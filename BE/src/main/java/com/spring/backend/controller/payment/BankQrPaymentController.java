package com.spring.backend.controller.payment;

import com.spring.backend.dto.bank.BankQrDto;
import com.spring.backend.helper.UserHelper;
import com.spring.backend.service.BankQrPaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Thanh toán bằng QR ngân hàng (VietQR). */
@RestController
@RequestMapping("/api/payment/bank-qr")
@RequiredArgsConstructor
public class BankQrPaymentController {

  private final BankQrPaymentService bankQrPaymentService;
  private final UserHelper userHelper;

  /**
   * Lấy mã QR thanh toán cho một đơn hàng.
   *
   * <p>Trả về ảnh QR kèm số tài khoản, tên chủ tài khoản, số tiền và nội dung chuyển khoản để khách
   * quét và chuyển khoản.
   */
  @GetMapping("/{orderId}")
  public ResponseEntity<BankQrDto> getQrCode(@PathVariable Long orderId) {
    return ResponseEntity.ok(
        bankQrPaymentService.createQrForOrder(orderId, userHelper.getCurrentUserId()));
  }

  /** Đối soát thủ công — dùng để khách tự kiểm tra nếu polling bị chậm. */
  @PostMapping("/{orderId}/reconcile")
  public ResponseEntity<Void> reconcile(@PathVariable Long orderId) {
    bankQrPaymentService.reconcileSingleOrder(orderId, userHelper.getCurrentUserId());
    return ResponseEntity.ok().build();
  }
}
