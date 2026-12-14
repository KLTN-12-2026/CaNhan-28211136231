package com.spring.backend.adapter.ai;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.spring.backend.exception.AIRateLimitException;
import com.spring.backend.exception.AIServiceException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.ai.retry.NonTransientAiException;
import org.springframework.ai.retry.TransientAiException;
import org.springframework.web.client.RestClientResponseException;

final class AIProviderErrors {
  private AIProviderErrors() {}

  static boolean hasHttpStatus(Throwable failure, int statusCode) {
    for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
      if (cause instanceof RestClientResponseException response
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

  static AIServiceException wrap(String message, Throwable failure) {
    if (failure instanceof AIServiceException aiFailure) return aiFailure;
    for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
      boolean rateLimited =
          cause instanceof RestClientResponseException response
              ? response.getStatusCode().value() == 429
              : (cause instanceof NonTransientAiException || cause instanceof TransientAiException)
                  && cause.getMessage() != null
                  && cause.getMessage().matches("(?s)^(?:HTTP\\s+)?429\\b.*");
      if (!rateLimited) continue;
      String body =
          cause instanceof RestClientResponseException response
              ? response.getResponseBodyAsString()
              : cause.getMessage();
      boolean dailyQuota = false;
      Long retryAfter = null;
      try {
        int start = body.indexOf('{');
        int end = body.lastIndexOf('}');
        if (start >= 0 && end > start) {
          var error = new ObjectMapper().readTree(body.substring(start, end + 1)).path("error");
          for (var detail : error.path("details")) {
            if (detail.path("@type").asText().endsWith("QuotaFailure")) {
              for (var violation : detail.path("violations")) {
                if (violation.path("quotaId").asText().contains("PerDay")) dailyQuota = true;
              }
            }
            if (detail.path("@type").asText().endsWith("RetryInfo")) {
              String delay = detail.path("retryDelay").asText();
              if (delay.matches("[0-9]+(?:\\.[0-9]+)?s")) {
                long seconds =
                    new BigDecimal(delay.substring(0, delay.length() - 1))
                        .setScale(0, RoundingMode.CEILING)
                        .longValueExact();
                if (seconds > 0) retryAfter = seconds;
              }
            }
          }
        }
      } catch (JsonProcessingException | ArithmeticException ex) {
        // Keep the HTTP 429 classification even when provider details are malformed.
      }
      return new AIRateLimitException(dailyQuota, retryAfter, failure);
    }
    return new AIServiceException(message, failure);
  }
}
