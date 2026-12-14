package com.spring.backend.controller;

import com.spring.backend.adapter.mail.MailDeliveryException;
import com.spring.backend.dto.chat.ChatResponseDto;
import com.spring.backend.exception.AIRateLimitException;
import com.spring.backend.exception.AIServiceException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.HashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

  @ExceptionHandler(AIRateLimitException.class)
  public ResponseEntity<ChatResponseDto<Object>> handleAIRateLimitException(
      AIRateLimitException ex) {
    log.warn(
        "AI provider rate limit exceeded: dailyQuota={}, retryAfterSeconds={}",
        ex.isDailyQuotaExceeded(),
        ex.getRetryAfterSeconds());
    String message =
        ex.isDailyQuotaExceeded()
            ? "Dịch vụ AI đã hết hạn mức sử dụng trong ngày nên chưa thể đọc ảnh CCCD hoặc trả lời yêu cầu. "
                + "Vui lòng chờ hạn mức được đặt lại hoặc liên hệ quản trị viên để kiểm tra gói dịch vụ."
            : "Dịch vụ AI đang vượt giới hạn lượt gọi. Vui lòng chờ rồi thử lại.";
    if (ex.getRetryAfterSeconds() != null) {
      long minutes = ex.getRetryAfterSeconds() / 60 + (ex.getRetryAfterSeconds() % 60 == 0 ? 0 : 1);
      String wait =
          minutes >= 60 ? minutes / 60 + " giờ " + minutes % 60 + " phút" : minutes + " phút";
      message += " Thời gian chờ theo nhà cung cấp: khoảng " + wait + ".";
    }
    var response = ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS);
    if (ex.getRetryAfterSeconds() != null) {
      response.header("Retry-After", ex.getRetryAfterSeconds().toString());
    }
    return response.body(
        new ChatResponseDto<>(
            message, ex.isDailyQuotaExceeded() ? "AI_QUOTA_EXCEEDED" : "AI_RATE_LIMITED"));
  }

  @ExceptionHandler(AIServiceException.class)
  public ResponseEntity<ChatResponseDto<Object>> handleAIServiceException(AIServiceException ex) {
    log.warn("AI provider request failed", ex);
    return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
        .body(
            new ChatResponseDto<>(
                "Dịch vụ AI hiện không khả dụng. Vui lòng thử lại sau hoặc liên hệ quản trị viên.",
                "AI_UNAVAILABLE"));
  }

  /** Lỗi gửi email (quên mật khẩu) */
  @ExceptionHandler(MailDeliveryException.class)
  public ResponseEntity<Map<String, Object>> handleMailDeliveryException(MailDeliveryException ex) {
    log.warn("Không gửi được email: {}", ex.getMessage());
    return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
        .body(
            Map.of(
                "status",
                HttpStatus.SERVICE_UNAVAILABLE.value(),
                "error",
                "Mail Delivery Error",
                "message",
                ex.getMessage() == null
                    ? "Không gửi được email. Vui lòng thử lại sau."
                    : ex.getMessage()));
  }

  // 🔍 Handle 404 - resource not found (prevent catching SpringDoc/static endpoints as 500)
  @ExceptionHandler(NoResourceFoundException.class)
  public ResponseEntity<Map<String, Object>> handleNoResourceFoundException(
      NoResourceFoundException ex) {
    Map<String, Object> body = new HashMap<>();
    body.put("status", HttpStatus.NOT_FOUND.value());
    body.put("error", "🔍 Not Found");
    body.put("message", ex.getMessage());
    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
  }

  // 🧩 Handle specific exceptions
  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<Map<String, Object>> handleValidationException(
      MethodArgumentNotValidException ex) {
    Map<String, Object> body = new HashMap<>();
    body.put("status", HttpStatus.BAD_REQUEST.value());
    body.put("error", "🚨 Validation Error");

    Map<String, String> fieldErrors = new HashMap<>();
    ex.getBindingResult()
        .getFieldErrors()
        .forEach(err -> fieldErrors.put(err.getField(), err.getDefaultMessage()));

    body.put("details", fieldErrors);

    log.warn("❗ Validation error: {}", fieldErrors);
    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
  }

  // 🔒 Handle authentication errors (e.g., Bad Credentials)
  @ExceptionHandler(AuthenticationException.class)
  public ResponseEntity<Map<String, Object>> handleAuthenticationException(
      AuthenticationException ex) {
    Map<String, Object> body = new HashMap<>();
    body.put("status", HttpStatus.UNAUTHORIZED.value());
    body.put("error", "🔑 Unauthorized");
    body.put("message", ex.getMessage());

    log.warn("🔐 Authentication failed: {}", ex.getMessage());
    return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(body);
  }

  @ExceptionHandler(io.jsonwebtoken.JwtException.class)
  public ResponseEntity<Map<String, Object>> handleInvalidJwt(io.jsonwebtoken.JwtException ex) {
    return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
        .body(
            Map.of(
                "status",
                401,
                "error",
                "Unauthorized",
                "message",
                "Phiên đăng nhập đã hết hạn hoặc không hợp lệ. Vui lòng đăng nhập lại."));
  }

  // 🧱 Catch all known exceptions
  @ExceptionHandler(org.springframework.web.server.ResponseStatusException.class)
  public ResponseEntity<Map<String, Object>> handleResponseStatus(
      org.springframework.web.server.ResponseStatusException ex) {
    return ResponseEntity.status(ex.getStatusCode())
        .body(
            Map.of(
                "status",
                ex.getStatusCode().value(),
                "message",
                ex.getReason() == null ? "Yêu cầu không hợp lệ." : ex.getReason()));
  }

  @ExceptionHandler(RuntimeException.class)
  public ResponseEntity<Map<String, Object>> handleRuntimeException(RuntimeException ex) {
    Map<String, Object> body = new HashMap<>();
    body.put("details", logErrorWithStackTrace(ex));
    body.put("status", HttpStatus.INTERNAL_SERVER_ERROR.value());
    body.put("error", "🚨 Runtime Error");
    body.put("message", ex.getMessage());
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
  }

  // 🧨 Catch absolutely everything else (fallback)
  @ExceptionHandler(Exception.class)
  public ResponseEntity<Map<String, Object>> handleGenericException(Exception ex) {
    Map<String, Object> body = new HashMap<>();
    body.put("details", logErrorWithStackTrace(ex));
    body.put("status", HttpStatus.INTERNAL_SERVER_ERROR.value());
    body.put("error", "🚨 Unexpected Error");
    body.put("message", ex.getMessage());
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
  }

  /** Utility — format stack trace like console */
  private String[] logErrorWithStackTrace(Exception ex) {
    StringWriter sw = new StringWriter();
    ex.printStackTrace(new PrintWriter(sw));

    return ExceptionUtils.getRootCauseStackTrace(ex);
  }
}
