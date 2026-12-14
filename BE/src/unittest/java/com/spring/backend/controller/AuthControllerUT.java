package com.spring.backend.controller;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.spring.backend.controller.auth.AuthController;
import com.spring.backend.dto.auth.AuthRequestDto;
import com.spring.backend.dto.auth.AuthResponseDto;
import com.spring.backend.dto.auth.ForgotPasswordRequestDto;
import com.spring.backend.dto.auth.ForgotPasswordResponseDto;
import com.spring.backend.dto.auth.RegisterRequestDto;
import com.spring.backend.dto.auth.RegisterResponseDto;
import com.spring.backend.dto.auth.RenewTokenRequestDto;
import com.spring.backend.service.AuthService;
import com.spring.backend.service.ForgotPasswordService;
import com.spring.backend.service.RegisterService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class AuthControllerUT {

  private MockMvc mockMvc;

  @Mock private AuthService authService;
  @Mock private RegisterService registerService;
  @Mock private ForgotPasswordService forgotPasswordService;

  @InjectMocks private AuthController authController;

  private final ObjectMapper objectMapper = new ObjectMapper();

  @BeforeEach
  void setUp() {
    mockMvc = MockMvcBuilders.standaloneSetup(authController).build();
  }

  @Test
  @DisplayName("getToken should return response")
  void getToken_Works() throws Exception {
    AuthRequestDto request = AuthRequestDto.builder().username("user").build();
    AuthResponseDto response = AuthResponseDto.builder().accessToken("access").build();

    when(authService.createToken(any())).thenReturn(response);

    mockMvc
        .perform(
            post("/api/auth/token")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.accessToken").value("access"));
  }

  @Test
  @DisplayName("logout should return no content")
  void logout_Works() throws Exception {
    doNothing().when(authService).handleLogout(anyString());

    mockMvc
        .perform(post("/api/auth/logout").header("Authorization", "Bearer token"))
        .andExpect(status().isNoContent());
  }

  @Test
  @DisplayName("renewToken should return new response")
  void renewToken_Works() throws Exception {
    RenewTokenRequestDto request = RenewTokenRequestDto.builder().refreshToken("refresh").build();
    AuthResponseDto response = AuthResponseDto.builder().accessToken("new_access").build();

    when(authService.handleRenewToken(any())).thenReturn(response);

    mockMvc
        .perform(
            post("/api/auth/refresh-token")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.accessToken").value("new_access"));
  }

  @Test
  @DisplayName("forgotPassword should return response")
  void forgotPassword_Works() throws Exception {
    ForgotPasswordRequestDto request =
        ForgotPasswordRequestDto.builder().email("khach@example.com").build();
    ForgotPasswordResponseDto response =
        ForgotPasswordResponseDto.builder()
            .message("Đã gửi mật khẩu mới tới email của bạn.")
            .build();

    when(forgotPasswordService.forgotPassword(any())).thenReturn(response);

    mockMvc
        .perform(
            post("/api/auth/forgot-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.message").value("Đã gửi mật khẩu mới tới email của bạn."));
  }

  @Test
  @DisplayName("forgotPassword should reject a blank email")
  void forgotPassword_BlankEmail_Returns400() throws Exception {
    ForgotPasswordRequestDto request = ForgotPasswordRequestDto.builder().email("").build();

    mockMvc
        .perform(
            post("/api/auth/forgot-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isBadRequest());

    verify(forgotPasswordService, never()).forgotPassword(any());
  }

  private RegisterRequestDto validRegisterRequest() {
    return RegisterRequestDto.builder()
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
  @DisplayName("register should return username")
  void register_Works() throws Exception {
    when(registerService.register(any()))
        .thenReturn(
            RegisterResponseDto.builder()
                .username("012345678901")
                .message("Đăng ký thành công.")
                .build());

    mockMvc
        .perform(
            post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validRegisterRequest())))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.username").value("012345678901"));
  }

  @Test
  @DisplayName("register should reject a missing email")
  void register_MissingEmail_Returns400() throws Exception {
    var request =
        RegisterRequestDto.builder()
            .name("Bùi Gia Huy")
            .cardId("012345678901")
            .birthDate("01/01/1990")
            .gender("MALE")
            .address("Số 1 Đường ABC")
            .email("")
            .phone("0900000000")
            .password("matkhau123")
            .build();

    mockMvc
        .perform(
            post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isBadRequest());

    verify(registerService, never()).register(any());
  }

  @Test
  @DisplayName("register should reject a missing phone")
  void register_MissingPhone_Returns400() throws Exception {
    var request =
        RegisterRequestDto.builder()
            .name("Bùi Gia Huy")
            .cardId("012345678901")
            .birthDate("01/01/1990")
            .gender("MALE")
            .address("Số 1 Đường ABC")
            .email("huy@example.com")
            .phone("")
            .password("matkhau123")
            .build();

    mockMvc
        .perform(
            post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isBadRequest());

    verify(registerService, never()).register(any());
  }

  @Test
  @DisplayName("register should reject an invalid phone format")
  void register_InvalidPhone_Returns400() throws Exception {
    var request =
        RegisterRequestDto.builder()
            .name("Bùi Gia Huy")
            .cardId("012345678901")
            .birthDate("01/01/1990")
            .gender("MALE")
            .address("Số 1 Đường ABC")
            .email("huy@example.com")
            .phone("12345")
            .password("matkhau123")
            .build();

    mockMvc
        .perform(
            post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isBadRequest());

    verify(registerService, never()).register(any());
  }

  @Test
  @DisplayName("register should reject an invalid email format")
  void register_InvalidEmail_Returns400() throws Exception {
    var request =
        RegisterRequestDto.builder()
            .name("Bùi Gia Huy")
            .cardId("012345678901")
            .birthDate("01/01/1990")
            .gender("MALE")
            .address("Số 1 Đường ABC")
            .email("khong-phai-email")
            .phone("0900000000")
            .password("matkhau123")
            .build();

    mockMvc
        .perform(
            post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isBadRequest());

    verify(registerService, never()).register(any());
  }
}
