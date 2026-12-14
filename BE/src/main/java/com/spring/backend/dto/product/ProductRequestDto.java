package com.spring.backend.dto.product;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ProductRequestDto {
  private Long id;

  @NotBlank private String name;

  @Min(1)
  private Double price;

  @Min(1)
  @NotNull
  private Double dailyProfit;

  @NotNull private Integer stockQty;

  @NotNull private LocalDate startDate;

  @NotNull private LocalDate endDate;

  @NotNull private Long categoryId;

  /**
   * Mô tả sản phẩm — tối đa 7 gạch đầu dòng.
   *
   * <p>Mỗi gạch đầu dòng nằm trên một dòng, bắt đầu bằng "- ".
   */
  @Size(max = 2000, message = "Mô tả sản phẩm không được vượt quá 2000 ký tự")
  private String description;

  @NotNull private Long customerId;

  /**
   * Mã hợp đồng / số seri.
   *
   * <p>Không bắt buộc khi tạo mới — backend tự sinh mã nếu không có. Chỉ dùng để ghi đè khi admin
   * muốn chỉnh sửa mã của một hợp đồng đã tồn tại.
   */
  private String code;

  @Size(min = 4, max = 4, message = "Product must have exactly 4 images")
  @NotNull
  private List<Long> imageIds;
}
