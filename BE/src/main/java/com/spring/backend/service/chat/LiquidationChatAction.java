package com.spring.backend.service.chat;

import com.spring.backend.dto.product.ProductResponseDto;
import com.spring.backend.entity.ProductEntity;
import com.spring.backend.enums.ProductStatus;
import com.spring.backend.repository.ProductRepository;
import com.spring.backend.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class LiquidationChatAction {
  private final ProductRepository productRepository;
  private final ProductService productService;
  private final ChatAdminAccess adminAccess;

  public record Preview(ProductResponseDto product, String version) {}

  @Transactional(readOnly = true)
  public Preview preview(Long productId, String productCode) {
    ProductEntity product;
    if (productId != null) {
      product =
          productRepository
              .findById(productId)
              .orElseThrow(
                  () -> new IllegalArgumentException("Không tìm thấy sản phẩm có ID này."));
      if (productCode != null && !productCode.equals(product.getCode())) {
        throw new IllegalArgumentException("ID và mã sản phẩm không khớp. Vui lòng kiểm tra lại.");
      }
    } else {
      var products = productRepository.findByCodeAndIsActivedTrue(productCode);
      if (products.isEmpty()) {
        throw new IllegalArgumentException(
            "Không tìm thấy sản phẩm đang hoạt động thuộc mã hợp đồng “"
                + productCode
                + "”. Vui lòng kiểm tra lại mã hợp đồng.");
      }
      var accessible = products.stream().filter(adminAccess::canManageProduct).toList();
      if (accessible.isEmpty()) {
        throw new IllegalArgumentException(
            "Bạn chỉ được đăng thanh lý sản phẩm thuộc sở hữu của mình.");
      }
      var eligible =
          accessible.stream()
              .filter(
                  p ->
                      Boolean.TRUE.equals(p.getIsActived())
                          && p.getStatus() != ProductStatus.SOLD_OUT
                          && p.getStatus() != ProductStatus.LIQUIDATION
                          && p.getAvailableQty() > 0
                          && p.getReservedQty() == 0)
              .toList();
      if (eligible.size() > 1) {
        throw new IllegalArgumentException(
            "Mã hợp đồng “"
                + productCode
                + "” đang trùng ở nhiều sản phẩm đủ điều kiện thanh lý. Vui lòng liên hệ quản trị viên kiểm tra và sửa mã hợp đồng trước khi tiếp tục.");
      }
      if (eligible.isEmpty()) {
        throw new IllegalArgumentException(
            "Mã hợp đồng “"
                + productCode
                + "” không còn sản phẩm đủ điều kiện thanh lý: sản phẩm đã bán hết, đã đăng thanh lý hoặc đang được giữ cho đơn hàng.");
      }
      product = eligible.getFirst();
    }
    requireOwnership(product);
    validate(product);
    return new Preview(
        ProductResponseDto.builder()
            .id(product.getId())
            .name(product.getName())
            .code(product.getCode())
            .price(product.getPrice())
            .status(product.getStatus())
            .availableQty(product.getAvailableQty())
            .stockQty(product.getStockQty())
            .build(),
        version(product));
  }

  @Transactional
  public ProductResponseDto publish(Long productId, String expectedVersion) {
    if (!adminAccess.canPublishProducts()) {
      throw new IllegalArgumentException("Tài khoản không có quyền đăng sản phẩm thanh lý.");
    }
    ProductEntity product =
        productRepository
            .findByIdWithLock(productId)
            .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sản phẩm."));
    requireOwnership(product);
    validate(product);
    if (!version(product).equals(expectedVersion)) {
      throw new IllegalArgumentException(
          "Thông tin sản phẩm đã thay đổi. Vui lòng chọn lại sản phẩm và xác nhận thông tin mới.");
    }
    return productService.liquidationProduct(productId, product.getPrice());
  }

  private void validate(ProductEntity product) {
    if (!Boolean.TRUE.equals(product.getIsActived())
        || product.getStatus() == ProductStatus.SOLD_OUT
        || product.getAvailableQty() <= 0
        || product.getReservedQty() > 0) {
      throw new IllegalArgumentException(
          "Sản phẩm không còn khả dụng hoặc đang được giữ cho đơn hàng, không thể đăng thanh lý.");
    }
    if (product.getStatus() == ProductStatus.LIQUIDATION) {
      throw new IllegalArgumentException("Sản phẩm này đã được đăng thanh lý.");
    }
  }

  private void requireOwnership(ProductEntity product) {
    if (!adminAccess.canManageProduct(product)) {
      throw new IllegalArgumentException(
          "Bạn chỉ được đăng thanh lý sản phẩm thuộc sở hữu của mình.");
    }
  }

  private String statusLabel(ProductStatus status) {
    if (status == null) return "chưa có trạng thái";
    return switch (status) {
      case NEW -> "mới";
      case IN_PROGRESS -> "đang cầm cố";
      case EXPIRED -> "hết hạn";
      case LIQUIDATION -> "đã đăng thanh lý";
      case SOLD_OUT -> "đã bán hết";
    };
  }

  private String version(ProductEntity product) {
    return product.getId()
        + "|"
        + product.getCode()
        + "|"
        + product.getName()
        + "|"
        + product.getStatus()
        + "|"
        + product.getPrice()
        + "|"
        + product.getAvailableQty();
  }
}
