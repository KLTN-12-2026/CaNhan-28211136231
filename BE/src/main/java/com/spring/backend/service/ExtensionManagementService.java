package com.spring.backend.service;

import com.spring.backend.dto.page.Pagination;
import com.spring.backend.dto.product.ExtensionManagementDto;
import com.spring.backend.entity.OrderEntity;
import com.spring.backend.entity.ProductEntity;
import com.spring.backend.entity.UserEntity;
import com.spring.backend.enums.PaymentStatus;
import com.spring.backend.enums.UserRole;
import com.spring.backend.helper.UserHelper;
import com.spring.backend.repository.OrderRepository;
import com.spring.backend.repository.ProductRepository;
import com.spring.backend.repository.UserRepository;
import com.spring.backend.utils.PawningCalculator;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Quản lý gia hạn hợp đồng (ADMIN).
 *
 * <p>Cung cấp danh sách theo dõi các hợp đồng đang thế chấp: số lần đã gia hạn, số lần còn được gia
 * hạn, tiền gia hạn đã thu, kỳ hạn hiện tại và trạng thái thanh toán.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ExtensionManagementService {

  private final ProductRepository productRepository;
  private final OrderRepository orderRepository;
  private final UserRepository userRepository;
  private final UserHelper userHelper;

  /** Đảm bảo chỉ ADMIN được truy cập dữ liệu quản lý gia hạn. */
  private void requireAdmin() {
    Long userId = userHelper.getCurrentUserId();
    if (userId == null) {
      throw new RuntimeException("User not found");
    }
    UserEntity user =
        userRepository.findById(userId).orElseThrow(() -> new RuntimeException("User not found"));
    if (user.getRole() != UserRole.ADMIN) {
      throw new RuntimeException("Chỉ admin được quản lý gia hạn");
    }
  }

  /**
   * Danh sách quản lý gia hạn, có phân trang.
   *
   * @param page Số trang (0-based)
   * @param size Số bản ghi mỗi trang
   * @param filter "ALL" (tất cả hợp đồng đang thế chấp), "EXTENDED" (đã gia hạn ít nhất 1 lần)
   * @param name Tìm theo tên sản phẩm / mã sản phẩm / tên chủ thế chấp
   */
  @Transactional(readOnly = true)
  public Pagination<ExtensionManagementDto> getExtensionManagement(
      int page, int size, String filter, String name) {

    requireAdmin();

    List<ProductEntity> products =
        "EXTENDED".equalsIgnoreCase(filter)
            ? productRepository.findAllExtendedProducts()
            : productRepository.findAllPawningProducts();

    // Lọc theo từ khoá: tên sản phẩm, mã sản phẩm hoặc tên chủ thế chấp
    if (name != null && !name.isBlank()) {
      String keyword = name.trim().toLowerCase();
      products =
          products.stream()
              .filter(
                  p ->
                      (p.getName() != null && p.getName().toLowerCase().contains(keyword))
                          || (p.getCode() != null && p.getCode().toLowerCase().contains(keyword))
                          || (p.getCustomer() != null
                              && p.getCustomer().getName() != null
                              && p.getCustomer().getName().toLowerCase().contains(keyword)))
              .toList();
    }

    // Tổng hợp thông tin đơn gia hạn theo sản phẩm
    Map<Long, List<OrderEntity>> ordersByProduct =
        orderRepository.findAllExtensionOrders().stream()
            .filter(o -> o.getExtensionProduct() != null)
            .collect(Collectors.groupingBy(o -> o.getExtensionProduct().getId()));

    List<ExtensionManagementDto> all =
        products.stream()
            .map(p -> toDto(p, ordersByProduct.get(p.getId())))
            .sorted(
                Comparator.comparing(
                        (ExtensionManagementDto d) ->
                            d.getExtensionCount() == null ? 0 : d.getExtensionCount())
                    .reversed()
                    .thenComparing(
                        ExtensionManagementDto::getEndDate,
                        Comparator.nullsLast(Comparator.naturalOrder())))
            .toList();

    // Phân trang thủ công để giữ thứ tự đã sắp xếp
    int totalElements = all.size();
    int totalPages = size <= 0 ? 0 : (int) Math.ceil((double) totalElements / size);
    int safePage = Math.max(0, Math.min(page, Math.max(0, totalPages - 1)));
    int from = safePage * size;
    int to = Math.min(from + size, totalElements);

    List<ExtensionManagementDto> pageData =
        from >= totalElements ? List.of() : new ArrayList<>(all.subList(from, to));

    return Pagination.<ExtensionManagementDto>builder()
        .data(pageData)
        .totalElements((long) totalElements)
        .totalPages(totalPages)
        .currentPage(safePage)
        .build();
  }

  /** Danh sách đơn hàng gia hạn của một sản phẩm — dùng để xem lịch sử gia hạn chi tiết. */
  @Transactional(readOnly = true)
  public List<ExtensionManagementDto> getProductExtensionHistory(Long productId) {
    requireAdmin();

    ProductEntity product =
        productRepository
            .findById(productId)
            .orElseThrow(() -> new RuntimeException("Product not found with id: " + productId));

    List<OrderEntity> orders = orderRepository.findExtensionOrdersByProductId(productId);
    return orders.stream().map(o -> toOrderDto(product, o)).toList();
  }

  /** Số lần đã gia hạn của sản phẩm (null-safe). */
  private int getExtensionCount(ProductEntity product) {
    return product.getExtensionCount() == null ? 0 : product.getExtensionCount();
  }

  /** Chuyển sản phẩm + đơn gia hạn gần nhất thành DTO quản lý. */
  private ExtensionManagementDto toDto(ProductEntity product, List<OrderEntity> orders) {
    OrderEntity lastOrder = (orders == null || orders.isEmpty()) ? null : orders.getFirst();

    ExtensionManagementDto dto =
        ExtensionManagementDto.builder()
            .productId(product.getId())
            .productCode(product.getCode())
            .productName(product.getName())
            .customerName(product.getCustomer() != null ? product.getCustomer().getName() : null)
            .customerId(product.getCustomer() != null ? product.getCustomer().getId() : null)
            .principal(product.getPrincipal())
            .startDate(product.getStartDate())
            .endDate(product.getEndDate())
            .extensionCount(getExtensionCount(product))
            .totalExtensionFee(product.getExtensionFeeAmount())
            .redemptionTotal(PawningCalculator.calcRedemptionTotal(product, LocalDate.now()))
            .productStatus(product.getStatus() != null ? product.getStatus().name() : null)
            .build();

    if (lastOrder != null) {
      dto.setLastOrderId(lastOrder.getId());
      dto.setLastExtensionDays(lastOrder.getExtensionDays());
      dto.setLastOrderStatus(lastOrder.getStatus());
      dto.setLastPaymentStatus(
          lastOrder.getPayment() != null ? lastOrder.getPayment().getStatus() : null);
      dto.setLastPaidAt(lastOrder.getPayment() != null ? lastOrder.getPayment().getPaidAt() : null);
    }

    return dto;
  }

  /** Chuyển một đơn gia hạn thành DTO quản lý (dùng cho lịch sử gia hạn). */
  private ExtensionManagementDto toOrderDto(ProductEntity product, OrderEntity order) {
    ExtensionManagementDto dto = toDto(product, List.of(order));
    dto.setLastOrderId(order.getId());
    dto.setLastExtensionDays(order.getExtensionDays());
    dto.setLastOrderStatus(order.getStatus());
    dto.setLastPaymentStatus(
        order.getPayment() != null ? order.getPayment().getStatus() : PaymentStatus.PENDING);
    dto.setLastPaidAt(order.getPayment() != null ? order.getPayment().getPaidAt() : null);
    return dto;
  }
}
