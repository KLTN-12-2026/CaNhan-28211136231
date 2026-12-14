package com.spring.backend.dto.product;

import com.spring.backend.enums.OrderStatus;
import com.spring.backend.enums.PaymentStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Thông tin quản lý gia hạn hợp đồng (ADMIN).
 *
 * <p>Dùng cho bảng "Quản lý gia hạn" trong dashboard: theo dõi số lần gia hạn, tiền gia hạn đã thu,
 * kỳ hạn hiện tại và trạng thái thanh toán.
 */
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ExtensionManagementDto {

  /** Id sản phẩm được gia hạn */
  private Long productId;

  /** Mã sản phẩm */
  private String productCode;

  /** Tên sản phẩm */
  private String productName;

  /** Tên chủ thế chấp */
  private String customerName;

  /** Id chủ thế chấp */
  private Long customerId;

  /** Tiền gốc (giá thế chấp) — dùng để tính tổng tiền chuộc */
  private Double principal;

  /** Ngày bắt đầu kỳ hạn hiện tại */
  private LocalDate startDate;

  /** Ngày kết thúc kỳ hạn hiện tại */
  private LocalDate endDate;

  /** Số lần đã gia hạn */
  private Integer extensionCount;

  /** Tổng tiền gia hạn đã thu */
  private Double totalExtensionFee;

  /** Tổng tiền chuộc hiện tại (KHÔNG bao gồm tiền gia hạn) */
  private BigDecimal redemptionTotal;

  /** Id đơn hàng thanh toán phí gia hạn gần nhất */
  private Long lastOrderId;

  /** Số ngày gia hạn của lần gần nhất */
  private Integer lastExtensionDays;

  /** Trạng thái thanh toán của lần gia hạn gần nhất */
  private PaymentStatus lastPaymentStatus;

  /** Trạng thái đơn hàng gia hạn gần nhất */
  private OrderStatus lastOrderStatus;

  /** Thời điểm thanh toán thành công lần gần nhất */
  private Instant lastPaidAt;

  /** Trạng thái sản phẩm */
  private String productStatus;
}
