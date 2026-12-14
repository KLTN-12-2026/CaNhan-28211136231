package com.spring.backend.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.spring.backend.entity.ProductEntity;
import com.spring.backend.entity.UserEntity;
import com.spring.backend.enums.ProductStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Pricing Calculator Unit Tests")
class PricingCalculatorUT {

  private static final LocalDate TODAY = LocalDate.of(2026, 1, 15);

  private ProductEntity buildProduct(
      ProductStatus status, double price, Double liquidationPrice, Long customerId) {
    ProductEntity product =
        ProductEntity.builder()
            .name("Test product")
            .price(price)
            .status(status)
            .startDate(TODAY)
            .endDate(TODAY.plusDays(30))
            .build();
    product.setPawnPrice(price);
    product.setLiquidationPrice(liquidationPrice);
    if (customerId != null) {
      UserEntity customer = UserEntity.builder().id(customerId).username("u" + customerId).build();
      product.setCustomer(customer);
    }
    return product;
  }

  @Test
  void isPawning_coversPawningStatuses() {
    assertTrue(PricingCalculator.isPawning(ProductStatus.NEW));
    assertTrue(PricingCalculator.isPawning(ProductStatus.IN_PROGRESS));
    assertTrue(PricingCalculator.isPawning(ProductStatus.EXPIRED));
    assertFalse(PricingCalculator.isPawning(ProductStatus.LIQUIDATION));
    assertFalse(PricingCalculator.isPawning(ProductStatus.SOLD_OUT));
  }

  @Test
  void isOwner_matchesTheCustomerOfTheProduct() {
    ProductEntity product = buildProduct(ProductStatus.LIQUIDATION, 100, 70d, 42L);
    assertTrue(PricingCalculator.isOwner(product, 42L));
    assertFalse(PricingCalculator.isOwner(product, 7L));
    assertFalse(PricingCalculator.isOwner(product, null));
  }

  @Test
  void resolveUnitPrice_pawningProduct_usesRedemptionTotal() {
    ProductEntity product = buildProduct(ProductStatus.IN_PROGRESS, 100, null, 42L);
    // 100 + 0 lãi + (100 × 0,07% × 10) = 101
    BigDecimal price =
        PricingCalculator.resolveUnitPrice(product, 7L, BigDecimal.valueOf(100), TODAY);
    assertEquals(0, BigDecimal.valueOf(101).compareTo(price));
  }

  @Test
  void resolveUnitPrice_liquidation_otherBuyer_usesLiquidationPrice() {
    ProductEntity product = buildProduct(ProductStatus.LIQUIDATION, 100, 70d, 42L);
    BigDecimal price =
        PricingCalculator.resolveUnitPrice(product, 7L, BigDecimal.valueOf(100), TODAY);
    assertEquals(0, BigDecimal.valueOf(70).compareTo(price));
  }

  @Test
  void resolveUnitPrice_liquidation_owner_alsoUsesLiquidationPrice() {
    ProductEntity product = buildProduct(ProductStatus.LIQUIDATION, 100, 70d, 42L);
    BigDecimal price =
        PricingCalculator.resolveUnitPrice(product, 42L, BigDecimal.valueOf(100), TODAY);
    // Sản phẩm đã đăng thanh lý → mọi khách đều mua theo giá đăng thanh lý: 70
    assertEquals(0, BigDecimal.valueOf(70).compareTo(price));
  }

  @Test
  void resolveUnitPrice_liquidation_ignoresPawnPriceAsPrincipal() {
    ProductEntity product = buildProduct(ProductStatus.LIQUIDATION, 100, 70d, 42L);
    // Sau khi đăng thanh lý: price = giá đăng thanh lý, pawnPrice = giá thế chấp gốc
    product.setPrice(70d);
    product.setPawnPrice(100d);
    BigDecimal price =
        PricingCalculator.resolveUnitPrice(product, 42L, BigDecimal.valueOf(70), TODAY);
    // Vẫn là giá đăng thanh lý, không phải tổng tiền chuộc
    assertEquals(0, BigDecimal.valueOf(70).compareTo(price));
  }

  @Test
  void resolveUnitPrice_liquidation_withoutLiquidationPrice_fallsBackToOriginal() {
    ProductEntity product = buildProduct(ProductStatus.LIQUIDATION, 100, null, 42L);
    BigDecimal price =
        PricingCalculator.resolveUnitPrice(product, 7L, BigDecimal.valueOf(100), TODAY);
    assertEquals(0, BigDecimal.valueOf(100).compareTo(price));
  }

  @Test
  void resolveUnitPrice_soldOut_usesFallbackPrice() {
    ProductEntity product = buildProduct(ProductStatus.SOLD_OUT, 100, 70d, 42L);
    BigDecimal price =
        PricingCalculator.resolveUnitPrice(product, 7L, BigDecimal.valueOf(100), TODAY);
    assertEquals(BigDecimal.valueOf(100), price);
  }

  @Test
  void resolvePriceType_labelsEachScenario() {
    ProductEntity liquidating = buildProduct(ProductStatus.LIQUIDATION, 100, 70d, 42L);
    assertEquals(
        PricingCalculator.PRICE_TYPE_LIQUIDATION,
        PricingCalculator.resolvePriceType(liquidating, 7L));
    assertEquals(
        PricingCalculator.PRICE_TYPE_LIQUIDATION,
        PricingCalculator.resolvePriceType(liquidating, 42L));

    ProductEntity pawning = buildProduct(ProductStatus.IN_PROGRESS, 100, null, 42L);
    assertEquals(
        PricingCalculator.PRICE_TYPE_REDEMPTION, PricingCalculator.resolvePriceType(pawning, 7L));

    ProductEntity soldOut = buildProduct(ProductStatus.SOLD_OUT, 100, null, 42L);
    assertEquals(
        PricingCalculator.PRICE_TYPE_ORIGINAL, PricingCalculator.resolvePriceType(soldOut, 7L));
  }
}
