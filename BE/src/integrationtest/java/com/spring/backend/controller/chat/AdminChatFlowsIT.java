package com.spring.backend.controller.chat;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.spring.backend.config.BaseIntegrationTest;
import com.spring.backend.configuration.user_details.UserDetailsCustom;
import com.spring.backend.entity.ProductEntity;
import com.spring.backend.entity.UserEntity;
import com.spring.backend.enums.ProductStatus;
import com.spring.backend.enums.UserRole;
import com.spring.backend.repository.ProductRepository;
import com.spring.backend.repository.UserRepository;
import com.spring.backend.service.AIClient;
import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

@Transactional
class AdminChatFlowsIT extends BaseIntegrationTest {
  @Autowired private UserRepository userRepository;
  @Autowired private ProductRepository productRepository;

  @Autowired
  private org.springframework.security.authentication.AuthenticationManager authenticationManager;

  @MockitoBean private AIClient aiClient;
  private UserEntity admin;
  private UserEntity customer;

  @BeforeEach
  void setUp() {
    String suffix = UUID.randomUUID().toString();
    admin =
        userRepository.save(
            UserEntity.builder()
                .username("admin-" + suffix)
                .name("Quản trị thử nghiệm")
                .email(suffix + "@admin.test")
                .password("test-only")
                .phone("0900000000")
                .cardId("999999999999")
                .role(UserRole.ADMIN)
                .build());
    customer =
        userRepository.save(
            UserEntity.builder()
                .username("customer-" + suffix)
                .name("Khách thử nghiệm")
                .email(suffix + "@customer.test")
                .password("never-return")
                .phone("0900000001")
                .cardId("012345678901")
                .role(UserRole.CUSTOMER)
                .build());
  }

  private UserDetailsCustom principal(UserEntity entity) {
    return UserDetailsCustom.builder()
        .id(entity.getId())
        .username(entity.getUsername())
        .password("test")
        .build();
  }

  private org.springframework.mock.web.MockMultipartFile cardImage() throws Exception {
    var bytes = new java.io.ByteArrayOutputStream();
    javax.imageio.ImageIO.write(
        new java.awt.image.BufferedImage(2, 2, java.awt.image.BufferedImage.TYPE_INT_RGB),
        "png",
        bytes);
    return new org.springframework.mock.web.MockMultipartFile(
        "file", "card.png", "image/png", bytes.toByteArray());
  }

  @Test
  void guestCanUploadCardCreateAccountAndLoginWithoutContacts() throws Exception {
    String guest = UUID.randomUUID().toString();
    String key = "registration-" + UUID.randomUUID() + ".png";
    when(s3Adapter.uploadFile(any()))
        .thenReturn(com.spring.backend.adapter.s3.dto.UploadFileDto.builder().key(key).build());
    mockMvc
        .perform(
            post("/api/chat")
                .header("X-Chat-Session", guest)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("content", "tạo tài khoản"))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.intent").value("CREATE_ACCOUNT"));
    verifyNoInteractions(aiClient);
    mockMvc
        .perform(
            multipart("/api/chat/identity-image").file(cardImage()).header("X-Chat-Session", guest))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.url").value(key));
    mockMvc
        .perform(
            post("/api/chat")
                .header("X-Chat-Session", UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("content", "", "fileUrl", key))))
        .andExpect(status().isBadRequest());
    when(aiClient.chat(anyString(), anyString(), eq(key)))
        .thenReturn(
            """
        {"extracted":{"id_number":"001234567891","full_name":"Test Customer",
        "date_of_birth":"01/01/1990","gender":"Male","place_of_residence":"Test address"}}
        """);
    var result =
        mockMvc
            .perform(
                post("/api/chat")
                    .header("X-Chat-Session", guest)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        objectMapper.writeValueAsString(Map.of("content", "", "fileUrl", key))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.result.username").value("001234567891"))
            .andExpect(jsonPath("$.data.result.password").isNotEmpty())
            .andReturn();
    var created = userRepository.findByUsername("001234567891").orElseThrow();
    assertThat(created.getRole()).isEqualTo(UserRole.CUSTOMER);
    assertThat(created.getEmail()).isNull();
    assertThat(created.getPhone()).isNull();
    String password =
        objectMapper
            .readTree(result.getResponse().getContentAsString())
            .path("data")
            .path("result")
            .path("password")
            .asText();
    assertThat(
            authenticationManager
                .authenticate(
                    new org.springframework.security.authentication
                        .UsernamePasswordAuthenticationToken("001234567891", password))
                .isAuthenticated())
        .isTrue();
  }

