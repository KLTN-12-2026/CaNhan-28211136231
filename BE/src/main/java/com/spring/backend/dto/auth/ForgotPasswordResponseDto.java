package com.spring.backend.dto.auth;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ForgotPasswordResponseDto {

  /** Thông báo hiển thị cho người dùng */
  private String message;

  /**
   * Mật khẩu mới.
   *
   * <p>Chỉ được trả về khi hệ thống chưa cấu hình dịch vụ gửi email — khi đó mật khẩu mới được hiển
   * thị trực tiếp để khách vẫn đăng nhập được. Khi đã cấu hình email, trường này là null và mật
   * khẩu được gửi qua email.
   */
  private String newPassword;
}
