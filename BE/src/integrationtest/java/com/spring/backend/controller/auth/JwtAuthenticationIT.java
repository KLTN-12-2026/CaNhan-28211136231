package com.spring.backend.controller.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.spring.backend.config.BaseIntegrationTest;
import com.spring.backend.entity.TokenEntity;
import com.spring.backend.entity.UserEntity;
import com.spring.backend.enums.UserRole;
import com.spring.backend.helper.JwtTokenHelper;
import com.spring.backend.repository.TokenRepository;
import com.spring.backend.repository.UserRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

@Transactional
class JwtAuthenticationIT extends BaseIntegrationTest {
  @Autowired private UserRepository users;
  @Autowired private TokenRepository tokens;
  @Autowired private PasswordEncoder passwordEncoder;

  @Value("${spring.security.secret-key}")
  private String secret;

  private UserEntity user;

  @BeforeEach
  void setUp() {
    String suffix = UUID.randomUUID().toString();
    user =
        users.save(
            UserEntity.builder()
                .username("jwt-" + suffix.substring(0, 8))
                .name("JWT Test")
                .password(passwordEncoder.encode("test-password"))
                .email(suffix + "@test.invalid")
                .phone(suffix)
                .cardId(suffix)
                .role(UserRole.CUSTOMER)
                .isActive(true)
                .build());
  }

  private String jwt(String type, boolean expired) {
    return Jwts.builder()
        .subject(user.getUsername())
        .claim(JwtTokenHelper.TOKEN_TYPE, type)
        .expiration(Date.from(Instant.now().plusSeconds(expired ? -60 : 600)))
        .signWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)))
        .compact();
  }

  @Test
  void expiredAndMalformedAccessTokensReturn401WithoutLeakingClaims() throws Exception {
    for (String token :
        new String[] {
          jwt(JwtTokenHelper.ACCESS_TOKEN, true),
          "malformed-token",
          jwt(JwtTokenHelper.REFRESH_TOKEN, false)
        }) {
      mockMvc
          .perform(get("/api/users/me").header("Authorization", "Bearer " + token))
          .andExpect(status().isUnauthorized())
          .andExpect(jsonPath("$.status").value(401))
          .andExpect(jsonPath("$.message").isString())
          .andExpect(jsonPath("$.details").doesNotExist())
          .andExpect(header().string("WWW-Authenticate", "Bearer error=\"invalid_token\""));
    }
  }

  @Test
  void validTokenWorksButRevokedTokenReturns401() throws Exception {
    String token = jwt(JwtTokenHelper.ACCESS_TOKEN, false);
    mockMvc
        .perform(get("/api/users/me").header("Authorization", "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.username").value(user.getUsername()));
    tokens.save(
        TokenEntity.builder()
            .refreshToken("revoked-" + UUID.randomUUID())
            .accessToken(token)
            .build());
    mockMvc
        .perform(get("/api/users/me").header("Authorization", "Bearer " + token))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void loginIgnoresExpiredAccessHeaderAndIssuesNewTokens() throws Exception {
    mockMvc
        .perform(
            post("/api/auth/token")
                .header("Authorization", "Bearer " + jwt(JwtTokenHelper.ACCESS_TOKEN, true))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    objectMapper.writeValueAsString(
                        Map.of("username", user.getUsername(), "password", "test-password"))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.accessToken").isNotEmpty())
        .andExpect(jsonPath("$.refreshToken").isNotEmpty());
  }

  @Test
  void validRefreshTokenRenewsExpiredAccessAndNewTokenAuthenticates() throws Exception {
    String refresh = jwt(JwtTokenHelper.REFRESH_TOKEN, false);
    tokens.save(TokenEntity.builder().refreshToken(refresh).build());
    var result =
        mockMvc
            .perform(
                post("/api/auth/refresh-token")
                    .header("Authorization", "Bearer " + jwt(JwtTokenHelper.ACCESS_TOKEN, true))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(Map.of("refreshToken", refresh))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accessToken").isNotEmpty())
            .andReturn();
    String access =
        objectMapper
            .readTree(result.getResponse().getContentAsString())
            .path("accessToken")
            .asText();
    mockMvc
        .perform(get("/api/users/me").header("Authorization", "Bearer " + access))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.username").value(user.getUsername()));
  }

  @Test
  void expiredRefreshTokenReturns401InsteadOf500() throws Exception {
    String refresh = jwt(JwtTokenHelper.REFRESH_TOKEN, true);
    tokens.save(TokenEntity.builder().refreshToken(refresh).build());
    mockMvc
        .perform(
            post("/api/auth/refresh-token")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("refreshToken", refresh))))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.message").isString())
        .andExpect(jsonPath("$.details").doesNotExist());
  }
}
