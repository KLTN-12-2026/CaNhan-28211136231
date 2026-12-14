package com.spring.backend.enums;

public enum PaymentMethod {
  /** Thanh toán qua Stripe (Visa/Mastercard) */
  STRIPE,

  /** Thanh toán qua QR ngân hàng (VietQR) — khách quét mã và chuyển khoản trực tiếp */
  BANK_QR,

  /** Thanh toán khi nhận hàng (COD) */
  COD,

  /**
   * @deprecated dùng {@link #COD}
   */
  @Deprecated
  CASH
}
