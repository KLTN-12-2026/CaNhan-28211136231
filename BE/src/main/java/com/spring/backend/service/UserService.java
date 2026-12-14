package com.spring.backend.service;

import com.spring.backend.adapter.s3.S3Adapter;
import com.spring.backend.adapter.s3.dto.UploadFileDto;
import com.spring.backend.configuration.user_details.UserDetailsCustom;
import com.spring.backend.dto.user.UserDto;
import com.spring.backend.entity.UserEntity;
import com.spring.backend.repository.UserRepository;
import com.spring.backend.service.mapper.UserMapper;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {
  private final UserRepository userRepository;
  private final S3Adapter s3Adapter;
  private final BCryptPasswordEncoder passwordEncoder;

  public List<UserDto> getAll() {
    List<UserEntity> userEntity = userRepository.findByIsActiveTrue();

    List<UserDto> userDto = new ArrayList<>();
    for (UserEntity user : userEntity) {
      userDto.add(UserMapper.toUserDto(user, s3Adapter));
    }
    return userDto;
  }

  @Transactional
  public UserDto createUser(UserDto userDto) {
    UserEntity userEntity = UserMapper.toEntity(userDto);
    userEntity.setIsActive(true);
    UserEntity saveUser = userRepository.save(userEntity);

    return UserMapper.toUserDto(saveUser, s3Adapter);
  }

  public UserDto getByIdCard(Long id) {
    UserEntity productUser = userRepository.findById(id).orElseThrow();
    return UserMapper.toUserDto(productUser, s3Adapter);
  }

  public UserDto getMyInfo() {
    UserDetailsCustom currentUser =
        (UserDetailsCustom) SecurityContextHolder.getContext().getAuthentication().getPrincipal();

    UserEntity productUser = userRepository.findById(currentUser.getId()).get();
    return UserMapper.toUserDto(productUser, s3Adapter);
  }

  public Page<UserDto> searchUser(
      String name, String email, String phone, String cardId, String username, int page, int size) {
    Specification<UserEntity> spec = UserRepository.search(name, email, phone, cardId, username);
    Pageable pageable = PageRequest.of(page, size);

    Page<UserEntity> usersEntities = userRepository.findAll(spec, pageable);

    List<UserDto> userDtos =
        usersEntities.getContent().stream().map(u -> UserMapper.toUserDto(u, s3Adapter)).toList();

    return new PageImpl<>(userDtos, pageable, usersEntities.getTotalElements());
  }

  @Transactional
  public void delete(Long id) {

    UserEntity userEntity =
        userRepository.findById(id).orElseThrow(() -> new RuntimeException("User not found"));

    userEntity.setIsActive(false);

    userRepository.save(userEntity);
  }

  @Transactional
  public UserDto updateMyInfo(UserDto userDto) {

    UserDetailsCustom currentUser =
        (UserDetailsCustom) SecurityContextHolder.getContext().getAuthentication().getPrincipal();

    UserEntity userEntity =
        userRepository
            .findById(currentUser.getId())
            .orElseThrow(() -> new RuntimeException("User not found"));

    userEntity.setName(userDto.getName());
    userEntity.setEmail(userDto.getEmail());
    userEntity.setPhone(userDto.getPhone());
    userEntity.setAddress(userDto.getAddress());
    userEntity.setGender(userDto.getGender());
    if (userDto.getCardId() != null) {
      userEntity.setCardId(userDto.getCardId());
    }
    userEntity.setAvatar(userDto.getAvatar());

    UserEntity updatedUser = userRepository.save(userEntity);

    return UserMapper.toUserDto(updatedUser, s3Adapter);
  }

  @Transactional
  public UserDto updateUser(Long id, UserDto userDto) {
    UserEntity userEntity =
        userRepository.findById(id).orElseThrow(() -> new RuntimeException("User not found"));

    UserMapper.toEntity(userDto, userEntity);

    // Cho phép ADMIN đặt lại mật khẩu ngay khi cập nhật thông tin khách hàng
    if (userDto.getPassword() != null && !userDto.getPassword().isBlank()) {
      userEntity.setPassword(passwordEncoder.encode(userDto.getPassword()));
    }

    UserEntity updatedUser = userRepository.save(userEntity);

    return UserMapper.toUserDto(updatedUser, s3Adapter);
  }

  /**
   * Đặt lại mật khẩu cho khách hàng (ADMIN).
   *
   * <p>Mật khẩu mới được mã hoá BCrypt trước khi lưu.
   *
   * @param id Id khách hàng
   * @param newPassword Mật khẩu mới
   */
  @Transactional
  public UserDto resetPassword(Long id, String newPassword) {
    if (newPassword == null || newPassword.isBlank()) {
      throw new RuntimeException("Mật khẩu không được để trống");
    }
    if (newPassword.length() < 6) {
      throw new RuntimeException("Mật khẩu phải có ít nhất 6 ký tự");
    }

    UserEntity userEntity =
        userRepository.findById(id).orElseThrow(() -> new RuntimeException("User not found"));

    userEntity.setPassword(passwordEncoder.encode(newPassword));
    UserEntity updatedUser = userRepository.save(userEntity);

    return UserMapper.toUserDto(updatedUser, s3Adapter);
  }

  /**
   * Đổi mật khẩu cho người dùng đang đăng nhập.
   *
   * <p>Yêu cầu nhập đúng mật khẩu hiện tại để xác thực chính chủ tài khoản. Mật khẩu mới được mã
   * hoá BCrypt trước khi lưu và không được trùng với mật khẩu hiện tại.
   *
   * @param currentPassword Mật khẩu hiện tại
   * @param newPassword Mật khẩu mới
   */
  @Transactional
  public UserDto changeMyPassword(String currentPassword, String newPassword) {
    if (currentPassword == null || currentPassword.isBlank()) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Mật khẩu hiện tại không được để trống.");
    }
    if (newPassword == null || newPassword.isBlank()) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Mật khẩu mới không được để trống.");
    }
    if (newPassword.length() < 8) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Mật khẩu mới phải có ít nhất 8 ký tự.");
    }

    UserDetailsCustom currentUser =
        (UserDetailsCustom) SecurityContextHolder.getContext().getAuthentication().getPrincipal();

    UserEntity userEntity =
        userRepository
            .findById(currentUser.getId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

    // Xác thực mật khẩu hiện tại
    if (!passwordEncoder.matches(currentPassword, userEntity.getPassword())) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Mật khẩu hiện tại không đúng. Vui lòng thử lại.");
    }

    // Không cho đặt lại đúng mật khẩu cũ
    if (passwordEncoder.matches(newPassword, userEntity.getPassword())) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Mật khẩu mới không được trùng với mật khẩu hiện tại.");
    }

    userEntity.setPassword(passwordEncoder.encode(newPassword));
    UserEntity updatedUser = userRepository.save(userEntity);

    return UserMapper.toUserDto(updatedUser, s3Adapter);
  }

  @Transactional
  public UserDto uploadAvatar(MultipartFile file) {
    UserDetailsCustom currentUser =
        (UserDetailsCustom) SecurityContextHolder.getContext().getAuthentication().getPrincipal();

    UserEntity userEntity =
        userRepository
            .findById(currentUser.getId())
            .orElseThrow(() -> new RuntimeException("User not found"));

    UploadFileDto uploadFileDto = s3Adapter.uploadFile(file);
    userEntity.setAvatar(uploadFileDto.getKey());

    UserEntity updatedUser = userRepository.save(userEntity);

    return UserMapper.toUserDto(updatedUser, s3Adapter);
  }
}
