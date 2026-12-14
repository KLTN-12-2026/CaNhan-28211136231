package com.spring.backend.service;

import com.spring.backend.dto.dashboard.DashboardResponseDto;
import com.spring.backend.dto.dashboard.DashboardStatisticDto;
import com.spring.backend.dto.dashboard.DashboardStatisticDto.DailyTransactionDto;
import com.spring.backend.entity.OrderEntity;
import com.spring.backend.entity.ProductStatistic;
import com.spring.backend.enums.OrderType;
import com.spring.backend.enums.PaymentStatus;
import com.spring.backend.repository.OrderRepository;
import com.spring.backend.repository.ProductRepository;
import com.spring.backend.repository.UserRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Year;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DashboardService {

  private static final DateTimeFormatter DAY_LABEL = DateTimeFormatter.ofPattern("dd/MM");

  private final ProductRepository productRepository;
  private final UserRepository userRepository;
  private final OrderRepository orderRepository;

  public DashboardResponseDto getStatistic() {
    long numberOfProduct = productRepository.count();
    long numberOfUser = userRepository.count();
    long numberOfUserActive = userRepository.countByIsActiveIsTrue();

    return new DashboardResponseDto(numberOfProduct, numberOfUser, numberOfUserActive);
  }

  /**
   * Thống kê dashboard theo khoảng ngày.
   *
   * <p>Khi không truyền {@code from}/{@code to} thì các chỉ số theo khoảng ngày bằng 0 và danh sách
   * theo ngày rỗng.
   *
   * @param from Ngày bắt đầu (null = toàn bộ)
   * @param to Ngày kết thúc (null = toàn bộ)
   */
  @Transactional(readOnly = true)
  public DashboardStatisticDto getStatisticByDateRange(LocalDate from, LocalDate to) {
    boolean hasRange = from != null || to != null;

    long numberOfProduct = productRepository.count();
    long numberOfUser = userRepository.count();
    long numberOfUserActive = userRepository.countByIsActiveIsTrue();

    long numberOfNewUser = 0;
    long numberOfNewProduct = 0;
    long numberOfOrder = 0;
    BigDecimal totalRevenue = BigDecimal.ZERO;
    BigDecimal totalExtensionRevenue = BigDecimal.ZERO;
    List<DailyTransactionDto> dailyTransactions = new ArrayList<>();
    List<DailyTransactionDto> dailyRevenue = new ArrayList<>();

    if (hasRange) {
      LocalDate safeFrom = from != null ? from : LocalDate.now().withDayOfYear(1);
      LocalDate safeTo = to != null ? to : LocalDate.now();

      if (safeTo.isBefore(safeFrom)) {
        LocalDate tmp = safeFrom;
        safeFrom = safeTo;
        safeTo = tmp;
      }

      ZoneId zone = ZoneId.systemDefault();
      Instant startInstant = safeFrom.atStartOfDay(zone).toInstant();
      Instant endInstant = safeTo.plusDays(1).atStartOfDay(zone).toInstant();

      numberOfNewUser = userRepository.countCreatedBetween(startInstant, endInstant);
      numberOfNewProduct = productRepository.countCreatedBetween(startInstant, endInstant);

      List<OrderEntity> orders = orderRepository.findCreatedBetween(startInstant, endInstant);
      numberOfOrder = orders.size();

      Map<LocalDate, long[]> dailyCount = new HashMap<>();
      Map<LocalDate, BigDecimal> dailySum = new HashMap<>();

      for (OrderEntity order : orders) {
        LocalDate day = order.getCreatedAt().atZone(zone).toLocalDate();

        long[] counters = dailyCount.computeIfAbsent(day, k -> new long[2]);
        counters[0] += 1;

        boolean paid =
            order.getPayment() != null && order.getPayment().getStatus() == PaymentStatus.SUCCESS;
        BigDecimal amount =
            order.getTotalAmount() != null ? order.getTotalAmount() : BigDecimal.ZERO;

        if (paid) {
          totalRevenue = totalRevenue.add(amount);
          counters[1] += 1;
          dailySum.merge(day, amount, BigDecimal::add);

          if (order.getOrderType() == OrderType.CONTRACT_EXTENSION) {
            totalExtensionRevenue = totalExtensionRevenue.add(amount);
          }
        }
      }

      // Dựng chuỗi ngày liên tục trong khoảng lọc
      for (LocalDate day = safeFrom; !day.isAfter(safeTo); day = day.plusDays(1)) {
        long[] counters = dailyCount.get(day);
        long transactions = counters != null ? counters[0] : 0;
        long paidCount = counters != null ? counters[1] : 0;
        BigDecimal revenue = dailySum.getOrDefault(day, BigDecimal.ZERO);

        dailyTransactions.add(
            DailyTransactionDto.builder()
                .date(day)
                .label(day.format(DAY_LABEL))
                .transactions(transactions)
                .revenue(revenue)
                .build());

        dailyRevenue.add(
            DailyTransactionDto.builder()
                .date(day)
                .label(day.format(DAY_LABEL))
                .transactions(paidCount)
                .revenue(revenue)
                .build());
      }
    }

    return DashboardStatisticDto.builder()
        .numberOfProduct(numberOfProduct)
        .numberOfUser(numberOfUser)
        .numberOfUserActive(numberOfUserActive)
        .numberOfNewUser(numberOfNewUser)
        .numberOfNewProduct(numberOfNewProduct)
        .numberOfOrder(numberOfOrder)
        .totalRevenue(totalRevenue)
        .totalExtensionRevenue(totalExtensionRevenue)
        .from(from)
        .to(to)
        .dailyTransactions(dailyTransactions)
        .dailyRevenue(dailyRevenue)
        .build();
  }

  public List<ProductStatistic> statisticProductsByCurrentYear() {

    int year = Year.now().getValue();

    return productRepository.statisticProductByMonth(year);
  }
}
