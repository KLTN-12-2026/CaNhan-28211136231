package com.spring.backend.adapter.bank.dto;

import java.math.BigDecimal;
import java.time.Instant;
import lombok.Builder;
import lombok.Data;

/** Một giao dịch ngân hàng chuẩn hoá, đã đọc từ nhiều phiên bản API khác nhau. */
@Data
@Builder
public class BankTransactionDto {

  /** Mã giao dịch — dùng làm khoá chống xử lý trùng */
  private String transactionId;

  /** Số tiền giao dịch (VND) */
  private BigDecimal amount;

  /** Nội dung chuyển khoản */
  private String description;

  /** Loại giao dịch: IN (tiền vào) hoặc OUT (tiền ra) */
  private String type;

  /** Tên người nhận */
  private String receiverName;

  /** Tên ngân hàng của giao dịch */
  private String bankName;

  /** Số tài khoản người nhận */
  private String receiverAccountNumber;

  /** Thời điểm giao dịch */
  private Instant transactionDate;

  /**
   * Giao dịch đi vào tài khoản hay không.
   *
   * <p>Chỉ xử lý giao dịch tiền VÀO.
   */
  public boolean isIncoming() {
    return type != null && "IN".equalsIgnoreCase(type.trim());
  }
}
