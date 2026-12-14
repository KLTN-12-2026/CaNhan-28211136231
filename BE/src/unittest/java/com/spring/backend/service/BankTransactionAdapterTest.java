package com.spring.backend.services;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.spring.backend.adapter.bank.BankQrProperties;
import com.spring.backend.adapter.bank.BankTransactionAdapter;
import com.spring.backend.adapter.bank.dto.BankTransactionDto;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

@DisplayName("BankTransactionAdapter parsing tests")
class BankTransactionAdapterTest {

  private final BankTransactionAdapter adapter =
      new BankTransactionAdapter(new BankQrProperties(), new ObjectMapper(), RestClient.builder());

  /** Payload thực tế từ API Thuê API Bank phiên bản V2 */
  private static final String V2_PAYLOAD =
      """
      {
        "status": "success",
        "message": "Thành công",
        "transactions": [
          {
            "transactionID": "ab08423acb006b8a389b726bfe92c080",
            "amount": 129,
            "description": "Lai nhap von",
            "transactionDate": "19/11/2026",
            "type": "IN"
          },
          {
            "transactionID": "e92f498b63549a5af8fabe1516c4aed2",
            "amount": 5000000,
            "description": "NGUYEN VAN HUNG Chuyen tien GD 6317BIDVELLZ4A8U 131126-21:06:02",
            "transactionDate": "13/11/2026",
            "type": "IN"
          }
        ]
      }
      """;

  /** Payload thực tế từ API Thuê API Bank phiên bản V1 */
  private static final String V1_PAYLOAD =
      """
      {
        "time": "2024-04-05T22:00:38.033+07:00",
        "codeStatus": 200,
        "messageStatus": "success",
        "data": [
          {
            "amount": 100000,
            "accountName": "TKTT TRUC TUYEN KHTN (CN) VND",
            "receiverName": "HA VIET ANH",
            "transactionNumber": 2505,
            "description": "HA VIET ANH chuyen khoan-310324-18:45:33 957110",
            "bankName": "MB - NH TMCP QUAN DOI",
            "isOnline": true,
            "postingDate": 1711904400000,
            "type": "OUT",
            "receiverAccountNumber": "",
            "currency": "VND",
            "account": 16687381,
            "activeDatetime": 1711885534000,
            "effectiveDate": 1711904400000
          },
          {
            "amount": 100000,
            "description": "RW5843 GD 111973-033124 17:02:18",
            "transactionNumber": 2504,
            "type": "IN",
            "effectiveDate": 1711904400000
          }
        ],
        "redisTook": 0
      }
      """;

  @Nested
  @DisplayName("parse")
  class ParseTests {

    @Test
    @DisplayName("đọc được danh sách giao dịch từ payload V2")
    void parsesV2Payload() {
      List<BankTransactionDto> result = adapter.parse(V2_PAYLOAD);

      assertThat(result).hasSize(2);
      assertThat(result.get(0).getTransactionId()).isEqualTo("ab08423acb006b8a389b726bfe92c080");
      assertThat(result.get(0).getAmount()).isEqualByComparingTo("129");
      assertThat(result.get(0).getDescription()).isEqualTo("Lai nhap von");
      assertThat(result.get(0).isIncoming()).isTrue();
      assertThat(result.get(0).getTransactionDate()).isNotNull();
    }

    @Test
    @DisplayName("đọc được danh sách giao dịch từ payload V1")
    void parsesV1Payload() {
      List<BankTransactionDto> result = adapter.parse(V1_PAYLOAD);

      assertThat(result).hasSize(2);
      assertThat(result.get(0).getTransactionId()).isEqualTo("2505");
      assertThat(result.get(0).isIncoming()).isFalse();
      assertThat(result.get(0).getBankName()).isEqualTo("MB - NH TMCP QUAN DOI");
      assertThat(result.get(1).getTransactionId()).isEqualTo("2504");
      assertThat(result.get(1).isIncoming()).isTrue();
    }

    @Test
    @DisplayName("payload không có danh sách giao dịch — trả về danh sách rỗng")
    void emptyPayload_returnsEmptyList() {
      assertThat(adapter.parse("{\"status\":\"success\",\"transactions\":[]}")).isEmpty();
    }

    @Test
    @DisplayName("token hết hạn — ném lỗi với thông báo rõ ràng")
    void expiredToken_throwsException() {
      org.assertj.core.api.Assertions.assertThatThrownBy(
              () -> adapter.parse("{\"exp\":\"token expired\"}"))
          .isInstanceOf(IllegalStateException.class)
          .hasMessageContaining("token");
    }
  }
}
