package com.spring.backend.service;

import com.spring.backend.adapter.s3.S3Adapter;
import com.spring.backend.dto.image.ImageResponseDto;
import com.spring.backend.dto.page.Pagination;
import com.spring.backend.dto.product.ProductDetailResponseDto;
import com.spring.backend.dto.product.ProductRequestDto;
import com.spring.backend.dto.product.ProductResponseDto;
import com.spring.backend.dto.product.ProductSearchDto;
import com.spring.backend.entity.CategoryEntity;
import com.spring.backend.entity.ImageEntity;
import com.spring.backend.entity.ProductEntity;
import com.spring.backend.entity.UserEntity;
import com.spring.backend.enums.ProductStatus;
import com.spring.backend.repository.CartItemRepository;
import com.spring.backend.repository.CategoryRepository;
import com.spring.backend.repository.ImageRepository;
import com.spring.backend.repository.ProductRepository;
import com.spring.backend.repository.UserRepository;
import com.spring.backend.service.mapper.PageMapper;
import com.spring.backend.service.mapper.ProductMapper;
import com.spring.backend.utils.ContractCodeGenerator;
import com.spring.backend.utils.LiquidationCalculator;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@Slf4j
public class ProductService {

  private final CategoryRepository categoryRepository;
  private final UserRepository userRepository;
  private final ProductRepository productRepository;
  private final ImageRepository imageRepository;
  private final CartItemRepository cartItemRepository;
  private final S3Adapter s3Adapter;
  private final ExpiredProductLiquidationService expiredProductLiquidationService;

  private void validateProductDate(LocalDate startDate, LocalDate endDate, boolean isCreate) {
    LocalDate today = LocalDate.now();

    if (startDate == null || endDate == null) {
      throw new IllegalArgumentException("Start date and end date must not be null");
    }

    if (isCreate && startDate.isBefore(today)) {
      throw new IllegalArgumentException("Start date must be today or later");
    }

    if (endDate.isBefore(startDate)) {
      throw new IllegalArgumentException("End date must be after or equal start date");
    }
  }

  public List<ProductResponseDto> getAll() {
    List<ProductEntity> entities =
        productRepository.findAll().stream()
            .filter(p -> Boolean.TRUE.equals(p.getIsActived()))
            .toList();

    if (CollectionUtils.isEmpty(entities)) {
      return new ArrayList<>();
    }

    return entities.stream()
        .map(
            p -> {
              if (CollectionUtils.isEmpty(p.getImages())) {
                return ProductMapper.toProductResponse(p, null);
              }
              String image = getImage(p.getImages().getFirst().getFileName());
              return ProductMapper.toProductResponse(p, image);
            })
        .toList();
  }

  @Transactional
  public ProductResponseDto createProduct(ProductRequestDto dto) {

    validateProductDate(dto.getStartDate(), dto.getEndDate(), true);

    List<ImageEntity> imageEntities = imageRepository.findAllById(dto.getImageIds());
    UserEntity userEntity = userRepository.findById(dto.getCustomerId()).orElseThrow();

    CategoryEntity categoryEntity =
        categoryRepository
            .findByIdAndIsActive(dto.getCategoryId(), true)
            .orElseThrow(() -> new RuntimeException("Category is inactive or not found"));

    ProductEntity productEntity =
        ProductMapper.toProductEntity(dto, imageEntities, categoryEntity, userEntity);

    // Mã hợp đồng được sinh tự động — admin không cần nhập tay.
    // Ưu tiên mã do giao diện hiển thị sẵn (để admin thấy đúng mã sẽ được lưu),
    // nếu không có thì backend tự sinh.
    productEntity.setCode(resolveContractCode(dto.getCode()));

    productEntity.setAvailableQty(productEntity.getStockQty());

    ProductEntity productUpdated = productRepository.save(productEntity);

    return ProductMapper.toProductResponse(
        productUpdated, getImage(imageEntities.getFirst().getFileName()));
  }

