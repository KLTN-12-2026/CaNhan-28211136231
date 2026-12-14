package com.spring.backend.service.chat;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.spring.backend.dto.classifier.AgentContext;
import com.spring.backend.dto.product.ProductResponseDto;
import com.spring.backend.service.AIClient;
import java.util.ArrayList;
import java.util.HashMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LiquidationChatServiceUT {
  @Mock private ChatAdminAccess adminAccess;
  @Mock private AIClient aiClient;
  @Mock private LiquidationChatAction action;
  private LiquidationChatService service;
  private AgentContext ctx;
  private ProductResponseDto product;

  @BeforeEach
  void setUp() {
    service = new LiquidationChatService(adminAccess, aiClient, new ObjectMapper(), action);
    ctx =
        AgentContext.builder()
            .intent("LIQUIDATE_PRODUCT")
            .collectedParams(new HashMap<>())
            .messages(new ArrayList<>())
            .build();
    product =
        ProductResponseDto.builder()
            .id(12L)
            .name("Đồng hồ thử nghiệm")
            .price(1000000D)
            .availableQty(1)
            .build();
  }

  private void preparePreview() {
    when(adminAccess.canPublishProducts()).thenReturn(true);
    when(aiClient.chat(anyString(), anyString())).thenReturn("{\"product_id\":12}");
    when(action.preview(12L, null)).thenReturn(new LiquidationChatAction.Preview(product, "v1"));
    service.process(ctx, "Thanh lý sản phẩm ID 12", null);
  }

  @Test
  void previewDoesNotPublishUntilExplicitConfirmation() {
    preparePreview();
    assertThat(ctx.getCollectedParams()).containsEntry("liquidation.productId", "12");
    assertThat(ctx.isComplete()).isFalse();
    verify(action, never()).publish(anyLong(), any());
    when(action.publish(12L, "v1")).thenReturn(product);
    var response = service.process(ctx, "xác nhận thanh lý", null);
    assertThat(response.getData().getReply()).contains("Đã đăng thanh lý");
    assertThat(ctx.isComplete()).isTrue();
    assertThat(ctx.getCollectedParams()).doesNotContainKey("liquidation.productId");
    verify(action, times(1)).publish(12L, "v1");
    verify(aiClient, times(1)).chat(anyString(), anyString());
  }

  @Test
  void customerCannotPreviewOrPublish() {
    assertThat(service.process(ctx, "Thanh lý sản phẩm ID 12", null).getStatus())
        .isEqualTo("error");
    verifyNoInteractions(aiClient, action);
  }

  @Test
  void cancelClearsPendingPublication() {
    preparePreview();
    var response = service.process(ctx, "hủy", null);
    assertThat(response.getData().getReply()).contains("Đã hủy");
    assertThat(ctx.getCollectedParams()).isEmpty();
    verify(action, never()).publish(anyLong(), any());
  }

  @Test
  void confirmationWithoutPreviewDoesNotPublish() {
    when(adminAccess.canPublishProducts()).thenReturn(true);
    assertThat(service.process(ctx, "xác nhận", null).getData().getReply()).contains("mã hợp đồng");
    verifyNoInteractions(aiClient, action);
  }

  @Test
  void doesNotUseIdentifierInventedByModel() {
    when(adminAccess.canPublishProducts()).thenReturn(true);
    when(aiClient.chat(anyString(), anyString())).thenReturn("{\"product_id\":12}");
    service.process(ctx, "Tôi muốn thanh lý đồng hồ", null);
    verifyNoInteractions(action);
  }

  @Test
  void contractCodeIsResolvedWithoutGeminiAndDisplayedInsteadOfProductId() {
    when(adminAccess.canPublishProducts()).thenReturn(true);
    product.setCode("P-3123124142");
    when(action.preview(null, "P-3123124142"))
        .thenReturn(new LiquidationChatAction.Preview(product, "v1"));
    var preview = service.process(ctx, "P-3123124142", null);
    assertThat(preview.getData().getReply())
        .contains("mã hợp đồng: P-3123124142")
        .doesNotContain("ID:");
    when(action.publish(12L, "v1")).thenReturn(product);
    var published = service.process(ctx, "xác nhận thanh lý", null);
    assertThat(published.getData().getReply())
        .contains("mã hợp đồng: P-3123124142")
        .doesNotContain("ID:");
    verifyNoInteractions(aiClient);
  }

  @Test
  void changedProductRequiresAnotherPreview() {
    preparePreview();
    when(action.publish(12L, "v1"))
        .thenThrow(new IllegalArgumentException("Thông tin sản phẩm đã thay đổi."));
    var response = service.process(ctx, "đồng ý", null);
    assertThat(response.getData().getReply()).contains("đã thay đổi");
    assertThat(ctx.getCollectedParams()).isEmpty();
    assertThat(ctx.isComplete()).isFalse();
  }
}
