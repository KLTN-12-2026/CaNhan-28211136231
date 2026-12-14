package com.spring.backend.controller.product;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.spring.backend.config.IntegrationTest;
import com.spring.backend.configuration.user_details.UserDetailsCustom;
import com.spring.backend.dto.product.ProductRequestDto;
import com.spring.backend.entity.CategoryEntity;
import com.spring.backend.entity.ImageEntity;
import com.spring.backend.entity.ProductEntity;
import com.spring.backend.entity.UserEntity;
import com.spring.backend.enums.ProductStatus;
import com.spring.backend.enums.UserRole;
import com.spring.backend.repository.CategoryRepository;
import com.spring.backend.repository.ImageRepository;
import com.spring.backend.repository.OrderItemRepository;
import com.spring.backend.repository.OrderRepository;
import com.spring.backend.repository.PaymentRepository;
import com.spring.backend.repository.ProductRepository;
import com.spring.backend.repository.UserRepository;
import com.spring.backend.service.ContractExtensionService;
import com.spring.backend.service.PaymentGatewayService;
import com.spring.backend.utils.PawningCalculator;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
@DisplayName("Product Controller Integration Tests")
class ProductControllerIT {

  @Autowired private MockMvc mockMvc;

  @Autowired private ObjectMapper objectMapper;

  @Autowired private ProductRepository productRepository;

  @Autowired private CategoryRepository categoryRepository;

  @Autowired private UserRepository userRepository;

  @Autowired private ImageRepository imageRepository;

  @Autowired private OrderRepository orderRepository;

  @Autowired private OrderItemRepository orderItemRepository;

  @Autowired private PaymentRepository paymentRepository;

  @Autowired private ContractExtensionService contractExtensionService;

  @MockitoBean private PaymentGatewayService paymentGatewayService;

  private UserEntity testUser;
  private CategoryEntity testCategory;
  private List<ImageEntity> testImages;

  @BeforeEach
  void setUp() {
    // Đơn gia hạn tạo order_items / orders / payments tham chiếu product → xóa trước
    orderItemRepository.deleteAll();
    paymentRepository.deleteAll();
    orderRepository.deleteAll();
    imageRepository.deleteAll();
    productRepository.deleteAll();
    categoryRepository.deleteAll();
    userRepository.deleteAll();
    SecurityContextHolder.clearContext();

    testUser =
        UserEntity.builder()
            .username("testuser")
            .password("password")
            .email("test@example.com")
            .cardId("CARD123")
            .phone("0123456789")
            .role(UserRole.ADMIN)
            .isActive(true)
            .build();
    userRepository.save(testUser);

    testCategory = CategoryEntity.builder().name("Electronics").isActive(true).build();
    categoryRepository.save(testCategory);

    testImages = new ArrayList<>();
    for (int i = 1; i <= 4; i++) {
      ImageEntity img = ImageEntity.builder().fileName("image" + i + ".png").build();
      testImages.add(imageRepository.save(img));
    }
  }

  private UserDetailsCustom getUserDetails() {
    return UserDetailsCustom.builder()
        .id(testUser.getId())
        .username(testUser.getUsername())
        .password(testUser.getPassword())
        .build();
  }

