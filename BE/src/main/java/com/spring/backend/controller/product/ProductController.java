package com.spring.backend.controller.product;

import com.spring.backend.dto.page.Pagination;
import com.spring.backend.dto.product.ExtensionRequestDto;
import com.spring.backend.dto.product.ExtensionResponseDto;
import com.spring.backend.dto.product.LiquidationRequestDto;
import com.spring.backend.dto.product.ProductDetailResponseDto;
import com.spring.backend.dto.product.ProductRequestDto;
import com.spring.backend.dto.product.ProductResponseDto;
import com.spring.backend.dto.product.ProductSearchDto;
import com.spring.backend.enums.PaymentMethod;
import com.spring.backend.helper.UserHelper;
import com.spring.backend.service.ContractExtensionService;
import com.spring.backend.service.ProductService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

  private final ProductService productService;
  private final ContractExtensionService contractExtensionService;
  private final UserHelper userHelper;

  @GetMapping("/me")
  public List<ProductResponseDto> getMyProducts() {
    return productService.getProductsByUserId(userHelper.getCurrentUserId());
  }

  @PostMapping
  public ProductResponseDto createProduct(@RequestBody @Valid ProductRequestDto dto) {
    return productService.createProduct(dto);
  }

  @GetMapping
  public List<ProductResponseDto> getAll() {
    return productService.getAll();
  }

  @GetMapping("/{id}")
  public ProductDetailResponseDto getById(@PathVariable Long id) {
    return productService.getById(id);
  }

  @GetMapping("/{id}/related")
  public Pagination<ProductResponseDto> getRelatedProducts(
      @PathVariable Long id,
      @RequestParam(required = false) Integer page,
      @RequestParam(required = false) Integer size) {
    return productService.getRelatedProducts(id, page, size);
  }

  @GetMapping("/search")
  public Pagination<ProductResponseDto> searchProduct(ProductSearchDto searchDto) {
    return productService.search(searchDto);
  }

  @DeleteMapping("/{id}")
  public void deleteById(@PathVariable Long id) {
    productService.deleteById(id);
  }

  @PutMapping("/{id}")
  public ProductResponseDto updateById(
      @PathVariable Long id, @RequestBody @Valid ProductRequestDto dto) {
    return productService.updateById(id, dto);
  }

  @PatchMapping("/{id}/liquidation")
  public ProductResponseDto liquidationProduct(
      @PathVariable Long id, @Valid @RequestBody LiquidationRequestDto dto) {
    return productService.liquidationProduct(id, dto.getLiquidationPrice());
  }

  /**
   * Gia hạn hợp đồng thế chấp cho sản phẩm đang ở trạng thái NEW.
   *
   * <p>Tạo đơn thanh toán phí gia hạn và trả về link thanh toán. Ngày hợp đồng chỉ được cập nhật
   * sau khi thanh toán thành công.
   *
   * <p>Tiền gia hạn = P × (r_lãi + r_phí) × số ngày gia hạn (mặc định 30 ngày).
   */
  @PatchMapping("/{id}/extension")
  public ExtensionResponseDto extendContract(
      @PathVariable Long id, @RequestBody(required = false) ExtensionRequestDto dto) {
    Integer extensionDays = dto == null ? null : dto.resolveExtensionDays();
    PaymentMethod paymentMethod = dto == null ? null : dto.getPaymentMethod();
    return contractExtensionService.requestExtension(id, extensionDays, paymentMethod);
  }
}
