package com.spring.backend.service.mapper;

import com.spring.backend.dto.cart.CartItemResponseDto;
import com.spring.backend.dto.cart.CartResponseDto;
import com.spring.backend.entity.CartEntity;
import com.spring.backend.entity.CartItemEntity;
import com.spring.backend.entity.ProductEntity;
import com.spring.backend.enums.ProductStatus;
import com.spring.backend.utils.PawningCalculator;
import com.spring.backend.utils.PricingCalculator;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.function.Function;

public class CartMapper {

  /** Các trạng thái sản phẩm vẫn đang được khách thế chấp (chưa thanh lý, chưa chuộc) */
  private static boolean isPawning(ProductStatus status) {
    return PricingCalculator.isPawning(status);
  }

  public static CartItemResponseDto toItemDto(
      CartItemEntity entity, String image, LocalDate today, Long buyerId) {
    ProductEntity product = entity.getProduct();
    ProductStatus productStatus = product != null ? product.getStatus() : null;

    BigDecimal redemptionPrice = null;
    if (isPawning(productStatus) || PricingCalculator.isLiquidation(productStatus)) {
      redemptionPrice = PawningCalculator.calcRedemptionTotal(product, today);
    }

    BigDecimal liquidationPrice = null;
    if (product != null && product.getLiquidationPrice() != null) {
      liquidationPrice = BigDecimal.valueOf(product.getLiquidationPrice());
    }

    BigDecimal effectivePrice =
        PricingCalculator.resolveUnitPrice(product, buyerId, entity.getPrice(), today);

    String priceType = PricingCalculator.resolvePriceType(product, buyerId);

    return new CartItemResponseDto(
        entity.getId(),
        product.getId(),
        product.getName(),
        image,
        entity.getPrice(),
        redemptionPrice,
        liquidationPrice,
        effectivePrice,
        priceType,
        product.getCustomer() != null ? product.getCustomer().getId() : null,
        product.getPawnPrice() != null ? BigDecimal.valueOf(product.getPawnPrice()) : null,
        BigDecimal.valueOf(product.getExtensionFeeAmount()),
        entity.getQuantity(),
        entity.getStatus().name(),
        product.getIsActived(),
        productStatus != null ? productStatus.name() : null,
        product.getStartDate(),
        product.getEndDate());
  }

  public static CartResponseDto toCartDto(
      CartEntity cart, Function<CartItemEntity, String> imageFunction) {
    LocalDate today = LocalDate.now();
    Long buyerId = cart.getCustomer() != null ? cart.getCustomer().getId() : null;
    return new CartResponseDto(
        cart.getId(),
        buyerId,
        cart.getItems().stream()
            .map(i -> toItemDto(i, imageFunction.apply(i), today, buyerId))
            .toList());
  }
}
