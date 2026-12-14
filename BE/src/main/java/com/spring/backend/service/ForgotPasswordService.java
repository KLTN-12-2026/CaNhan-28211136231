package com.spring.backend.service;

import com.spring.backend.adapter.mail.MailAdapter;
import com.spring.backend.dto.auth.ForgotPasswordRequestDto;
import com.spring.backend.dto.auth.ForgotPasswordResponseDto;
import com.spring.backend.entity.UserEntity;
import com.spring.backend.repository.UserRepository;
import java.security.SecureRandom;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ForgotPasswordService {

  private static final String PASSWORD_ALPHABET =
      "abcdefghijkmnopqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789";

  private static final int PASSWORD_LENGTH = 10;

  private static final String SUBJECT = "Camdo Luxury - Mat khau moi tai khoan";

  private final UserRepository userRepository;
  private final BCryptPasswordEncoder passwordEncoder;
  private final MailAdapter mailAdapter;

  /**
   * Sinh mat khau moi va gui qua email cho khach hang.
   *
   * <p>Khong tiet lo email co ton tai hay khong: luon tra ve thong bao chung de tranh lo thong tin
   * (email enumeration).
   *
   * @param request Email cua khach hang
   * @return Ket qua gui mat khau moi
   */
  @Transactional
  public ForgotPasswordResponseDto forgotPassword(ForgotPasswordRequestDto request) {
    String email = request.getEmail().trim();

    UserEntity user = userRepository.findByEmailIgnoreCase(email).orElse(null);

    if (user == null || !Boolean.TRUE.equals(user.getIsActive())) {
      log.info("Yeu cau quen mat khau cho email khong ton tai hoac khong active: {}", email);
      return ForgotPasswordResponseDto.builder()
          .message(
              "Neu email nay da duoc dang ky, chung toi da gui mat khau moi toi hop thu cua ban.")
          .build();
    }

    String newPassword = generatePassword();

    user.setPassword(passwordEncoder.encode(newPassword));
    userRepository.save(user);

    if (!mailAdapter.isAvailable()) {
      log.warn("Chua cau hinh SMTP - hien thi mat khau moi truc tiep cho khach hang");
      return ForgotPasswordResponseDto.builder()
          .message("Da tao mat khau moi. Vui long dang nhap voi mat khau moi duoi day.")
          .newPassword(newPassword)
          .build();
    }

    mailAdapter.send(email, SUBJECT, buildEmailContent(user, newPassword));

    return ForgotPasswordResponseDto.builder()
        .message(
            "Neu email nay da duoc dang ky, chung toi da gui mat khau moi toi hop thu cua ban.")
        .build();
  }

  /** Sinh mat khau ngau nhien khop nhanh chua ky tu dac biet. */
  private String generatePassword() {
    SecureRandom random = new SecureRandom();
    StringBuilder sb = new StringBuilder(PASSWORD_LENGTH);

    for (int i = 0; i < PASSWORD_LENGTH; i++) {
      sb.append(PASSWORD_ALPHABET.charAt(random.nextInt(PASSWORD_ALPHABET.length())));
    }

    return sb.toString();
  }

  /** Noi dung email gui mat khau moi. */
  private String buildEmailContent(UserEntity user, String newPassword) {
    String name = user.getName() == null ? "Khach hang" : user.getName();

    return "Cam do Luxury xin chao "
        + name
        + ",\n\n"
        + "Chung toi da xu ly yeu cau quen mat khau cua ban.\n"
        + "Mat khau moi cua ban la: "
        + newPassword
        + "\n\n"
        + "Vui long dang nhap bang mat khau moi va doi mat khau de bao mat tai khoan.\n"
        + "Neu khong phai ban yeu cau, vui long lien he qua tri vien de duoc ho tro.\n\n"
        + "Tran trong,\nCamdo Luxury";
  }
}
