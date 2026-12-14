package com.spring.backend.configuration.interceptor;

import static com.spring.backend.helper.JwtTokenHelper.*;

import com.spring.backend.configuration.user_details.UserDetailsCustom;
import com.spring.backend.entity.UserEntity;
import com.spring.backend.helper.JwtTokenHelper;
import com.spring.backend.repository.TokenRepository;
import com.spring.backend.repository.UserRepository;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@RequiredArgsConstructor
public class InterceptorConfiguration extends OncePerRequestFilter {

  private final UserRepository userRepository;
  private final TokenRepository tokenRepository;
  private final JwtTokenHelper jwtTokenHelper;

  @Override
  protected boolean shouldNotFilter(HttpServletRequest request) {
    String path = request.getRequestURI().substring(request.getContextPath().length());
    return "POST".equals(request.getMethod())
        && ("/api/auth/token".equals(path)
            || "/api/auth/register".equals(path)
            || "/api/auth/refresh-token".equals(path));
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {

    String token = request.getHeader(AUTHORIZATION);

    if (StringUtils.isEmpty(token)) {
      doFilter(request, response, filterChain);
      return;
    }

    try {
      if (!token.startsWith(TOKEN_PREFIX) || token.substring(TOKEN_PREFIX.length()).isBlank()) {
        throw new BadCredentialsException("Invalid token");
      }
      authenticate(token.substring(TOKEN_PREFIX.length()));
    } catch (JwtException | AuthenticationException ex) {
      SecurityContextHolder.clearContext();
      response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
      response.setContentType("application/json");
      response.setCharacterEncoding("UTF-8");
      response.setHeader("WWW-Authenticate", "Bearer error=\"invalid_token\"");
      response
          .getWriter()
          .write(
              "{\"status\":401,\"error\":\"Unauthorized\",\"message\":\"Phiên đăng nhập đã hết hạn hoặc không hợp lệ. Vui lòng đăng nhập lại.\"}");
      return;
    }
    filterChain.doFilter(request, response);
  }

  private void authenticate(String token) {
    String tokenType = jwtTokenHelper.extractTokenType(token);

    if (!ACCESS_TOKEN.equals(tokenType)) {
      throw new BadCredentialsException("Invalid token");
    }

    tokenRepository
        .findByAccessToken(token)
        .ifPresent(
            tokenEntity -> {
              throw new BadCredentialsException("Token has been revoked");
            });

    String username = jwtTokenHelper.extractUsername(token);

    if (StringUtils.isEmpty(username)) {
      throw new BadCredentialsException("Invalid token subject");
    }

    var userOptional = userRepository.findByUsername(username);
    if (userOptional.isEmpty()) {
      throw new BadCredentialsException("Unknown token subject");
    }

    UserEntity userEntity = userOptional.get();
    UserDetailsCustom userDetailsCustom = toUserDetailsCustom(userEntity);

    UsernamePasswordAuthenticationToken authenticationToken =
        new UsernamePasswordAuthenticationToken(
            userDetailsCustom, null, userDetailsCustom.getAuthorities());

    SecurityContextHolder.getContext().setAuthentication(authenticationToken);
  }

  private UserDetailsCustom toUserDetailsCustom(UserEntity userEntity) {
    return UserDetailsCustom.builder()
        .id(userEntity.getId())
        .username(userEntity.getUsername())
        .password(userEntity.getPassword())
        .build();
  }
}
