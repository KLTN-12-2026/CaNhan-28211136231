package com.spring.backend.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.spring.backend.entity.ProductEntity;
import com.spring.backend.enums.ProductStatus;
import com.spring.backend.repository.CartItemRepository;
import com.spring.backend.repository.ProductRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.domain.Specification;

@ExtendWith(MockitoExtension.class)
class ExpiredProductLiquidationServiceUT {

  @Mock private ProductRepository productRepository;
  @Mock private CartItemRepository cartItemRepository;

  @InjectMocks private ExpiredProductLiquidationService liquidationService;

  private ProductEntity buildPawningProduct(Long id, double valuationPrice) {
    ProductEntity product = new ProductEntity();
    product.setId(id);
    product.setStatus(ProductStatus.IN_PROGRESS);
    product.setPrice(valuationPrice);
    product.setPawnPrice(valuationPrice);
    product.setStartDate(LocalDate.now().minusDays(40));
    product.setEndDate(LocalDate.now().minusDays(10));
    return product;
  }

  @Test
  @DisplayName("should liquidate expired pawning products at the valuation price plus 15%")
  void liquidateExpiredProducts_Applies15PercentMarkup() {
    ProductEntity product = buildPawningProduct(1L, 10_000_000.0);
    when(productRepository.findAll(any(Specification.class))).thenReturn(List.of(product));
    when(productRepository.saveAll(any())).thenReturn(List.of(product));

    int count = liquidationService.liquidateExpiredProducts();

    assertThat(count).isEqualTo(1);
    assertThat(product.getStatus()).isEqualTo(ProductStatus.LIQUIDATION);
    // 10.000.000 + 15% = 11.500.000
    assertThat(product.getLiquidationPrice()).isEqualTo(11_500_000.0);
    // Giá sản phẩm được cập nhật theo giá đăng thanh lý
    assertThat(product.getPrice()).isEqualTo(11_500_000.0);
    // Giá thế chấp gốc được giữ lại để tính Tổng tiền chuộc
    assertThat(product.getPawnPrice()).isEqualTo(10_000_000.0);

    verify(productRepository).saveAll(any());
    verify(cartItemRepository).updatePriceByProductId(1L, BigDecimal.valueOf(11_500_000.0));
  }

  @Test
  @DisplayName("should liquidate products in NEW, IN_PROGRESS and EXPIRED states alike")
  void liquidateExpiredProducts_HandlesAllPawningStatuses() {
    ProductEntity newProduct = buildPawningProduct(1L, 10_000_000.0);
    newProduct.setStatus(ProductStatus.NEW);

    ProductEntity inProgressProduct = buildPawningProduct(2L, 20_000_000.0);
    inProgressProduct.setStatus(ProductStatus.IN_PROGRESS);

    ProductEntity expiredProduct = buildPawningProduct(3L, 30_000_000.0);
    expiredProduct.setStatus(ProductStatus.EXPIRED);

    when(productRepository.findAll(any(Specification.class)))
        .thenReturn(List.of(newProduct, inProgressProduct, expiredProduct));
    when(productRepository.saveAll(any())).thenAnswer(i -> i.getArgument(0));

    int count = liquidationService.liquidateExpiredProducts();

    assertThat(count).isEqualTo(3);
    assertThat(newProduct.getLiquidationPrice()).isEqualTo(11_500_000.0);
    assertThat(inProgressProduct.getLiquidationPrice()).isEqualTo(23_000_000.0);
    assertThat(expiredProduct.getLiquidationPrice()).isEqualTo(34_500_000.0);
  }

  @Test
  @DisplayName("should skip products without a valuation price")
  void liquidateExpiredProducts_SkipsProductsWithoutValuation() {
    ProductEntity product = buildPawningProduct(1L, 0.0);
    product.setPawnPrice(null);
    product.setPrice(0);

    when(productRepository.findAll(any(Specification.class))).thenReturn(List.of(product));

    int count = liquidationService.liquidateExpiredProducts();

    assertThat(count).isEqualTo(0);
    assertThat(product.getStatus()).isEqualTo(ProductStatus.IN_PROGRESS);
    verify(productRepository, never()).saveAll(any());
    verify(cartItemRepository, never()).updatePriceByProductId(anyLong(), any());
  }

  @Test
  @DisplayName("should skip products that are already liquidated or sold out")
  void liquidateExpiredProducts_SkipsFinalStatuses() {
    ProductEntity liquidated = buildPawningProduct(1L, 10_000_000.0);
    liquidated.setStatus(ProductStatus.LIQUIDATION);

    ProductEntity soldOut = buildPawningProduct(2L, 10_000_000.0);
    soldOut.setStatus(ProductStatus.SOLD_OUT);

    when(productRepository.findAll(any(Specification.class)))
        .thenReturn(List.of(liquidated, soldOut));

    int count = liquidationService.liquidateExpiredProducts();

    assertThat(count).isEqualTo(0);
    verify(productRepository, never()).saveAll(any());
  }

  @Test
  @DisplayName("should do nothing when there is no expired product")
  void liquidateExpiredProducts_NoCandidates() {
    when(productRepository.findAll(any(Specification.class))).thenReturn(List.of());

    int count = liquidationService.liquidateExpiredProducts();

    assertThat(count).isEqualTo(0);
    verify(productRepository, never()).saveAll(any());
    verify(cartItemRepository, never()).updatePriceByProductId(anyLong(), any());
  }

  @Test
  @DisplayName("should keep the original valuation price as pawnPrice when it is missing")
  void liquidateExpiredProducts_KeepsValuationAsPawnPrice() {
    ProductEntity product = buildPawningProduct(1L, 10_000_000.0);
    product.setPawnPrice(null);

    when(productRepository.findAll(any(Specification.class))).thenReturn(List.of(product));
    when(productRepository.saveAll(any())).thenAnswer(i -> i.getArgument(0));

    liquidationService.liquidateExpiredProducts();

    // Giá trị định giá được giữ lại làm giá thế chấp gốc
    assertThat(product.getPawnPrice()).isEqualTo(10_000_000.0);
    assertThat(product.getLiquidationPrice()).isEqualTo(11_500_000.0);
  }
}