  @Test
  void registrationUploadRejectsInvalidFilesWithoutLimitingValidUploads() throws Exception {
    var invalid =
        new org.springframework.mock.web.MockMultipartFile(
            "file", "fake.png", "image/png", "not-image".getBytes());
    mockMvc
        .perform(multipart("/api/chat/identity-image").file(invalid))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(s3Adapter);
    String guest = UUID.randomUUID().toString();
    when(s3Adapter.uploadFile(any()))
        .thenReturn(
            com.spring.backend.adapter.s3.dto.UploadFileDto.builder().key("limited.png").build());
    for (int i = 0; i < 21; i++) {
      mockMvc
          .perform(
              multipart("/api/chat/identity-image")
                  .file(cardImage())
                  .header("X-Chat-Session", guest))
          .andExpect(status().isOk());
    }
    verify(s3Adapter, times(21)).uploadFile(any());
    mockMvc
        .perform(multipart("/api/files/upload").file(cardImage()))
        .andExpect(status().isForbidden());
  }

  @Test
  void adminCanUploadCardAfterAnImagePromptAndRetrieveTheirHistory() throws Exception {
    mockMvc
        .perform(
            post("/api/chat")
                .with(user(principal(admin)))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    objectMapper.writeValueAsString(
                        Map.of("content", "Tra cứu khách hàng từ CCCD"))))
        .andExpect(status().isOk())
        .andExpect(
            jsonPath("$.data.reply")
                .value(org.hamcrest.Matchers.containsString("ảnh mặt trước CCCD")));
    when(aiClient.chat(anyString(), anyString(), eq("fixture-cccd.png")))
        .thenReturn("{\"is_cccd\":true,\"id_number\":\"012345678901\"}");
    mockMvc
        .perform(
            post("/api/chat")
                .with(user(principal(admin)))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    objectMapper.writeValueAsString(
                        Map.of("content", "", "fileUrl", "fixture-cccd.png"))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.intent").value("OCR_IDENTITY"))
        .andExpect(jsonPath("$.data.result.id").value(customer.getId().intValue()))
        .andExpect(jsonPath("$.data.result.password").doesNotExist());
    mockMvc
        .perform(get("/api/chat/history").with(user(principal(admin))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(2));
  }

  @Test
  void customerCannotLookupCustomers() throws Exception {
    for (String content : new String[] {"Tra cứu khách hàng từ CCCD"}) {
      mockMvc
          .perform(
              post("/api/chat")
                  .with(user(principal(customer)))
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(
                      objectMapper.writeValueAsString(
                          Map.of("content", content, "fileUrl", "fixture-cccd.png"))))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.status").value("error"));
    }
    verifyNoInteractions(aiClient);
  }

  @Test
  void guestsCanChatWithIsolatedHistoryWithoutCallingGemini() throws Exception {
    var result =
        mockMvc
            .perform(
                post("/api/chat")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"content\":\"Tra cứu khách hàng từ CCCD\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("success"))
            .andExpect(
                jsonPath("$.data.reply").value(org.hamcrest.Matchers.containsString("đăng nhập")))
            .andReturn();
    var guestSession =
        (org.springframework.mock.web.MockHttpSession) result.getRequest().getSession(false);
    mockMvc
        .perform(get("/api/chat/history").session(guestSession))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(1));
    mockMvc
        .perform(get("/api/chat/history"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(0));
    verifyNoInteractions(aiClient);
  }

  @Test
  void guestsCanSearchButCannotPublishOrUploadIdentityCards() throws Exception {
    mockMvc
        .perform(
            post("/api/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    objectMapper.writeValueAsString(
                        Map.of("content", "Tìm sản phẩm thanh lý: đồng hồ"))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.intent").value("SEARCH_LIQUIDATION"));
    for (String message : new String[] {"Đăng thanh lý sản phẩm ID 1", "xác nhận"}) {
      mockMvc
          .perform(
              post("/api/chat")
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(objectMapper.writeValueAsString(Map.of("content", message))))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.data.intent").value("OTHER"));
    }
    mockMvc
        .perform(
            post("/api/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"content\":\"\",\"fileUrl\":\"fixture-cccd.png\"}"))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(aiClient);
  }

  @Test
  void existingProductIsPublishedOnlyAfterConfirmation() throws Exception {
    ProductEntity product =
        productRepository.saveAndFlush(
            ProductEntity.builder()
                .name("Đồng hồ thử nghiệm")
                .code("SP-" + UUID.randomUUID())
                .price(1000000D)
                .stockQty(2)
                .availableQty(2)
                .status(ProductStatus.EXPIRED)
                .startDate(java.time.LocalDate.of(2026, 11, 4))
                .endDate(java.time.LocalDate.of(2026, 11, 30))
                .images(new ArrayList<>())
                .build());
    when(aiClient.chat(anyString(), anyString()))
        .thenReturn("{\"product_id\":" + product.getId() + "}");
    mockMvc
        .perform(
            post("/api/chat")
                .with(user(principal(admin)))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    objectMapper.writeValueAsString(
                        Map.of("content", "Đăng thanh lý sản phẩm ID " + product.getId()))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.result.id").value(product.getId().intValue()));
    assertThat(productRepository.findById(product.getId()).orElseThrow().getStatus())
        .isEqualTo(ProductStatus.EXPIRED);
    mockMvc
        .perform(
            post("/api/chat")
                .with(user(principal(admin)))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("content", "xác nhận thanh lý"))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.result.status").value("LIQUIDATION"));
    assertThat(productRepository.findById(product.getId()).orElseThrow().getStatus())
        .isEqualTo(ProductStatus.LIQUIDATION);
    verify(aiClient, times(1)).chat(anyString(), anyString());
    mockMvc
        .perform(get("/api/chat/history").with(user(principal(admin))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[1].aiResponse.data.result.status").value("LIQUIDATION"))
        .andExpect(jsonPath("$[1].aiResponse.data.result.startDate").value("2026-11-04"))
        .andExpect(jsonPath("$[1].aiResponse.data.result.endDate").value("2026-11-30"));
  }

  @Test
  void cardAccountCanLoginWithoutContactsAndAddThemLater() throws Exception {
    String cardId = "001234567890";
    when(aiClient.chat(anyString(), anyString(), eq("account-card.png")))
        .thenReturn(
            """
            {"status":"PARTIAL","extracted":{"id_number":"001234567890",
            "full_name":"Khách mới thử nghiệm","date_of_birth":"01/01/1990",
            "gender":"Male","place_of_residence":"Địa chỉ thử nghiệm"},
            "missing_fields":["username","email","phone"]}
            """);
    var mvcResult =
        mockMvc
            .perform(
                post("/api/chat")
                    .with(user(principal(admin)))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        objectMapper.writeValueAsString(
                            Map.of(
                                "content",
                                "Tạo tài khoản từ CCCD",
                                "fileUrl",
                                "account-card.png"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.result.username").value(cardId))
            .andExpect(jsonPath("$.data.result.missingFields.length()").value(0))
            .andReturn();
    String password =
        objectMapper
            .readTree(mvcResult.getResponse().getContentAsString())
            .path("data")
            .path("result")
            .path("password")
            .asText();
    UserEntity created = userRepository.findByUsername(cardId).orElseThrow();
    assertThat(created.getEmail()).isNull();
    assertThat(created.getPhone()).isNull();
    assertThat(created.getPassword()).isNotEqualTo(password);
    assertThat(
            authenticationManager
                .authenticate(
                    new org.springframework.security.authentication
                        .UsernamePasswordAuthenticationToken(cardId, password))
                .isAuthenticated())
        .isTrue();
    var update = com.spring.backend.service.mapper.UserMapper.toUserDto(created);
    update.setEmail("later@example.test");
    update.setPhone("0900000002");
    mockMvc
        .perform(
            put("/api/users/" + created.getId())
                .with(user(principal(admin)))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(update)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.email").value("later@example.test"))
        .andExpect(jsonPath("$.phone").value("0900000002"))
        .andExpect(jsonPath("$.username").value(cardId));
  }

  @Test
  void customerGreetingAndHelpWorkWithoutProviderAccess() throws Exception {
    for (String content : new String[] {"chào b", "hỗ trợ"}) {
      mockMvc
          .perform(
              post("/api/chat")
                  .with(user(principal(customer)))
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(objectMapper.writeValueAsString(Map.of("content", content))))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.status").value("success"))
          .andExpect(jsonPath("$.data.reply").isNotEmpty());
    }
    verifyNoInteractions(aiClient);
    mockMvc
        .perform(get("/api/chat/history").with(user(principal(customer))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(2));
  }

  private ProductEntity product(String name, ProductStatus status, UserEntity owner, int quantity) {
    return productRepository.saveAndFlush(
        ProductEntity.builder()
            .name(name)
            .code("CHAT-" + UUID.randomUUID())
            .customer(owner)
            .price(1000000D)
            .stockQty(quantity)
            .availableQty(quantity)
            .status(status)
            .images(new ArrayList<>())
            .build());
  }

  @Test
  void customerPublishesByContractCodeWithoutIdsOrGeminiEvenWithSoldOutDuplicate()
      throws Exception {
    String code = "P-" + UUID.randomUUID().toString().replace("-", "");
    var sold = product("Sold item", ProductStatus.SOLD_OUT, customer, 0);
    var available = product("Available item", ProductStatus.NEW, customer, 1);
    sold.setCode(code);
    available.setCode(code);
    productRepository.saveAllAndFlush(java.util.List.of(sold, available));
    mockMvc
        .perform(
            post("/api/chat")
                .with(user(principal(customer)))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("content", code))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.result.id").value(available.getId().intValue()))
        .andExpect(
            jsonPath("$.data.reply")
                .value(org.hamcrest.Matchers.containsString("mã hợp đồng: " + code)))
        .andExpect(
            jsonPath("$.data.reply")
                .value(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("ID:"))));
    mockMvc
        .perform(
            post("/api/chat")
                .with(user(principal(customer)))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("content", "xác nhận thanh lý"))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.result.status").value("LIQUIDATION"))
        .andExpect(jsonPath("$.data.reply").value(org.hamcrest.Matchers.containsString(code)));
    assertThat(productRepository.findById(sold.getId()).orElseThrow().getStatus())
        .isEqualTo(ProductStatus.SOLD_OUT);
    verifyNoInteractions(aiClient);
  }

  @Test
  void customerCanPublishOnlyTheirOwnProduct() throws Exception {
    var own = product("Owned item", ProductStatus.EXPIRED, customer, 1);
    when(aiClient.chat(anyString(), anyString()))
        .thenReturn("{\"product_id\":" + own.getId() + "}");
    mockMvc
        .perform(
            post("/api/chat")
                .with(user(principal(customer)))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    objectMapper.writeValueAsString(
                        Map.of("content", "Đăng thanh lý sản phẩm ID " + own.getId()))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.result.id").value(own.getId().intValue()));
    mockMvc
        .perform(
            post("/api/chat")
                .with(user(principal(customer)))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("content", "xác nhận thanh lý"))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.result.status").value("LIQUIDATION"));
    assertThat(productRepository.findById(own.getId()).orElseThrow().getStatus())
        .isEqualTo(ProductStatus.LIQUIDATION);
  }

  @Test
  void customerCannotPreviewSomeoneElsesProductForPublication() throws Exception {
    var other = product("Other owner item", ProductStatus.EXPIRED, admin, 1);
    when(aiClient.chat(anyString(), anyString()))
        .thenReturn("{\"product_id\":" + other.getId() + "}");
    mockMvc
        .perform(
            post("/api/chat")
                .with(user(principal(customer)))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    objectMapper.writeValueAsString(
                        Map.of("content", "Đăng thanh lý sản phẩm ID " + other.getId()))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.result").isEmpty())
        .andExpect(
            jsonPath("$.data.reply")
                .value(org.hamcrest.Matchers.containsString("sở hữu của mình")));
    assertThat(productRepository.findById(other.getId()).orElseThrow().getStatus())
        .isEqualTo(ProductStatus.EXPIRED);
  }

  @Test
  void ownershipIsCheckedAgainAfterPreview() throws Exception {
    var own = product("Transferred item", ProductStatus.EXPIRED, customer, 1);
    when(aiClient.chat(anyString(), anyString()))
        .thenReturn("{\"product_id\":" + own.getId() + "}");
    mockMvc
        .perform(
            post("/api/chat")
                .with(user(principal(customer)))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    objectMapper.writeValueAsString(
                        Map.of("content", "Đăng thanh lý sản phẩm ID " + own.getId()))))
        .andExpect(status().isOk());
    own.setCustomer(admin);
    productRepository.saveAndFlush(own);
    mockMvc
        .perform(
            post("/api/chat")
                .with(user(principal(customer)))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("content", "xác nhận thanh lý"))))
        .andExpect(status().isOk())
        .andExpect(
            jsonPath("$.data.reply")
                .value(org.hamcrest.Matchers.containsString("sở hữu của mình")));
    assertThat(productRepository.findById(own.getId()).orElseThrow().getStatus())
        .isEqualTo(ProductStatus.EXPIRED);
  }

  @Test
  void searchOnlyReturnsActiveInStockLiquidationProductsWithoutCallingAi() throws Exception {
    var visible = product("MATCH listed", ProductStatus.LIQUIDATION, admin, 2);
    product("MATCH expired", ProductStatus.EXPIRED, customer, 2);
    product("MATCH empty", ProductStatus.LIQUIDATION, admin, 0);
    var hidden = product("MATCH inactive", ProductStatus.LIQUIDATION, admin, 2);
    hidden.setIsActived(false);
    productRepository.saveAndFlush(hidden);
    mockMvc
        .perform(
            post("/api/chat")
                .with(user(principal(customer)))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    objectMapper.writeValueAsString(
                        Map.of("content", "Tra cứu sản phẩm đang thanh lý: MATCH"))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.intent").value("SEARCH_LIQUIDATION"))
        .andExpect(jsonPath("$.data.result.products.length()").value(1))
        .andExpect(jsonPath("$.data.result.products[0].id").value(visible.getId().intValue()))
        .andExpect(jsonPath("$.data.result.products[0].customer").doesNotExist());
    mockMvc
        .perform(get("/api/chat/history").with(user(principal(customer))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].aiResponse.data.result.products.length()").value(1));
    verifyNoInteractions(aiClient);
  }
}