  /**
   * Xác định mã hợp đồng cho sản phẩm mới.
   *
   * <p>Ưu tiên mã do giao diện gửi lên (mã đã hiển thị sẵn cho admin). Nếu giao diện không gửi mã
   * thì backend tự sinh mã mới.
   */
  private String resolveContractCode(String requestedCode) {
    if (requestedCode != null && !requestedCode.isBlank()) {
      return requestedCode.trim();
    }
    return generateUniqueCode();
  }

  /**
   * Sinh mã hợp đồng chắc chắn chưa tồn tại trong hệ thống.
   *
   * <p>Mã có thể bị trùng rất hiếm (ngày + 6 chữ số ngẫu nhiên) nên vẫn kiểm tra lại và thử lại tối
   * đa 10 lần trước khi gán vào sản phẩm.
   */
  private String generateUniqueCode() {
    for (int i = 0; i < 10; i++) {
      String code = ContractCodeGenerator.generate();
      if (productRepository.findByCodeAndIsActivedTrue(code).isEmpty()) {
        return code;
      }
    }
    // Hết 10 lần thì bổ sung hậu tố ngẫu nhiên để chắc chắn không trùng.
    return ContractCodeGenerator.generate() + "-" + System.nanoTime();
  }

  public ProductDetailResponseDto getById(Long id) {
    ProductEntity productEntity = productRepository.findById(id).orElseThrow();

    List<ImageResponseDto> images =
        productEntity.getImages().stream()
            .map(
                i ->
                    ImageResponseDto.builder()
                        .url(s3Adapter.getUrl(i.getFileName()))
                        .id(i.getId())
                        .build())
            .toList();

    return ProductMapper.toProductDetailResponse(productEntity, images, s3Adapter);
  }

  public Pagination<ProductResponseDto> getRelatedProducts(Long id, Integer page, Integer size) {
    ProductEntity product = productRepository.findById(id).orElseThrow();
    Pageable pageable =
        PageMapper.getPageable(page, size, Sort.by(Sort.Direction.DESC, "startDate"));

    Page<ProductEntity> pageRelatedProducts =
        productRepository
            .findByCategoryIdAndStatusAndIdNotAndIsActivedTrueAndAvailableQtyGreaterThan(
                product.getCategory().getId(), ProductStatus.LIQUIDATION, id, 0, pageable);

    List<ProductResponseDto> productResponseDtos =
        pageRelatedProducts.getContent().stream()
            .map(
                p -> {
                  String image = null;
                  if (!CollectionUtils.isEmpty(p.getImages())) {
                    image = getImage(p.getImages().getFirst().getFileName());
                  }
                  return ProductMapper.toProductResponse(p, image);
                })
            .toList();

    return PageMapper.toPagination(pageRelatedProducts, productResponseDtos);
  }

  public Pagination<ProductResponseDto> search(ProductSearchDto searchDto) {
    Specification<ProductEntity> spec =
        ProductRepository.search(
            searchDto.getName(),
            searchDto.getStatus(),
            searchDto.getPrice(),
            searchDto.getStartDate(),
            searchDto.getEndDate(),
            searchDto.getCode(),
            searchDto.getCustomerId(),
            searchDto.getCategoryIds());

    Sort sort =
        Sort.by(Sort.Direction.DESC, "isActived").and(Sort.by(Sort.Direction.DESC, "createdAt"));
    Pageable pageable = PageMapper.getPageable(searchDto.getPage(), searchDto.getSize(), sort);

    Page<ProductEntity> pageProductEntity = productRepository.findAll(spec, pageable);

    List<ProductResponseDto> productResponseDtos = new ArrayList<>();
    for (ProductEntity productEntity : pageProductEntity.getContent()) {
      String imageUrl = null;
      if (productEntity.getImages() != null && !productEntity.getImages().isEmpty()) {
        imageUrl = getImage(productEntity.getImages().getFirst().getFileName());
      }
      productResponseDtos.add(ProductMapper.toProductResponse(productEntity, imageUrl));
    }

    return PageMapper.toPagination(pageProductEntity, productResponseDtos);
  }