  @Test
  @DisplayName("POST /api/products - returns 200 and creates product when authenticated")
  void createProduct_authenticated_returns200() throws Exception {
    ProductRequestDto request = new ProductRequestDto();
    request.setName("Smartphone");
    request.setPrice(1000.0);
    request.setDailyProfit(10.0);
    request.setStockQty(50);
    request.setStartDate(LocalDate.now());
    request.setEndDate(LocalDate.now().plusMonths(1));
    request.setCategoryId(testCategory.getId());
    request.setCustomerId(testUser.getId());
    request.setCode("PROD001");
    request.setImageIds(testImages.stream().map(ImageEntity::getId).toList());
    request.setDescription("A high-end smartphone");

    mockMvc
        .perform(
            post("/api/products")
                .with(user(getUserDetails()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andDo(print())
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("Smartphone"))
        .andExpect(jsonPath("$.price").value(1000.0))
        // Mã hợp đồng do giao diện sinh sẵn được giữ nguyên
        .andExpect(jsonPath("$.code").value("PROD001"));
  }

  @Test
  @DisplayName("POST /api/products - auto-generates contract code when client omits it")
  void createProduct_withoutCode_autoGeneratesCode() throws Exception {
    ProductRequestDto request = new ProductRequestDto();
    request.setName("Smartphone Auto");
    request.setPrice(1000.0);
    request.setDailyProfit(10.0);
    request.setStockQty(50);
    request.setStartDate(LocalDate.now());
    request.setEndDate(LocalDate.now().plusMonths(1));
    request.setCategoryId(testCategory.getId());
    request.setCustomerId(testUser.getId());
    // Không set mã — backend tự sinh
    request.setImageIds(testImages.stream().map(ImageEntity::getId).toList());

    mockMvc
        .perform(
            post("/api/products")
                .with(user(getUserDetails()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andDo(print())
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(org.hamcrest.Matchers.startsWith("P-")));
  }

  @Test
  @DisplayName("GET /api/products - returns all products (Public)")
  void getAllProducts_returns200() throws Exception {
    ProductEntity product =
        ProductEntity.builder()
            .name("Laptop")
            .price(1500.0)
            .code("LAP001")
            .status(ProductStatus.NEW)
            .isActived(true)
            .category(testCategory)
            .customer(testUser)
            .build();
    productRepository.save(product);

    mockMvc
        .perform(get("/api/products"))
        .andDo(print())
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].name").value("Laptop"));
  }

  @Test
  @DisplayName("GET /api/products/{id} - returns product detail (Public)")
  void getProductById_returns200() throws Exception {
    ProductEntity product =
        ProductEntity.builder()
            .name("Tablet")
            .price(500.0)
            .code("TAB001")
            .status(ProductStatus.NEW)
            .isActived(true)
            .category(testCategory)
            .customer(testUser)
            .build();
    productRepository.save(product);

    mockMvc
        .perform(get("/api/products/" + product.getId()))
        .andDo(print())
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("Tablet"))
        .andExpect(jsonPath("$.code").value("TAB001"));
  }

  @Test
  @DisplayName("GET /api/products/{id}/related - returns related products (Public)")
  void getRelatedProducts_returns200() throws Exception {
    ProductEntity product1 =
        ProductEntity.builder()
            .name("P1")
            .category(testCategory)
            .customer(testUser)
            .status(ProductStatus.NEW)
            .stockQty(10)
            .availableQty(10)
            .isActived(true)
            .build();
    ProductEntity product2 =
        ProductEntity.builder()
            .name("P2")
            .category(testCategory)
            .customer(testUser)
            .status(ProductStatus.NEW)
            .stockQty(10)
            .availableQty(10)
            .isActived(true)
            .build();
    productRepository.saveAll(List.of(product1, product2));

    mockMvc
        .perform(get("/api/products/" + product1.getId() + "/related"))
        .andDo(print())
        .andExpect(status().isOk());
  }

  @Test
  @DisplayName("GET /api/products/search - returns paged products (Public)")
  void searchProducts_returns200() throws Exception {
    ProductEntity product =
        ProductEntity.builder()
            .name("SearchMe")
            .category(testCategory)
            .customer(testUser)
            .status(ProductStatus.NEW)
            .isActived(true)
            .build();
    productRepository.save(product);

    mockMvc
        .perform(get("/api/products/search").param("name", "SearchMe"))
        .andDo(print())
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data[0].name").value("SearchMe"));
  }

  @Test
  void publicSearchDoesNotReturnDeletedLiquidationProducts() throws Exception {
    productRepository.save(
        ProductEntity.builder()
            .name("Removed liquidation")
            .category(testCategory)
            .customer(testUser)
            .status(ProductStatus.LIQUIDATION)
            .isActived(false)
            .build());
    productRepository.save(
        ProductEntity.builder()
            .name("Active new product")
            .category(testCategory)
            .customer(testUser)
            .status(ProductStatus.NEW)
            .isActived(true)
            .build());
    mockMvc
        .perform(get("/api/products/search").param("status", "LIQUIDATION"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.length()").value(0))
        .andExpect(jsonPath("$.totalElements").value(0));
    mockMvc
        .perform(get("/api/products/search"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.length()").value(1))
        .andExpect(jsonPath("$.data[0].name").value("Active new product"));
  }

  @Test
  @DisplayName("DELETE /api/products/{id} - deletes product when authenticated")
  void deleteProduct_authenticated_returns200() throws Exception {
    ProductEntity product =
        ProductEntity.builder()
            .name("To Delete")
            .category(testCategory)
            .customer(testUser)
            .status(ProductStatus.NEW)
            .isActived(true)
            .build();
    productRepository.save(product);

    mockMvc
        .perform(delete("/api/products/" + product.getId()).with(user(getUserDetails())))
        .andDo(print())
        .andExpect(status().isOk());

    assert !productRepository.existsById(product.getId())
        || !productRepository.findById(product.getId()).get().getIsActived();
  }

  @Test
  @DisplayName("PUT /api/products/{id} - updates product when authenticated")
  void updateProduct_authenticated_returns200() throws Exception {
    ProductEntity product =
        ProductEntity.builder()
            .name("Old Name")
            .category(testCategory)
            .customer(testUser)
            .status(ProductStatus.NEW)
            .isActived(true)
            .startDate(LocalDate.now())
            .endDate(LocalDate.now().plusMonths(1))
            .stockQty(50)
            .availableQty(50)
            .build();
    productRepository.save(product);

    ProductRequestDto request = new ProductRequestDto();
    request.setName("New Name");
    request.setPrice(1200.0);
    request.setDailyProfit(15.0);
    request.setStockQty(60);
    request.setStartDate(LocalDate.now());
    request.setEndDate(LocalDate.now().plusMonths(2));
    request.setCategoryId(testCategory.getId());
    request.setCustomerId(testUser.getId());
    request.setCode("PROD002");
    request.setImageIds(testImages.stream().map(ImageEntity::getId).toList());

    mockMvc
        .perform(
            put("/api/products/" + product.getId())
                .with(user(getUserDetails()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andDo(print())
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("New Name"));
  }

  @Test
  @DisplayName("PUT /api/products/{id} - admin chỉnh sửa được ngày bắt đầu của các tháng trước")
  void updateProduct_backdatedStartDate_returns200() throws Exception {
    LocalDate currentStart = LocalDate.now();
    LocalDate backdatedStart = currentStart.minusMonths(3);

    ProductEntity product =
        ProductEntity.builder()
            .name("Backdate Me")
            .category(testCategory)
            .customer(testUser)
            .status(ProductStatus.NEW)
            .isActived(true)
            .startDate(currentStart)
            .endDate(currentStart.plusMonths(1))
            .stockQty(50)
            .availableQty(50)
            .build();
    productRepository.save(product);

    ProductRequestDto request = new ProductRequestDto();
    request.setName("Backdate Me");
    request.setPrice(1200.0);
    request.setDailyProfit(15.0);
    request.setStockQty(50);
    // Ngày bắt đầu nằm trong quá khứ (3 tháng trước)
    request.setStartDate(backdatedStart);
    request.setEndDate(currentStart.plusMonths(1));
    request.setCategoryId(testCategory.getId());
    request.setCustomerId(testUser.getId());
    request.setCode("PROD002");
    request.setImageIds(testImages.stream().map(ImageEntity::getId).toList());

    mockMvc
        .perform(
            put("/api/products/" + product.getId())
                .with(user(getUserDetails()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andDo(print())
        .andExpect(status().isOk());

    ProductEntity updated = productRepository.findById(product.getId()).orElseThrow();
    assertThat(updated.getStartDate()).isEqualTo(backdatedStart);
    assertThat(updated.getEndDate()).isEqualTo(currentStart.plusMonths(1));
  }

  @Test
  @DisplayName("PUT /api/products/{id} - ngày kết thúc phải sau ngày bắt đầu")
  void updateProduct_endDateBeforeStartDate_returns500() throws Exception {
    LocalDate currentStart = LocalDate.now();

    ProductEntity product =
        ProductEntity.builder()
            .name("Invalid Range")
            .category(testCategory)
            .customer(testUser)
            .status(ProductStatus.NEW)
            .isActived(true)
            .startDate(currentStart)
            .endDate(currentStart.plusMonths(1))
            .stockQty(50)
            .availableQty(50)
            .build();
    productRepository.save(product);

    ProductRequestDto request = new ProductRequestDto();
    request.setName("Invalid Range");
    request.setPrice(1200.0);
    request.setDailyProfit(15.0);
    request.setStockQty(50);
    request.setStartDate(currentStart.minusMonths(2));
    request.setEndDate(currentStart.minusMonths(3)); // kết thúc trước ngày bắt đầu
    request.setCategoryId(testCategory.getId());
    request.setCustomerId(testUser.getId());
    request.setCode("PROD002");
    request.setImageIds(testImages.stream().map(ImageEntity::getId).toList());

    mockMvc
        .perform(
            put("/api/products/" + product.getId())
                .with(user(getUserDetails()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andDo(print())
        .andExpect(status().isInternalServerError())
        .andExpect(jsonPath("$.message").value("End date must be after or equal start date"));
  }

  @Test
  @DisplayName("PATCH /api/products/{id}/liquidation - liquidates product when authenticated")
  void liquidationProduct_authenticated_returns200() throws Exception {
    ProductEntity product =
        ProductEntity.builder()
            .name("Liquidate Me")
            .category(testCategory)
            .customer(testUser)
            .status(ProductStatus.NEW)
            .isActived(true)
            .build();
    productRepository.save(product);

    mockMvc
        .perform(
            patch("/api/products/" + product.getId() + "/liquidation")
                .with(user(getUserDetails()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("liquidationPrice", 5_000_000.0))))
        .andDo(print())
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.liquidationPrice").value(5_000_000.0));
  }

  @Test
  @DisplayName("POST /api/products - returns 500 when category is inactive")
  void createProduct_inactiveCategory_returns500() throws Exception {
    CategoryEntity inactiveCategory =
        CategoryEntity.builder().name("Inactive").isActive(false).build();
    categoryRepository.save(inactiveCategory);

    ProductRequestDto request = new ProductRequestDto();
    request.setName("Smartphone");
    request.setPrice(1000.0);
    request.setDailyProfit(10.0);
    request.setStockQty(50);
    request.setStartDate(LocalDate.now());
    request.setEndDate(LocalDate.now().plusMonths(1));
    request.setCategoryId(inactiveCategory.getId());
    request.setCustomerId(testUser.getId());
    request.setCode("PROD001");
    request.setImageIds(testImages.stream().map(ImageEntity::getId).toList());
    request.setDescription("A high-end smartphone");

    mockMvc
        .perform(
            post("/api/products")
                .with(user(getUserDetails()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andDo(print())
        .andExpect(status().isInternalServerError())
        .andExpect(jsonPath("$.message").value("Category is inactive or not found"));
  }

  @Test
  @DisplayName("PATCH /api/products/{id}/extension - creates a payment order for NEW product")
  void extendContract_newProduct_returns200() throws Exception {
    ProductEntity product =
        ProductEntity.builder()
            .name("Extend Me")
            .category(testCategory)
            .customer(testUser)
            .status(ProductStatus.NEW)
            .isActived(true)
            .price(10_000_000.0)
            .pawnPrice(10_000_000.0)
            .startDate(LocalDate.now())
            .endDate(LocalDate.now().plusMonths(1))
            .build();
    productRepository.save(product);

    when(paymentGatewayService.createPaymentUrl(any(), any(), any(), any()))
        .thenReturn("http://stripe-extension-session");

    mockMvc
        .perform(
            patch("/api/products/" + product.getId() + "/extension")
                .with(user(getUserDetails()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("extensionDays", 30))))
        .andDo(print())
        .andExpect(status().isOk())
        // Tiền gia hạn = 10.000.000 × (0,05% + 0,07%) × 30 = 360.000
        .andExpect(jsonPath("$.extensionFee").value(360000.0))
        .andExpect(jsonPath("$.extensionDays").value(30))
        // Đã tạo đơn thanh toán và trả về link thanh toán
        .andExpect(jsonPath("$.orderId").exists())
        .andExpect(jsonPath("$.paymentUrl").value("http://stripe-extension-session"));

    // Ngày hợp đồng CHƯA được cập nhật — chỉ cập nhật sau khi thanh toán thành công
    ProductEntity unchanged = productRepository.findById(product.getId()).orElseThrow();
    assertThat(unchanged.getEndDate()).isEqualTo(LocalDate.now().plusMonths(1));
    assertThat(unchanged.getExtensionFeeAmount()).isEqualTo(0.0);
    assertThat(unchanged.getExtensionCount()).isEqualTo(0);
  }

  @Test
  @DisplayName("PATCH /api/products/{id}/extension - defaults to 30 days when not specified")
  void extendContract_defaultDays_returns200() throws Exception {
    ProductEntity product =
        ProductEntity.builder()
            .name("Extend Default")
            .category(testCategory)
            .customer(testUser)
            .status(ProductStatus.NEW)
            .isActived(true)
            .price(10_000_000.0)
            .pawnPrice(10_000_000.0)
            .startDate(LocalDate.now())
            .endDate(LocalDate.now().plusMonths(1))
            .build();
    productRepository.save(product);

    when(paymentGatewayService.createPaymentUrl(any(), any(), any(), any()))
        .thenReturn("http://stripe-extension-session");

    mockMvc
        .perform(
            patch("/api/products/" + product.getId() + "/extension")
                .with(user(getUserDetails()))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
        .andDo(print())
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.extensionDays").value(30))
        .andExpect(jsonPath("$.extensionFee").value(360000.0));
  }

  @Test
  @DisplayName("PATCH /api/products/{id}/extension - returns 500 when product is not NEW")
  void extendContract_notNewProduct_returns500() throws Exception {
    ProductEntity product =
        ProductEntity.builder()
            .name("Already In Progress")
            .category(testCategory)
            .customer(testUser)
            .status(ProductStatus.IN_PROGRESS)
            .isActived(true)
            .price(10_000_000.0)
            .pawnPrice(10_000_000.0)
            .startDate(LocalDate.now())
            .endDate(LocalDate.now().plusMonths(1))
            .build();
    productRepository.save(product);

    mockMvc
        .perform(
            patch("/api/products/" + product.getId() + "/extension")
                .with(user(getUserDetails()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("extensionDays", 30))))
        .andDo(print())
        .andExpect(status().isInternalServerError())
        .andExpect(jsonPath("$.message").value("Chỉ sản phẩm ở trạng thái NEW mới được gia hạn"));
  }

  @Test
  @DisplayName("Gia hạn - chỉ cập nhật ngày hợp đồng sau khi thanh toán thành công")
  void extendContract_appliesNewPeriodOnlyAfterPaymentSuccess() throws Exception {
    ProductEntity product =
        ProductEntity.builder()
            .name("Extend After Payment")
            .category(testCategory)
            .customer(testUser)
            .status(ProductStatus.NEW)
            .isActived(true)
            .price(10_000_000.0)
            .pawnPrice(10_000_000.0)
            .startDate(LocalDate.now().minusDays(10))
            .endDate(LocalDate.now().plusDays(20))
            .build();
    productRepository.save(product);

    when(paymentGatewayService.createPaymentUrl(any(), any(), any(), any()))
        .thenReturn("http://stripe-extension-session");

    // 1. Khách yêu cầu gia hạn → tạo đơn thanh toán
    String response =
        mockMvc
            .perform(
                patch("/api/products/" + product.getId() + "/extension")
                    .with(user(getUserDetails()))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(Map.of("extensionDays", 30))))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();

    Long orderId = objectMapper.readTree(response).get("orderId").asLong();

    // 2. Trước khi thanh toán: ngày hợp đồng chưa đổi
    ProductEntity beforePayment = productRepository.findById(product.getId()).orElseThrow();
    assertThat(beforePayment.getEndDate()).isEqualTo(LocalDate.now().plusDays(20));

    // 3. Thanh toán thành công → áp dụng kỳ hạn mới
    contractExtensionService.applyExtension(orderId);

    ProductEntity afterPayment = productRepository.findById(product.getId()).orElseThrow();
    // Ngày bắt đầu mới = ngày kết thúc cũ (xoá lãi + phí DV của kỳ cũ)
    assertThat(afterPayment.getStartDate()).isEqualTo(LocalDate.now().plusDays(20));
    // Ngày kết thúc mới = ngày kết thúc cũ + 30 ngày
    assertThat(afterPayment.getEndDate()).isEqualTo(LocalDate.now().plusDays(50));
    // Tiền gia hạn đã ghi nhận
    assertThat(afterPayment.getExtensionFeeAmount()).isEqualTo(360000.0);
    assertThat(afterPayment.getExtensionCount()).isEqualTo(1);
  }

  @Test
  @DisplayName("Gia hạn - lãi và phí dịch vụ của kỳ cũ bị xóa, chỉ tính lại từ ngày bắt đầu mới")
  void extendContract_clearsPreviousPeriodInterestAndFee() throws Exception {
    LocalDate oldStart = LocalDate.now().minusDays(30);
    LocalDate oldEnd = LocalDate.now();

    ProductEntity product =
        ProductEntity.builder()
            .name("Clear Old Period")
            .category(testCategory)
            .customer(testUser)
            .status(ProductStatus.NEW)
            .isActived(true)
            .price(10_000_000.0)
            .pawnPrice(10_000_000.0)
            .startDate(oldStart)
            .endDate(oldEnd)
            .build();
    productRepository.save(product);

    when(paymentGatewayService.createPaymentUrl(any(), any(), any(), any()))
        .thenReturn("http://stripe-extension-session");

    // Trước gia hạn: N = 30 ngày → lãi = 150.000, phí DV = 210.000
    BigDecimal totalBefore = PawningCalculator.calcRedemptionTotal(product, LocalDate.now());
    assertThat(totalBefore).isEqualTo(new BigDecimal("10360000"));

    String response =
        mockMvc
            .perform(
                patch("/api/products/" + product.getId() + "/extension")
                    .with(user(getUserDetails()))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(Map.of("extensionDays", 30))))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();

    Long orderId = objectMapper.readTree(response).get("orderId").asLong();
    contractExtensionService.applyExtension(orderId);

    ProductEntity afterPayment = productRepository.findById(product.getId()).orElseThrow();
    // Kỳ mới chưa bắt đầu (bắt đầu ở ngày kết thúc cũ = hôm nay) → N = 0, D = 10
    // Tổng tiền chuộc = 10.000.000 + 0 + 70.000 — không còn lãi/phí DV của kỳ cũ
    BigDecimal totalAfter = PawningCalculator.calcRedemptionTotal(afterPayment, LocalDate.now());
    assertThat(totalAfter).isEqualTo(new BigDecimal("10070000"));
  }

  @Test
  @DisplayName("Gia hạn - webhook lặp không áp dụng kỳ hạn hai lần")
  void extendContract_isIdempotentOnRepeatedWebhook() throws Exception {
    ProductEntity product =
        ProductEntity.builder()
            .name("Idempotent Extend")
            .category(testCategory)
            .customer(testUser)
            .status(ProductStatus.NEW)
            .isActived(true)
            .price(10_000_000.0)
            .pawnPrice(10_000_000.0)
            .startDate(LocalDate.now().minusDays(10))
            .endDate(LocalDate.now().plusDays(20))
            .build();
    productRepository.save(product);

    when(paymentGatewayService.createPaymentUrl(any(), any(), any(), any()))
        .thenReturn("http://stripe-extension-session");

    String response =
        mockMvc
            .perform(
                patch("/api/products/" + product.getId() + "/extension")
                    .with(user(getUserDetails()))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(Map.of("extensionDays", 30))))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();

    Long orderId = objectMapper.readTree(response).get("orderId").asLong();

    contractExtensionService.applyExtension(orderId);
    contractExtensionService.applyExtension(orderId); // webhook lặp

    ProductEntity afterPayment = productRepository.findById(product.getId()).orElseThrow();
    // Ngày bắt đầu / kết thúc không bị kéo dài lần thứ hai
    assertThat(afterPayment.getStartDate()).isEqualTo(LocalDate.now().plusDays(20));
    assertThat(afterPayment.getEndDate()).isEqualTo(LocalDate.now().plusDays(50));
    // Tiền gia hạn chỉ được cộng một lần
    assertThat(afterPayment.getExtensionFeeAmount()).isEqualTo(360000.0);
    assertThat(afterPayment.getExtensionCount()).isEqualTo(1);
  }

  @Test
  @DisplayName("PATCH /api/products/{id}/liquidation - returns 500 when product not found")
  void liquidationProduct_notFound_returns500() throws Exception {
    long nonExistentId = 999999L;

    mockMvc
        .perform(
            patch("/api/products/" + nonExistentId + "/liquidation")
                .with(user(getUserDetails()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("liquidationPrice", 5_000_000.0))))
        .andDo(print())
        .andExpect(status().isInternalServerError())
        .andExpect(jsonPath("$.message").value("Product not found with id: " + nonExistentId));
  }

  @Test
  @DisplayName("GET /api/products/{id}/related - returns related products with images")
  void getRelatedProducts_withImages() throws Exception {
    ProductEntity product1 =
        ProductEntity.builder()
            .name("P1")
            .category(testCategory)
            .customer(testUser)
            .status(ProductStatus.NEW)
            .stockQty(10)
            .availableQty(10)
            .isActived(true)
            .build();
    product1 = productRepository.save(product1);

    ProductEntity product2 =
        ProductEntity.builder()
            .name("P2")
            .category(testCategory)
            .customer(testUser)
            .status(ProductStatus.LIQUIDATION)
            .stockQty(10)
            .availableQty(10)
            .isActived(true)
            .build();
    product2 = productRepository.save(product2);

    ImageEntity existingImg = testImages.get(0);
    product2.setImages(new java.util.ArrayList<>(List.of(existingImg)));
    product2 = productRepository.save(product2);

    mockMvc
        .perform(get("/api/products/" + product1.getId() + "/related"))
        .andExpect(status().isOk());
  }

  @Autowired private com.spring.backend.service.ProductService productService;

  @Test
  @DisplayName("Exceptions mapping in ProductService direct checks")
  void testExceptionsInProductServiceDirect() {
    ProductRequestDto req = new ProductRequestDto();
    req.setName("Test");
    req.setPrice(100.0);
    req.setDailyProfit(10.0);
    req.setStockQty(50);
    req.setCode("TEST01");
    req.setCategoryId(testCategory.getId());
    req.setCustomerId(testUser.getId());
    req.setImageIds(testImages.stream().map(ImageEntity::getId).toList());

    // 1. StartDate/EndDate null
    req.setStartDate(null);
    req.setEndDate(null);
    org.junit.jupiter.api.Assertions.assertThrows(
        IllegalArgumentException.class, () -> productService.createProduct(req));

    // 2. StartDate < today
    req.setStartDate(LocalDate.now().minusDays(1));
    req.setEndDate(LocalDate.now().plusDays(1));
    org.junit.jupiter.api.Assertions.assertThrows(
        IllegalArgumentException.class, () -> productService.createProduct(req));

    // 3. EndDate < StartDate
    req.setStartDate(LocalDate.now());
    req.setEndDate(LocalDate.now().minusDays(1));
    org.junit.jupiter.api.Assertions.assertThrows(
        IllegalArgumentException.class, () -> productService.createProduct(req));

    // Prepare Sold Out Product
    ProductEntity soldOutProduct =
        ProductEntity.builder()
            .name("SOLD OUT PROD")
            .category(testCategory)
            .customer(testUser)
            .status(ProductStatus.SOLD_OUT)
            .isActived(true)
            .startDate(LocalDate.now())
            .endDate(LocalDate.now().plusMonths(1))
            .build();
    soldOutProduct = productRepository.save(soldOutProduct);

    // 4. updateById - SOLD OUT
    req.setStartDate(LocalDate.now());
    req.setEndDate(LocalDate.now().plusDays(5));
    final Long soldOutId = soldOutProduct.getId();
    org.junit.jupiter.api.Assertions.assertThrows(
        RuntimeException.class, () -> productService.updateById(soldOutId, req));

    // 5. liquidationProduct - SOLD OUT
    org.junit.jupiter.api.Assertions.assertThrows(
        RuntimeException.class, () -> productService.liquidationProduct(soldOutId, 5_000_000.0));

    // Prepare Valid Product
    ProductEntity validProduct =
        ProductEntity.builder()
            .name("VALID")
            .category(testCategory)
            .customer(testUser)
            .status(ProductStatus.NEW)
            .isActived(true)
            .startDate(LocalDate.now())
            .endDate(LocalDate.now().plusMonths(1))
            .build();
    validProduct = productRepository.save(validProduct);
    final Long validId = validProduct.getId();

    // 6. updateById - invalid image count
    req.setImageIds(List.of(testImages.get(0).getId()));
    org.junit.jupiter.api.Assertions.assertThrows(
        IllegalArgumentException.class, () -> productService.updateById(validId, req));

    // 7. updateById - endDate < startDate (ngày bắt đầu được sửa về quá khứ nhưng
    //    ngày kết thúc vẫn phải sau ngày bắt đầu)
    req.setImageIds(testImages.stream().map(ImageEntity::getId).toList());
    req.setStartDate(LocalDate.now().minusMonths(2));
    req.setEndDate(LocalDate.now().minusMonths(3));
    org.junit.jupiter.api.Assertions.assertThrows(
        IllegalArgumentException.class, () -> productService.updateById(validId, req));

    // 8. updateById - admin được sửa ngày bắt đầu về quá khứ (không lỗi)
    req.setStartDate(LocalDate.now().minusMonths(2));
    req.setEndDate(LocalDate.now().plusMonths(1));
    productService.updateById(validId, req);

    ProductEntity backdated = productRepository.findById(validId).orElseThrow();
    assertThat(backdated.getStartDate()).isEqualTo(LocalDate.now().minusMonths(2));
  }
}
