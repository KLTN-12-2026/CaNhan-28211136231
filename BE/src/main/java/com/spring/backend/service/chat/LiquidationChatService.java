package com.spring.backend.service.chat;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.spring.backend.dto.chat.ChatResponseDto;
import com.spring.backend.dto.classifier.AgentContext;
import com.spring.backend.dto.product.ProductResponseDto;
import com.spring.backend.enums.AgentAIStep;
import com.spring.backend.service.AIClient;
import com.spring.backend.utils.AIResponseUtils;
import java.text.Normalizer;
import java.util.HashMap;
import java.util.Locale;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LiquidationChatService extends AbstractChatService {
  private static final String PRODUCT_ID = "liquidation.productId";
  private static final String VERSION = "liquidation.version";
  private final ChatAdminAccess adminAccess;
  private final AIClient aiClient;
  private final ObjectMapper objectMapper;
  private final LiquidationChatAction action;

  @Override
  public ChatResponseDto<?> process(AgentContext ctx, String message, String fileUrl) {
    if (!adminAccess.canPublishProducts()) {
      return ChatResponseDto.errorAnswer("Tài khoản không có quyền đăng sản phẩm thanh lý.");
    }
    if (ctx.getCollectedParams() == null) ctx.setCollectedParams(new HashMap<>());
    String command =
        Normalizer.normalize(message, Normalizer.Form.NFD)
            .replaceAll("\\p{M}", "")
            .replace('đ', 'd')
            .replace('Đ', 'D')
            .trim()
            .toLowerCase(Locale.ROOT);
    if (Set.of("huy", "huy thanh ly", "khong", "khong dong y").contains(command)) {
      ctx.getCollectedParams().remove(PRODUCT_ID);
      ctx.getCollectedParams().remove(VERSION);
      return answer(ctx, "Đã hủy yêu cầu đăng thanh lý.", null, true);
    }
    boolean confirm = Set.of("xac nhan", "xac nhan thanh ly", "dong y").contains(command);
    if (confirm) {
      if (!ctx.getCollectedParams().containsKey(PRODUCT_ID)) {
        return answer(
            ctx,
            "Vui lòng cung cấp mã hợp đồng cần đăng thanh lý trước khi xác nhận.",
            null,
            false);
      }
      try {
        ProductResponseDto product =
            action.publish(
                Long.valueOf(ctx.getCollectedParams().get(PRODUCT_ID)),
                ctx.getCollectedParams().get(VERSION));
        ctx.getCollectedParams().remove(PRODUCT_ID);
        ctx.getCollectedParams().remove(VERSION);
        return answer(
            ctx,
            "Đã đăng thanh lý sản phẩm "
                + product.getName()
                + " (mã hợp đồng: "
                + product.getCode()
                + ").",
            product,
            true);
      } catch (IllegalArgumentException ex) {
        ctx.getCollectedParams().remove(PRODUCT_ID);
        ctx.getCollectedParams().remove(VERSION);
        return answer(ctx, ex.getMessage(), null, false);
      }
    }
    ctx.getCollectedParams().remove(PRODUCT_ID);
    ctx.getCollectedParams().remove(VERSION);
    var suppliedCode =
        java.util.regex.Pattern.compile(
                "(?<![\\p{L}\\p{N}-])[A-Za-z][A-Za-z0-9]*-[A-Za-z0-9]+(?:-[A-Za-z0-9]+)*(?![\\p{L}\\p{N}-])")
            .matcher(message);
    String raw =
        suppliedCode.find()
            ? objectMapper.createObjectNode().put("product_code", suppliedCode.group()).toString()
            : aiClient.chat(
                """
        Extract the exact pawn contract code explicitly supplied by the user into product_code.
        The contract code is stored as the product code. Never use a contract code's digits as product_id.
        For backwards compatibility only, a product ID may be extracted when explicitly labelled ID.
        Never invent IDs or codes. Do not treat names, prices, quantities or a CCCD number as product IDs.
        Return JSON only: {"product_id":123,"product_code":null}.
        A product ID must be a positive integer. A product code is an exact string supplied by the user.
        If neither identifier is supplied, return {"product_id":null,"product_code":null}.
        """,
                message);
    try {
      var data = objectMapper.readTree(AIResponseUtils.stripMarkdown(raw));
      Long id =
          data != null
                  && data.path("product_id").isIntegralNumber()
                  && data.path("product_id").canConvertToLong()
              ? data.path("product_id").longValue()
              : null;
      String code =
          data != null && data.path("product_code").isTextual()
              ? data.path("product_code").asText().trim()
              : null;
      if (id != null && id <= 0) id = null;
      if (code != null && code.isBlank()) code = null;
      if (id != null
          && !java.util.regex.Pattern.compile("(?<![0-9])" + id + "(?![0-9])")
              .matcher(message)
              .find()) id = null;
      if (code != null && !message.contains(code)) code = null;
      if (id == null && code == null) {
        return answer(
            ctx,
            "Vui lòng cung cấp mã hợp đồng đã có trong hệ thống để đăng thanh lý.",
            null,
            false);
      }
      var preview = action.preview(id, code);
      ctx.getCollectedParams().put(PRODUCT_ID, preview.product().getId().toString());
      ctx.getCollectedParams().put(VERSION, preview.version());
      return answer(
          ctx,
          "Sản phẩm: "
              + preview.product().getName()
              + " (mã hợp đồng: "
              + preview.product().getCode()
              + "), giá bán: "
              + java.math.BigDecimal.valueOf(preview.product().getPrice()).toPlainString()
              + " VNĐ, số lượng khả dụng: "
              + preview.product().getAvailableQty()
              + ". Gửi “xác nhận thanh lý” để đăng hoặc “hủy” để dừng.",
          preview.product(),
          false);
    } catch (JsonProcessingException ex) {
      return answer(
          ctx, "Chưa đọc được mã hợp đồng. Vui lòng nhập lại mã hợp đồng chính xác.", null, false);
    } catch (IllegalArgumentException ex) {
      return answer(ctx, ex.getMessage(), null, false);
    }
  }

  private ChatResponseDto<ProductResponseDto> answer(
      AgentContext ctx, String reply, ProductResponseDto product, boolean complete) {
    ctx.setStep(complete ? AgentAIStep.COMPLETED : AgentAIStep.IN_PROGRESS);
    return ChatResponseDto.<ProductResponseDto>builder()
        .status("success")
        .data(
            ChatResponseDto.ChatData.<ProductResponseDto>builder()
                .reply(reply)
                .intent(intent().name())
                .isComplete(complete)
                .result(product)
                .messages(ctx.getMessages())
                .build())
        .build();
  }

  @Override
  public AIIntent intent() {
    return AIIntent.LIQUIDATE_PRODUCT;
  }
}
