package com.spring.backend.controller.dashboard;

import com.spring.backend.dto.dashboard.DashboardResponseDto;
import com.spring.backend.dto.dashboard.DashboardStatisticDto;
import com.spring.backend.entity.ProductStatistic;
import com.spring.backend.service.DashboardService;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

  private final DashboardService dashboardService;

  @GetMapping("/statistic")
  public DashboardResponseDto getStatistic() {
    return dashboardService.getStatistic();
  }

  /**
   * Thống kê dashboard theo khoảng ngày.
   *
   * @param from Ngày bắt đầu (yyyy-MM-dd) — bỏ trống = từ đầu năm
   * @param to Ngày kết thúc (yyyy-MM-dd) — bỏ trống = hôm nay
   */
  @GetMapping("/statistic-by-date")
  public DashboardStatisticDto getStatisticByDate(
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
    return dashboardService.getStatisticByDateRange(from, to);
  }

  @GetMapping("/statistic-products")
  public List<ProductStatistic> statisticProducts() {
    return dashboardService.statisticProductsByCurrentYear();
  }
}
