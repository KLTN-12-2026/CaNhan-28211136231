package com.spring.backend.service;

import com.spring.backend.adapter.bank.BankQrCodeBuilder;
import com.spring.backend.adapter.bank.BankQrProperties;
import com.spring.backend.adapter.bank.BankTransactionAdapter;
import com.spring.backend.adapter.bank.dto.BankTransactionDto;
import com.spring.backend.dto.bank.BankQrDto;
import com.spring.backend.entity.BankTransactionEntity;
import com.spring.backend.entity.OrderEntity;
import com.spring.backend.entity.OrderItemEntity;
import com.spring.backend.entity.PaymentEntity;
import com.spring.backend.enums.OrderStatus;
import com.spring.backend.enums.PaymentMethod;
import com.spring.backend.enums.PaymentStatus;
import com.spring.backend.repository.BankTransactionRepository;
import com.spring.backend.repository.OrderItemRepository;
import com.spring.backend.repository.OrderRepository;
import com.spring.backend.repository.PaymentRepository;
import com.spring.backend.utils.PaymentReferenceGenerator;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Thanh toán bằng QR ngân hàng.
 *
 * <p>Luồng:
 *
 * <ol>
 *   <li>Khách chọn phương thức "QR ngân hàng" → tạo đơn, sinh mã nội dung chuyển khoản và trả về
 *       ảnh QR.
 *   <li>Khách quét QR và chuyển khoản trực tiếp từ app ngân hàng.
 *   <li>Backend đối soát định kỳ với API lịch sử giao dịch của ngân hàng: khớp số tiền + mã nội
 *       dung chuyển khoản → đánh dấu thanh toán thành công.
 * </ol>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class BankQrPaymentService {

  private final BankQrProperties properties;
  private final BankTransactionAdapter transactionAdapter;
  private final BankTransactionRepository bankTransactionRepository;
  private final OrderRepository orderRepository;
  private final OrderItemRepository orderItemRepository;
  private final PaymentRepository paymentRepository;
  private final ContractExtensionService contractExtensionService;
  private final InventoryService inventoryService;

  /**
   * Sinh ảnh QR cho một đơn hàng.
   *
   * @param orderId id đơn hàng
   * @param userId id chủ đơn (dùng để kiểm tra quyền)
   * @return thông tin QR
   */
  @Transactional
  public BankQrDto createQrForOrder(Long orderId, Long userId) {
    OrderEntity order =
        orderRepository
            .findByIdAndUserId(orderId, userId)
            .orElseThrow(() -> new RuntimeException("Order not found: " + orderId));

    if (!properties.isConfigured()) {
      throw new RuntimeException(
          "Thanh toán QR ngân hàng chưa được cấu hình (thiếu số tài khoản hoặc tên chủ tài khoản)");
    }

    // Đảm bảo đơn đã có mã nội dung chuyển khoản
    if (order.getPaymentReference() == null || order.getPaymentReference().isBlank()) {
      order.setPaymentReference(PaymentReferenceGenerator.generate());
      orderRepository.save(order);
    }

    long amount = order.getTotalAmount().setScale(0, java.math.RoundingMode.HALF_UP).longValue();

    return BankQrDto.builder()
        .orderId(order.getId())
        .qrImageUrl(
            BankQrCodeBuilder.buildQrImageUrl(properties, amount, order.getPaymentReference()))
        .accountNumber(properties.getAccountNumber())
        .accountName(properties.getAccountName())
        .bankCode(properties.getBankCode())
        .amount(amount)
        .transferContent(order.getPaymentReference())
        .build();
  }

  /**
   * Đối soát giao dịch ngân hàng với các đơn đang chờ thanh toán bằng QR.
   *
   * <p>Chạy định kỳ bằng JobRunr. Mỗi giao dịch tiền vào được so khớp theo mã nội dung chuyển khoản
   * và số tiền.
   *
   * @return số đơn hàng được xác nhận thanh toán thành công
   */
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public int reconcilePendingOrders() {
    List<OrderEntity> pendingOrders = orderRepository.findPendingBankQrOrders();

    if (pendingOrders.isEmpty()) {
      return 0;
    }

    List<BankTransactionDto> transactions;
    try {
      transactions = transactionAdapter.fetchRecentTransactions();
    } catch (Exception e) {
      log.warn("Không lấy được lịch sử giao dịch ngân hàng: {}", e.getMessage());
      return 0;
    }

    int confirmed = 0;
    for (OrderEntity order : pendingOrders) {
      try {
        if (matchAndConfirm(order, transactions)) {
          confirmed++;
        }
      } catch (Exception e) {
        log.warn("Đối soát đơn {} thất bại: {}", order.getId(), e.getMessage());
      }
    }
    return confirmed;
  }

  /**
   * Tìm giao dịch khớp với đơn hàng và xác nhận thanh toán.
   *
   * @return true nếu đơn hàng được xác nhận thanh toán
   */
  private boolean matchAndConfirm(OrderEntity order, List<BankTransactionDto> transactions) {
    String reference = order.getPaymentReference();
    if (reference == null || reference.isBlank()) {
      return false;
    }

    String expectedCode = BankQrCodeBuilder.normalizeTransferContent(reference);
    BigDecimal expectedAmount = order.getTotalAmount().setScale(0, java.math.RoundingMode.HALF_UP);

    for (BankTransactionDto transaction : transactions) {
      // Chỉ xử lý giao dịch tiền VÀO
      if (!transaction.isIncoming()) {
        continue;
      }

      // Khớp số tiền
      if (transaction.getAmount() == null
          || transaction
                  .getAmount()
                  .setScale(0, java.math.RoundingMode.HALF_UP)
                  .compareTo(expectedAmount)
              != 0) {
        continue;
      }

      // Khớp mã nội dung chuyển khoản
      String actualCode = BankQrCodeBuilder.normalizeTransferContent(transaction.getDescription());
      if (!actualCode.contains(expectedCode)) {
        continue;
      }

      // Chống xử lý trùng — mã giao dịch đã lưu thì bỏ qua
      if (bankTransactionRepository.existsByTransactionId(transaction.getTransactionId())) {
        continue;
      }

      confirmPayment(order, transaction);
      return true;
    }
    return false;
  }

  /** Xác nhận thanh toán thành công cho đơn hàng. */
  private void confirmPayment(OrderEntity order, BankTransactionDto transaction) {
    PaymentEntity payment =
        paymentRepository
            .findByOrderId(order.getId())
            .orElseThrow(
                () -> new RuntimeException("Payment not found for order: " + order.getId()));

    if (payment.getStatus() == PaymentStatus.SUCCESS) {
      return;
    }

    log.info(
        "Xác nhận thanh toán QR cho đơn {} — mã giao dịch {}, số tiền {}",
        order.getId(),
        transaction.getTransactionId(),
        transaction.getAmount());

    order.setStatus(OrderStatus.CONFIRMED);
    payment.setStatus(PaymentStatus.SUCCESS);
    payment.setPaidAt(Instant.now());
    payment.setTransactionId(transaction.getTransactionId());
    payment.setGatewayResponse(transaction.getDescription());

    if (order.getOrderType() == com.spring.backend.enums.OrderType.CONTRACT_EXTENSION) {
      contractExtensionService.applyExtension(order.getId());
    } else {
      inventoryService.deductStock(orderItems(order.getId()));
    }

    orderRepository.save(order);
    paymentRepository.save(payment);

    // Lưu giao dịch đã xử lý để chống đối soát trùng
    BankTransactionEntity record = new BankTransactionEntity();
    record.setTransactionId(transaction.getTransactionId());
    record.setOrderId(order.getId());
    record.setTransactionCode(
        BankQrCodeBuilder.normalizeTransferContent(transaction.getDescription()));
    record.setAmount(transaction.getAmount());
    record.setDescription(transaction.getDescription());
    record.setReceivedAt(Instant.now());
    bankTransactionRepository.save(record);
  }

  private List<OrderItemEntity> orderItems(Long orderId) {
    return orderItemRepository.findByOrderId(orderId);
  }

  /** Lấy trạng thái thanh toán của một đơn QR (dùng cho polling ở frontend). */
  @Transactional(readOnly = true)
  public Optional<PaymentStatus> getPaymentStatus(Long orderId, Long userId) {
    OrderEntity order =
        orderRepository
            .findByIdAndUserId(orderId, userId)
            .orElseThrow(() -> new RuntimeException("Order not found: " + orderId));

    return paymentRepository.findByOrderId(order.getId()).map(PaymentEntity::getStatus);
  }

  /** Kiểm tra phương thức thanh toán có phải QR ngân hàng không. */
  public static boolean isBankQr(PaymentEntity payment) {
    return payment != null && payment.getPaymentMethod() == PaymentMethod.BANK_QR;
  }

  /**
   * Đối soát một đơn hàng cụ thể — khách bấm nút "Tôi đã thanh toán" hoặc polling gọi vào.
   *
   * @param orderId id đơn hàng
   * @param userId id chủ đơn — dùng kiểm tra quyền
   */
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void reconcileSingleOrder(Long orderId, Long userId) {
    OrderEntity order =
        orderRepository
            .findByIdAndUserId(orderId, userId)
            .orElseThrow(() -> new RuntimeException("Order not found: " + orderId));

    if (order.getStatus() != OrderStatus.PENDING) {
      return;
    }

    PaymentEntity payment = paymentRepository.findByOrderId(orderId).orElse(null);
    if (payment == null || !isBankQr(payment)) {
      return;
    }

    List<BankTransactionDto> transactions;
    try {
      transactions = transactionAdapter.fetchRecentTransactions();
    } catch (Exception e) {
      log.warn("Không lấy được lịch sử giao dịch ngân hàng: {}", e.getMessage());
      return;
    }

    matchAndConfirm(order, transactions);
  }
}
