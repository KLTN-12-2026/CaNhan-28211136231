package com.spring.backend.job;

import com.spring.backend.service.BankQrPaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jobrunr.jobs.annotations.Job;
import org.jobrunr.jobs.annotations.Recurring;
import org.springframework.stereotype.Service;

/**
 * Đối soát giao dịch thanh toán QR ngân hàng.
 *
 * <p>Chạy mỗi 2 phút để xác nhận các đơn hàng QR mà khách đã chuyển khoản. Bổ sung cho luồng
 * polling ở frontend, đảm bảo đơn được xác nhận kể cả khi người dùng đóng trình duyệt.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class BankQrReconciliationJob {

  private final BankQrPaymentService bankQrPaymentService;

  @Recurring(id = "reconcile-bank-qr-payments", cron = "0 */2 * * * *")
  @Job(name = "reconcile-bank-qr-payments", retries = 0)
  public void reconcileBankQrPayments() {
    try {
      int confirmed = bankQrPaymentService.reconcilePendingOrders();
      if (confirmed > 0) {
        log.info("Đã xác nhận {} đơn hàng thanh toán QR ngân hàng", confirmed);
      }
    } catch (Exception e) {
      log.error("Lỗi khi đối soát thanh toán QR ngân hàng", e);
    }
  }
}
