package com.spring.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.spring.backend.adapter.bank.dto.BankTransactionDto;
import com.spring.backend.config.IntegrationTest;
import com.spring.backend.entity.OrderEntity;
import com.spring.backend.entity.PaymentEntity;
import com.spring.backend.entity.UserEntity;
import com.spring.backend.enums.OrderStatus;
import com.spring.backend.enums.OrderType;
import com.spring.backend.enums.PaymentMethod;
import com.spring.backend.enums.PaymentStatus;
import com.spring.backend.enums.UserRole;
import com.spring.backend.repository.OrderItemRepository;
import com.spring.backend.repository.OrderRepository;
import com.spring.backend.repository.PaymentRepository;
import com.spring.backend.repository.UserRepository;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;

/**
 * Kiểm thử tích hợp cho luồng thanh toán bằng QR ngân hàng.
 *
 * <p>Quy tắc nghiệp vụ: đơn hàng thanh toán bằng QR ngân hàng chỉ được xác nhận thành công khi có
 * giao dịch tiền VÀO khớp số tiền VÀ chứa mã nội dung chuyển khoản của đơn hàng.
 */
@IntegrationTest
@DisplayName("Bank QR payment reconciliation")
class BankQrPaymentIT {

  @Autowired private OrderRepository orderRepository;
  @Autowired private OrderItemRepository orderItemRepository;
  @Autowired private PaymentRepository paymentRepository;
  @Autowired private UserRepository userRepository;
  @Autowired private BankQrPaymentService bankQrPaymentService;

  @MockBean private com.spring.backend.adapter.bank.BankTransactionAdapter transactionAdapter;

  private static final String REFERENCE = "DH241126483920";

  private UserEntity testUser;

  @BeforeEach
  void setUp() {
    orderItemRepository.deleteAll();
    paymentRepository.deleteAll();
    orderRepository.deleteAll();
    userRepository.deleteAll();
    testUser =
        UserEntity.builder()
            .username("qruser")
            .password("password")
            .email("qr@example.com")
            .cardId("CARD888")
            .phone("0123456789")
            .role(UserRole.CUSTOMER)
            .isActive(true)
            .build();
    userRepository.save(testUser);
  }

  private OrderEntity createOrder() {
    OrderEntity order =
        OrderEntity.builder()
            .user(testUser)
            .status(OrderStatus.PENDING)
            .orderType(OrderType.PRODUCT_PURCHASE)
            .totalAmount(new BigDecimal("360000"))
            .paymentReference(REFERENCE)
            .shippingName("Nguyen Van A")
            .shippingPhone("0123456789")
            .shippingAddress("123 Duong")
            .build();
    orderRepository.save(order);

    PaymentEntity payment =
        PaymentEntity.builder()
            .order(order)
            .amount(new BigDecimal("360000"))
            .paymentMethod(PaymentMethod.BANK_QR)
            .status(PaymentStatus.PENDING)
            .build();
    paymentRepository.save(payment);

    return order;
  }

  private BankTransactionDto transaction(
      String id, String amount, String description, String type) {
    return BankTransactionDto.builder()
        .transactionId(id)
        .amount(new BigDecimal(amount))
        .description(description)
        .type(type)
        .build();
  }

  @Test
  @DisplayName("giao dịch tiền vào khớp số tiền và mã nội dung — đơn được xác nhận thành công")
  void matchingIncomingTransaction_confirmsOrder() {
    OrderEntity order = createOrder();

    when(transactionAdapter.fetchRecentTransactions())
        .thenReturn(List.of(transaction("FT001", "360000", "DH241126483920 THANH TOAN", "IN")));

    int confirmed = bankQrPaymentService.reconcilePendingOrders();

    assertThat(confirmed).isEqualTo(1);

    OrderEntity updated = orderRepository.findById(order.getId()).orElseThrow();
    PaymentEntity updatedPayment = paymentRepository.findByOrderId(order.getId()).orElseThrow();

    assertThat(updated.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
    assertThat(updatedPayment.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
    assertThat(updatedPayment.getTransactionId()).isEqualTo("FT001");
  }

  @Test
  @DisplayName("giao dịch tiền RA — đơn vẫn chờ thanh toán")
  void outgoingTransaction_doesNotConfirmOrder() {
    OrderEntity order = createOrder();

    when(transactionAdapter.fetchRecentTransactions())
        .thenReturn(List.of(transaction("FT002", "360000", "DH241126483920", "OUT")));

    int confirmed = bankQrPaymentService.reconcilePendingOrders();

    assertThat(confirmed).isZero();
    assertThat(orderRepository.findById(order.getId()).orElseThrow().getStatus())
        .isEqualTo(OrderStatus.PENDING);
  }

  @Test
  @DisplayName("sai số tiền — đơn vẫn chờ thanh toán")
  void wrongAmount_doesNotConfirmOrder() {
    OrderEntity order = createOrder();

    when(transactionAdapter.fetchRecentTransactions())
        .thenReturn(List.of(transaction("FT003", "999999", "DH241126483920", "IN")));

    int confirmed = bankQrPaymentService.reconcilePendingOrders();

    assertThat(confirmed).isZero();
    assertThat(paymentRepository.findByOrderId(order.getId()).orElseThrow().getStatus())
        .isEqualTo(PaymentStatus.PENDING);
  }

  @Test
  @DisplayName("không chứa mã nội dung chuyển khoản — đơn vẫn chờ thanh toán")
  void mismatchedReference_doesNotConfirmOrder() {
    OrderEntity order = createOrder();

    when(transactionAdapter.fetchRecentTransactions())
        .thenReturn(
            List.of(transaction("FT004", "360000", "CHUYEN KHOAN KHONG CO MA DON HANG", "IN")));

    int confirmed = bankQrPaymentService.reconcilePendingOrders();

    assertThat(confirmed).isZero();
    assertThat(paymentRepository.findByOrderId(order.getId()).orElseThrow().getStatus())
        .isEqualTo(PaymentStatus.PENDING);
  }

  @Test
  @DisplayName("đối soát lại lần hai — không xử lý trùng giao dịch đã xác nhận")
  void secondReconciliation_isIdempotent() {
    OrderEntity order = createOrder();

    when(transactionAdapter.fetchRecentTransactions())
        .thenReturn(List.of(transaction("FT005", "360000", "DH241126483920", "IN")));

    assertThat(bankQrPaymentService.reconcilePendingOrders()).isEqualTo(1);
    assertThat(bankQrPaymentService.reconcilePendingOrders()).isZero();

    assertThat(paymentRepository.findByOrderId(order.getId()).orElseThrow().getStatus())
        .isEqualTo(PaymentStatus.SUCCESS);
  }
}
