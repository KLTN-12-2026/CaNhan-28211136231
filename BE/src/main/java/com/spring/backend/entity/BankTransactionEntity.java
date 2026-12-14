package com.spring.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

/** Giao dịch ngân hàng đã xử lý — dùng làm khoá chống xử lý trùng khi đối soát QR. */
@Entity
@Table(
    name = "bank_transactions",
    indexes = {@Index(name = "idx_bank_txn_code", columnList = "transaction_code")})
@Getter
@Setter
public class BankTransactionEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  /** Mã giao dịch của ngân hàng — duy nhất */
  @Column(name = "transaction_id", nullable = false, unique = true, length = 100)
  private String transactionId;

  /** Mã đơn hàng đã đối soát thành công */
  @Column(name = "order_id")
  private Long orderId;

  /** Nội dung chuyển khoản đã chuẩn hoá */
  @Column(name = "transaction_code", length = 100)
  private String transactionCode;

  @Column(name = "amount", precision = 18, scale = 2)
  private BigDecimal amount;

  @Column(name = "description", columnDefinition = "TEXT")
  private String description;

  @Column(name = "received_at")
  private Instant receivedAt;
}
