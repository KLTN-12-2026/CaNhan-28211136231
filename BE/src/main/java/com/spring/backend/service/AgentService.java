package com.spring.backend.service;

import com.spring.backend.dto.chat.ChatHistoryItemDto;
import com.spring.backend.dto.chat.ChatResponseDto;
import com.spring.backend.dto.classifier.AgentContext;
import com.spring.backend.dto.classifier.ConversationMessage;
import com.spring.backend.enums.AgentAIStep;
import com.spring.backend.service.chat.AIIntent;
import com.spring.backend.service.chat.AbstractChatService;
import com.spring.backend.service.chat.ChatAdminAccess;
import com.spring.backend.service.chat.ChatSupportReplies;
import java.time.Instant;
import java.util.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class AgentService {

  private final AgentContextService contextService;
  private final AIClient aiClient;
  private final List<AbstractChatService> chatServices;
  private final ChatHistoryService chatHistoryService;
  private final ChatAdminAccess adminAccess;

  private static final String CUSTOMER_HELP =
      "Chat hỗ trợ tạo tài khoản bằng CCCD, đăng sản phẩm của bạn lên thanh lý và tra cứu sản phẩm đang thanh lý. "
          + "Bạn có thể nhập “Thanh lý hợp đồng P-123” hoặc “Tìm sản phẩm thanh lý: đồng hồ”.";

  private static final String GUEST_HELP =
      "Xin chào! Tôi có thể giúp bạn tạo tài khoản bằng ảnh CCCD và tra cứu sản phẩm đang thanh lý. "
          + "Để tạo tài khoản, hãy nhập “Tạo tài khoản” rồi gửi ảnh CCCD rõ nét. "
          + "Bạn có thể nhập “Tìm sản phẩm thanh lý: đồng hồ”. "
          + "Vui lòng đăng nhập để đăng sản phẩm của bạn lên thanh lý.";

  public ChatResponseDto<?> process(String sessionId, String message, String fileUrl) {
    long start = System.currentTimeMillis();
    boolean imageOnly = message == null || message.isBlank();
    if (imageOnly && (fileUrl == null || fileUrl.isBlank())) {
      return ChatResponseDto.errorAnswer("Vui lòng nhập nội dung tin nhắn.");
    }
    if (imageOnly) message = "Tra cứu khách hàng từ ảnh CCCD.";
    boolean admin = adminAccess.isAdmin();
    boolean guest = sessionId.startsWith("guest:");
    if (fileUrl == null || fileUrl.isBlank()) {
      String supportReply = ChatSupportReplies.forMessage(message);
      if (supportReply != null) {
        return localSupportReply(
            sessionId, message, guest ? GUEST_HELP : admin ? supportReply : CUSTOMER_HELP, start);
      }
    }
    Optional<AgentContext> existing = contextService.get(sessionId);
    AIIntent requestedIntent = explicitBusinessIntent(message);
    boolean registering =
        existing
            .filter(
                ctx -> !ctx.isComplete() && AIIntent.CREATE_ACCOUNT.name().equals(ctx.getIntent()))
            .isPresent();
    if (imageOnly && (!admin || registering)) requestedIntent = AIIntent.CREATE_ACCOUNT;
    if (guest
        && requestedIntent != AIIntent.SEARCH_LIQUIDATION
        && requestedIntent != AIIntent.CREATE_ACCOUNT
        && !(registering && requestedIntent == null)) {
      return localSupportReply(sessionId, message, GUEST_HELP, start);
    }

    // 1. Load context
    if (!admin && requestedIntent != null && !customerIntentAllowed(requestedIntent)) {
      return ChatResponseDto.errorAnswer(CUSTOMER_HELP);
    }
    if (imageOnly
        && existing.isPresent()
        && !existing.get().isComplete()
        && AIIntent.CREATE_ACCOUNT.name().equals(existing.get().getIntent())) {
      requestedIntent = null;
    }

    AgentContext ctx;
    boolean needsClassify =
        existing.isEmpty()
            || existing.get().isComplete()
            || AgentAIStep.COMPLETED == existing.get().getStep()
            || (requestedIntent != null
                && !requestedIntent.name().equals(existing.get().getIntent()));

    AbstractChatService chatService;
    if (needsClassify) {
      String intent = requestedIntent != null ? requestedIntent.name() : aiClient.classify(message);
      AIIntent aiIntent = parseIntent(intent);
      if (!admin && !customerIntentAllowed(aiIntent))
        return ChatResponseDto.errorAnswer(CUSTOMER_HELP);

      chatService = getSpecificChatService(aiIntent);
      if (chatService == null) {
        return ChatResponseDto.errorAnswer(
            "Tôi có thể hỗ trợ tài khoản, hồ sơ, đơn hàng, đăng thanh lý và tra cứu khách hàng từ CCCD. Bạn cần hỗ trợ việc nào?");
      }
      ctx = contextService.createNew(sessionId, intent);
    } else {
      ctx = existing.get();
      AIIntent aiIntent = parseIntent(ctx.getIntent());
      if (!admin && !customerIntentAllowed(aiIntent))
        return ChatResponseDto.errorAnswer(CUSTOMER_HELP);

      chatService = getSpecificChatService(aiIntent);
      if (chatService == null) {
        contextService.delete(sessionId);
        return ChatResponseDto.errorAnswer(
            "Phiên trò chuyện không hợp lệ. Vui lòng gửi lại yêu cầu.");
      }
      contextService.refreshTtl(sessionId);
    }

    // Add user message to history
    addMessage(ctx, "user", message);

    // 2. Delegate to specific service
    ChatResponseDto<?> response;
    if (AIIntent.CREATE_ACCOUNT.name().equals(ctx.getIntent())
        && (fileUrl == null || fileUrl.isBlank())
        && (ctx.getCollectedParams() == null || ctx.getCollectedParams().isEmpty())) {
      response =
          ChatResponseDto.builder()
              .status("success")
              .data(
                  ChatResponseDto.ChatData.builder()
                      .intent(AIIntent.CREATE_ACCOUNT.name())
                      .reply(
                          "Vui lòng tải ảnh CCCD rõ nét để tạo tài khoản. Tên đăng nhập là số CCCD; email và số điện thoại có thể cập nhật sau.")
                      .isComplete(false)
                      .build())
              .build();
    } else {
      response = chatService.process(ctx, message, fileUrl);
    }
    if (response.getData() == null) {
      return response;
    }

    // 3. Post-process: save history and context
    addMessage(ctx, "assistant", response.getData().getReply());
    contextService.save(ctx);

    long elapsed = System.currentTimeMillis() - start;

    // 4. Final metadata update
    ChatResponseDto<?> finalResponse =
        response.toBuilder()
            .meta(
                ChatResponseDto.ChatMeta.builder()
                    .sessionId(sessionId)
                    .responseTime(elapsed)
                    .build())
            .build();

    // 5. Store history for UI persistence
    chatHistoryService.save(
        sessionId,
        ChatHistoryItemDto.builder()
            .userMessage(message)
            .fileUrl(fileUrl)
            .aiResponse(finalResponse)
            .timestamp(Instant.now().toString())
            .build());

    return finalResponse;
  }

  private AbstractChatService getSpecificChatService(AIIntent aiIntent) {
    return chatServices.stream().filter(s -> s.intent() == aiIntent).findFirst().orElse(null);
  }

  private ChatResponseDto<?> localSupportReply(
      String sessionId, String message, String reply, long start) {
    ChatResponseDto<Object> response =
        ChatResponseDto.builder()
            .status("success")
            .data(
                ChatResponseDto.ChatData.builder()
                    .reply(reply)
                    .intent(AIIntent.OTHER.name())
                    .isComplete(true)
                    .build())
            .meta(
                ChatResponseDto.ChatMeta.builder()
                    .sessionId(sessionId)
                    .responseTime(System.currentTimeMillis() - start)
                    .build())
            .build();
    chatHistoryService.save(
        sessionId,
        ChatHistoryItemDto.builder()
            .userMessage(message)
            .aiResponse(response)
            .timestamp(Instant.now().toString())
            .build());
    return response;
  }

  private AIIntent parseIntent(String intent) {
    if (intent == null) return AIIntent.ERROR;
    try {
      return AIIntent.valueOf(intent.trim().toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException ex) {
      return AIIntent.ERROR;
    }
  }

  private boolean customerIntentAllowed(AIIntent intent) {
    return intent == AIIntent.LIQUIDATE_PRODUCT
        || intent == AIIntent.SEARCH_LIQUIDATION
        || intent == AIIntent.CREATE_ACCOUNT;
  }

  private AIIntent explicitBusinessIntent(String message) {
    String normalized =
        java.text.Normalizer.normalize(message, java.text.Normalizer.Form.NFD)
            .replaceAll("\\p{M}", "")
            .replace('đ', 'd')
            .replace('Đ', 'D')
            .toLowerCase(Locale.ROOT);
    if (normalized.contains("tao tai khoan")) return AIIntent.CREATE_ACCOUNT;
    if (normalized.trim().matches("p-[a-z0-9]+(?:-[a-z0-9]+)*")) return AIIntent.LIQUIDATE_PRODUCT;
    if (normalized.contains("cccd")
        && (normalized.contains("tra cuu")
            || normalized.contains("tim khach")
            || normalized.contains("thong tin khach"))) {
      return AIIntent.OCR_IDENTITY;
    }
    if ((normalized.contains("thanh ly") || normalized.contains("san pham"))
        && (normalized.contains("tra cuu")
            || normalized.contains("tim ")
            || normalized.contains("xem ")
            || normalized.contains("danh sach"))) {
      return AIIntent.SEARCH_LIQUIDATION;
    }
    if (normalized.contains("thanh ly")) return AIIntent.LIQUIDATE_PRODUCT;
    return null;
  }

  private void addMessage(AgentContext ctx, String role, String content) {
    if (ctx.getMessages() == null) {
      ctx.setMessages(new ArrayList<>());
    }
    ctx.getMessages()
        .add(
            ConversationMessage.builder()
                .role(role)
                .content(content)
                .timestamp(Instant.now().toString())
                .build());
  }
}
