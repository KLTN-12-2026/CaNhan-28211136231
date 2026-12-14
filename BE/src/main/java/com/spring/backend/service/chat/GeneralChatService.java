package com.spring.backend.service.chat;

import com.spring.backend.dto.chat.ChatResponseDto;
import com.spring.backend.dto.classifier.AgentContext;
import com.spring.backend.enums.AgentAIStep;
import com.spring.backend.service.AIClient;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class GeneralChatService extends AbstractChatService {
  private final AIClient aiClient;

  @Override
  public ChatResponseDto<?> process(AgentContext ctx, String message, String fileUrl) {
    String reply =
        aiClient.chat(
            """
        You are the Pawn Marketplace assistant. Reply politely in Vietnamese.
        Help users with account creation, profile information and ordering.
        Administrators can also publish existing products for liquidation and look up customers
        by uploading a clear photo of the front of their Vietnamese identity card (CCCD).
        For liquidation, ask for a product ID or code; publishing requires explicit confirmation.
        For greetings, introduce these capabilities and ask how you can help.
        Never claim to have accessed or changed accounts, products, orders or payments.
        Do not invent product availability, prices or order details.
        """,
            message);
    ctx.setStep(AgentAIStep.COMPLETED);
    return ChatResponseDto.builder()
        .status("success")
        .data(
            ChatResponseDto.ChatData.builder()
                .reply(reply)
                .intent("OTHER")
                .isComplete(true)
                .messages(ctx.getMessages())
                .build())
        .build();
  }

  @Override
  public AIIntent intent() {
    return AIIntent.OTHER;
  }
}
