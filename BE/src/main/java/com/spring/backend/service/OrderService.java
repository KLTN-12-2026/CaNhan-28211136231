package com.spring.backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.spring.backend.adapter.s3.S3Adapter;
import com.spring.backend.adapter.stripe.StripeAdapter;
import com.spring.backend.dto.checkout.CheckoutRequest;
import com.spring.backend.dto.checkout.CheckoutResponse;
import com.spring.backend.dto.order.OrderDetailResponse;
import com.spring.backend.dto.order.OrderStatusResponse;
import com.spring.backend.dto.order.WebhookPayload;
import com.spring.backend.dto.page.Pagination;
import com.spring.backend.entity.*;
import com.spring.backend.enums.OrderStatus;
import com.spring.backend.enums.OrderType;
import com.spring.backend.enums.PaymentMethod;
import com.spring.backend.enums.PaymentStatus;
import com.spring.backend.exception.DuplicateWebhookEventException;
import com.spring.backend.helper.UserHelper;
import com.spring.backend.repository.*;
import com.spring.backend.utils.PaymentReferenceGenerator;
import com.spring.backend.utils.PricingCalculator;
import com.stripe.model.Event;
import com.stripe.model.checkout.Session;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class OrderService {

  private final OrderRepository orderRepository;
  private final OrderItemRepository orderItemRepository;
  private final PaymentRepository paymentRepository;
  private final CartItemRepository cartItemRepository;
  private final PaymentGatewayService paymentGatewayService;
  private final InventoryService inventoryService;
  private final ContractExtensionService contractExtensionService;
  private final BankQrPaymentService bankQrPaymentService;
  private final UserHelper userHelper;
  private final UserRepository userRepository;
  private final S3Adapter s3Adapter;
  private final ObjectMapper objectMapper;
  private final StripeAdapter stripeAdapter;

  // ============================================================
  // 1. CHECKOUT - Tạo order từ các cart item được chọn
  // ============================================================
  public CheckoutResponse checkout(CheckoutRequest request) {
    Long userId = userHelper.getCurrentUserId();
    UserEntity userEntity =
        userRepository.findById(userId).orElseThrow(() -> new RuntimeException("User not found"));

    // Validate cart items - truy vấn qua cart.customer_id
    List<CartItemEntity> cartItems =
        cartItemRepository.findByIdInAndCartCustomerId(request.getCartItemIds(), userId);

    if (cartItems.isEmpty()) {
      throw new RuntimeException("No items selected");
    }
    if (cartItems.size() != request.getCartItemIds().size()) {
      throw new RuntimeException("Some items are invalid or not yours");
    }

    // Kiểm tra và Giữ chỗ tồn kho (Reserve) với Pessimistic Lock
    inventoryService.reserveStock(cartItems);

    // Tính tổng tiền — dùng giá động (Tổng tiền chuộc / giá thanh lý theo vai trò người mua)
    LocalDate today = LocalDate.now();
    BigDecimal total =
        cartItems.stream()
            .map(
                item ->
                    resolveUnitPrice(item, today, userId)
                        .multiply(BigDecimal.valueOf(item.getQuantity())))
            .reduce(BigDecimal.ZERO, BigDecimal::add);

    // Tạo Order
    OrderEntity order =
        OrderEntity.builder()
            .user(userEntity)
            .status(OrderStatus.PENDING)
            .totalAmount(total)
            .note(request.getNote())
            .shippingName(request.getShippingName())
            .shippingPhone(request.getShippingPhone())
            .shippingAddress(request.getShippingAddress())
            // Mã nội dung chuyển khoản — dùng để đối soát khi thanh toán bằng QR ngân hàng
            .paymentReference(
                request.getPaymentMethod() == PaymentMethod.BANK_QR
                    ? PaymentReferenceGenerator.generate()
                    : null)
            .build();
    orderRepository.save(order);

    // Tạo Order Items (snapshot - lưu lại thông tin tại thời điểm đặt hàng)
    List<OrderItemEntity> orderItems =
        cartItems.stream()
            .map(
                cart -> {
                  ProductEntity product = cart.getProduct();
                  // Lấy ảnh đầu tiên của sản phẩm
                  String productImage = null;
                  if (product.getImages() != null && !product.getImages().isEmpty()) {
                    productImage = product.getImages().getFirst().getFileName();
                  }
                  BigDecimal unitPrice = resolveUnitPrice(cart, today, userId);
                  return (OrderItemEntity)
                      OrderItemEntity.builder()
                          .order(order)
                          .product(product)
                          .productName(product.getName())
                          .productImage(productImage)
                          .unitPrice(unitPrice)
                          .quantity(cart.getQuantity())
                          .subtotal(unitPrice.multiply(BigDecimal.valueOf(cart.getQuantity())))
                          .build();
                })
            .toList();
    orderItemRepository.saveAll(orderItems);

    // Tạo Payment record
    PaymentEntity payment =
        PaymentEntity.builder()
            .order(order)
            .amount(total)
            .paymentMethod(request.getPaymentMethod())
            .status(PaymentStatus.PENDING)
            .build();
    paymentRepository.save(payment);

    // Lấy payment URL từ Gateway (Stripe session URL hoặc null nếu CASH)
    // Lưu ý: order.getItems() chưa có data trong session này nên truyền orderItems trực tiếp
    // PaymentGatewayService sẽ dùng tên từ items để tạo session description
    payment.getOrder().getItems().addAll(orderItems); // để service build tên

    String paymentUrl = paymentGatewayService.createPaymentUrl(order, payment);

    return CheckoutResponse.builder()
        .orderId(order.getId())
        .paymentUrl(paymentUrl)
        .totalAmount(total)
        .status(OrderStatus.PENDING)
        .build();
  }

  /**
   * Đơn giá áp dụng cho một mục giỏ hàng tại thời điểm thanh toán.
   *
   * <p>Sản phẩm đang thế chấp (NEW / IN_PROGRESS / EXPIRED) dùng Tổng tiền chuộc = Tiền gốc + Tiền
   * lãi + Phí dịch vụ. Sản phẩm đang thanh lý (LIQUIDATION): chủ thế chấp mua lại với giá chuộc,
   * người khác mua với giá đăng thanh lý. Các trạng thái khác dùng giá gốc.
   */
  private BigDecimal resolveUnitPrice(CartItemEntity cartItem, LocalDate today, Long buyerId) {
    ProductEntity product = cartItem.getProduct();
    if (product == null) {
      return cartItem.getPrice();
    }
    return PricingCalculator.resolveUnitPrice(product, buyerId, cartItem.getPrice(), today);
  }

  // ============================================================
  // 2. WEBHOOK - Gateway callback sau khi thanh toán
  // ============================================================
  public void handleWebhook(Event event, String rawPayload) {
    String stripeEventId = event.getId();
    String eventType = event.getType();

    // Application-layer dedup (D-02): fast path for already-processed events
    paymentRepository
        .findByStripeEventId(stripeEventId)
        .ifPresent(
            existing -> {
              log.warn(
                  "Duplicate Stripe event {} for order {} — skipping",
                  stripeEventId,
                  existing.getOrder().getId());
              throw new DuplicateWebhookEventException(stripeEventId);
            });

    // Parse the session ID from the raw payload (transactionId = Stripe session ID)
    WebhookPayload webhookPayload;
    try {
      webhookPayload = objectMapper.readValue(rawPayload, WebhookPayload.class);
    } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
      throw new RuntimeException("Failed to parse webhook payload", e);
    }

    if (!paymentGatewayService.verifyTransaction(webhookPayload)) {
      throw new RuntimeException("Webhook payload missing transactionId");
    }

    var trackedPayment = paymentRepository.findByTransactionId(webhookPayload.getTransactionId());
    if (trackedPayment.isEmpty()) {
      log.info(
          "Ignoring verified Stripe event {} of type {}: transaction is not tracked by this application",
          stripeEventId,
          eventType);
      return;
    }
    PaymentEntity payment = trackedPayment.get();

    OrderEntity order = payment.getOrder();

    // Idempotency guard: order already processed (status-level, secondary guard)
    if (order.getStatus() != OrderStatus.PENDING) {
      log.warn(
          "Order {} already processed (status={}), skipping", order.getId(), order.getStatus());
      return;
    }

    // Store raw response and event ID for dedup (D-01, D-03)
    payment.setGatewayResponse(rawPayload);
    payment.setStripeEventId(stripeEventId);

    log.info("Processing webhook event: {} for order: {}", eventType, order.getId());

    switch (eventType) {
      case "checkout.session.completed" -> handlePaymentSuccess(order, payment);
      case "checkout.session.expired" -> handlePaymentExpired(order, payment);
      case "payment_intent.payment_failed" -> handlePaymentFailed(order, payment);
      default -> {
        log.warn("Unhandled event type: {} for order: {}", eventType, order.getId());
        return; // Do not save for unknown event types
      }
    }

    orderRepository.save(order);
    paymentRepository.save(payment);
  }

  private void handlePaymentExpired(OrderEntity order, PaymentEntity payment) {
    log.warn("Payment expired for order {}", order.getId());

    order.setStatus(OrderStatus.CANCELLED);
    payment.setStatus(PaymentStatus.FAILED);

    // Hoàn reserve stock
    List<OrderItemEntity> items = orderItemRepository.findByOrderId(order.getId());
    inventoryService.releaseStock(items);
  }

  private void handlePaymentSuccess(OrderEntity order, PaymentEntity payment) {
    log.info("Payment success for order {}", order.getId());

    order.setStatus(OrderStatus.CONFIRMED);
    payment.setStatus(PaymentStatus.SUCCESS);
    payment.setPaidAt(Instant.now());

    // Đơn gia hạn hợp đồng: áp dụng kỳ hạn mới (ngày bắt đầu = ngày kết thúc cũ)
    if (order.getOrderType() == OrderType.CONTRACT_EXTENSION) {
      contractExtensionService.applyExtension(order.getId());
      return;
    }

    // Trừ tồn kho
    List<OrderItemEntity> items = orderItemRepository.findByOrderId(order.getId());
    inventoryService.deductStock(items);

    List<Long> cartItemProductIds = items.stream().map(OrderItemEntity::getProductId).toList();
    if (!cartItemProductIds.isEmpty()) {
      cartItemRepository.deleteByCartCustomerIdAndProductIdIn(
          order.getUser().getId(), cartItemProductIds);
    }

    // emailService.sendOrderConfirmation(order); // TODO: implement email later
  }

  private void handlePaymentFailed(OrderEntity order, PaymentEntity payment) {
    log.warn("Payment failed for order {}", order.getId());

    order.setStatus(OrderStatus.FAILED);
    payment.setStatus(PaymentStatus.FAILED);

    // Hoàn reserve stock khi thanh toán thất bại (người dùng sẽ phải đặt lại nếu muốn)
    List<OrderItemEntity> items = orderItemRepository.findByOrderId(order.getId());
    inventoryService.releaseStock(items);

    // KHÔNG xóa cart, KHÔNG trừ kho - user có thể thử lại
  }

  // ============================================================
  // 3. GET STATUS - FE polling sau khi redirect về từ Stripe
  // ============================================================
  @Transactional(readOnly = true)
  public OrderStatusResponse getOrderStatus(Long orderId) {
    Long userId = userHelper.getCurrentUserId();

    OrderEntity order =
        orderRepository
            .findByIdAndUserId(orderId, userId)
            .orElseThrow(() -> new RuntimeException("Order not found: " + orderId));

    PaymentEntity payment =
        paymentRepository
            .findByOrderId(orderId)
            .orElseThrow(() -> new RuntimeException("Payment not found for order: " + orderId));

    // Nếu thanh toán chưa được xác nhận, hỏi trực tiếp Stripe xem session đã hoàn tất chưa.
    // Điều này giúp luồng gia hạn (và mua hàng) hoạt động ngay cả khi webhook chưa được cấu hình.
    if (payment.getStatus() == PaymentStatus.PENDING && order.getStatus() == OrderStatus.PENDING) {
      if (payment.getPaymentMethod() == PaymentMethod.BANK_QR) {
        // Thanh toán QR ngân hàng: đối soát với lịch sử giao dịch của ngân hàng
        try {
          bankQrPaymentService.reconcileSingleOrder(orderId, userId);
        } catch (Exception e) {
          log.debug("Bank QR reconcile failed for order {}: {}", orderId, e.getMessage());
        }
      } else {
        try {
          reconcileSingleOrder(orderId);
          order = orderRepository.findByIdAndUserId(orderId, userId).orElse(order);
          payment = paymentRepository.findByOrderId(orderId).orElse(payment);
        } catch (Exception e) {
          log.debug("Reconcile on status check failed for order {}: {}", orderId, e.getMessage());
        }
      }
    }

    return OrderStatusResponse.builder()
        .orderId(order.getId())
        .orderStatus(order.getStatus())
        .paymentStatus(payment.getStatus())
        .build();
  }

  // ============================================================
  // 4. GET ORDERS - Danh sách orders của user (không paging)
  // ============================================================
  @Transactional(readOnly = true)
  public List<OrderDetailResponse> getOrders() {
    Long userId = userHelper.getCurrentUserId();
    List<OrderEntity> orders = orderRepository.findByUserId(userId);
    return orders.stream().map(this::toDetailResponse).toList();
  }

  // ============================================================
  // 4.1 GET MY ORDERS PAGINATED - Danh sách orders của user hiện tại
  // ============================================================
  @Transactional(readOnly = true)
  public Pagination<OrderDetailResponse> getMyOrdersPaginated(
      int page, int size, OrderStatus status) {
    Long userId = userHelper.getCurrentUserId();
    Page<OrderEntity> orderPage;

    if (status != null) {
      orderPage =
          orderRepository.findByUserIdAndStatusOrderByCreatedAtDesc(
              userId, status, PageRequest.of(page, size));
    } else {
      orderPage =
          orderRepository.findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(page, size));
    }

    return Pagination.<OrderDetailResponse>builder()
        .data(orderPage.getContent().stream().map(this::toDetailResponse).toList())
        .totalElements(orderPage.getTotalElements())
        .totalPages(orderPage.getTotalPages())
        .currentPage(page)
        .build();
  }

  // ============================================================
  // 4.2 GET ALL ORDERS PAGINATED (ADMIN) - Admin xem toàn bộ đơn hàng
  // ============================================================
  @Transactional(readOnly = true)
  public Pagination<OrderDetailResponse> getAllOrdersPaginatedForAdmin(
      int page, int size, OrderStatus status, Long orderId) {
    Page<OrderEntity> orderPage;

    if (orderId != null) {
      orderPage = orderRepository.findOrderById(orderId, PageRequest.of(page, size));
    } else if (status != null) {
      orderPage =
          orderRepository.findByStatusOrderByCreatedAtDesc(status, PageRequest.of(page, size));
    } else {
      orderPage = orderRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(page, size));
    }

    return Pagination.<OrderDetailResponse>builder()
        .data(orderPage.getContent().stream().map(this::toDetailResponse).toList())
        .totalElements(orderPage.getTotalElements())
        .totalPages(orderPage.getTotalPages())
        .currentPage(page)
        .build();
  }

  // ============================================================
  // 5. GET ORDER DETAIL - Chi tiết một order
  // ============================================================
  @Transactional(readOnly = true)
  public OrderDetailResponse getOrderDetail(Long orderId) {
    Long userId = userHelper.getCurrentUserId();
    UserEntity user =
        userRepository.findById(userId).orElseThrow(() -> new RuntimeException("User not found"));

    OrderEntity order;
    if (user.getRole() == com.spring.backend.enums.UserRole.ADMIN) {
      order =
          orderRepository
              .findById(orderId)
              .orElseThrow(() -> new RuntimeException("Order not found: " + orderId));
    } else {
      order =
          orderRepository
              .findByIdAndUserId(orderId, userId)
              .orElseThrow(() -> new RuntimeException("Order not found: " + orderId));
    }
    return toDetailResponse(order);
  }

  // ============================================================
  // Helpers
  // ============================================================
  private OrderDetailResponse toDetailResponse(OrderEntity order) {
    List<OrderItemEntity> items = orderItemRepository.findByOrderId(order.getId());

    List<OrderDetailResponse.OrderItemDto> itemDtos =
        items.stream()
            .map(
                item ->
                    OrderDetailResponse.OrderItemDto.builder()
                        .productId(item.getProductId())
                        .productName(item.getProductName())
                        .productImage(
                            item.getProductImage() != null
                                ? s3Adapter.getUrl(item.getProductImage())
                                : null)
                        .unitPrice(item.getUnitPrice())
                        .quantity(item.getQuantity())
                        .subtotal(item.getSubtotal())
                        .build())
            .toList();

    PaymentEntity payment = paymentRepository.findByOrderId(order.getId()).orElse(null);

    return OrderDetailResponse.builder()
        .orderId(order.getId())
        .orderStatus(order.getStatus())
        .totalAmount(order.getTotalAmount())
        .note(order.getNote())
        .createdAt(order.getCreatedAt())
        .shippingName(order.getShippingName())
        .shippingPhone(order.getShippingPhone())
        .shippingAddress(order.getShippingAddress())
        .paymentMethod(payment != null ? payment.getPaymentMethod() : null)
        .paymentStatus(payment != null ? payment.getStatus() : null)
        .paidAt(payment != null ? payment.getPaidAt() : null)
        .items(itemDtos)
        .build();
  }

  @Transactional
  public void cancelOrder(Long orderId) {
    Long userId = userHelper.getCurrentUserId();
    UserEntity user =
        userRepository.findById(userId).orElseThrow(() -> new RuntimeException("User not found"));

    OrderEntity order;
    if (user.getRole() == com.spring.backend.enums.UserRole.ADMIN) {
      order =
          orderRepository
              .findById(orderId)
              .orElseThrow(() -> new RuntimeException("Order not found: " + orderId));
    } else {
      order =
          orderRepository
              .findByIdAndUserId(orderId, userId)
              .orElseThrow(() -> new RuntimeException("Order not found: " + orderId));
    }

    // Chỉ cho phép hủy khi đơn hàng đang PENDING hoặc CONFIRMED
    if (order.getStatus() != OrderStatus.PENDING && order.getStatus() != OrderStatus.CONFIRMED) {
      throw new RuntimeException("Order cannot be cancelled in status: " + order.getStatus());
    }

    PaymentEntity payment =
        paymentRepository
            .findByOrderId(orderId)
            .orElseThrow(() -> new RuntimeException("Payment not found for order: " + orderId));

    // Nếu đã thanh toán thành công, thực hiện hoàn tiền.
    // Chỉ Stripe mới hỗ trợ hoàn tiền tự động — đơn QR ngân hàng và COD cần xử lý thủ công.
    if (payment.getStatus() == PaymentStatus.SUCCESS
        && payment.getPaymentMethod() == PaymentMethod.STRIPE) {
      log.info("Initiating refund for order: {}", orderId);
      paymentGatewayService.refund(payment.getTransactionId());
      payment.setStatus(PaymentStatus.REFUNDED);
    } else if (payment.getStatus() == PaymentStatus.SUCCESS) {
      // QR ngân hàng: đánh dấu cần hoàn tiền thủ công, chưa trừ kho
      log.warn("Order {} paid via {} — needs manual refund", orderId, payment.getPaymentMethod());
      payment.setStatus(PaymentStatus.REFUNDED);
    } else {
      payment.setStatus(PaymentStatus.FAILED);
    }

    // Hoàn lại tồn kho (dành cho cả đơn PENDING và CONFIRMED)
    List<OrderItemEntity> items = orderItemRepository.findByOrderId(orderId);
    inventoryService.releaseStock(items);

    order.setStatus(OrderStatus.CANCELLED);

    orderRepository.save(order);
    paymentRepository.save(payment);
  }

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void reconcileSingleOrder(Long orderId) {
    OrderEntity order =
        orderRepository
            .findById(orderId)
            .orElseThrow(
                () -> new RuntimeException("Order not found during reconciliation: " + orderId));

    // Guard: re-check status inside the new transaction to avoid race conditions
    if (order.getStatus() != OrderStatus.PENDING) {
      log.debug(
          "Reconciliation: order {} already in status {}, skipping", orderId, order.getStatus());
      return;
    }

    PaymentEntity payment = order.getPayment();
    if (payment == null || payment.getTransactionId() == null) {
      log.warn("Reconciliation: order {} has no payment/transactionId, skipping", orderId);
      return;
    }

    String sessionId = payment.getTransactionId();
    log.info("Reconciliation: checking Stripe session {} for order {}", sessionId, orderId);

    Session session = stripeAdapter.retrieveSession(sessionId);
    String status = session.getStatus(); // "complete" | "expired" | "open"

    switch (status) {
      case "complete" -> {
        log.info(
            "Reconciliation: session {} is complete — marking order {} CONFIRMED",
            sessionId,
            orderId);
        order.setStatus(OrderStatus.CONFIRMED);
        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setPaidAt(Instant.now());

        // Đơn gia hạn hợp đồng: áp dụng kỳ hạn mới
        if (order.getOrderType() == OrderType.CONTRACT_EXTENSION) {
          contractExtensionService.applyExtension(orderId);
        } else {
          List<OrderItemEntity> items = orderItemRepository.findByOrderId(orderId);
          inventoryService.deductStock(items);
        }

        orderRepository.save(order);
        paymentRepository.save(payment);
      }
      case "expired" -> {
        log.warn("Reconciliation: session {} expired — cancelling order {}", sessionId, orderId);
        order.setStatus(OrderStatus.CANCELLED);
        payment.setStatus(PaymentStatus.FAILED);

        List<OrderItemEntity> items = orderItemRepository.findByOrderId(orderId);
        inventoryService.releaseStock(items);

        orderRepository.save(order);
        paymentRepository.save(payment);
      }
      default ->
          log.warn(
              "Reconciliation: session {} status={} for order {} — no action taken",
              sessionId,
              status,
              orderId);
    }
  }
}
