package com.spring.backend.controller.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.spring.backend.config.IntegrationTest;
import com.spring.backend.entity.UserEntity;
import com.spring.backend.enums.UserRole;
import com.spring.backend.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
@DisplayName("Forgot Password Integration Tests")
class ForgotPasswordControllerIT {

  @Autowired private MockMvc mockMvc;

  @Autowired private UserRepository userRepository;

  @BeforeEach
  void setUp() {
    userRepository.deleteAll();

    userRepository.save(
        UserEntity.builder()
            .username("012345678901")
            .cardId("012345678901")
            .password("$2a$10$abcdefghijklmnopqrstuv")
            .name("Khách Test")
            .email("khach@example.com")
            .role(UserRole.CUSTOMER)
            .isActive(true)
            .build());
  }

  @Test
  @DisplayName("POST /api/auth/forgot-password - works without authentication")
  void forgotPassword_publicEndpoint_returns200() throws Exception {
    mockMvc
        .perform(
            post("/api/auth/forgot-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"khach@example.com\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.message").exists());
  }

  @Test
  @DisplayName("POST /api/auth/forgot-password - returns 400 for invalid email")
  void forgotPassword_invalidEmail_returns400() throws Exception {
    mockMvc
        .perform(
            post("/api/auth/forgot-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"khong-hop-le\"}"))
        .andExpect(status().isBadRequest());
  }

  @Test
  @DisplayName("POST /api/auth/forgot-password - does not leak unknown emails")
  void forgotPassword_unknownEmail_returns200WithoutLeak() throws Exception {
    mockMvc
        .perform(
            post("/api/auth/forgot-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"khong-ton-tai@example.com\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.message").exists())
        .andExpect(jsonPath("$.newPassword").doesNotExist());
  }
}
