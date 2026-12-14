package com.spring.backend.controller.user;

import com.spring.backend.dto.product.ProductResponseDto;
import com.spring.backend.dto.user.ChangePasswordRequestDto;
import com.spring.backend.dto.user.UserDto;
import com.spring.backend.service.ProductService;
import com.spring.backend.service.UserService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {
  private final UserService userService;
  private final ProductService productService;

  @PostMapping
  public UserDto createUser(@RequestBody UserDto userDto) {
    return userService.createUser(userDto);
  }

  @GetMapping
  public List<UserDto> getAllUsers() {
    return userService.getAll();
  }

  @GetMapping("/me")
  public UserDto getMyInfo() {
    return userService.getMyInfo();
  }

  @PutMapping("/me")
  public UserDto updateMyInfo(@RequestBody UserDto userDto) {
    return userService.updateMyInfo(userDto);
  }

  /**
   * Đổi mật khẩu cho người dùng đang đăng nhập.
   *
   * <p>Bắt buộc nhập đúng mật khẩu hiện tại để xác thực chính chủ tài khoản.
   */
  @PutMapping("/me/password")
  public UserDto changeMyPassword(@Valid @RequestBody ChangePasswordRequestDto request) {
    return userService.changeMyPassword(request.getCurrentPassword(), request.getNewPassword());
  }

  @GetMapping("/{id:\\d+}")
  public UserDto getUserById(@PathVariable Long id) {
    return userService.getByIdCard(id);
  }

  @GetMapping("/search")
  public Page<UserDto> searchUsers(
      @RequestParam(required = false) String name,
      @RequestParam(required = false) String email,
      @RequestParam(required = false) String phone,
      @RequestParam(required = false) String cardId,
      @RequestParam(required = false) String username,
      @RequestParam(required = false) Integer page,
      @RequestParam(required = false) Integer size) {
    return userService.searchUser(name, email, phone, cardId, username, page, size);
  }

  @DeleteMapping("/{id:\\d+}")
  public void deleteUserById(@PathVariable Long id) {
    userService.delete(id);
  }

  @PutMapping("/{id:\\d+}")
  public UserDto updateUserById(@PathVariable Long id, @RequestBody UserDto userDto) {
    return userService.updateUser(id, userDto);
  }

  /**
   * Đặt lại mật khẩu cho khách hàng (ADMIN).
   *
   * <p>Mật khẩu mới được mã hoá bằng BCrypt trước khi lưu. Mật khẩu cũ không thể hiển thị lại vì
   * server chỉ lưu dạng hash.
   *
   * @param id Id khách hàng
   * @param request Mật khẩu mới
   */
  @PutMapping("/{id:\\d+}/password")
  public UserDto resetPassword(@PathVariable Long id, @RequestBody ResetPasswordRequest request) {
    return userService.resetPassword(id, request.getPassword());
  }

  @GetMapping("/{userId}/products")
  public List<ProductResponseDto> getProductsByUserId(@PathVariable Long userId) {
    return productService.getProductsByUserId(userId);
  }

  @PostMapping("/avatar")
  public UserDto uploadAvatar(@RequestParam("file") MultipartFile file) {
    return userService.uploadAvatar(file);
  }
}
