package com.spring.backend.services.chat;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.spring.backend.dto.chat.CreateAccountResultDto;
import com.spring.backend.dto.classifier.AgentContext;
import com.spring.backend.entity.UserEntity;
import com.spring.backend.repository.UserRepository;
import com.spring.backend.service.AIClient;
import com.spring.backend.service.chat.AIIntent;
import com.spring.backend.service.chat.CreateAccountService;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@ExtendWith(MockitoExtension.class)
class CreateAccountServiceUT {
  @Mock private AIClient aiClient;
  @Mock private UserRepository userRepository;
  @Mock private BCryptPasswordEncoder passwordEncoder;
  @InjectMocks private CreateAccountService service;
  private AgentContext ctx;

  @BeforeEach
  void setUp() {
    ctx = AgentContext.builder().intent("CREATE_ACCOUNT").collectedParams(new HashMap<>()).build();
  }

  private Map<String, String> card() {
    return new HashMap<>(
        Map.of(
            "id_number",
            "012345678901",
            "full_name",
            "Khách thử nghiệm",
            "date_of_birth",
            "01/01/1990",
            "gender",
            "Male",
            "place_of_residence",
            "Địa chỉ thử nghiệm"));
  }

  private Map<String, String> cardWithContacts() {
    var fields = card();
    fields.put("email", "test@example.test");
    fields.put("phone", "0900000000");
    return fields;
  }

  private String reply(Map<String, String> fields) throws Exception {
    return new ObjectMapper()
        .writeValueAsString(
            Map.of(
                "status",
                "PARTIAL",
                "extracted",
                fields,
                "missing_fields",
                java.util.List.of("username", "email", "phone")));
  }

  @Test
  void asksForPhoneAndEmailBeforeCreatingAccount() throws Exception {
    when(aiClient.chat(anyString(), anyString(), anyString())).thenReturn(reply(card()));

    var response = service.process(ctx, "Tạo tài khoản", "card.png");

    assertThat(response.getData().isComplete()).isFalse();
    var result = (CreateAccountResultDto) response.getData().getResult();
    assertThat(result.getMissingFields()).contains("phone", "email").doesNotContain("username");
    assertThat(response.getData().getReply())
        .contains("số điện thoại")
        .contains("email")
        .contains("tạo tài khoản");
    verifyNoInteractions(userRepository, passwordEncoder);
  }

  @Test
  void createsAccountOnlyAfterPhoneAndEmailAreProvided() throws Exception {
    when(aiClient.chat(anyString(), anyString(), anyString())).thenReturn(reply(card()));
    when(aiClient.chat(anyString(), anyString())).thenReturn(reply(cardWithContacts()));
    when(passwordEncoder.encode(anyString())).thenReturn("hashed-password");

    service.process(ctx, "Tạo tài khoản", "card.png");
    assertThat(ctx.isComplete()).isFalse();

    var response = service.process(ctx, "SĐT 0900000000, email test@example.test", null);

    var captor = ArgumentCaptor.forClass(UserEntity.class);
    verify(userRepository).save(captor.capture());
    var saved = captor.getValue();
    assertThat(saved.getUsername()).isEqualTo("012345678901");
    assertThat(saved.getCardId()).isEqualTo(saved.getUsername());
    assertThat(saved.getEmail()).isEqualTo("test@example.test");
    assertThat(saved.getPhone()).isEqualTo("0900000000");
    assertThat(saved.getPassword()).isEqualTo("hashed-password");
    var result = (CreateAccountResultDto) response.getData().getResult();
    assertThat(result.getUsername()).isEqualTo("012345678901");
    assertThat(result.getPassword()).isNotBlank();
    assertThat(result.getMissingFields()).isEmpty();
    assertThat(response.getData().isComplete()).isTrue();
    assertThat(response.getData().getReply()).contains("Đã tạo tài khoản thành công");
  }

  @Test
  void invalidPhoneKeepsAccountUncreated() throws Exception {
    when(aiClient.chat(anyString(), anyString(), anyString())).thenReturn(reply(card()));
    var fields = cardWithContacts();
    fields.put("phone", "12345");
    when(aiClient.chat(anyString(), anyString())).thenReturn(reply(fields));

    service.process(ctx, "Tạo tài khoản", "card.png");
    var response = service.process(ctx, "SĐT 12345, email test@example.test", null);

    assertThat(response.getData().isComplete()).isFalse();
    assertThat(((CreateAccountResultDto) response.getData().getResult()).getMissingFields())
        .contains("phone");
    verify(userRepository, never()).save(any());
  }

