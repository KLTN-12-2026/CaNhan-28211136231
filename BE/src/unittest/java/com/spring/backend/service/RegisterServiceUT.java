package com.spring.backend.services;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.spring.backend.dto.auth.RegisterRequestDto;
import com.spring.backend.entity.UserEntity;
import com.spring.backend.repository.UserRepository;
import com.spring.backend.service.RegisterService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class RegisterServiceUT {

  @Mock private UserRepository userRepository;
  @Mock private BCryptPasswordEncoder passwordEncoder;
  @InjectMocks private RegisterService service;

  private RegisterRequestDto request;

  @BeforeEach
  void setUp() {
    request =
        RegisterRequestDto.builder()
            .name("Bùi Gia Huy")
            .cardId("012345678901")
            .birthDate("01/01/1990")
            .gender("MALE")
            .address("Số 1 Đường ABC")
            .email("huy@example.com")
            .phone("0900000000")
            .password("matkhau123")
            .build();
  }

  @Test
  @DisplayName("đăng ký lưu email và số điện thoại xuống tài khoản")
  void register_savesEmailAndPhone() {
    when(passwordEncoder.encode("matkhau123")).thenReturn("hashed");

    service.register(request);

    var captor = ArgumentCaptor.forClass(UserEntity.class);
    verify(userRepository).save(captor.capture());
    var saved = captor.getValue();
    assertThat(saved.getUsername()).isEqualTo("012345678901");
    assertThat(saved.getCardId()).isEqualTo("012345678901");
    assertThat(saved.getEmail()).isEqualTo("huy@example.com");
    assertThat(saved.getPhone()).isEqualTo("0900000000");
    assertThat(saved.getPassword()).isEqualTo("hashed");
  }

  @Test
  @DisplayName("email trùng bị từ chối")
  void register_duplicateEmailRejected() {
    when(userRepository.existsByEmail("huy@example.com")).thenReturn(true);
    assertThatThrownBy(() -> service.register(request))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("đã được sử dụng");
    verify(userRepository, never()).save(any());
  }

  @Test
  @DisplayName("số điện thoại trùng bị từ chối")
  void register_duplicatePhoneRejected() {
    when(userRepository.existsByPhone("0900000000")).thenReturn(true);
    assertThatThrownBy(() -> service.register(request))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("đã được sử dụng");
    verify(userRepository, never()).save(any());
  }

  @Test
  @DisplayName("số CCCD trùng bị từ chối")
  void register_duplicateCardIdRejected() {
    when(userRepository.existsByCardId("012345678901")).thenReturn(true);
    assertThatThrownBy(() -> service.register(request))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("đã được sử dụng");
    verify(userRepository, never()).save(any());
  }
}
