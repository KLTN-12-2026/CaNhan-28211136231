package com.spring.backend.adapter.stripe.dto.request;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PaymentRequest {
  private String productName;
  private Long amount;
  private String currency;
  private Long quantity;

  /** URL Stripe redirect tới sau khi thanh toán thành công (ghi đè mặc định nếu có) */
  private String successUrl;

  /** URL Stripe redirect tới khi khách hủy thanh toán (ghi đè mặc định nếu có) */
  private String cancelUrl;

  public String getCurrency() {
    return currency != null ? currency : "USD";
  }

  public Long getQuantity() {
    return quantity == null || quantity == 0 ? 1 : quantity;
  }
}
