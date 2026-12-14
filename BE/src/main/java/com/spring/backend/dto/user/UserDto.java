package com.spring.backend.dto.user;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.spring.backend.enums.UserRole;
import lombok.*;

@Setter
@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserDto {
  private Long id;
  private String email;
  private String name;
  private String username;
  private Integer age;
  private String birthDate;
  private String phone;
  private String cardId;
  private String address;
  private String gender;
  private UserRole role;
  private String avatar;
  private Boolean isActive;

  /**
   * Mật khẩu (chỉ dùng khi ADMIN đặt lại mật khẩu cho khách hàng).
   *
   * <p>Không bao giờ trả về mật khẩu gốc trong response — server luôn lưu dưới dạng BCrypt hash.
   */
  @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
  private String password;

  /** Khách hàng đã có mật khẩu hay chưa (mật khẩu luôn được lưu dạng BCrypt hash) */
  private Boolean hasPassword;
}
