package com.spring.backend.service.chat;

import com.spring.backend.enums.UserRole;
import com.spring.backend.helper.UserHelper;
import com.spring.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ChatAdminAccess {
  private final UserHelper userHelper;
  private final UserRepository userRepository;

  public boolean isAdmin() {
    Long userId = userHelper.getCurrentUserId();
    return userId != null
        && userRepository
            .findById(userId)
            .filter(user -> Boolean.TRUE.equals(user.getIsActive()))
            .filter(user -> user.getRole() == UserRole.ADMIN)
            .isPresent();
  }

  public boolean canPublishProducts() {
    Long userId = userHelper.getCurrentUserId();
    return userId != null
        && userRepository
            .findById(userId)
            .filter(user -> Boolean.TRUE.equals(user.getIsActive()))
            .filter(user -> user.getRole() == UserRole.ADMIN || user.getRole() == UserRole.CUSTOMER)
            .isPresent();
  }

  public boolean canManageProduct(com.spring.backend.entity.ProductEntity product) {
    Long userId = userHelper.getCurrentUserId();
    return userId != null
        && userRepository
            .findById(userId)
            .filter(user -> Boolean.TRUE.equals(user.getIsActive()))
            .filter(
                user ->
                    user.getRole() == UserRole.ADMIN
                        || (user.getRole() == UserRole.CUSTOMER
                            && product.getCustomer() != null
                            && userId.equals(product.getCustomer().getId())))
            .isPresent();
  }
}