  @Test
  void invalidEmailKeepsAccountUncreated() throws Exception {
    when(aiClient.chat(anyString(), anyString(), anyString())).thenReturn(reply(card()));
    var fields = cardWithContacts();
    fields.put("email", "khong-phai-email");
    when(aiClient.chat(anyString(), anyString())).thenReturn(reply(fields));

    service.process(ctx, "Tạo tài khoản", "card.png");
    var response = service.process(ctx, "email khong-phai-email", null);

    assertThat(response.getData().isComplete()).isFalse();
    assertThat(((CreateAccountResultDto) response.getData().getResult()).getMissingFields())
        .contains("email");
    verify(userRepository, never()).save(any());
  }

  @Test
  void prematureModelCompletionCannotCreateAccountWithMissingCardFields() {
    when(aiClient.chat(anyString(), anyString()))
        .thenReturn("{\"status\":\"COMPLETE\",\"extracted\":{\"id_number\":\"012345678901\"}}");
    var response = service.process(ctx, "Tạo tài khoản", null);
    assertThat(response.getData().isComplete()).isFalse();
    var result = (CreateAccountResultDto) response.getData().getResult();
    assertThat(result.getMissingFields())
        .contains("full_name", "date_of_birth")
        .doesNotContain("username");
    verifyNoInteractions(userRepository, passwordEncoder);
  }

  @Test
  void duplicateCardCannotCreateAnotherAccount() throws Exception {
    when(aiClient.chat(anyString(), anyString())).thenReturn(reply(cardWithContacts()));
    when(userRepository.existsByCardId("012345678901")).thenReturn(true);
    var response = service.process(ctx, "Tạo tài khoản", null);
    assertThat(response.getStatus()).isEqualTo("error");
    assertThat(response.getData().getReply()).contains("đã tồn tại");
    verify(userRepository, never()).save(any());
  }

  @Test
  void duplicateEmailOrPhoneIsRejected() throws Exception {
    when(aiClient.chat(anyString(), anyString())).thenReturn(reply(cardWithContacts()));
    when(userRepository.existsByEmail("test@example.test")).thenReturn(true);
    var response = service.process(ctx, "Tạo tài khoản", null);
    assertThat(response.getStatus()).isEqualTo("error");
    assertThat(response.getData().getReply()).contains("đã được sử dụng");
    verify(userRepository, never()).save(any());
  }

  @Test
  void nullFollowUpFieldsDoNotEraseCollectedIdentity() throws Exception {
    var fields = card();
    fields.remove("gender");
    ctx.getCollectedParams().putAll(fields);
    when(aiClient.chat(anyString(), anyString()))
        .thenReturn(
            "{\"extracted\":{\"id_number\":null,\"full_name\":null,\"gender\":\"Male\",\"email\":\"test@example.test\",\"phone\":\"0900000000\"}}");
    when(passwordEncoder.encode(anyString())).thenReturn("hash");
    assertThat(service.process(ctx, "Giới tính nam", null).getData().isComplete()).isTrue();
    verify(userRepository).save(any());
  }

  @Test
  void nonCardImageCannotCreateAccountFromStaleCollectedData() {
    ctx.getCollectedParams().putAll(cardWithContacts());
    when(aiClient.chat(anyString(), anyString(), anyString()))
        .thenReturn("{\"error\":\"NOT_CCCD\"}");
    assertThat(service.process(ctx, "Ảnh CCCD", "other.png").getData().isComplete()).isFalse();
    verifyNoInteractions(userRepository, passwordEncoder);
  }

  @Test
  void invalidBirthDateRequiresCorrection() throws Exception {
    var fields = cardWithContacts();
    fields.put("date_of_birth", "31/02/1990");
    when(aiClient.chat(anyString(), anyString())).thenReturn(reply(fields));
    var response = service.process(ctx, "Thông tin", null);
    assertThat(((CreateAccountResultDto) response.getData().getResult()).getMissingFields())
        .contains("date_of_birth");
    verifyNoInteractions(userRepository, passwordEncoder);
  }

  @Test
  void intentRemainsCompatible() {
    assertThat(service.intent()).isEqualTo(AIIntent.CREATE_ACCOUNT);
  }
}
