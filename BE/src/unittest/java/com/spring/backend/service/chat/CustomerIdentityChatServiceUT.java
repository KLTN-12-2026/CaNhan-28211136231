package com.spring.backend.service.chat;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.spring.backend.dto.classifier.AgentContext;
import com.spring.backend.entity.UserEntity;
import com.spring.backend.enums.UserRole;
import com.spring.backend.repository.UserRepository;
import com.spring.backend.service.AIClient;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CustomerIdentityChatServiceUT {
  @Mock private AIClient aiClient;
  @Mock private UserRepository userRepository;
  @Mock private ChatAdminAccess adminAccess;
  private CustomerIdentityChatService service;
  private AgentContext ctx;

  @BeforeEach
  void setUp() {
    service =
        new CustomerIdentityChatService(aiClient, userRepository, adminAccess, new ObjectMapper());
    ctx = AgentContext.builder().intent("OCR_IDENTITY").messages(new ArrayList<>()).build();
  }

  private void readCard(String response) {
    when(adminAccess.isAdmin()).thenReturn(true);
    when(aiClient.chat(anyString(), anyString(), eq("card.png"))).thenReturn(response);
  }

  @Test
  void exactCardLookupReturnsCustomerWithoutPassword() {
    readCard("```json\n{\"is_cccd\":true,\"id_number\":\"012345678901\"}\n```");
    var customer =
        UserEntity.builder()
            .id(8L)
            .name("Khách thử nghiệm")
            .phone("0900000000")
            .cardId("012345678901")
            .gender("Male")
            .address("Địa chỉ kiểm thử")
            .email("customer@example.test")
            .password("never-return-this")
            .role(UserRole.CUSTOMER)
            .build();
    when(userRepository.findByCardIdAndRoleAndIsActiveTrue("012345678901", UserRole.CUSTOMER))
        .thenReturn(List.of(customer));
    var response = service.process(ctx, "Tra cứu khách hàng", "card.png");
    assertThat(response.getData().getResult())
        .isInstanceOfSatisfying(
            com.spring.backend.dto.user.UserDto.class,
            result -> assertThat(result.getId()).isEqualTo(8L));
    assertThat(response.getData().getReply())
        .contains(
            "Họ và tên: Khách thử nghiệm",
            "Giới tính: Nam",
            "Số điện thoại: 0900000000",
            "CCCD: 012345678901",
            "Địa chỉ: Địa chỉ kiểm thử",
            "Email: customer@example.test");
    assertThat(ctx.isComplete()).isTrue();
    assertThatCode(
            () ->
                assertThat(new ObjectMapper().writeValueAsString(response))
                    .doesNotContain("never-return-this", "password"))
        .doesNotThrowAnyException();
  }

  @Test
  void unauthorizedLookupDoesNotReadImageOrQueryCustomers() {
    assertThat(service.process(ctx, "Tra cứu", "card.png").getStatus()).isEqualTo("error");
    verifyNoInteractions(aiClient, userRepository);
  }

  @Test
  void asksForImageBeforeCallingProvider() {
    when(adminAccess.isAdmin()).thenReturn(true);
    var response = service.process(ctx, "Tra cứu", null);
    assertThat(response.getData().getReply()).contains("ảnh mặt trước CCCD");
    assertThat(ctx.isComplete()).isFalse();
    verifyNoInteractions(aiClient, userRepository);
  }

  @Test
  void rejectsNonCardImageEvenIfItContainsTwelveDigits() {
    readCard("{\"is_cccd\":false,\"id_number\":\"012345678901\"}");
    service.process(ctx, "Tra cứu", "card.png");
    verifyNoInteractions(userRepository);
    assertThat(ctx.isComplete()).isFalse();
  }

  @Test
  void rejectsMalformedAndUnreadableOcr() {
    readCard("null");
    assertThat(service.process(ctx, "Tra cứu", "card.png").getData().getReply())
        .contains("Không đọc được");
    verifyNoInteractions(userRepository);
  }

  @Test
  void doesNotFuzzyMatchMissingDigits() {
    readCard("{\"is_cccd\":true,\"id_number\":\"01234567890\"}");
    service.process(ctx, "Tra cứu", "card.png");
    verifyNoInteractions(userRepository);
  }

  @Test
  void noMatchingCustomerDoesNotCreateAnAccount() {
    readCard("{\"is_cccd\":true,\"id_number\":\"012345678901\"}");
    when(userRepository.findByCardIdAndRoleAndIsActiveTrue(anyString(), eq(UserRole.CUSTOMER)))
        .thenReturn(List.of());
    var response = service.process(ctx, "Tra cứu", "card.png");
    assertThat(response.getData().getReply()).contains("Không tìm thấy");
    assertThat(response.getData().getResult()).isNull();
    verify(userRepository, never()).save(any());
  }

  @Test
  void duplicateIdentityRecordsDoNotExposeAnArbitraryCustomer() {
    readCard("{\"is_cccd\":true,\"id_number\":\"012345678901\"}");
    when(userRepository.findByCardIdAndRoleAndIsActiveTrue(anyString(), eq(UserRole.CUSTOMER)))
        .thenReturn(List.of(new UserEntity(), new UserEntity()));
    var response = service.process(ctx, "Tra cứu", "card.png");
    assertThat(response.getData().getResult()).isNull();
    assertThat(response.getData().getReply()).contains("trùng số CCCD");
  }
}
