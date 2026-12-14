package com.spring.backend.dto.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Yêu cầu đổi mật khẩu của người dùng đang đăng nhập.
 *
 * <p>Khác với {@code ResetPasswordRequest} (dành cho ADMIN đặt lại mật khẩu cho khách hàng), yêu
 * cầu này bắt buộc nhập mật khẩu hiện tại để xác thực chính chủ tài khoản.
 */
@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ChangePasswordRequestDto {

  @NotBlank(message = "Mật khẩu hiện tại không được để trống")
  private String currentPassword;

  @NotBlank(message = "Mật khẩu mới không được để trống")
  @Size(min = 8, message = "Mật khẩu mới tối thiểu 8 ký tự")
  private String newPassword;
}
