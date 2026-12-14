package com.spring.backend.dto.product;

import com.spring.backend.enums.PaymentMethod;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Yêu cầu gia hạn hợp đồng thế chấp.
 *
 * <p>Chỉ dành cho sản phẩm đang ở trạng thái NEW. Tiền gia hạn = P × (r_lãi + r_phí) × số ngày gia
 * hạn.
 */
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ExtensionRequestDto {

  /** Số ngày gia hạn — mặc định 30 ngày */
  @Min(value = 1, message = "Số ngày gia hạn phải lớn hơn 0")
  @Max(value = 365, message = "Số ngày gia hạn tối đa 365 ngày")
  private Integer extensionDays;

  /** Phương thức thanh toán phí gia hạn — mặc định STRIPE */
  private PaymentMethod paymentMethod;

  public int resolveExtensionDays() {
    return extensionDays == null || extensionDays <= 0 ? 30 : extensionDays;
  }
}
