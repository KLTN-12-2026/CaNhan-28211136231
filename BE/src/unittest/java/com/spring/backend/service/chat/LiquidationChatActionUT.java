package com.spring.backend.service.chat;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.spring.backend.dto.product.ProductResponseDto;
import com.spring.backend.entity.ProductEntity;
import com.spring.backend.enums.ProductStatus;
import com.spring.backend.repository.ProductRepository;
import com.spring.backend.service.ProductService;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LiquidationChatActionUT {
  @Mock private ProductRepository productRepository;
  @Mock private ProductService productService;
  @Mock private ChatAdminAccess adminAccess;
  private LiquidationChatAction action;
  private ProductEntity product;

  @BeforeEach
  void setUp() {
    lenient().when(adminAccess.canManageProduct(any())).thenReturn(true);
    action = new LiquidationChatAction(productRepository, productService, adminAccess);
    product =
        ProductEntity.builder()
            .id(12L)
            .name("Đồng hồ")
            .code("SP-12")
            .price(1000000D)
            .status(ProductStatus.EXPIRED)
            .stockQty(2)
            .availableQty(2)
            .build();
  }

  @Test
  void publicationLocksAndRevalidatesPreview() {
    when(adminAccess.canPublishProducts()).thenReturn(true);
    when(productRepository.findById(12L)).thenReturn(Optional.of(product));
    var preview = action.preview(12L, null);
    when(productRepository.findByIdWithLock(12L)).thenReturn(Optional.of(product));
    var result = ProductResponseDto.builder().id(12L).status(ProductStatus.LIQUIDATION).build();
    when(productService.liquidationProduct(12L, 1000000D)).thenReturn(result);
    assertThat(action.publish(12L, preview.version())).isSameAs(result);
    var order = inOrder(productRepository, productService);
    order.verify(productRepository).findByIdWithLock(12L);
    order.verify(productService).liquidationProduct(12L, 1000000D);
  }

  @Test
  void changedPriceCannotBePublishedUsingStaleConfirmation() {
    when(adminAccess.canPublishProducts()).thenReturn(true);
    when(productRepository.findById(12L)).thenReturn(Optional.of(product));
    var preview = action.preview(12L, null);
    product.setPrice(2000000D);
    when(productRepository.findByIdWithLock(12L)).thenReturn(Optional.of(product));
    assertThatThrownBy(() -> action.publish(12L, preview.version()))
        .hasMessageContaining("đã thay đổi");
    verifyNoInteractions(productService);
  }

  @Test
  void reservedProductCannotBePublished() {
    when(adminAccess.canPublishProducts()).thenReturn(true);
    product.setReservedQty(1);
    when(productRepository.findByIdWithLock(12L)).thenReturn(Optional.of(product));
    assertThatThrownBy(() -> action.publish(12L, "old")).hasMessageContaining("đang được giữ");
    verifyNoInteractions(productService);
  }

  @Test
  void repeatPublicationDoesNotWriteAgain() {
    when(adminAccess.canPublishProducts()).thenReturn(true);
    product.setStatus(ProductStatus.LIQUIDATION);
    when(productRepository.findByIdWithLock(12L)).thenReturn(Optional.of(product));
    assertThatThrownBy(() -> action.publish(12L, "old")).hasMessageContaining("đã được đăng");
    verifyNoInteractions(productService);
  }

  @Test
  void ambiguousCodeDoesNotPickAnArbitraryProduct() {
    when(productRepository.findByCodeAndIsActivedTrue("SP-12"))
        .thenReturn(List.of(product, product));
    assertThatThrownBy(() -> action.preview(null, "SP-12")).hasMessageContaining("mã hợp đồng");
    verifyNoInteractions(productService);
  }

  @Test
  void nonAdminCannotPublishEvenWithAnExistingPreview() {
    assertThatThrownBy(() -> action.publish(12L, "old")).hasMessageContaining("quyền");
    verifyNoInteractions(productRepository, productService);
  }

  @Test
  void missingCodeIsReportedAsMissingRatherThanAmbiguous() {
    when(productRepository.findByCodeAndIsActivedTrue("MISSING-12")).thenReturn(List.of());
    assertThatThrownBy(() -> action.preview(null, "MISSING-12"))
        .hasMessageContaining("Không tìm thấy")
        .hasMessageContaining("MISSING-12")
        .hasMessageNotContaining("trùng");
    verifyNoInteractions(productService);
  }

  @Test
  void duplicateCodeWithNoEligibleProductsDoesNotAskForIds() {
    product.setStatus(ProductStatus.LIQUIDATION);
    var other = ProductEntity.builder().id(13L).status(ProductStatus.SOLD_OUT).build();
    when(productRepository.findByCodeAndIsActivedTrue("SP-12")).thenReturn(List.of(product, other));
    assertThatThrownBy(() -> action.preview(null, "SP-12"))
        .hasMessageContaining("không còn sản phẩm đủ điều kiện")
        .hasMessageNotContaining("ID");
    verifyNoInteractions(productService);
  }

  @Test
  void duplicateCodeDoesNotExposeAnotherOwnersProduct() {
    var other = ProductEntity.builder().id(999L).status(ProductStatus.EXPIRED).build();
    when(adminAccess.canManageProduct(other)).thenReturn(false);
    when(productRepository.findByCodeAndIsActivedTrue("SP-12")).thenReturn(List.of(product, other));
    assertThat(action.preview(null, "SP-12").product().getId()).isEqualTo(12L);
    verifyNoInteractions(productService);
  }

  @Test
  void contractCodeSelectsTheOnlyEligibleProductAndIgnoresSoldOutDuplicate() {
    var sold = ProductEntity.builder().id(1L).status(ProductStatus.SOLD_OUT).build();
    when(productRepository.findByCodeAndIsActivedTrue("SP-12")).thenReturn(List.of(sold, product));
    assertThat(action.preview(null, "SP-12").product().getId()).isEqualTo(12L);
    verifyNoInteractions(productService);
  }
}
