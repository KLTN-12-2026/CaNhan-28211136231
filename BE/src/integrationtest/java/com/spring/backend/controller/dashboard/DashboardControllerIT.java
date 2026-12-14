package com.spring.backend.controller.dashboard;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.spring.backend.config.BaseIntegrationTest;
import com.spring.backend.configuration.user_details.UserDetailsCustom;
import com.spring.backend.entity.OrderEntity;
import com.spring.backend.entity.PaymentEntity;
import com.spring.backend.entity.ProductEntity;
import com.spring.backend.entity.UserEntity;
import com.spring.backend.enums.OrderStatus;
import com.spring.backend.enums.OrderType;
import com.spring.backend.enums.PaymentMethod;
import com.spring.backend.enums.PaymentStatus;
import com.spring.backend.enums.UserRole;
import com.spring.backend.repository.OrderRepository;
import com.spring.backend.repository.PaymentRepository;
import com.spring.backend.repository.ProductRepository;
import com.spring.backend.repository.UserRepository;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;

@DisplayName("Dashboard Controller Integration Tests")
class DashboardControllerIT extends BaseIntegrationTest {

  @Autowired private UserRepository userRepository;

  @Autowired private ProductRepository productRepository;

  @Autowired private OrderRepository orderRepository;

  @Autowired private PaymentRepository paymentRepository;

  @Autowired private JdbcTemplate jdbcTemplate;

  private UserEntity testUser;

  @BeforeEach
  void setUp() {
    orderRepository.deleteAll();
    productRepository.deleteAll();
    userRepository.deleteAll();
    SecurityContextHolder.clearContext();

    testUser =
        UserEntity.builder()
            .username("admin_dash")
            .password("password")
            .email("admin_dash@example.com")
            .cardId("DASH123")
            .phone("0123456789")
            .role(UserRole.ADMIN)
            .isActive(true)
            .build();
    userRepository.save(testUser);
  }

  private UserDetailsCustom getUserDetails() {
    return UserDetailsCustom.builder()
        .id(testUser.getId())
        .username(testUser.getUsername())
        .password(testUser.getPassword())
        .build();
  }

  /** Tạo đơn hàng đã thanh toán thành công và gán createdAt theo ngày mong muốn. */
  private void createPaidOrder(LocalDate date, double amount) {
    OrderEntity order =
        OrderEntity.builder()
            .user(testUser)
            .status(OrderStatus.CONFIRMED)
            .orderType(OrderType.PRODUCT_PURCHASE)
            .totalAmount(BigDecimal.valueOf(amount))
            .shippingName("Khách Test")
            .shippingPhone("0123456789")
            .build();
    orderRepository.save(order);

    PaymentEntity payment =
        PaymentEntity.builder()
            .order(order)
            .paymentMethod(PaymentMethod.STRIPE)
            .status(PaymentStatus.SUCCESS)
            .amount(BigDecimal.valueOf(amount))
            .build();
    paymentRepository.save(payment);

    // @CreatedDate ghi đè giá trị khi persist — phải ép bằng native SQL
    jdbcTemplate.update(
        "UPDATE orders SET created_at = ? WHERE id = ?",
        Timestamp.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant()),
        order.getId());
  }

  @Test
  @DisplayName("GET /api/dashboard/statistic-by-date - returns daily breakdown for selected range")
  void getStatisticByDate_returnsDailyBreakdown() throws Exception {
    LocalDate today = LocalDate.now();
    createPaidOrder(today, 1_000_000);
    createPaidOrder(today.minusDays(1), 500_000);

    String from = today.minusDays(2).toString();
    String to = today.toString();

    mockMvc
        .perform(
            get("/api/dashboard/statistic-by-date")
                .param("from", from)
                .param("to", to)
                .with(user(getUserDetails())))
        .andDo(print())
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.from").value(from))
        .andExpect(jsonPath("$.to").value(to))
        .andExpect(jsonPath("$.numberOfOrder").value(2))
        .andExpect(jsonPath("$.dailyTransactions.length()").value(3))
        .andExpect(jsonPath("$.totalRevenue").value(1500000.0));
  }

  @Test
  @DisplayName("GET /api/dashboard/statistic-by-date - without params returns zeroed range metrics")
  void getStatisticByDate_withoutParams_returnsZeroedMetrics() throws Exception {
    mockMvc
        .perform(get("/api/dashboard/statistic-by-date").with(user(getUserDetails())))
        .andDo(print())
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.numberOfOrder").value(0))
        .andExpect(jsonPath("$.dailyTransactions.length()").value(0))
        .andExpect(jsonPath("$.totalRevenue").value(0.0));
  }

  @Test
  @DisplayName("GET /api/dashboard/statistic - keeps original behaviour")
  void getStatistic_keepsOriginalBehaviour() throws Exception {
    productRepository.save(ProductEntity.builder().name("Sản phẩm").isActived(true).build());

    mockMvc
        .perform(get("/api/dashboard/statistic").with(user(getUserDetails())))
        .andDo(print())
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.numberOfProduct").value(1))
        .andExpect(jsonPath("$.numberOfUser").value(1))
        .andExpect(jsonPath("$.numberOfUserActive").value(1));
  }
}
