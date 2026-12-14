package com.spring.backend.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.spring.backend.dto.chat.ChatResponseDto;
import com.spring.backend.dto.classifier.AgentContext;
import com.spring.backend.enums.AgentAIStep;
import com.spring.backend.service.chat.AIIntent;
import com.spring.backend.service.chat.AbstractChatService;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AgentServiceUT {

  @Mock private AgentContextService contextService;
  @Mock private AIClient aiClient;
  @Mock private AbstractChatService chatService;
  @Mock private ChatHistoryService chatHistoryService;

  @Mock private com.spring.backend.service.chat.ChatAdminAccess adminAccess;
  private AgentService agentService;

  @BeforeEach
  void setUp() {
    lenient().when(adminAccess.isAdmin()).thenReturn(true);
    lenient().when(chatService.intent()).thenReturn(AIIntent.ORDER);
    agentService =
        new AgentService(
            contextService, aiClient, List.of(chatService), chatHistoryService, adminAccess);
  }

  @Test
  @DisplayName("process should classify and create new context if none exists")
  void process_NewContext() {
    String sessionId = "sess";
    String msg = "request";

    when(contextService.get(sessionId)).thenReturn(Optional.empty());
    when(aiClient.classify(msg)).thenReturn("ORDER");

    AgentContext ctx = AgentContext.builder().intent("ORDER").messages(new ArrayList<>()).build();
    when(contextService.createNew(sessionId, "ORDER")).thenReturn(ctx);

    ChatResponseDto response =
        ChatResponseDto.builder()
            .data(ChatResponseDto.ChatData.builder().reply("hi").build())
            .build();
    doReturn(response).when(chatService).process(any(), any(), any());

    ChatResponseDto<?> result = agentService.process(sessionId, msg, null);

    assertThat(result.getData()).isNotNull();
    verify(aiClient).classify(msg);
    verify(contextService).createNew(sessionId, "ORDER");
  }

  @Test
  @DisplayName("process should use existing context if valid")
  void process_ExistingContext() {
    String sessionId = "sess";
    String msg = "more";

    AgentContext ctx =
        AgentContext.builder()
            .intent("ORDER")
            .step(AgentAIStep.IN_PROGRESS)
            .messages(new ArrayList<>())
            .build();
    when(contextService.get(sessionId)).thenReturn(Optional.of(ctx));

    ChatResponseDto response =
        ChatResponseDto.builder()
            .data(ChatResponseDto.ChatData.builder().reply("ok").build())
            .build();
    doReturn(response).when(chatService).process(any(), any(), any());

    agentService.process(sessionId, msg, null);

    verify(aiClient, never()).classify(any());
    verify(contextService).refreshTtl(sessionId);
  }

  @Test
  void unsupportedIntentReturnsErrorWithoutCreatingContext() {
    when(contextService.get("sess")).thenReturn(Optional.empty());
    when(aiClient.classify("request")).thenReturn("UNKNOWN");
    ChatResponseDto<?> response = agentService.process("sess", "request", null);
    assertThat(response.getStatus()).isEqualTo("error");
    verify(contextService, never()).createNew(any(), any());
    verify(chatService, never()).process(any(), any(), any());
  }

  @Test
  void errorResponseDoesNotDereferenceMissingData() {
    AgentContext ctx =
        AgentContext.builder()
            .intent("ORDER")
            .step(AgentAIStep.IN_PROGRESS)
            .messages(new ArrayList<>())
            .build();
    when(contextService.get("sess")).thenReturn(Optional.of(ctx));
    ChatResponseDto<?> error = ChatResponseDto.errorAnswer("Order unavailable");
    doReturn(error).when(chatService).process(any(), any(), any());
    assertThat(agentService.process("sess", "order", null)).isSameAs(error);
    verifyNoInteractions(chatHistoryService);
  }

  @Test
  void blankMessageDoesNotCallAiOrRedis() {
    assertThat(agentService.process("sess", "  ", null).getStatus()).isEqualTo("error");
    verifyNoInteractions(aiClient, contextService, chatHistoryService);
  }

  @Test
  void invalidStoredIntentIsCleared() {
    when(contextService.get("sess"))
        .thenReturn(
            Optional.of(
                AgentContext.builder().intent("UNKNOWN").step(AgentAIStep.IN_PROGRESS).build()));
    assertThat(agentService.process("sess", "request", null).getStatus()).isEqualTo("error");
    verify(contextService).delete("sess");
    verifyNoInteractions(aiClient);
  }

  @Test
  void greetingsAndHelpDoNotCallGeminiOrChangeActiveContext() {
    for (String message : List.of("hello", "chao b", "ho tro", "huong dan quy trinh dat hang")) {
      var response = agentService.process("sess", message, null);
      assertThat(response.getStatus()).isEqualTo("success");
      assertThat(response.getData().getReply()).isNotBlank();
      assertThat(response.getMeta().getSessionId()).isEqualTo("sess");
    }
    verifyNoInteractions(aiClient, contextService);
    verify(chatHistoryService, times(4)).save(eq("sess"), any());
  }

  @Test
  void customerCanStartAccountCreationWithoutCallingGemini() {
    when(adminAccess.isAdmin()).thenReturn(false);
    when(chatService.intent()).thenReturn(AIIntent.CREATE_ACCOUNT);
    when(contextService.createNew("sess", "CREATE_ACCOUNT"))
        .thenReturn(AgentContext.builder().intent("CREATE_ACCOUNT").build());
    var response = agentService.process("sess", "Tạo tài khoản từ CCCD", null);
    assertThat(response.getStatus()).isEqualTo("success");
    assertThat(response.getData().getIntent()).isEqualTo("CREATE_ACCOUNT");
    verifyNoInteractions(aiClient);
    verify(chatService, never()).process(any(), any(), any());
  }

  @Test
  void customerCannotResumeAnOldPrivilegedContext() {
    when(adminAccess.isAdmin()).thenReturn(false);
    when(contextService.get("sess"))
        .thenReturn(
            Optional.of(
                AgentContext.builder().intent("PROFILE").step(AgentAIStep.IN_PROGRESS).build()));
    assertThat(agentService.process("sess", "tiếp tục", null).getStatus()).isEqualTo("error");
    verifyNoInteractions(aiClient);
    verify(chatService, never()).process(any(), any(), any());
  }

  @Test
  void customerCannotUseOrderIntentSelectedByAi() {
    when(adminAccess.isAdmin()).thenReturn(false);
    when(contextService.get("sess")).thenReturn(Optional.empty());
    when(aiClient.classify("xem đơn của tôi")).thenReturn("ORDER");
    assertThat(agentService.process("sess", "xem đơn của tôi", null).getStatus())
        .isEqualTo("error");
    verify(contextService, never()).createNew(any(), any());
    verify(chatService, never()).process(any(), any(), any());
  }

  @Test
  void customerHelpOnlyAdvertisesAllowedFeatures() {
    when(adminAccess.isAdmin()).thenReturn(false);
    var response = agentService.process("sess", "hỗ trợ", null);
    assertThat(response.getData().getReply())
        .contains("đăng sản phẩm", "tra cứu sản phẩm")
        .doesNotContain("thanh toán", "hồ sơ", "đơn hàng");
    verifyNoInteractions(aiClient, contextService);
  }
}
