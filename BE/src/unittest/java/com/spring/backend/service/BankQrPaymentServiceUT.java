package com.spring.backend.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.spring.backend.adapter.bank.BankQrCodeBuilder;
import com.spring.backend.adapter.bank.BankQrProperties;
import com.spring.backend.adapter.bank.BankTransactionAdapter;
import com.spring.backend.adapter.bank.dto.BankTransactionDto;
import com.spring.backend.entity.OrderEntity;
import com.spring.backend.entity.PaymentEntity;
import com.spring.backend.enums.OrderStatus;
import com.spring.backend.enums.OrderType;
import com.spring.backend.enums.PaymentMethod;
import com.spring.backend.enums.PaymentStatus;
import com.spring.backend.repository.BankTransactionRepository;
import com.spring.backend.repository.OrderItemRepository;
import com.spring.backend.repository.OrderRepository;
import com.spring.backend.repository.PaymentRepository;
import com.spring.backend.service.BankQrPaymentService;
import com.spring.backend.service.ContractExtensionService;
import com.spring.backend.service.InventoryService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("BankQrPaymentService Unit Tests")
class BankQrPaymentServiceUT {

  @Mock private BankQrProperties properties;
  @Mock private BankTransactionAdapter transactionAdapter;
  @Mock private BankTransactionRepository bankTransactionRepository;
  @Mock private OrderRepository orderRepository;
  @Mock private OrderItemRepository orderItemRepository;
  @Mock private PaymentRepository paymentRepository;
  @Mock private ContractExtensionService contractExtensionService;
  @Mock private InventoryService inventoryService;

  @InjectMocks private BankQrPaymentService bankQrPaymentService;

  private static final Long USER_ID = 7L;
  private static final Long ORDER_ID = 42L;
  private static final String REFERENCE = "DH241126483920";

  private OrderEntity order;
  private PaymentEntity payment;

  @BeforeEach
  void setUp() {
    order =
        OrderEntity.builder()
            .id(ORDER_ID)
            .status(OrderStatus.PENDING)
            .orderType(OrderType.PRODUCT_PURCHASE)
            .totalAmount(new BigDecimal("360000"))
            .paymentReference(REFERENCE)
            .build();

    payment =
        PaymentEntity.builder()
            .order(order)
            .amount(new BigDecimal("360000"))
            .paymentMethod(PaymentMethod.BANK_QR)
            .status(PaymentStatus.PENDING)
            .build();

    when(orderRepository.findByIdAndUserId(ORDER_ID, USER_ID)).thenReturn(Optional.of(order));
    when(paymentRepository.findByOrderId(ORDER_ID)).thenReturn(Optional.of(payment));
    when(orderItemRepository.findByOrderId(ORDER_ID)).thenReturn(List.of());
  }

  private BankTransactionDto incoming(String transactionId, String amount, String description) {
    return BankTransactionDto.builder()
        .transactionId(transactionId)
        .amount(new BigDecimal(amount))
        .description(description)
        .type("IN")
        .build();
  }

  @Nested
  @DisplayName("reconcilePendingOrders")
  class ReconcilePendingOrdersTests {

    @Test
    @DisplayName("xác nhận thanh toán khi giao dịch tiền vào khớp số tiền và mã nội dung")
    void matchingIncomingTransaction_confirmsPayment() {
      when(orderRepository.findPendingBankQrOrders()).thenReturn(List.of(order));
      when(transactionAdapter.fetchRecentTransactions())
          .thenReturn(List.of(incoming("FT001", "360000", "DH241126483920 THANH TOAN DON HANG")));
      when(bankTransactionRepository.existsByTransactionId("FT001")).thenReturn(false);

      int confirmed = bankQrPaymentService.reconcilePendingOrders();

      assertThat(confirmed).isEqualTo(1);
      assertThat(order.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
      assertThat(payment.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
      verify(bankTransactionRepository).save(any());
    }

    @Test
    @DisplayName("bỏ qua giao dịch tiền RA")
    void outgoingTransaction_isIgnored() {
      when(orderRepository.findPendingBankQrOrders()).thenReturn(List.of(order));
      when(transactionAdapter.fetchRecentTransactions())
          .thenReturn(
              List.of(
                  BankTransactionDto.builder()
                      .transactionId("FT002")
                      .amount(new BigDecimal("360000"))
                      .description("DH241126483920")
                      .type("OUT")
                      .build()));

      int confirmed = bankQrPaymentService.reconcilePendingOrders();

      assertThat(confirmed).isZero();
      assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING);
    }

    @Test
    @DisplayName("bỏ qua giao dịch sai số tiền")
    void wrongAmount_isIgnored() {
      when(orderRepository.findPendingBankQrOrders()).thenReturn(List.of(order));
      when(transactionAdapter.fetchRecentTransactions())
          .thenReturn(List.of(incoming("FT003", "999999", "DH241126483920")));

      int confirmed = bankQrPaymentService.reconcilePendingOrders();

      assertThat(confirmed).isZero();
      assertThat(payment.getStatus()).isEqualTo(PaymentStatus.PENDING);
    }

    @Test
    @DisplayName("bỏ qua giao dịch không chứa mã nội dung chuyển khoản")
    void mismatchedReference_isIgnored() {
      when(orderRepository.findPendingBankQrOrders()).thenReturn(List.of(order));
      when(transactionAdapter.fetchRecentTransactions())
          .thenReturn(
              List.of(incoming("FT004", "360000", "KHACH HANG CHUYEN KHAN KHONG MAA DON HANG")));

      int confirmed = bankQrPaymentService.reconcilePendingOrders();

      assertThat(confirmed).isZero();
      assertThat(payment.getStatus()).isEqualTo(PaymentStatus.PENDING);
    }

    @Test
    @DisplayName("không xử lý lại giao dịch đã lưu — chống đối soát trùng")
    void alreadyProcessedTransaction_isSkipped() {
      when(orderRepository.findPendingBankQrOrders()).thenReturn(List.of(order));
      when(transactionAdapter.fetchRecentTransactions())
          .thenReturn(List.of(incoming("FT005", "360000", "DH241126483920")));
      when(bankTransactionRepository.existsByTransactionId("FT005")).thenReturn(true);

      int confirmed = bankQrPaymentService.reconcilePendingOrders();

      assertThat(confirmed).isZero();
      assertThat(payment.getStatus()).isEqualTo(PaymentStatus.PENDING);
      verify(bankTransactionRepository, never()).save(any());
    }

    @Test
    @DisplayName("lỗi gọi API ngân hàng — trả về 0, không ném exception")
    void apiFailure_returnsZero() {
      when(orderRepository.findPendingBankQrOrders()).thenReturn(List.of(order));
      when(transactionAdapter.fetchRecentTransactions())
          .thenThrow(new IllegalStateException("token expired"));

      int confirmed = bankQrPaymentService.reconcilePendingOrders();

      assertThat(confirmed).isZero();
    }

    @Test
    @DisplayName("không có đơn chờ — không gọi API ngân hàng")
    void noPendingOrders_doesNotCallBankApi() {
      when(orderRepository.findPendingBankQrOrders()).thenReturn(List.of());

      int confirmed = bankQrPaymentService.reconcilePendingOrders();

      assertThat(confirmed).isZero();
      verify(transactionAdapter, never()).fetchRecentTransactions();
    }
  }

