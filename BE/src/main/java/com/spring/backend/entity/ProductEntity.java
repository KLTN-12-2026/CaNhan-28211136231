package com.spring.backend.entity;

import com.spring.backend.enums.ProductStatus;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.List;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Table(name = "products")
@Entity
@Getter
@Setter
@SuperBuilder
public class ProductEntity extends BaseEntity {
  public ProductEntity() {}

  @Column(name = "is_actived")
  @Builder.Default
  private Boolean isActived = true;

  @Column(name = "name")
  private String name;

  @Column(name = "price")
  private double price;

  @Column(name = "start_date")
  private LocalDate startDate;

  @Column(name = "end_date")
  private LocalDate endDate;

  @Column(name = "code")
  private String code;

  /** Mô tả sản phẩm — tối đa 7 gạch đầu dòng, mỗi gạch đầu dòng nằm trên một dòng. */
  @Column(name = "description", columnDefinition = "TEXT")
  private String description;

  @Column(name = "stock_qty", columnDefinition = "integer default 0", nullable = false)
  @Builder.Default
  private int stockQty = 0;

  @Column(name = "reserved_qty", columnDefinition = "integer default 0", nullable = false)
  @Builder.Default
  private int reservedQty = 0;

  @Column(name = "available_qty", columnDefinition = "integer default 0", nullable = false)
  @Builder.Default
  private int availableQty = 0;

  public void setStockQty(int stockQty) {
    this.stockQty = stockQty;
    this.availableQty = this.stockQty - this.reservedQty;
  }

  public void setReservedQty(int reservedQty) {
    this.reservedQty = reservedQty;
    this.availableQty = this.stockQty - this.reservedQty;
  }

  @Column(name = "status")
  @Enumerated(EnumType.STRING)
  private ProductStatus status;

  @OneToMany(
      mappedBy = "product",
      fetch = FetchType.LAZY,
      cascade = CascadeType.ALL,
      orphanRemoval = true)
  private List<ImageEntity> images;

  @Column(name = "daily_profit")
  private Double dailyProfit;

  /** Giá bán dự kiến khi sản phẩm được đăng thanh lý (không ảnh hưởng giá trị định giá) */
  @Column(name = "liquidation_price")
  private Double liquidationPrice;

  /**
   * Giá thế chấp gốc (giá trị định giá tại thời điểm giải ngân).
   *
   * <p>Được giữ lại khi sản phẩm được đăng thanh lý để tính Tổng tiền chuộc cho chủ thế chấp. Khi
   * chưa có giá trị này thì dùng {@code price}.
   */
  @Column(name = "pawn_price")
  private Double pawnPrice;

  /**
   * Tổng tiền gia hạn đã phát sinh (chưa tính vào Tổng tiền chuộc).
   *
   * <p>Mỗi lần gia hạn: Tiền gia hạn = P × (r_lãi + r_phí) × số ngày gia hạn. Khoản này được cộng
   * vào Tổng tiền chuộc khi khách thanh toán.
   */
  @Column(name = "extension_fee", columnDefinition = "double default 0", nullable = false)
  @Builder.Default
  private Double extensionFee = 0.0;

  /** Số lần khách đã gia hạn hợp đồng */
  @Column(name = "extension_count", columnDefinition = "integer default 0", nullable = false)
  @Builder.Default
  private Integer extensionCount = 0;

  /** Lấy tiền gốc dùng để tính tiền lãi / phí dịch vụ. */
  public double getPrincipal() {
    return (pawnPrice != null && pawnPrice > 0) ? pawnPrice : price;
  }

  /** Lấy tổng tiền gia hạn đã phát sinh (0 nếu chưa gia hạn). */
  public double getExtensionFeeAmount() {
    return (extensionFee != null && extensionFee > 0) ? extensionFee : 0.0;
  }

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "category_id")
  private CategoryEntity category;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "customer_id")
  private UserEntity customer;

  public void addImage(ImageEntity image) {
    images.add(image);
    image.setProduct(this);
  }

  public void setImages(List<ImageEntity> images) {
    this.images = images;
    if (images != null) {
      for (ImageEntity image : images) {
        image.setProduct(this);
      }
    }
  }
}
