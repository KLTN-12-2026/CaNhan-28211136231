package com.spring.backend.service;

import com.spring.backend.dto.product.ExtensionResponseDto;
import com.spring.backend.entity.OrderEntity;
import com.spring.backend.entity.OrderItemEntity;
import com.spring.backend.entity.PaymentEntity;
import com.spring.backend.entity.ProductEntity;
import com.spring.backend.entity.UserEntity;
import com.spring.backend.enums.OrderStatus;
import com.spring.backend.enums.OrderType;
import com.spring.backend.enums.PaymentMethod;
import com.spring.backend.enums.PaymentStatus;
import com.spring.backend.enums.ProductStatus;
import com.spring.backend.helper.UserHelper;
import com.spring.backend.repository.OrderItemRepository;
import com.spring.backend.repository.OrderRepository;
import com.spring.backend.repository.PaymentRepository;
import com.spring.backend.repository.ProductRepository;
import com.spring.backend.repository.UserRepository;
import com.spring.backend.utils.PawningCalculator;
import com.spring.backend.utils.PaymentReferenceGenerator;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gia hạn hợp đồng thế chấp.
 *
 * <p>Luồng xử lý:
 *
 * <ol>
 *   <li>Khách bấm "Gia hạn" → tạo đơn hàng (OrderType = CONTRACT_EXTENSION) với tiền gia hạn = P ×
 *       (r_lãi + r_phí) × số ngày gia hạn và trả về link thanh toán.
 *   <li>Chỉ khi thanh toán THÀNH CÔNG mới áp dụng kỳ hạn mới: ngày bắt đầu mới = ngày kết thúc cũ,
 *       ngày kết thúc mới = ngày kết thúc cũ + số ngày gia hạn. Nhờ đó lãi và phí dịch vụ của kỳ cũ
 *       bị xóa, chỉ tính lại từ ngày bắt đầu mới.
 * </ol>
 *
 * <p>Tiền gia hạn KHÔNG cộng vào Tổng tiền chuộc — khách đã thanh toán riêng khi gia hạn.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ContractExtensionService {

  private final ProductRepository productRepository;
  private final OrderRepository orderRepository;
  private final OrderItemRepository orderItemRepository;
  private final PaymentRepository paymentRepository;
  private final UserRepository userRepository;
  private final UserHelper userHelper;
  private final PaymentGatewayService paymentGatewayService;

  /** Base URL của frontend — dùng để tạo link redirect sau thanh toán */
  @Value("${frontend.base-url:http://localhost:5173}")
  private String frontendBaseUrl;

  /**
   * Tạo đơn thanh toán phí gia hạn và trả về link thanh toán.
   *
   * <p>Chưa cập nhật ngày hợp đồng — việc này chỉ thực hiện khi thanh toán thành công.
   *
   * @param productId Id sản phẩm cần gia hạn
   * @param extensionDays Số ngày gia hạn (mặc định 30)
   */
  @Transactional
  public ExtensionResponseDto requestExtension(Long productId, Integer extensionDays) {
    return requestExtension(productId, extensionDays, PaymentMethod.STRIPE);
  }

  /**
   * Tạo đơn thanh toán phí gia hạn với phương thức thanh toán được chọn.
   *
   * @param productId Id sản phẩm cần gia hạn
   * @param extensionDays Số ngày gia hạn (mặc định 30)
   * @param paymentMethod Phương thức thanh toán — STRIPE hoặc BANK_QR
   */
  @Transactional
  public ExtensionResponseDto requestExtension(
      Long productId, Integer extensionDays, PaymentMethod paymentMethod) {
    Long currentUserId = userHelper.getCurrentUserId();

    ProductEntity product =
        productRepository
            .findById(productId)
            .orElseThrow(() -> new RuntimeException("Product not found with id: " + productId));

    validateExtendable(product, currentUserId);

    UserEntity user =
        userRepository
            .findById(currentUserId)
            .orElseThrow(() -> new RuntimeException("User not found"));

    int days =
        extensionDays == null || extensionDays <= 0
            ? PawningCalculator.DEFAULT_EXTENSION_DAYS
            : extensionDays;

    // Tiền gia hạn = P × (r_lãi + r_phí) × số ngày gia hạn
    BigDecimal extensionFee = PawningCalculator.calcExtensionFee(product, days);

    // Lưu lại kỳ hạn cũ để áp dụng sau khi thanh toán thành công
    LocalDate previousStartDate = product.getStartDate();
    LocalDate previousEndDate = product.getEndDate();

    OrderEntity order =
        OrderEntity.builder()
            .user(user)
            .status(OrderStatus.PENDING)
            .orderType(OrderType.CONTRACT_EXTENSION)
            .extensionProduct(product)
            .extensionDays(days)
            .previousStartDate(previousStartDate)
            .previousEndDate(previousEndDate)
            .totalAmount(extensionFee)
            // Mã nội dung chuyển khoản — dùng để đối soát khi thanh toán bằng QR ngân hàng
            .paymentReference(PaymentReferenceGenerator.generate())
            // Đơn gia hạn không giao hàng — dùng thông tin chủ thế chấp cho đầy đủ dữ liệu
            .shippingName(
                user.getName() != null && !user.getName().isBlank()
                    ? user.getName()
                    : user.getUsername())
            .shippingPhone(user.getPhone() != null ? user.getPhone() : "")
            .shippingAddress(user.getAddress() != null ? user.getAddress() : "")
            .note("Gia hạn hợp đồng " + days + " ngày — " + product.getName())
            .build();
    orderRepository.save(order);

    // Order item: snapshot phí gia hạn
    String productImage = null;
    if (product.getImages() != null && !product.getImages().isEmpty()) {
      productImage = product.getImages().getFirst().getFileName();
    }

    OrderItemEntity orderItem =
        OrderItemEntity.builder()
            .order(order)
            .product(product)
            .productName("Gia hạn hợp đồng - " + product.getName())
            .productImage(productImage)
            .unitPrice(extensionFee)
            .quantity(1)
            .subtotal(extensionFee)
            .build();
    orderItemRepository.save(orderItem);

    // Payment record
    PaymentEntity payment =
        PaymentEntity.builder()
            .order(order)
            .amount(extensionFee)
            .paymentMethod(paymentMethod == null ? PaymentMethod.STRIPE : paymentMethod)
            .status(PaymentStatus.PENDING)
            .build();
    paymentRepository.save(payment);

    order.getItems().add(orderItem);

    // Điều hướng về đúng trang sau khi thanh toán:
    // - Thành công → trang thanh toán thành công (dùng orderId để poll trạng thái)
    // - Hủy → trang "sản phẩm của tôi"
    String successUrl =
        frontendBaseUrl + "/payment-success?orderId=" + order.getId() + "&type=extension";
    String cancelUrl = frontendBaseUrl + "/my-products";

    String paymentUrl =
        paymentGatewayService.createPaymentUrl(order, payment, successUrl, cancelUrl);

    log.info(
        "Extension order {} created for product {} — {} days, fee {}",
        order.getId(),
        productId,
        days,
        extensionFee);

    return ExtensionResponseDto.builder()
        .productId(product.getId())
        .endDate(previousEndDate)
        .extensionDays(days)
        .extensionFee(extensionFee)
        .totalExtensionFee(BigDecimal.valueOf(product.getExtensionFeeAmount()))
        .extensionCount(product.getExtensionCount() != null ? product.getExtensionCount() : 0)
        .redemptionTotal(PawningCalculator.calcRedemptionTotal(product, LocalDate.now()))
        .orderId(order.getId())
        .paymentUrl(paymentUrl)
        .build();
  }

  /** Kiểm tra điều kiện được gia hạn: sản phẩm NEW và người gọi là chủ thế chấp. */
  private void validateExtendable(ProductEntity product, Long currentUserId) {
    if (product.getStatus() != ProductStatus.NEW) {
      throw new RuntimeException("Chỉ sản phẩm ở trạng thái NEW mới được gia hạn");
    }

    if (currentUserId == null
        || product.getCustomer() == null
        || !currentUserId.equals(product.getCustomer().getId())) {
      throw new RuntimeException("Bạn không có quyền gia hạn hợp đồng này");
    }
  }

  /**
   * Áp dụng kỳ hạn mới sau khi thanh toán phí gia hạn thành công.
   *
   * <p>Ngày bắt đầu mới = ngày kết thúc cũ; ngày kết thúc mới = ngày kết thúc cũ + số ngày gia hạn.
   * Việc này làm lãi và phí dịch vụ của kỳ cũ bị xóa — chỉ tính lại từ ngày bắt đầu mới.
   *
   * <p>Idempotent: cờ {@code extensionApplied} đảm bảo webhook gửi lặp không áp dụng kỳ hạn hai
   * lần.
   */
  @Transactional
  public void applyExtension(Long orderId) {
    OrderEntity order =
        orderRepository
            .findById(orderId)
            .orElseThrow(() -> new RuntimeException("Order not found: " + orderId));

    if (order.getOrderType() != OrderType.CONTRACT_EXTENSION) {
      return;
    }

    // Đã áp dụng rồi (webhook lặp) → bỏ qua
    if (Boolean.TRUE.equals(order.getExtensionApplied())) {
      log.debug("Extension order {} already applied — skipping (idempotency guard)", orderId);
      return;
    }

    ProductEntity product = order.getExtensionProduct();
    if (product == null) {
      log.warn("Extension order {} has no extension product — skipping", orderId);
      return;
    }

    // Dùng pessimistic lock để tránh race condition khi gia hạn đồng thời
    ProductEntity locked =
        productRepository
            .findByIdWithLock(product.getId())
            .orElseThrow(() -> new RuntimeException("Product not found: " + product.getId()));

    int days = order.getExtensionDays() == null ? 30 : order.getExtensionDays();

    // Ngày bắt đầu mới = ngày kết thúc cũ (xoá lãi + phí DV của kỳ cũ)
    LocalDate newStartDate = order.getPreviousEndDate();
    if (newStartDate == null) {
      newStartDate = locked.getEndDate() != null ? locked.getEndDate() : LocalDate.now();
    }
    LocalDate newEndDate = newStartDate.plusDays(days);

    locked.setStartDate(newStartDate);
    locked.setEndDate(newEndDate);

    // Cộng dồn tiền gia hạn (chỉ để lưu kết quả thanh toán, KHÔNG cộng vào Tổng tiền chuộc)
    BigDecimal extensionFee = order.getTotalAmount();
    locked.setExtensionFee(locked.getExtensionFeeAmount() + extensionFee.doubleValue());
    locked.setExtensionCount(
        (locked.getExtensionCount() == null ? 0 : locked.getExtensionCount()) + 1);

    productRepository.save(locked);

    // Đánh dấu đã áp dụng → chống webhook lặp áp dụng lại kỳ hạn
    order.setExtensionApplied(true);
    orderRepository.save(order);

    log.info(
        "Extension applied for product {} — new period {} → {} ({} days)",
        locked.getId(),
        newStartDate,
        newEndDate,
        days);
  }
}