  public List<ProductResponseDto> getProductsByUserId(Long userId) {
    List<ProductEntity> products = productRepository.findByCustomerIdAndIsActivedTrue(userId);

    List<ProductResponseDto> product = new ArrayList<>();

    for (ProductEntity p : products) {
      String image = null;
      if (!p.getImages().isEmpty()) {
        image = getImage(p.getImages().getFirst().getFileName());
      }
      product.add(ProductMapper.toProductResponse(p, image));
    }

    return product;
  }

  /**
   * Xóa (soft-delete) sản phẩm.
   *
   * <p>Sản phẩm đã bán ({@link ProductStatus#SOLD_OUT}) vẫn có thể xóa — thao tác chỉ ẩn sản phẩm
   * khỏi danh sách (đặt {@code isActived = false}) nên lịch sử đơn hàng vẫn giữ nguyên.
   */
  @Transactional
  public void deleteById(Long id) {
    ProductEntity product = productRepository.findById(id).orElseThrow();
    product.setIsActived(false);
    productRepository.save(product);
  }

  @Transactional
  public ProductResponseDto updateById(Long id, ProductRequestDto dto) {

    validateProductDate(dto.getStartDate(), dto.getEndDate(), false);

    ProductEntity productEntity = productRepository.findById(id).orElseThrow();
    if (productEntity.getStatus() == ProductStatus.SOLD_OUT) {
      throw new RuntimeException("Cannot update a sold out product");
    }

    CategoryEntity categoryEntity =
        categoryRepository.findByIdAndIsActive(dto.getCategoryId(), true).orElseThrow();
    UserEntity userEntity = userRepository.findById(dto.getCustomerId()).orElseThrow();

    List<ImageEntity> currentImages = productEntity.getImages();

    if (dto.getImageIds() != null) {
      List<ImageEntity> newImages = imageRepository.findAllById(dto.getImageIds());

      if (newImages.size() != 4) {
        throw new IllegalArgumentException("Some images not found");
      }

      if (!new HashSet<>(currentImages).containsAll(newImages)
          || currentImages.size() != newImages.size()) {
        currentImages.clear();
        newImages.forEach(image -> image.setProduct(productEntity));
        currentImages.addAll(newImages);
      }
    }

    LocalDate newStartDate = dto.getStartDate();

    // Admin được phép chỉnh sửa ngày bắt đầu của các tháng trước (kể cả ngày trong quá khứ)
    // để điều chỉnh lại kỳ tính lãi và phí dịch vụ của hợp đồng.
    // Ràng buộc ngày kết thúc >= ngày bắt đầu đã được validateProductDate kiểm tra.
    productEntity.setStartDate(newStartDate);

    productEntity.setEndDate(dto.getEndDate());

    productEntity.setName(dto.getName());

    boolean alreadyLiquidated = productEntity.getStatus() == ProductStatus.LIQUIDATION;

    if (alreadyLiquidated) {
      // Sản phẩm đã đăng thanh lý: `price` là giá bán, không phải giá trị định giá.
      // dto.getPrice() là giá trị định giá mới → cập nhật vào pawnPrice.
      // `price` giữ nguyên giá đăng thanh lý để khớp với giá khách hàng đang mua.
      productEntity.setPawnPrice(dto.getPrice());
      if (productEntity.getLiquidationPrice() != null && productEntity.getLiquidationPrice() > 0) {
        productEntity.setPrice(productEntity.getLiquidationPrice());
      } else {
        productEntity.setPrice(dto.getPrice());
      }
    } else {
      productEntity.setPrice(dto.getPrice());
      if (productEntity.getPawnPrice() == null || productEntity.getPawnPrice() <= 0) {
        productEntity.setPawnPrice(dto.getPrice());
      } else if (LiquidationCalculator.isPawning(productEntity.getStatus())) {
        // Sản phẩm vẫn đang thế chấp: giá trị định giá mới phải đồng bộ với giá thế chấp gốc,
        // nếu không giá thanh lý tự động (15%) sẽ dùng giá trị định giá cũ.
        productEntity.setPawnPrice(dto.getPrice());
      }
    }
    productEntity.setDescription(dto.getDescription());
    productEntity.setStockQty(dto.getStockQty());
    productEntity.setCategory(categoryEntity);
    productEntity.setCustomer(userEntity);
    productEntity.setDailyProfit(dto.getDailyProfit());

    if (dto.getCode() != null) {
      productEntity.setCode(dto.getCode());
    }

    ProductEntity saved = productRepository.save(productEntity);
    cartItemRepository.updatePriceByProductId(id, BigDecimal.valueOf(saved.getPrice()));
    return ProductMapper.toProductResponse(saved, null);
  }

