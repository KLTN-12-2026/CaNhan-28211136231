package com.spring.backend.adapter.bank;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.spring.backend.adapter.bank.dto.BankTransactionDto;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Adapter đọc lịch sử giao dịch từ API Thuê API Bank.
 *
 * <p>Hỗ trợ 3 phiên bản endpoint:
 *
 * <ul>
 *   <li>V1 — {@code GET /historyapiacb/{token}} — trả về {@code codeStatus} + {@code data[]}
 *   <li>V2 — {@code GET /historyapiacbv2/{token}} — trả về {@code transactions[]}
 *   <li>V3 — {@code GET /historyapiacbv3/{password}/{account}/{token}} — trả về {@code
 *       transactions[]}
 * </ul>
 *
 * <p>Adapter chuẩn hoá dữ liệu về {@link BankTransactionDto} để phần đối soát không phụ thuộc vào
 * phiên bản API.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class BankTransactionAdapter {

  private final BankQrProperties properties;
  private final ObjectMapper objectMapper;
  private final RestClient.Builder restClientBuilder;

  /** Lấy lịch sử giao dịch mới nhất của tài khoản nhận tiền. */
  public List<BankTransactionDto> fetchRecentTransactions() {
    String token = properties.getThueApiToken();
    if (token == null || token.isBlank()) {
      throw new IllegalStateException(
          "Chưa cấu hình token đối soát giao dịch (THUE_API_BANK_TOKEN)");
    }

    String url = buildHistoryUrl(token);
    log.info("Đang lấy lịch sử giao dịch từ {}", maskUrl(url));

    String raw;
    try {
      raw =
          restClientBuilder
              .baseUrl(properties.getThueApiBaseUrl())
              .build()
              .get()
              .uri(url)
              .header("Accept", "application/json")
              .retrieve()
              .body(String.class);
    } catch (Exception e) {
      throw new IllegalStateException(
          "Không gọi được API lịch sử giao dịch ngân hàng: " + e.getMessage(), e);
    }

    if (raw == null || raw.isBlank()) {
      return List.of();
    }

    return parse(raw);
  }

  /** Dựng URL endpoint theo phiên bản đã cấu hình. */
  private String buildHistoryUrl(String token) {
    String version = properties.getThueApiVersion() == null ? "v1" : properties.getThueApiVersion();
    return switch (version.toLowerCase()) {
      case "v2" -> "/historyapiacbv2/" + token;
      case "v3" ->
          "/historyapiacbv3/"
              + properties.getAccountNumber()
              + "/"
              + properties.getAccountNumber()
              + "/"
              + token;
      default -> "/historyapiacb/" + token;
    };
  }

  /** Phân tích payload của cả 3 phiên bản về danh sách giao dịch chuẩn hoá. */
  public List<BankTransactionDto> parse(String raw) {
    try {
      JsonNode root = objectMapper.readTree(raw);

      // V1 trả về {"exp": "..."} khi token hết hạn
      if (root.has("exp")) {
        throw new IllegalStateException(
            "Token API ngân hàng không hợp lệ: " + root.get("exp").asText());
      }

      JsonNode array = null;
      for (String field : new String[] {"data", "transactions"}) {
        if (root.has(field) && root.get(field).isArray()) {
          array = root.get(field);
          break;
        }
      }

      if (array == null) {
        log.warn("API ngân hàng không trả về danh sách giao dịch: {}", abbreviate(raw));
        return List.of();
      }

      List<BankTransactionDto> result = new ArrayList<>();
      for (JsonNode node : array) {
        BankTransactionDto dto = toDto(node);
        if (dto != null) {
          result.add(dto);
        }
      }
      return result;
    } catch (IllegalStateException e) {
      throw e;
    } catch (Exception e) {
      throw new IllegalStateException(
          "Không đọc được dữ liệu giao dịch ngân hàng: " + e.getMessage(), e);
    }
  }

  /** Chuyển một node JSON của bất kỳ phiên bản nào về DTO chuẩn hoá. */
  private BankTransactionDto toDto(JsonNode node) {
    String transactionId = firstText(node, "transactionID", "transactionNumber", "transactionId");
    if (transactionId == null || transactionId.isBlank()) {
      return null;
    }

    BigDecimal amount = firstDecimal(node, "amount");
    if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
      return null;
    }

    return BankTransactionDto.builder()
        .transactionId(transactionId)
        .amount(amount)
        .description(firstText(node, "description", "transferContent"))
        .type(firstText(node, "type"))
        .receiverName(firstText(node, "receiverName"))
        .bankName(firstText(node, "bankName"))
        .receiverAccountNumber(firstText(node, "receiverAccountNumber"))
        .transactionDate(firstInstant(node))
        .build();
  }

  private String firstText(JsonNode node, String... fields) {
    for (String field : fields) {
      JsonNode value = node.get(field);
      if (value != null && !value.isNull()) {
        String text = value.asText();
        if (text != null && !text.isBlank()) {
          return text.trim();
        }
      }
    }
    return null;
  }

  private BigDecimal firstDecimal(JsonNode node, String... fields) {
    for (String field : fields) {
      JsonNode value = node.get(field);
      if (value != null && value.isNumber()) {
        return value.decimalValue();
      }
      if (value != null && value.isTextual()) {
        try {
          return new BigDecimal(value.asText().replaceAll("[^0-9.\\-]", ""));
        } catch (NumberFormatException ignored) {
          // thử field tiếp theo
        }
      }
    }
    return null;
  }

  /** Đọc thời điểm giao dịch — hỗ trợ epoch millis (V1) và chuỗi ngày giờ (V2/V3). */
  private Instant firstInstant(JsonNode node) {
    for (String field : new String[] {"effectiveDate", "postingDate", "transactionDate"}) {
      JsonNode value = node.get(field);
      if (value == null || value.isNull()) {
        continue;
      }
      if (value.isNumber()) {
        return Instant.ofEpochMilli(value.asLong());
      }
      String text = value.asText().trim();
      if (text.isEmpty()) {
        continue;
      }
      try {
        // Định dạng V3: 2026-09-19 10:24:36
        if (text.matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}")) {
          return java.time.LocalDateTime.parse(text.replace(" ", "T"))
              .atZone(java.time.ZoneId.systemDefault())
              .toInstant();
        }
        // Định dạng V2: 01/02/2024
        if (text.matches("\\d{2}/\\d{2}/\\d{4}")) {
          return java.time.LocalDate.parse(
                  text, java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"))
              .atStartOfDay(java.time.ZoneId.systemDefault())
              .toInstant();
        }
        return Instant.parse(text);
      } catch (Exception ignored) {
        // bỏ qua định dạng không nhận diện được
      }
    }
    return null;
  }

  /** Che token trong URL trước khi ghi log. */
  private String maskUrl(String url) {
    return url.replaceAll("/[^/]{16,}$", "/***");
  }

  private String abbreviate(String text) {
    return text.length() > 300 ? text.substring(0, 300) + "..." : text;
  }
}
