package com.spring.backend.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.spring.backend.config.IntegrationTest;
import com.spring.backend.entity.CategoryEntity;
import com.spring.backend.entity.ProductEntity;
import com.spring.backend.entity.UserEntity;
import com.spring.backend.enums.ProductStatus;
import com.spring.backend.enums.UserRole;
import com.spring.backend.repository.CategoryRepository;
import com.spring.backend.repository.ProductRepository;
import com.spring.backend.repository.UserRepository;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Kiểm thử tích hợp cho luồng tự động thanh lý sản phẩm cầm cố quá ngày kết thúc.
 *
 * <p>Quy tắc nghiệp vụ: sản phẩm đang thế chấp (NEW / IN_PROGRESS / EXPIRED) đã qua ngày kết thúc
 * hợp đồng sẽ tự động chuyển sang trạng thái đang thanh lý với giá đăng thanh lý = Giá trị định giá
 * + 15%.
 */
@IntegrationTest
@DisplayName("Auto liquidation of expired pawning products")
class ExpiredProductLiquidationIT {

  @Autowired private ProductRepository productRepository;
  @Autowired private UserRepository userRepository;
  @Autowired private CategoryRepository categoryRepository;

  @Autowired private ExpiredProductLiquidationService liquidationService;

  private UserEntity testUser;
  private CategoryEntity testCategory;

  @BeforeEach
  void setUp() {
    productRepository.deleteAll();
    categoryRepository.deleteAll();
    userRepository.deleteAll();

    testUser =
        UserEntity.builder()
            .username("pawnuser")
            .password("password")
            .email("pawn@example.com")
            .cardId("CARD777")
            .phone("0123456789")
            .role(UserRole.CUSTOMER)
            .isActive(true)
            .build();
    userRepository.save(testUser);

    testCategory = CategoryEntity.builder().name("Laptop").isActive(true).build();
    categoryRepository.save(testCategory);
  }

  private ProductEntity createProduct(
      Long id, ProductStatus status, double valuationPrice, LocalDate endDate) {
    ProductEntity product = new ProductEntity();
    product.setName("Dell Latitude 5320 - Like New");
    product.setCode("P-261120122252");
    product.setPrice(valuationPrice);
    product.setPawnPrice(valuationPrice);
    product.setDailyProfit(5000.0);
    product.setStockQty(1);
    product.setAvailableQty(1);
    // @Builder.Default chỉ áp dụng khi dùng builder — set thủ công cho new ProductEntity()
    product.setExtensionCount(0);
    product.setExtensionFee(0.0);
    product.setIsActived(true);
    product.setStatus(status);
    product.setStartDate(endDate.minusDays(30));
    product.setEndDate(endDate);
    product.setCustomer(testUser);
    product.setCategory(testCategory);
    return productRepository.save(product);
  }

  @Test
  @DisplayName("Product past its end date is moved to liquidation at valuation price + 15%")
  void expiredProduct_isAutoLiquidated() {
    // Ngày kết thúc đã qua 1 ngày
    ProductEntity product =
        createProduct(20L, ProductStatus.NEW, 10_000_000.0, LocalDate.now().minusDays(1));

    int count = liquidationService.liquidateExpiredProducts();

    assertThat(count).isEqualTo(1);

    ProductEntity updated = productRepository.findById(product.getId()).orElseThrow();
    assertThat(updated.getStatus()).isEqualTo(ProductStatus.LIQUIDATION);
    // 10.000.000 + 15% = 11.500.000
    assertThat(updated.getLiquidationPrice()).isEqualTo(11_500_000.0);
    assertThat(updated.getPrice()).isEqualTo(11_500_000.0);
    // Giá thế chấp gốc giữ nguyên để tính Tổng tiền chuộc
    assertThat(updated.getPawnPrice()).isEqualTo(10_000_000.0);
  }

  @Test
  @DisplayName("A product whose end date is today is not yet liquidated")
  void productEndingToday_isNotLiquidated() {
    ProductEntity product = createProduct(21L, ProductStatus.NEW, 10_000_000.0, LocalDate.now());

    int count = liquidationService.liquidateExpiredProducts();

    assertThat(count).isEqualTo(0);
    ProductEntity updated = productRepository.findById(product.getId()).orElseThrow();
    assertThat(updated.getStatus()).isEqualTo(ProductStatus.NEW);
    assertThat(updated.getLiquidationPrice()).isNull();
  }

