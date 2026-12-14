package com.spring.backend.service.chat;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.spring.backend.entity.UserEntity;
import com.spring.backend.enums.UserRole;
import com.spring.backend.helper.UserHelper;
import com.spring.backend.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ChatAdminAccessUT {
  @Test
  void requiresAnAuthenticatedActiveAdminFromDatabase() {
    var helper = mock(UserHelper.class);
    var repository = mock(UserRepository.class);
    var access = new ChatAdminAccess(helper, repository);
    when(helper.getCurrentUserId()).thenReturn(null);
    assertThat(access.isAdmin()).isFalse();
    verifyNoInteractions(repository);
    when(helper.getCurrentUserId()).thenReturn(1L);
    var user = UserEntity.builder().role(UserRole.CUSTOMER).isActive(true).build();
    when(repository.findById(1L)).thenReturn(Optional.of(user));
    assertThat(access.isAdmin()).isFalse();
    user.setRole(UserRole.ADMIN);
    assertThat(access.isAdmin()).isTrue();
    user.setIsActive(false);
    assertThat(access.isAdmin()).isFalse();
  }

  @Test
  void customerCanManageOnlyOwnedProductsAndAdminCanManageAll() {
    var helper = mock(UserHelper.class);
    var repository = mock(UserRepository.class);
    var access = new ChatAdminAccess(helper, repository);
    when(helper.getCurrentUserId()).thenReturn(1L);
    var current = UserEntity.builder().id(1L).role(UserRole.CUSTOMER).isActive(true).build();
    when(repository.findById(1L)).thenReturn(Optional.of(current));
    var own = com.spring.backend.entity.ProductEntity.builder().customer(current).build();
    var other =
        com.spring.backend.entity.ProductEntity.builder()
            .customer(UserEntity.builder().id(2L).build())
            .build();
    assertThat(access.canPublishProducts()).isTrue();
    assertThat(access.canManageProduct(own)).isTrue();
    assertThat(access.canManageProduct(other)).isFalse();
    current.setRole(UserRole.ADMIN);
    assertThat(access.canManageProduct(other)).isTrue();
    current.setIsActive(false);
    assertThat(access.canPublishProducts()).isFalse();
    assertThat(access.canManageProduct(own)).isFalse();
  }
}
