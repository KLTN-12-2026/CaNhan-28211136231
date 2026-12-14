package com.spring.backend.utils;

import static org.assertj.core.api.Assertions.*;

import com.spring.backend.entity.ProductEntity;
import com.spring.backend.enums.ProductStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LiquidationCalculatorUT {

  @Test
  @DisplayName("autoLiquidationPrice should be the valuation price plus 15%")
  void autoLiquidationPrice_Plus15Percent() {
    ProductEntity product = new ProductEntity();
    product.setPrice(10_000_000.0);
    product.setPawnPrice(10_000_000.0);

    // 10.000.000 + 15% = 11.500.000
    assertThat(LiquidationCalculator.autoLiquidationPrice(product)).isEqualTo(11_500_000.0);
  }

  @Test
  @DisplayName("autoLiquidationPrice should round to the nearest dong")
  void autoLiquidationPrice_RoundsToNearestDong() {
    ProductEntity product = new ProductEntity();
    product.setPrice(12_345_678.0);
    product.setPawnPrice(12_345_678.0);

    // 12.345.678 × 1,15 = 14.197.529,7 → làm tròn = 14.197.530
    assertThat(LiquidationCalculator.autoLiquidationPrice(product)).isEqualTo(14_197_530.0);
  }

  @Test
  @DisplayName("autoLiquidationPrice should use pawnPrice (valuation) instead of the sale price")
  void autoLiquidationPrice_UsesPawnPrice() {
    ProductEntity product = new ProductEntity();
    // price đã đổi sang giá bán sau khi đăng thanh lý, pawnPrice mới là giá trị định giá
    product.setPrice(11_500_000.0);
    product.setPawnPrice(10_000_000.0);

    assertThat(LiquidationCalculator.autoLiquidationPrice(product)).isEqualTo(11_500_000.0);
  }

  @Test
  @DisplayName("autoLiquidationPrice should fall back to price when pawnPrice is missing")
  void autoLiquidationPrice_FallsBackToPrice() {
    ProductEntity product = new ProductEntity();
    product.setPrice(20_000_000.0);

    // 20.000.000 + 15% = 23.000.000
    assertThat(LiquidationCalculator.autoLiquidationPrice(product)).isEqualTo(23_000_000.0);
  }

  @Test
  @DisplayName("autoLiquidationPrice should return 0 when there is no valuation price")
  void autoLiquidationPrice_ZeroWhenNoValuation() {
    ProductEntity product = new ProductEntity();
    product.setPrice(0);
    product.setPawnPrice(null);

    assertThat(LiquidationCalculator.autoLiquidationPrice(product)).isEqualTo(0.0);
    assertThat(LiquidationCalculator.autoLiquidationPrice(null)).isEqualTo(0.0);
  }

  @Test
  @DisplayName("the markup rate and multiplier should be 15% and 1,15")
  void constants_Works() {
    assertThat(LiquidationCalculator.LIQUIDATION_MARKUP_RATE).isEqualTo(0.15);
    assertThat(LiquidationCalculator.LIQUIDATION_MULTIPLIER).isEqualTo(1.15);
  }

  @Test
  @DisplayName("isPawning should cover NEW, IN_PROGRESS and EXPIRED")
  void isPawning_CoversPawningStatuses() {
    assertThat(LiquidationCalculator.isPawning(ProductStatus.NEW)).isTrue();
    assertThat(LiquidationCalculator.isPawning(ProductStatus.IN_PROGRESS)).isTrue();
    assertThat(LiquidationCalculator.isPawning(ProductStatus.EXPIRED)).isTrue();
  }

  @Test
  @DisplayName("isPawning should be false for liquidated and sold out products")
  void isPawning_FalseForFinalStatuses() {
    assertThat(LiquidationCalculator.isPawning(ProductStatus.LIQUIDATION)).isFalse();
    assertThat(LiquidationCalculator.isPawning(ProductStatus.SOLD_OUT)).isFalse();
  }

  @Test
  @DisplayName("isPastEndDate should detect a contract past its end date")
  void isPastEndDate_Works() {
    assertThat(
            LiquidationCalculator.isPastEndDate(
                java.time.LocalDate.now().minusDays(1), java.time.LocalDate.now()))
        .isTrue();
    assertThat(
            LiquidationCalculator.isPastEndDate(
                java.time.LocalDate.now().plusDays(1), java.time.LocalDate.now()))
        .isFalse();
    assertThat(LiquidationCalculator.isPastEndDate(null, java.time.LocalDate.now())).isFalse();
  }
}