  @Test
  @DisplayName("A product still within its contract period is not liquidated")
  void productNotExpired_isNotLiquidated() {
    ProductEntity product =
        createProduct(22L, ProductStatus.IN_PROGRESS, 10_000_000.0, LocalDate.now().plusDays(10));

    int count = liquidationService.liquidateExpiredProducts();

    assertThat(count).isEqualTo(0);
    ProductEntity updated = productRepository.findById(product.getId()).orElseThrow();
    assertThat(updated.getStatus()).isEqualTo(ProductStatus.IN_PROGRESS);
  }

  @Test
  @DisplayName("Expired products in NEW, IN_PROGRESS and EXPIRED are all liquidated")
  void allPawningStatuses_areLiquidated() {
    ProductEntity newProduct =
        createProduct(31L, ProductStatus.NEW, 10_000_000.0, LocalDate.now().minusDays(2));
    ProductEntity inProgressProduct =
        createProduct(32L, ProductStatus.IN_PROGRESS, 20_000_000.0, LocalDate.now().minusDays(3));
    ProductEntity expiredProduct =
        createProduct(33L, ProductStatus.EXPIRED, 30_000_000.0, LocalDate.now().minusDays(4));

    int count = liquidationService.liquidateExpiredProducts();

    assertThat(count).isEqualTo(3);
    assertThat(productRepository.findById(newProduct.getId()).orElseThrow().getLiquidationPrice())
        .isEqualTo(11_500_000.0);
    assertThat(
            productRepository
                .findById(inProgressProduct.getId())
                .orElseThrow()
                .getLiquidationPrice())
        .isEqualTo(23_000_000.0);
    assertThat(
            productRepository.findById(expiredProduct.getId()).orElseThrow().getLiquidationPrice())
        .isEqualTo(34_500_000.0);
  }

  @Test
  @DisplayName("Running the liquidation twice does not change the price again")
  void liquidation_isIdempotent() {
    ProductEntity product =
        createProduct(41L, ProductStatus.IN_PROGRESS, 10_000_000.0, LocalDate.now().minusDays(5));

    liquidationService.liquidateExpiredProducts();
    int secondRun = liquidationService.liquidateExpiredProducts();

    assertThat(secondRun).isEqualTo(0);

    ProductEntity updated = productRepository.findById(product.getId()).orElseThrow();
    assertThat(updated.getStatus()).isEqualTo(ProductStatus.LIQUIDATION);
    // Không bị cộng thêm 15% lần nữa
    assertThat(updated.getLiquidationPrice()).isEqualTo(11_500_000.0);
    assertThat(updated.getPrice()).isEqualTo(11_500_000.0);
  }

  @Test
  @DisplayName(
      "Updating an already liquidated product keeps the liquidation price and valuation separate")
  void updatingLiquidatedProduct_keepsPricesSeparate() {
    ProductEntity product =
        createProduct(61L, ProductStatus.NEW, 10_000_000.0, LocalDate.now().minusDays(1));
    liquidationService.liquidateExpiredProducts();

    ProductEntity liquidated = productRepository.findById(product.getId()).orElseThrow();
    assertThat(liquidated.getStatus()).isEqualTo(ProductStatus.LIQUIDATION);
    assertThat(liquidated.getPrice()).isEqualTo(11_500_000.0);

    // Admin mở form sửa: giá trị định giá vẫn phải là giá thế chấp gốc (10.000.000),
    // không phải giá bán 11.500.000.
    assertThat(liquidated.getPawnPrice()).isEqualTo(10_000_000.0);
    assertThat(liquidated.getLiquidationPrice()).isEqualTo(11_500_000.0);
  }

  @Test
  @DisplayName("A sold out product is never liquidated")
  void soldOutProduct_isNotLiquidated() {
    ProductEntity product =
        createProduct(51L, ProductStatus.SOLD_OUT, 10_000_000.0, LocalDate.now().minusDays(5));

    int count = liquidationService.liquidateExpiredProducts();

    assertThat(count).isEqualTo(0);
    ProductEntity updated = productRepository.findById(product.getId()).orElseThrow();
    assertThat(updated.getStatus()).isEqualTo(ProductStatus.SOLD_OUT);
  }
}
