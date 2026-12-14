package com.spring.backend.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RegisterRequestDto {

  @NotBlank(message = "Họ tên không được để trống")
  @Size(max = 120, message = "Họ tên quá dài")
  private String name;

  @NotBlank(message = "Số CCCD không được để trống")
  @Pattern(regexp = "\\d{12}", message = "Số CCCD phải gồm đúng 12 chữ số")
  private String cardId;

  @NotBlank(message = "Ngày sinh không được để trống")
  @Pattern(regexp = "\\d{2}/\\d{2}/\\d{4}", message = "Ngày sinh phải có định dạng dd/MM/yyyy")
  private String birthDate;

  @NotBlank(message = "Giới tính không được để trống")
  private String gender;

  @NotBlank(message = "Nơi thường trú không được để trống")
  private String address;

  @NotBlank(message = "Email không được để trống")
  @Email(message = "Email không hợp lệ")
  private String email;

  @NotBlank(message = "Số điện thoại không được để trống")
  @Pattern(regexp = "^0\\d{9}$", message = "Số điện thoại không hợp lệ")
  private String phone;

  @NotBlank(message = "Mật khẩu không được để trống")
  @Size(min = 8, message = "Mật khẩu tối thiểu 8 ký tự")
  private String password;
}
