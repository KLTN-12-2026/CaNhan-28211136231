package com.spring.backend.service;

import com.spring.backend.dto.auth.RegisterRequestDto;
import com.spring.backend.dto.auth.RegisterResponseDto;
import com.spring.backend.entity.UserEntity;
import com.spring.backend.enums.UserRole;
import com.spring.backend.repository.UserRepository;
import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class RegisterService {

  private static final DateTimeFormatter BIRTH_DATE =
      DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

  private final UserRepository userRepository;
  private final BCryptPasswordEncoder passwordEncoder;

  @Transactional
  public RegisterResponseDto register(RegisterRequestDto request) {
    String cardId = request.getCardId().trim();

    if (userRepository.existsByUsername(cardId) || userRepository.existsByCardId(cardId)) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT,
          "Số CCCD này đã được sử dụng. Vui lòng đăng nhập hoặc liên hệ quản trị viên.");
    }
    if (userRepository.existsByEmail(request.getEmail().trim())) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "Email này đã được sử dụng. Vui lòng chọn email khác.");
    }
    if (userRepository.existsByPhone(request.getPhone().trim())) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "Số điện thoại này đã được sử dụng. Vui lòng chọn số khác.");
    }

    LocalDate birthDate;
    try {
      birthDate = LocalDate.parse(request.getBirthDate().trim(), BIRTH_DATE);
    } catch (Exception ex) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ngày sinh không hợp lệ.");
    }
    if (birthDate.isAfter(LocalDate.now())) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ngày sinh không hợp lệ.");
    }

    UserEntity user =
        UserEntity.builder()
            .username(cardId)
            .cardId(cardId)
            .password(passwordEncoder.encode(request.getPassword()))
            .name(request.getName().trim())
            .birthDate(birthDate)
            .age(Period.between(birthDate, LocalDate.now()).getYears())
            .email(request.getEmail().trim())
            .phone(request.getPhone().trim())
            .address(request.getAddress().trim())
            .gender(request.getGender().trim())
            .role(UserRole.CUSTOMER)
            .isActive(true)
            .build();

    userRepository.save(user);

    return RegisterResponseDto.builder()
        .username(cardId)
        .message("Đăng ký thành công. Vui lòng đăng nhập bằng số CCCD của bạn.")
        .build();
  }
}
