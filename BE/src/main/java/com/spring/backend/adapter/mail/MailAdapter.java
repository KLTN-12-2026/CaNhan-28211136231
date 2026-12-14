package com.spring.backend.adapter.mail;

import com.spring.backend.configuration.MailProperties;
import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

/**
 * Gửi email qua SMTP.
 *
 * <p>Được dùng bởi chức năng "Quên mật khẩu" để gửi mật khẩu mới tới khách hàng.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class MailAdapter {

  private final JavaMailSender mailSender;
  private final MailProperties mailProperties;

  /**
   * Gửi email dạng text.
   *
   * @param to Địa chỉ nhận
   * @param subject Tiêu đề
   * @param content Nội dung
   */
  public void send(String to, String subject, String content) {
    if (!isAvailable()) {
      throw new MailDeliveryException("Chưa cấu hình dịch vụ gửi email (app.mail).");
    }

    try {
      MimeMessage message = mailSender.createMimeMessage();
      MimeMessageHelper helper =
          new MimeMessageHelper(message, false, StandardCharsets.UTF_8.name());

      helper.setFrom(mailProperties.getFrom(), mailProperties.getFromName());
      helper.setTo(to);
      helper.setSubject(subject);
      helper.setText(content, false);

      mailSender.send(message);
      log.info("Đã gửi email tới {}", to);
    } catch (MailDeliveryException ex) {
      throw ex;
    } catch (Exception ex) {
      log.error("Không gửi được email tới {}", to, ex);
      throw new MailDeliveryException("Không gửi được email. Vui lòng thử lại sau.", ex);
    }
  }

  /** Email có thể gửi được hay không (đã cấu hình địa chỉ gửi chưa). */
  public boolean isAvailable() {
    return mailProperties.isEnabled()
        && mailProperties.getFrom() != null
        && !mailProperties.getFrom().isBlank();
  }
}
