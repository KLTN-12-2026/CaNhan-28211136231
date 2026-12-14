package com.spring.backend.adapter.ai;

import static org.assertj.core.api.Assertions.*;

import com.spring.backend.controller.GlobalExceptionHandler;
import com.spring.backend.exception.AIRateLimitException;
import com.spring.backend.exception.AIServiceException;
import org.junit.jupiter.api.Test;
import org.springframework.ai.retry.NonTransientAiException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;

class AIProviderErrorsUT {
  @Test
  void geminiDailyQuotaPreservesRetryTimeAndReturnsVietnameseError() {
    String body =
        """
        HTTP 429 - [{"error":{"code":429,"status":"RESOURCE_EXHAUSTED",
        "message":"private-provider-message",
        "details":[
          {"@type":"type.googleapis.com/google.rpc.QuotaFailure",
           "violations":[{"quotaId":"GenerateRequestsPerDayPerProjectPerModel-FreeTier"}]},
          {"@type":"type.googleapis.com/google.rpc.RetryInfo","retryDelay":"76598s"}
        ]}}]
        """;
    var failure =
        AIProviderErrors.wrap("AI image request failed", new NonTransientAiException(body));
    assertThat(failure).isInstanceOf(AIRateLimitException.class);
    var limited = (AIRateLimitException) failure;
    assertThat(limited.isDailyQuotaExceeded()).isTrue();
    assertThat(limited.getRetryAfterSeconds()).isEqualTo(76598L);
    var response = new GlobalExceptionHandler().handleAIRateLimitException(limited);
    assertThat(response.getStatusCode().value()).isEqualTo(429);
    assertThat(response.getHeaders().getFirst("Retry-After")).isEqualTo("76598");
    assertThat(response.getBody().getError().getCode()).isEqualTo("AI_QUOTA_EXCEEDED");
    assertThat(response.getBody().getError().getMessage())
        .contains("hết hạn mức", "21 giờ 17 phút")
        .doesNotContain("private-provider-message");
  }

  @Test
  void shortRateLimitDoesNotClaimThatDailyQuotaWasExhausted() {
    var cause =
        HttpClientErrorException.create(
            HttpStatus.TOO_MANY_REQUESTS,
            "Too Many Requests",
            HttpHeaders.EMPTY,
            "{}".getBytes(java.nio.charset.StandardCharsets.UTF_8),
            null);
    var limited = (AIRateLimitException) AIProviderErrors.wrap("AI unavailable", cause);
    assertThat(limited.isDailyQuotaExceeded()).isFalse();
    var response = new GlobalExceptionHandler().handleAIRateLimitException(limited);
    assertThat(response.getBody().getError().getCode()).isEqualTo("AI_RATE_LIMITED");
    assertThat(response.getHeaders()).doesNotContainKey("Retry-After");
  }

  @Test
  void malformedDetailsKeepRateLimitClassification() {
    var failure =
        AIProviderErrors.wrap(
            "AI unavailable", new NonTransientAiException("HTTP 429 - invalid json"));
    assertThat(failure).isInstanceOf(AIRateLimitException.class);
    assertThat(((AIRateLimitException) failure).getRetryAfterSeconds()).isNull();
  }

  @Test
  void nestedQuotaExceptionIsDetected() {
    var cause = new IllegalStateException("wrapped", new NonTransientAiException("HTTP 429 - []"));
    assertThat(AIProviderErrors.wrap("AI unavailable", cause))
        .isInstanceOf(AIRateLimitException.class);
  }

  @Test
  void unrelatedErrorsAndAlreadyMappedErrorsRetainTheirMeaning() {
    var cause = new IllegalStateException("HTTP 429 in untrusted user data");
    var mapped = AIProviderErrors.wrap("AI image request failed", cause);
    assertThat(mapped).isExactlyInstanceOf(AIServiceException.class).hasCause(cause);
    assertThat(AIProviderErrors.wrap("again", mapped)).isSameAs(mapped);
  }
}
