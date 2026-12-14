package com.spring.backend.dto.cart;

import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class CartItemResponseDto {
  private Long cartItemId;
  private Long productId;
  private String productName;
  private String image;

  /** Giá gốc (giá trị định giá) của sản phẩm */
  private BigDecimal price;

  /**
   * Tổng tiền chuộc (P + tiền lãi + phí dịch vụ) — null nếu sản phẩm không còn hiệu lực tính lãi
   */
  private BigDecimal redemptionPrice;

  /** Giá đăng thanh lý — dùng cho người mua không phải chủ thế chấp */
  private BigDecimal liquidationPrice;

  /**
   * Đơn giá thực tế áp dụng cho người đang đăng nhập.
   *
   * <p>REDEMPTION = tổng tiền chuộc; LIQUIDATION = giá đăng thanh lý; ORIGINAL = giá gốc.
   */
  private BigDecimal effectivePrice;

  /** Nhãn của đơn giá: REDEMPTION / LIQUIDATION / ORIGINAL */
  private String priceType;

  /** Id của chủ thế chấp — người mua này sẽ mua với giá chuộc */
  private Long customerId;

  /** Giá thế chấp gốc — tiền gốc dùng để tính tổng tiền chuộc */
  private BigDecimal pawnPrice;

  /** Tổng tiền gia hạn đã phát sinh — đã cộng vào Tổng tiền chuộc */
  private BigDecimal extensionFee;

  private Integer quantity;
  private String status;
  private Boolean isActived;

  /** Trạng thái của sản phẩm (NEW / IN_PROGRESS / EXPIRED / LIQUIDATION / SOLD_OUT) */
  private String productStatus;

  /** Ngày giải ngân — dùng để tính số ngày khách cầm đồ */
  private LocalDate startDate;

  /** Ngày kết thúc hợp đồng */
  private LocalDate endDate;
}
