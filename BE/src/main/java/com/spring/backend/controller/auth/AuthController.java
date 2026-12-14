package com.spring.backend.controller.auth;

import com.spring.backend.dto.auth.AuthRequestDto;
import com.spring.backend.dto.auth.AuthResponseDto;
import com.spring.backend.dto.auth.ForgotPasswordRequestDto;
import com.spring.backend.dto.auth.ForgotPasswordResponseDto;
import com.spring.backend.dto.auth.RegisterRequestDto;
import com.spring.backend.dto.auth.RegisterResponseDto;
import com.spring.backend.dto.auth.RenewTokenRequestDto;
import com.spring.backend.helper.JwtTokenHelper;
import com.spring.backend.service.AuthService;
import com.spring.backend.service.ForgotPasswordService;
import com.spring.backend.service.RegisterService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.apache.coyote.BadRequestException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

  private final AuthService authService;
  private final RegisterService registerService;
  private final ForgotPasswordService forgotPasswordService;

  @PostMapping("/token")
  public AuthResponseDto getToken(@RequestBody AuthRequestDto authRequestDto) {
    return authService.createToken(authRequestDto);
  }

  @PostMapping("/register")
  @ResponseStatus(HttpStatus.CREATED)
  public RegisterResponseDto register(@Valid @RequestBody RegisterRequestDto requestDto) {
    return registerService.register(requestDto);
  }

  @PostMapping("/logout")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void logout(@RequestHeader(JwtTokenHelper.AUTHORIZATION) String token) {
    authService.handleLogout(token);
  }

  @PostMapping("/refresh-token")
  public AuthResponseDto renewToken(@RequestBody RenewTokenRequestDto requestDto)
      throws BadRequestException {
    return authService.handleRenewToken(requestDto);
  }

  /**
   * Quên mật khẩu — sinh mật khẩu mới và gửi qua email cho khách hàng.
   *
   * <p>Không yêu cầu đăng nhập.
   */
  @PostMapping("/forgot-password")
  public ForgotPasswordResponseDto forgotPassword(
      @Valid @RequestBody ForgotPasswordRequestDto requestDto) {
    return forgotPasswordService.forgotPassword(requestDto);
  }
}
