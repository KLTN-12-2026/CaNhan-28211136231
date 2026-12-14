package com.spring.backend.utils;

import com.spring.backend.entity.ProductEntity;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Công thức tính tiền cầm đồ — Camdo Luxury
 *
 * <p>Gọi:
 *
 * <ul>
 *   <li>P = Tiền gốc (giá trị định giá)
 *   <li>N = Số ngày thực tế khách cầm đồ (từ ngày giải ngân đến ngày khách đến chuộc)
 * </ul>
 *
 * <p>Số ngày tính tiền:
 *
 * <ul>
 *   <li>N &lt;= 10 → D = 10 ngày (gói dịch vụ tối thiểu 10 ngày trong hợp đồng)
 *   <li>N &gt;= 11 → D = N ngày (tính chính xác theo từng ngày thực tế)
 * </ul>
 *
 * <p>Tiền lãi = P × 0,05% × N; Phí dịch vụ = P × 0,07% × D; Tổng tiền chuộc = P + Tiền lãi + Phí
 * dịch vụ.
 */
public final class PawningCalculator {

  /** Lãi suất tiền lãi mỗi ngày: 0,05% trên tiền gốc */
  public static final BigDecimal DAILY_INTEREST_RATE = new BigDecimal("0.0005");

  /** Phí dịch vụ mỗi ngày: 0,07% trên tiền gốc */
  public static final BigDecimal DAILY_SERVICE_FEE_RATE = new BigDecimal("0.0007");

  /** Gói dịch vụ tối thiểu áp dụng khi khách cầm dưới 10 ngày */
  public static final int MIN_BILLABLE_DAYS = 10;

  /** Số ngày gia hạn mặc định của mỗi lần gia hạn hợp đồng */
  public static final int DEFAULT_EXTENSION_DAYS = 30;

  private PawningCalculator() {}

  /**
   * Tính số ngày khách thực sự cầm đồ.
   *
   * <p>Nếu hợp đồng đã kết thúc (endDate &lt;= hôm nay) → N = endDate − startDate. Nếu hợp đồng
   * đang chạy → N = hôm nay − startDate.
   */
  public static long calcActualDays(LocalDate startDate, LocalDate endDate, LocalDate today) {
    if (startDate == null) {
      return 0;
    }
    LocalDate redemption = (endDate != null && endDate.isBefore(today)) ? endDate : today;
    long days = ChronoUnit.DAYS.between(startDate, redemption);
    return Math.max(0, days);
  }

  /** Số ngày tính tiền: tối thiểu 10 ngày theo thỏa thuận gói dịch vụ. */
  public static int calcBillableDays(long actualDays) {
    if (actualDays <= 0) {
      return MIN_BILLABLE_DAYS;
    }
    return actualDays <= MIN_BILLABLE_DAYS ? MIN_BILLABLE_DAYS : (int) actualDays;
  }

  /**
   * Tổng tiền chuộc của sản phẩm đang thế chấp.
   *
   * <p>Dùng giá thế chấp gốc ({@link ProductEntity#getPrincipal()}) làm tiền gốc.
   *
   * <p>Tổng tiền chuộc = Tiền gốc + Tiền lãi + Phí dịch vụ.
   *
   * <p>Tiền gia hạn KHÔNG cộng vào Tổng tiền chuộc — khách đã thanh toán riêng khi gia hạn.
   *
   * @return tổng tiền chuộc, hoặc giá gốc nếu sản phẩm không còn hiệu lực tính lãi
   */
  public static BigDecimal calcRedemptionTotal(ProductEntity product, LocalDate today) {
    if (product == null) {
      return BigDecimal.ZERO;
    }
    BigDecimal principal = BigDecimal.valueOf(product.getPrincipal());
    long actualDays = calcActualDays(product.getStartDate(), product.getEndDate(), today);
    int billableDays = calcBillableDays(actualDays);

    BigDecimal interest =
        principal.multiply(DAILY_INTEREST_RATE).multiply(BigDecimal.valueOf(actualDays));
    BigDecimal serviceFee =
        principal.multiply(DAILY_SERVICE_FEE_RATE).multiply(BigDecimal.valueOf(billableDays));

    return principal
        .add(interest.setScale(0, RoundingMode.HALF_UP))
        .add(serviceFee.setScale(0, RoundingMode.HALF_UP))
        .setScale(0, RoundingMode.HALF_UP);
  }

  /** Tính tổng tiền chuộc từ các giá trị rời rạc. */
  public static BigDecimal calcRedemptionTotal(BigDecimal principal, long actualDays) {
    if (principal == null) {
      return BigDecimal.ZERO;
    }
    int billableDays = calcBillableDays(actualDays);
    BigDecimal interest =
        principal.multiply(DAILY_INTEREST_RATE).multiply(BigDecimal.valueOf(actualDays));
    BigDecimal serviceFee =
        principal.multiply(DAILY_SERVICE_FEE_RATE).multiply(BigDecimal.valueOf(billableDays));
    return principal
        .add(interest.setScale(0, RoundingMode.HALF_UP))
        .add(serviceFee.setScale(0, RoundingMode.HALF_UP))
        .setScale(0, RoundingMode.HALF_UP);
  }

  /**
   * Tiền gia hạn của một lần gia hạn hợp đồng.
   *
   * <p>Công thức: Tiền gia hạn = P × (r_lãi + r_phí) × số ngày gia hạn.
   *
   * <p>Với r_lãi = 0,05%/ngày và r_phí = 0,07%/ngày ⇒ hệ số chung 0,12%/ngày.
   *
   * @param principal Tiền gốc (giá trị định giá)
   * @param extensionDays Số ngày gia hạn
   */
  public static BigDecimal calcExtensionFee(BigDecimal principal, int extensionDays) {
    if (principal == null || principal.compareTo(BigDecimal.ZERO) <= 0) {
      return BigDecimal.ZERO.setScale(0, RoundingMode.HALF_UP);
    }
    if (extensionDays <= 0) {
      return BigDecimal.ZERO.setScale(0, RoundingMode.HALF_UP);
    }
    BigDecimal combinedRate = DAILY_INTEREST_RATE.add(DAILY_SERVICE_FEE_RATE);
    return principal
        .multiply(combinedRate)
        .multiply(BigDecimal.valueOf(extensionDays))
        .setScale(0, RoundingMode.HALF_UP);
  }

  /**
   * Tiền gia hạn của sản phẩm đang thế chấp.
   *
   * @param product Sản phẩm cần gia hạn
   * @param extensionDays Số ngày gia hạn
   */
  public static BigDecimal calcExtensionFee(ProductEntity product, int extensionDays) {
    if (product == null) {
      return BigDecimal.ZERO.setScale(0, RoundingMode.HALF_UP);
    }
    return calcExtensionFee(BigDecimal.valueOf(product.getPrincipal()), extensionDays);
  }
}
