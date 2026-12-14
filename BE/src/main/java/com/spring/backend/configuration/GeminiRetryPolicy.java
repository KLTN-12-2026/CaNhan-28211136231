package com.spring.backend.configuration;

import com.spring.backend.exception.AIRateLimitException;
import org.springframework.ai.retry.NonTransientAiException;
import org.springframework.ai.retry.TransientAiException;
import org.springframework.retry.RetryContext;
import org.springframework.retry.RetryPolicy;
import org.springframework.retry.context.RetryContextSupport;
import org.springframework.web.client.ResourceAccessException;

public class GeminiRetryPolicy implements RetryPolicy {
  private final int maxAttempts;
  private final AiRequestTimeout aiRequestTimeout;

  public GeminiRetryPolicy(int maxAttempts, AiRequestTimeout aiRequestTimeout) {
    this.maxAttempts = maxAttempts;
    this.aiRequestTimeout = aiRequestTimeout;
  }

  @Override
  public boolean canRetry(RetryContext context) {
    if (Thread.currentThread().isInterrupted() || context.getRetryCount() >= maxAttempts) {
      return false;
    }
    if (aiRequestTimeout.isOcrRequest() && aiRequestTimeout.remainingOcrNanos() == 0) {
      return false;
    }

    Throwable failure = context.getLastThrowable();
    if (failure == null) {
      return true;
    }
    if (aiRequestTimeout.isOcrRequest() && hasHttpStatus(failure, 503)) {
      return false;
    }
    for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
      if (cause instanceof TransientAiException
          || cause instanceof ResourceAccessException
          || cause instanceof AIRateLimitException) {
        return true;
      }
    }
    return false;
  }

  private boolean hasHttpStatus(Throwable failure, int statusCode) {
    for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
      if (cause instanceof org.springframework.web.client.RestClientResponseException response
          && response.getStatusCode().value() == statusCode) {
        return true;
      }
      if ((cause instanceof NonTransientAiException || cause instanceof TransientAiException)
          && cause.getMessage() != null
          && cause.getMessage().matches("(?s)^(?:HTTP\\s+)?" + statusCode + "\\b.*")) {
        return true;
      }
    }
    return false;
  }

  @Override
  public RetryContext open(RetryContext parent) {
    return new RetryContextSupport(parent);
  }

  @Override
  public void close(RetryContext context) {}

  @Override
  public void registerThrowable(RetryContext context, Throwable throwable) {
    ((RetryContextSupport) context).registerThrowable(throwable);
  }

  @Override
  public int getMaxAttempts() {
    return maxAttempts;
  }
}