  @Nested
  @DisplayName("createQrForOrder")
  class CreateQrForOrderTests {

    @Test
    @DisplayName("trả về URL ảnh QR kèm số tiền và mã nội dung chuyển khoản")
    void returnsQrDetails() {
      when(properties.isConfigured()).thenReturn(true);
      when(properties.getAccountNumber()).thenReturn("1234567890");
      when(properties.getAccountName()).thenReturn("NGUYEN VAN A");
      when(properties.getBankCode()).thenReturn("970436");
      when(properties.getImageBaseUrl()).thenReturn("https://img.vietqr.io/image");

      var result = bankQrPaymentService.createQrForOrder(ORDER_ID, USER_ID);

      assertThat(result.getAccountNumber()).isEqualTo("1234567890");
      assertThat(result.getAccountName()).isEqualTo("NGUYEN VAN A");
      assertThat(result.getAmount()).isEqualTo(360000L);
      assertThat(result.getTransferContent()).isEqualTo(REFERENCE);
      assertThat(result.getQrImageUrl())
          .contains("970436")
          .contains("1234567890")
          .contains("360000");
    }

    @Test
    @DisplayName("chưa cấu hình tài khoản — ném lỗi")
    void notConfigured_throwsException() {
      when(properties.isConfigured()).thenReturn(false);

      assertThatThrownBy(() -> bankQrPaymentService.createQrForOrder(ORDER_ID, USER_ID))
          .isInstanceOf(RuntimeException.class)
          .hasMessageContaining("chưa được cấu hình");
    }
  }

  @Nested
  @DisplayName("BankQrCodeBuilder")
  class BankQrCodeBuilderTests {

    @Test
    @DisplayName("chuẩn hoá nội dung chuyển khoản — bỏ ký tự đặc biệt, viết hoa")
    void normalizeTransferContent_stripsSpecialCharacters() {
      assertThat(BankQrCodeBuilder.normalizeTransferContent("dh-241126 483920"))
          .isEqualTo("DH241126483920");
      assertThat(BankQrCodeBuilder.normalizeTransferContent(null)).isEmpty();
    }

    @Test
    @DisplayName("URL ảnh QR chứa mã ngân hàng, số tài khoản, số tiền và nội dung")
    void buildQrImageUrl_containsAllParts() {
      BankQrProperties props = new BankQrProperties();
      props.setBankCode("970436");
      props.setAccountNumber("1234567890");
      props.setAccountName("NGUYEN VAN A");
      props.setImageBaseUrl("https://img.vietqr.io/image");

      String url = BankQrCodeBuilder.buildQrImageUrl(props, 360000L, "DH241126483920");

      // VietQR chỉ nhúng số tiền (EMVCo tag 54) và nội dung (tag 62) khi dùng query parameter
      assertThat(url)
          .isEqualTo(
              "https://img.vietqr.io/image/970436-1234567890-compact2.jpg"
                  + "?amount=360000&addInfo=DH241126483920&accountName=NGUYEN+VAN+A");
    }

    @Test
    @DisplayName("URL ảnh QR không kèm số tiền vẫn giữ nội dung chuyển khoản")
    void buildQrImageUrl_withoutAmount_keepsTransferContent() {
      BankQrProperties props = new BankQrProperties();
      props.setBankCode("970416");
      props.setAccountNumber("16291431");
      props.setAccountName("BÙI GIA HUY");
      props.setImageBaseUrl("https://img.vietqr.io/image");

      String url = BankQrCodeBuilder.buildQrImageUrl(props, "DH261120000231");

      assertThat(url)
          .doesNotContain("amount=")
          .contains("addInfo=DH261120000231")
          .contains("accountName=B%C3%99I+GIA+HUY");
    }
  }
}
