package com.spring.backend.repository;

import com.spring.backend.entity.OrderEntity;
import com.spring.backend.enums.OrderStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<OrderEntity, Long> {
  List<OrderEntity> findByUserId(Long userId);

  Page<OrderEntity> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

  Page<OrderEntity> findByUserIdAndStatusOrderByCreatedAtDesc(
      Long userId, OrderStatus status, Pageable pageable);

  Optional<OrderEntity> findByIdAndUserId(Long id, Long userId);

  List<OrderEntity> findByUserIdAndStatusOrderByCreatedAtDesc(Long userId, OrderStatus status);

  List<OrderEntity> findByUserIdOrderByCreatedAtDesc(Long userId);

  /** Đơn hàng gia hạn hợp đồng — dùng cho danh sách quản lý gia hạn (ADMIN) */
  @Query(
      "SELECT o FROM OrderEntity o "
          + "WHERE o.orderType = com.spring.backend.enums.OrderType.CONTRACT_EXTENSION "
          + "ORDER BY o.createdAt DESC")
  List<OrderEntity> findAllExtensionOrders();

  /** Đơn hàng gia hạn của một sản phẩm cụ thể — mới nhất trước */
  @Query(
      "SELECT o FROM OrderEntity o "
          + "WHERE o.extensionProduct.id = :productId "
          + "AND o.orderType = com.spring.backend.enums.OrderType.CONTRACT_EXTENSION "
          + "ORDER BY o.createdAt DESC")
  List<OrderEntity> findExtensionOrdersByProductId(@Param("productId") Long productId);

  Page<OrderEntity> findAllByOrderByCreatedAtDesc(Pageable pageable);

  Page<OrderEntity> findByStatusOrderByCreatedAtDesc(OrderStatus status, Pageable pageable);

  /**
   * Finds PENDING orders with a Stripe transaction ID that are older than the given cutoff time.
   * Uses JOIN FETCH on payment to avoid N+1 queries in the reconciliation job.
   */
  @Query(
      """
    SELECT o
    FROM OrderEntity o
    WHERE o.id = :orderId
    ORDER BY o.createdAt DESC
""")
  Page<OrderEntity> findOrderById(@Param("orderId") Long orderId, Pageable pageable);

  @Query(
      "SELECT DISTINCT o FROM OrderEntity o "
          + "JOIN FETCH o.payment p "
          + "WHERE o.status = 'PENDING' "
          + "AND p.transactionId IS NOT NULL "
          + "AND o.createdAt >= :lookbackCutoff "
          + "AND o.createdAt < :minAgeCutoff")
  List<OrderEntity> findStuckPendingOrders(
      @Param("lookbackCutoff") Instant lookbackCutoff, @Param("minAgeCutoff") Instant minAgeCutoff);

  /** Đơn hàng đang chờ thanh toán bằng QR ngân hàng — dùng cho tác vụ đối soát định kỳ. */
  @Query(
      "SELECT DISTINCT o FROM OrderEntity o "
          + "JOIN FETCH o.payment p "
          + "WHERE o.status = 'PENDING' "
          + "AND p.paymentMethod = com.spring.backend.enums.PaymentMethod.BANK_QR "
          + "AND o.paymentReference IS NOT NULL")
  List<OrderEntity> findPendingBankQrOrders();

  /** Đơn hàng tạo trong khoảng thời gian — dùng cho bộ lọc dashboard theo ngày */
  @Query(
      "SELECT o FROM OrderEntity o "
          + "LEFT JOIN FETCH o.payment p "
          + "WHERE o.createdAt >= :from AND o.createdAt < :to "
          + "ORDER BY o.createdAt ASC")
  List<OrderEntity> findCreatedBetween(@Param("from") Instant from, @Param("to") Instant to);
}
