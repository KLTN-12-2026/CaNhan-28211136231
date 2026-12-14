package com.spring.backend.dto.product;

import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Kết quả báo giá / thanh toán gia hạn hợp đồng thế chấp.
 *
 * <p>Gia hạn chỉ được áp dụng khi thanh toán phí gia hạn thành công. Tiền gia hạn = P × (r_lãi +
 * r_phí) × số ngày gia hạn.
 */
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ExtensionResponseDto {

  /** Id sản phẩm được gia hạn */
  private Long productId;

  /** Ngày kết thúc hợp đồng hiện tại (trước khi áp dụng gia hạn) */
  private LocalDate endDate;

  /** Số ngày gia hạn */
  private Integer extensionDays;

  /** Tiền gia hạn của lần gia hạn này — số tiền khách phải thanh toán */
  private BigDecimal extensionFee;

  /** Tổng tiền gia hạn đã phát sinh từ trước đến nay */
  private BigDecimal totalExtensionFee;

  /** Số lần đã gia hạn */
  private Integer extensionCount;

  /** Tổng tiền chuộc hiện tại (KHÔNG bao gồm tiền gia hạn) */
  private BigDecimal redemptionTotal;

  /** Id đơn hàng thanh toán phí gia hạn — chỉ có khi đã tạo đơn */
  private Long orderId;

  /** Link thanh toán — chỉ có khi đã tạo đơn */
  private String paymentUrl;
}
