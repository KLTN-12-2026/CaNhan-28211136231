package com.spring.backend.service;

import com.spring.backend.entity.ProductEntity;
import com.spring.backend.enums.ProductStatus;
import com.spring.backend.repository.CartItemRepository;
import com.spring.backend.repository.ProductRepository;
import com.spring.backend.utils.LiquidationCalculator;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Tự động đưa sản phẩm cầm cố quá ngày kết thúc lên trạng thái đang thanh lý.
 *
 * <p>Giá đăng thanh lý = Giá trị định giá + 15%.
 *
 * <p>Service tách riêng khỏi {@link ProductService} để có thể chạy trong transaction riêng ({@link
 * Propagation#REQUIRES_NEW}) — nhờ đó có thể gọi được từ các API đọc dữ liệu (vốn chạy trong
 * transaction read-only) mà không bị ảnh hưởng.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ExpiredProductLiquidationService {

  private final ProductRepository productRepository;
  private final CartItemRepository cartItemRepository;

  /**
   * Chuyển toàn bộ sản phẩm thế chấp quá hạn sang trạng thái đang thanh lý.
   *
   * <p>Áp dụng cho mọi sản phẩm đang được khách thế chấp (NEW / IN_PROGRESS / EXPIRED) mà đã qua
   * ngày kết thúc hợp đồng. Sản phẩm đã đăng thanh lý hoặc đã bán thì bỏ qua.
   *
   * @return Số lượng sản phẩm đã chuyển sang trạng thái thanh lý
   */
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public int liquidateExpiredProducts() {
    LocalDate today = LocalDate.now();

    List<ProductEntity> candidates =
        productRepository.findAll(
            ProductRepository.findByPawningStatusesAndEndDateBefore(
                List.of(ProductStatus.NEW, ProductStatus.IN_PROGRESS, ProductStatus.EXPIRED),
                today));

    List<ProductEntity> liquidated = new ArrayList<>();

    for (ProductEntity product : candidates) {
      if (product.getStatus() == ProductStatus.LIQUIDATION
          || product.getStatus() == ProductStatus.SOLD_OUT) {
        continue;
      }

      // Giá trị định giá = giá thế chấp gốc (pawnPrice), fallback về price.
      double principal = LiquidationCalculator.principalOf(product);
      if (principal <= 0) {
        log.warn(
            "Bỏ qua tự động thanh lý sản phẩm {} vì không có giá trị định giá", product.getId());
        continue;
      }

      double liquidationPrice = LiquidationCalculator.autoLiquidationPrice(product);
      if (liquidationPrice <= 0) {
        continue;
      }

      // Giữ lại giá thế chấp gốc để tính Tổng tiền chuộc cho chủ thế chấp.
      if (product.getPawnPrice() == null || product.getPawnPrice() <= 0) {
        product.setPawnPrice(product.getPrice());
      }

      product.setStatus(ProductStatus.LIQUIDATION);
      product.setLiquidationPrice(liquidationPrice);
      // Cập nhật giá sản phẩm theo giá đăng thanh lý.
      product.setPrice(liquidationPrice);

      liquidated.add(product);
    }

    if (liquidated.isEmpty()) {
      return 0;
    }

    productRepository.saveAll(liquidated);

    // Đồng bộ giá trong giỏ hàng với giá thanh lý mới.
    for (ProductEntity product : liquidated) {
      cartItemRepository.updatePriceByProductId(
          product.getId(), BigDecimal.valueOf(product.getLiquidationPrice()));
    }

    log.info("Đã tự động đưa {} sản phẩm quá hạn sang trạng thái đang thanh lý", liquidated.size());

    return liquidated.size();
  }
}
