package com.spring.backend.exception;

public class AIRateLimitException extends AIServiceException {
  private final boolean dailyQuotaExceeded;
  private final Long retryAfterSeconds;

  public AIRateLimitException(boolean dailyQuotaExceeded, Long retryAfterSeconds, Throwable cause) {
    super("AI provider rate limit exceeded", cause);
    this.dailyQuotaExceeded = dailyQuotaExceeded;
    this.retryAfterSeconds = retryAfterSeconds;
  }

  public boolean isDailyQuotaExceeded() {
    return dailyQuotaExceeded;
  }

  public Long getRetryAfterSeconds() {
    return retryAfterSeconds;
  }
}
