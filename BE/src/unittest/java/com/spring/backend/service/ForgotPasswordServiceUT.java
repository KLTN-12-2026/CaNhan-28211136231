package com.spring.backend.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.spring.backend.adapter.mail.MailAdapter;
import com.spring.backend.dto.auth.ForgotPasswordRequestDto;
import com.spring.backend.dto.auth.ForgotPasswordResponseDto;
import com.spring.backend.entity.UserEntity;
import com.spring.backend.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@ExtendWith(MockitoExtension.class)
class ForgotPasswordServiceUT {

  @Mock private UserRepository userRepository;
  @Mock private MailAdapter mailAdapter;
  @Mock private BCryptPasswordEncoder passwordEncoder;

  @InjectMocks private ForgotPasswordService forgotPasswordService;

  private UserEntity buildUser() {
    return UserEntity.builder()
        .id(1L)
        .username("012345678901")
        .email("khach@example.com")
        .name("Khách Test")
        .isActive(true)
        .build();
  }

  @Test
  @DisplayName("forgotPassword should reset password and send email")
  void forgotPassword_SendsEmail() {
    UserEntity user = buildUser();

    when(userRepository.findByEmailIgnoreCase("khach@example.com")).thenReturn(Optional.of(user));
    when(passwordEncoder.encode(anyString())).thenReturn("hashed-password");
    when(mailAdapter.isAvailable()).thenReturn(true);
    when(userRepository.save(any())).thenAnswer(i -> i.getArgument(0));

    ForgotPasswordResponseDto result =
        forgotPasswordService.forgotPassword(
            ForgotPasswordRequestDto.builder().email("khach@example.com").build());

    assertThat(result.getMessage()).isNotBlank();
    // Khi đã cấu hình email thì không trả mật khẩu trực tiếp
    assertThat(result.getNewPassword()).isNull();

    verify(mailAdapter).send(eq("khach@example.com"), anyString(), anyString());
    verify(userRepository).save(user);
    assertThat(user.getPassword()).isEqualTo("hashed-password");
  }

  @Test
  @DisplayName("forgotPassword should not leak whether the email exists")
  void forgotPassword_UnknownEmail_ReturnsGenericMessage() {
    when(userRepository.findByEmailIgnoreCase("khong-ton-tai@example.com"))
        .thenReturn(Optional.empty());

    ForgotPasswordResponseDto result =
        forgotPasswordService.forgotPassword(
            ForgotPasswordRequestDto.builder().email("khong-ton-tai@example.com").build());

    assertThat(result.getMessage()).isNotBlank();
    assertThat(result.getNewPassword()).isNull();

    verify(mailAdapter, never()).send(anyString(), anyString(), anyString());
    verify(userRepository, never()).save(any());
  }

  @Test
  @DisplayName("forgotPassword should return the password when mail is not configured")
  void forgotPassword_MailNotConfigured_ReturnsPassword() {
    UserEntity user = buildUser();

    when(userRepository.findByEmailIgnoreCase("khach@example.com")).thenReturn(Optional.of(user));
    when(passwordEncoder.encode(anyString())).thenReturn("hashed-password");
    when(mailAdapter.isAvailable()).thenReturn(false);
    when(userRepository.save(any())).thenAnswer(i -> i.getArgument(0));

    ForgotPasswordResponseDto result =
        forgotPasswordService.forgotPassword(
            ForgotPasswordRequestDto.builder().email("khach@example.com").build());

    assertThat(result.getNewPassword()).isNotNull();
    assertThat(result.getNewPassword()).hasSize(10);
    // Không gửi email khi chưa cấu hình SMTP
    verify(mailAdapter, never()).send(anyString(), anyString(), anyString());
  }

  @Test
  @DisplayName("forgotPassword should ignore inactive users")
  void forgotPassword_InactiveUser_DoesNothing() {
    UserEntity user = buildUser();
    user.setIsActive(false);

    when(userRepository.findByEmailIgnoreCase("khach@example.com")).thenReturn(Optional.of(user));

    ForgotPasswordResponseDto result =
        forgotPasswordService.forgotPassword(
            ForgotPasswordRequestDto.builder().email("khach@example.com").build());

    assertThat(result.getNewPassword()).isNull();
    verify(userRepository, never()).save(any());
    verify(mailAdapter, never()).send(anyString(), anyString(), anyString());
  }
}
