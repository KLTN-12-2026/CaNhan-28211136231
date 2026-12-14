package com.spring.backend.repository;

import com.spring.backend.entity.UserEntity;
import com.spring.backend.enums.UserRole;
import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface UserRepository
    extends JpaRepository<UserEntity, Long>, JpaSpecificationExecutor<UserEntity> {

  Optional<UserEntity> findByUsername(String username);

  boolean existsByUsername(String username);

  boolean existsByEmail(String email);

  /** Tìm khách hàng theo email (không phân biệt hoa thường) — dùng cho quên mật khẩu */
  Optional<UserEntity> findByEmailIgnoreCase(String email);

  boolean existsByPhone(String phone);

  boolean existsByCardId(String cardId);

  List<UserEntity> findByCardIdAndRoleAndIsActiveTrue(String cardId, UserRole role);

  long countByIsActiveIsTrue();

  List<UserEntity> findByIsActiveTrue();

  /** Đếm khách hàng đăng ký trong khoảng thời gian (dùng cho bộ lọc dashboard theo ngày) */
  @Query("SELECT COUNT(u) FROM UserEntity u WHERE u.createdAt >= :from AND u.createdAt < :to")
  long countCreatedBetween(@Param("from") Instant from, @Param("to") Instant to);

  static Specification<UserEntity> search(
      String name, String email, String phone, String cardId, String username) {

    return (root, query, cb) -> {
      List<Predicate> predicates = new ArrayList<>();

      predicates.add(cb.isTrue(root.get("isActive")));

      if (name != null) {
        predicates.add(cb.like(root.get("name"), "%" + name + "%"));
      }

      if (email != null) {
        predicates.add(cb.like(root.get("email"), "%" + email + "%"));
      }

      if (phone != null) {
        predicates.add(cb.like(root.get("phone"), "%" + phone + "%"));
      }

      if (cardId != null) {
        predicates.add(cb.like(root.get("cardId"), "%" + cardId + "%"));
      }

      if (username != null) {
        predicates.add(cb.like(root.get("username"), "%" + username + "%"));
      }

      return cb.and(predicates.toArray(new Predicate[0]));
    };
  }
}
