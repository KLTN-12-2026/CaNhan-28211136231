package com.spring.backend.dto.product;

import com.spring.backend.dto.category.CategoryResponseDto;
import com.spring.backend.enums.ProductStatus;
import java.time.LocalDate;
import lombok.*;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ProductResponseDto {
  private Long id;
  private String name;
  private Double price;
  private LocalDate startDate;
  private LocalDate endDate;
  private String image;
  private CategoryResponseDto category;
  private String code;
  private Boolean isActived;
  private ProductStatus status;
  private Integer availableQty;
  private Integer stockQty;
  private Double dailyProfit;

  /** Giá bán dự kiến khi sản phẩm được đăng thanh lý */
  private Double liquidationPrice;

  /** Id của chủ thế chấp (người cầm đồ) — dùng để phân giá khi mua */
  private Long customerId;

  /** Giá thế chấp gốc — tiền gốc dùng để tính tổng tiền chuộc sau khi đăng thanh lý */
  private Double pawnPrice;

  /** Tổng tiền gia hạn đã phát sinh — cộng vào Tổng tiền chuộc */
  private Double extensionFee;

  /** Số lần khách đã gia hạn hợp đồng */
  private Integer extensionCount;
}