  @Transactional
  public ProductResponseDto liquidationProduct(Long id, Double liquidationPrice) {
    ProductEntity productEntity =
        productRepository
            .findById(id)
            .orElseThrow(() -> new RuntimeException("Product not found with id: " + id));

    if (productEntity.getStatus() == ProductStatus.SOLD_OUT) {
      throw new RuntimeException("Cannot liquidate a sold out product");
    }

    if (liquidationPrice == null || liquidationPrice <= 0) {
      throw new RuntimeException("Giá thanh lý phải lớn hơn 0");
    }

    // Giữ lại giá thế chấp gốc để tính Tổng tiền chuộc cho chủ thế chấp
    if (productEntity.getPawnPrice() == null || productEntity.getPawnPrice() <= 0) {
      productEntity.setPawnPrice(productEntity.getPrice());
    }

    productEntity.setStatus(ProductStatus.LIQUIDATION);
    productEntity.setLiquidationPrice(liquidationPrice);
    // Cập nhật lại giá sản phẩm theo giá đăng thanh lý
    productEntity.setPrice(liquidationPrice);

    ProductEntity updated = productRepository.save(productEntity);

    // Đồng bộ giá trong giỏ hàng với giá thanh lý mới
    cartItemRepository.updatePriceByProductId(id, BigDecimal.valueOf(liquidationPrice));

    String imageUrl = null;
    if (!updated.getImages().isEmpty()) {
      imageUrl = getImage(updated.getImages().getFirst().getFileName());
    }

    return ProductMapper.toProductResponse(updated, imageUrl);
  }

  @Transactional
  public void updateStatusIsProgress() {
    LocalDate today = LocalDate.now();

    List<ProductEntity> productEntities =
        productRepository.findAll(
            ProductRepository.findByDateAndStatus(
                "startDate", today.minusDays(2), ProductStatus.NEW));

    productEntities.forEach(productEntity -> productEntity.setStatus(ProductStatus.IN_PROGRESS));

    productRepository.saveAll(productEntities);
  }

  @Transactional
  public void updateStatusIsExpired() {
    LocalDate today = LocalDate.now();

    List<ProductEntity> productEntities =
        productRepository.findAll(
            ProductRepository.findByDateAndStatus("endDate", today, ProductStatus.IN_PROGRESS));

    productEntities.forEach(productEntity -> productEntity.setStatus(ProductStatus.EXPIRED));

    productRepository.saveAll(productEntities);
  }

  /**
   * Tự động đưa sản phẩm cầm cố quá ngày kết thúc lên trạng thái đang thanh lý.
   *
   * <p>Giá đăng thanh lý = Giá trị định giá + 15%.
   *
   * <p>Áp dụng cho mọi sản phẩm đang được khách thế chấp (NEW / IN_PROGRESS / EXPIRED) mà đã qua
   * ngày kết thúc hợp đồng.
   *
   * @return Số lượng sản phẩm đã chuyển sang trạng thái thanh lý
   */
  @Transactional
  public int autoLiquidateExpiredProducts() {
    return expiredProductLiquidationService.liquidateExpiredProducts();
  }

  private String getImage(String fileName) {
    return s3Adapter.getUrl(fileName);
  }
}
