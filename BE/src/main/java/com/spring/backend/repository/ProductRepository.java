package com.spring.backend.repository;

import com.spring.backend.entity.ProductEntity;
import com.spring.backend.entity.ProductStatistic;
import com.spring.backend.enums.ProductStatus;
import jakarta.persistence.LockModeType;
import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.util.CollectionUtils;

@Repository
public interface ProductRepository
    extends JpaRepository<ProductEntity, Long>, JpaSpecificationExecutor<ProductEntity> {

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT p FROM ProductEntity p WHERE p.id = :id")
  Optional<ProductEntity> findByIdWithLock(Long id);

  List<ProductEntity> findByCodeAndIsActivedTrue(String code);

  @Query(
      """
    SELECT
      MONTH(p.startDate) AS month,
      COUNT(p) AS productCount
    FROM ProductEntity p
    WHERE YEAR(p.startDate) = :year AND p.isActived = true
    GROUP BY MONTH(p.startDate)
    ORDER BY MONTH(p.startDate)
  """)
  List<ProductStatistic> statisticProductByMonth(int year);

  List<ProductEntity> findByCustomerIdAndIsActivedTrue(Long customerId);

  /** Đếm sản phẩm tạo trong khoảng thời gian (dùng cho bộ lọc dashboard theo ngày) */
  @Query("SELECT COUNT(p) FROM ProductEntity p WHERE p.createdAt >= :from AND p.createdAt < :to")
  long countCreatedBetween(@Param("from") Instant from, @Param("to") Instant to);

  /** Sản phẩm đang thế chấp (NEW / IN_PROGRESS) — dùng cho danh sách quản lý gia hạn */
  @Query(
      "SELECT p FROM ProductEntity p "
          + "WHERE p.isActived = true "
          + "AND p.status IN (com.spring.backend.enums.ProductStatus.NEW, "
          + "com.spring.backend.enums.ProductStatus.IN_PROGRESS) "
          + "ORDER BY p.extensionCount DESC, p.endDate ASC")
  List<ProductEntity> findAllPawningProducts();

  /** Sản phẩm đã từng gia hạn (extensionCount > 0) — dùng cho danh sách quản lý gia hạn */
  @Query(
      "SELECT p FROM ProductEntity p "
          + "WHERE p.isActived = true "
          + "AND (p.extensionCount IS NULL OR p.extensionCount > 0) "
          + "ORDER BY p.extensionCount DESC, p.endDate ASC")
  List<ProductEntity> findAllExtendedProducts();

  Page<ProductEntity> findByCategoryIdAndStatusAndIdNotAndIsActivedTrueAndAvailableQtyGreaterThan(
      Long categoryId, ProductStatus status, Long id, int availableQty, Pageable pageable);

  /**
   * Sản phẩm đang được khách thế chấp và đã qua ngày kết thúc hợp đồng.
   *
   * <p>Dùng cho quy trình tự động đưa sản phẩm quá hạn lên trạng thái đang thanh lý.
   *
   * @param statuses Danh sách trạng thái thế chấp (NEW / IN_PROGRESS / EXPIRED)
   * @param today Ngày hiện tại — sản phẩm có endDate &lt; today được lấy ra
   */
  static Specification<ProductEntity> findByPawningStatusesAndEndDateBefore(
      final List<ProductStatus> statuses, final LocalDate today) {
    return (root, query, cb) -> {
      List<Predicate> predicates = new ArrayList<>();

      predicates.add(cb.isTrue(root.get("isActived")));

      if (statuses != null && !statuses.isEmpty()) {
        predicates.add(root.get("status").in(statuses));
      }

      if (today != null) {
        predicates.add(cb.lessThan(root.get("endDate"), today));
      }

      return cb.and(predicates.toArray(new Predicate[0]));
    };
  }

  static Specification<ProductEntity> findByDateAndStatus(
      final String dateType, final LocalDate localDate, final ProductStatus status) {
    return (root, query, cb) -> {
      List<Predicate> predicates = new ArrayList<>();

      if (localDate != null) {
        predicates.add(cb.lessThan(root.get(dateType), localDate));
      }

      if (status != null) {
        predicates.add(cb.equal(root.get("status"), status));
      }

      return cb.and(predicates.toArray(new Predicate[0]));
    };
  }

  static Specification<ProductEntity> search(
      String name,
      ProductStatus status,
      Double price,
      LocalDate startDate,
      LocalDate endDate,
      String code,
      Long customerId,
      List<Integer> categoryIds) {

    return (root, query, cb) -> {
      List<Predicate> predicates = new ArrayList<>();

      predicates.add(cb.isTrue(root.get("isActived")));

      if (StringUtils.isNotBlank(name)) {
        predicates.add(cb.like(root.get("name"), "%" + name + "%"));
      }

      if (status != null) {
        predicates.add(cb.equal(root.get("status"), status));
      }

      if (price != null) {
        predicates.add(cb.equal(root.get("price"), price));
      }

      if (startDate != null && endDate != null) {
        predicates.add(cb.between(root.get("startDate"), startDate, endDate));
      }

      if (StringUtils.isNotBlank(code)) {
        predicates.add(cb.equal(root.get("code"), code));
      }

      if (!CollectionUtils.isEmpty(categoryIds)) {
        predicates.add(root.get("category").get("id").in(categoryIds));
      }

      if (customerId != null) {
        predicates.add(cb.equal(root.get("customer").get("id"), customerId));
      }

      return cb.and(predicates.toArray(new Predicate[0]));
    };
  }
}
