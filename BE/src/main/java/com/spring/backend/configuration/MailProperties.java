package com.spring.backend.configuration;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Cấu hình gửi email của hệ thống.
 *
 * <p>Dùng cho chức năng "Quên mật khẩu": hệ thống sinh mật khẩu mới rồi gửi về email của khách
 * hàng.
 *
 * <p>Các giá trị được cấu hình trong {@code application.yml} (mã {@code app.mail.*}).
 */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.mail")
public class MailProperties {

  /** Địa chỉ gửi email (nếu trống thì chức năng quên mật khẩu sẽ báo chưa cấu hình) */
  private String from;

  /** Tên hiển thị của người gửi */
  private String fromName = "Camdo Luxury";

  /** Có bật chức năng gửi email hay không */
  private boolean enabled = false;
}
