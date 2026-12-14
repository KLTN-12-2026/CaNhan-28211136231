package com.spring.backend.utils;

import com.spring.backend.entity.ProductEntity;
import com.spring.backend.enums.ProductStatus;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Phân giá sản phẩm theo vai trò của người mua.
 *
 * <p>Quy tắc:
 *
 * <ul>
 *   <li>Sản phẩm đang thế chấp (NEW / IN_PROGRESS / EXPIRED): Tổng tiền chuộc = Tiền gốc + Tiền lãi
 *       + Phí dịch vụ.
 *   <li>Sản phẩm đã đăng thanh lý (LIQUIDATION): luôn dùng <b>Giá đăng thanh lý</b>
 *       (liquidationPrice), áp dụng cho mọi khách hàng.
 *   <li>Các trạng thái khác: giá gốc của mục giỏ hàng.
 * </ul>
 */
public final class PricingCalculator {

  /** Nhãn giá: tổng tiền chuộc */
  public static final String PRICE_TYPE_REDEMPTION = "REDEMPTION";

  /** Nhãn giá: giá đăng thanh lý */
  public static final String PRICE_TYPE_LIQUIDATION = "LIQUIDATION";

  /** Nhãn giá: giá gốc */
  public static final String PRICE_TYPE_ORIGINAL = "ORIGINAL";

  private PricingCalculator() {}

  /** Sản phẩm còn đang được khách thế chấp (chưa thanh lý, chưa chuộc). */
  public static boolean isPawning(ProductStatus status) {
    return status == ProductStatus.NEW
        || status == ProductStatus.IN_PROGRESS
        || status == ProductStatus.EXPIRED;
  }

  /** Sản phẩm đã được đăng thanh lý. */
  public static boolean isLiquidation(ProductStatus status) {
    return status == ProductStatus.LIQUIDATION;
  }

  /** Người mua có phải chủ thế chấp (người cầm đồ) của sản phẩm hay không. */
  public static boolean isOwner(ProductEntity product, Long buyerId) {
    if (product == null || buyerId == null || product.getCustomer() == null) {
      return false;
    }
    return buyerId.equals(product.getCustomer().getId());
  }

  /** Đơn giá áp dụng cho người mua cụ thể. */
  public static BigDecimal resolveUnitPrice(
      ProductEntity product, Long buyerId, BigDecimal fallbackPrice, LocalDate today) {
    if (product == null) {
      return fallbackPrice != null ? fallbackPrice : BigDecimal.ZERO;
    }

    ProductStatus status = product.getStatus();

    if (isLiquidation(status)) {
      // Đã đăng thanh lý → mọi khách hàng đều mua theo giá đăng thanh lý
      if (product.getLiquidationPrice() != null && product.getLiquidationPrice() > 0) {
        return BigDecimal.valueOf(product.getLiquidationPrice());
      }
      return BigDecimal.valueOf(product.getPrice());
    }

    if (isPawning(status)) {
      return PawningCalculator.calcRedemptionTotal(product, today);
    }

    if (fallbackPrice != null) {
      return fallbackPrice;
    }
    return BigDecimal.valueOf(product.getPrice());
  }

  /** Nhãn hiển thị của đơn giá vừa resolve. */
  public static String resolvePriceType(ProductEntity product, Long buyerId) {
    if (product == null) {
      return PRICE_TYPE_ORIGINAL;
    }
    ProductStatus status = product.getStatus();
    if (isLiquidation(status)) {
      return PRICE_TYPE_LIQUIDATION;
    }
    if (isPawning(status)) {
      return PRICE_TYPE_REDEMPTION;
    }
    return PRICE_TYPE_ORIGINAL;
  }
}
