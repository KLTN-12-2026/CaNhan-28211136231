package com.spring.backend.entity;

import com.spring.backend.enums.OrderStatus;
import com.spring.backend.enums.OrderType;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.*;
import lombok.experimental.SuperBuilder;

@Entity
@Table(
    name = "orders",
    indexes = {@Index(name = "idx_order_user", columnList = "user_id")})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@ToString(exclude = {"user", "items", "payment"})
@EqualsAndHashCode(callSuper = true)
public class OrderEntity extends BaseEntity {

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "user_id", nullable = false)
  private UserEntity user;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 20)
  @Builder.Default
  private OrderStatus status = OrderStatus.PENDING;

  /** Loại đơn hàng — PRODUCT_PURCHASE (mua sản phẩm) hoặc CONTRACT_EXTENSION (gia hạn) */
  @Enumerated(EnumType.STRING)
  @Column(name = "order_type", nullable = false, length = 30)
  @Builder.Default
  private OrderType orderType = OrderType.PRODUCT_PURCHASE;

  /**
   * Sản phẩm được gia hạn (chỉ dùng cho đơn CONTRACT_EXTENSION).
   *
   * <p>Dùng để áp dụng kỳ hạn mới sau khi thanh toán phí gia hạn thành công.
   */
  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "extension_product_id")
  private ProductEntity extensionProduct;

  /**
   * Số ngày gia hạn (chỉ dùng cho đơn CONTRACT_EXTENSION).
   *
   * <p>Ngày kết thúc mới = ngày kết thúc cũ + số ngày này.
   */
  @Column(name = "extension_days")
  private Integer extensionDays;

  /**
   * Ngày bắt đầu của kỳ cũ (chỉ dùng cho đơn CONTRACT_EXTENSION).
   *
   * <p>Khi thanh toán thành công: ngày bắt đầu mới = ngày kết thúc cũ, ngày kết thúc mới = ngày kết
   * thúc cũ + số ngày gia hạn. Nhờ đó lãi và phí dịch vụ của kỳ cũ bị xóa.
   */
  @Column(name = "previous_start_date")
  private LocalDate previousStartDate;

  /** Ngày kết thúc của kỳ cũ (chỉ dùng cho đơn CONTRACT_EXTENSION) */
  @Column(name = "previous_end_date")
  private LocalDate previousEndDate;

  /**
   * Đã áp dụng kỳ hạn mới hay chưa (chỉ dùng cho đơn CONTRACT_EXTENSION).
   *
   * <p>Dùng làm cờ idempotency để webhook gửi lặp không áp dụng kỳ hạn hai lần.
   */
  @Column(name = "extension_applied", nullable = false)
  @Builder.Default
  private Boolean extensionApplied = false;

  @Column(name = "total_amount", nullable = false, precision = 18, scale = 2)
  private BigDecimal totalAmount;

  /**
   * Mã nội dung chuyển khoản dùng cho thanh toán QR ngân hàng.
   *
   * <p>Sinh tự động khi tạo đơn. Nội dung chuyển khoản trên sao kê ngân hàng chứa mã này nên có thể
   * đối soát chính xác giao dịch với đơn hàng.
   */
  @Column(name = "payment_reference", length = 50)
  private String paymentReference;

  @Column(name = "note", columnDefinition = "TEXT")
  private String note;

  // Thông tin giao hàng — bắt buộc với đơn mua sản phẩm (PRODUCT_PURCHASE).
  // Đơn gia hạn hợp đồng (CONTRACT_EXTENSION) không giao hàng nên có thể để trống.
  @Column(name = "shipping_name", length = 255)
  private String shippingName;

  @Column(name = "shipping_phone", length = 20)
  private String shippingPhone;

  @Column(name = "shipping_address", columnDefinition = "TEXT")
  private String shippingAddress;

  @OneToMany(
      mappedBy = "order",
      cascade = CascadeType.ALL,
      orphanRemoval = true,
      fetch = FetchType.LAZY)
  @Builder.Default
  private List<OrderItemEntity> items = new ArrayList<>();

  @OneToOne(mappedBy = "order", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
  private PaymentEntity payment;
}
