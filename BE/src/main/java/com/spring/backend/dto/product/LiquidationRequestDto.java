package com.spring.backend.dto.product;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Request đăng sản phẩm thanh lý kèm giá bán dự kiến. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class LiquidationRequestDto {

  /** Giá bán của sản phẩm khi đăng thanh lý. */
  @NotNull(message = "Giá thanh lý không được để trống")
  @Min(value = 1, message = "Giá thanh lý phải lớn hơn 0")
  private Double liquidationPrice;
}
