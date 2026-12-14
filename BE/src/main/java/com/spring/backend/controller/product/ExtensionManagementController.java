package com.spring.backend.controller.product;

import com.spring.backend.dto.page.Pagination;
import com.spring.backend.dto.product.ExtensionManagementDto;
import com.spring.backend.service.ExtensionManagementService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Quản lý gia hạn hợp đồng thế chấp (ADMIN). */
@RestController
@RequestMapping("/api/extensions")
@RequiredArgsConstructor
public class ExtensionManagementController {

  private final ExtensionManagementService extensionManagementService;

  /**
   * Danh sách quản lý gia hạn.
   *
   * @param filter ALL | EXTENDED
   */
  @GetMapping
  public Pagination<ExtensionManagementDto> getExtensionManagement(
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "10") int size,
      @RequestParam(required = false) String filter,
      @RequestParam(required = false) String name) {
    return extensionManagementService.getExtensionManagement(page, size, filter, name);
  }

  /** Lịch sử gia hạn của một sản phẩm cụ thể. */
  @GetMapping("/product/{productId}")
  public List<ExtensionManagementDto> getProductExtensionHistory(@PathVariable Long productId) {
    return extensionManagementService.getProductExtensionHistory(productId);
  }
}
