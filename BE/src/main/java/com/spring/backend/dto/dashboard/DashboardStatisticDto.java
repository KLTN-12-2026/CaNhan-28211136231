package com.spring.backend.dto.dashboard;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Thống kê dashboard theo khoảng ngày (ADMIN).
 *
 * <p>Khi không truyền {@code from}/{@code to} thì trả về số liệu toàn hệ thống như trước.
 */
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class DashboardStatisticDto {

  /** Tổng sản phẩm (trong khoảng ngày nếu có bộ lọc) */
  private long numberOfProduct;

  /** Tổng khách hàng */
  private long numberOfUser;

  /** Tài khoản hoạt động */
  private long numberOfUserActive;

  /** Khách hàng đăng ký mới trong khoảng ngày */
  private long numberOfNewUser;

  /** Sản phẩm tạo mới trong khoảng ngày */
  private long numberOfNewProduct;

  /** Tổng số đơn hàng trong khoảng ngày */
  private long numberOfOrder;

  /** Tổng doanh thu trong khoảng ngày (đơn đã thanh toán thành công) */
  private BigDecimal totalRevenue;

  /** Tổng tiền gia hạn đã thu trong khoảng ngày */
  private BigDecimal totalExtensionRevenue;

  /** Ngày bắt đầu của khoảng lọc (null = toàn bộ) */
  private LocalDate from;

  /** Ngày kết thúc của khoảng lọc (null = toàn bộ) */
  private LocalDate to;

  /** Số giao dịch theo từng ngày trong khoảng lọc */
  private List<DailyTransactionDto> dailyTransactions;

  /** Doanh thu theo từng ngày trong khoảng lọc */
  private List<DailyTransactionDto> dailyRevenue;

  /** Một điểm dữ liệu theo ngày. */
  @Getter
  @Setter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class DailyTransactionDto {
    /** Ngày (yyyy-MM-dd) */
    private LocalDate date;

    /** Nhãn hiển thị (dd/MM) */
    private String label;

    /** Số giao dịch */
    private long transactions;

    /** Doanh thu */
    private BigDecimal revenue;
  }
}
