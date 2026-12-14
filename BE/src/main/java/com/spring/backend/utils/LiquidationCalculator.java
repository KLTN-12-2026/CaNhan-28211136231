package com.spring.backend.utils;

import com.spring.backend.entity.ProductEntity;
import com.spring.backend.enums.ProductStatus;

/**
 * Tính giá đăng thanh lý cho sản phẩm thế chấp.
 *
 * <p>Quy tắc nghiệp vụ: giá đăng thanh lý được tính trên giá trị định giá của sản phẩm:
 *
 * <pre>
 *   Giá đăng thanh lý = Giá trị định giá + 15% × Giá trị định giá
 *                     = Giá trị định giá × 1,15
 * </pre>
 *
 * <p>Ví dụ: giá trị định giá 10.000.000 ₫ ⇒ giá đăng thanh lý 11.500.000 ₫.
 *
 * <p>Giá trị định giá được lấy từ {@code pawnPrice} (giá thế chấp gốc tại thời điểm giải ngân) vì
 * {@code price} có thể đã bị thay đổi theo giá đăng thanh lý.
 */
public final class LiquidationCalculator {

  /** Tỉ lệ cộng thêm vào giá trị định giá để tính giá đăng thanh lý: 15%. */
  public static final double LIQUIDATION_MARKUP_RATE = 0.15;

  /** Hệ số nhân của giá trị định giá để tính giá đăng thanh lý: 1,15. */
  public static final double LIQUIDATION_MULTIPLIER = 1 + LIQUIDATION_MARKUP_RATE;

  private LiquidationCalculator() {}

  /**
   * Sản phẩm có đang được khách thế chấp giữ hay không.
   *
   * <p>Gồm {@code NEW}, {@code IN_PROGRESS} và {@code EXPIRED}. Sản phẩm đã đăng thanh lý hoặc đã
   * bán thì không còn xét nữa.
   */
  public static boolean isPawning(ProductStatus status) {
    return status == ProductStatus.NEW
        || status == ProductStatus.IN_PROGRESS
        || status == ProductStatus.EXPIRED;
  }

  /** Giá trị định giá (tiền gốc) của sản phẩm. */
  public static double principalOf(ProductEntity product) {
    if (product == null) {
      return 0;
    }
    return product.getPrincipal();
  }

  /**
   * Giá đăng thanh lý = Giá trị định giá + 15% (làm tròn về đồng).
   *
   * @param product Sản phẩm cần tính giá đăng thanh lý
   * @return giá đăng thanh lý, hoặc {@code 0} nếu không tính được
   */
  public static double autoLiquidationPrice(ProductEntity product) {
    double principal = principalOf(product);
    if (principal <= 0) {
      return 0;
    }
    return Math.round(principal * LIQUIDATION_MULTIPLIER);
  }

  /**
   * Sản phẩm đã qua ngày kết thúc hợp đồng hay chưa.
   *
   * @param endDate Ngày kết thúc hợp đồng
   * @param today Ngày hiện tại
   */
  public static boolean isPastEndDate(java.time.LocalDate endDate, java.time.LocalDate today) {
    return endDate != null && endDate.isBefore(today);
  }
}
