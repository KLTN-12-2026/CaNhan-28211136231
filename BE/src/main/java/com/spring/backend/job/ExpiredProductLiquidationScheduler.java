package com.spring.backend.job;

import com.spring.backend.service.ExpiredProductLiquidationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Bộ lập lịch tự động đưa sản phẩm cầm cố quá ngày kết thúc lên trạng thái đang thanh lý.
 *
 * <p>Giá đăng thanh lý = Giá trị định giá + 15%.
 *
 * <p>Chạy mỗi phút để sản phẩm quá hạn được chuyển sang trạng thái thanh lý kịp thời, không phải
 * chờ tới cron job chạy lúc 22:15.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ExpiredProductLiquidationScheduler {

  private final ExpiredProductLiquidationService expiredProductLiquidationService;

  /** Cron: mỗi phút. */
  @Scheduled(cron = "0 * * * * *")
  public void liquidateExpiredProducts() {
    try {
      int count = expiredProductLiquidationService.liquidateExpiredProducts();
      if (count > 0) {
        log.info("[Scheduler] Đã đưa {} sản phẩm quá hạn sang trạng thái đang thanh lý", count);
      }
    } catch (Exception e) {
      // Không để lỗi của một lần chạy làm hỏng các lần chạy sau của scheduler.
      log.error("[Scheduler] Lỗi khi tự động thanh lý sản phẩm quá hạn", e);
    }
  }
}
