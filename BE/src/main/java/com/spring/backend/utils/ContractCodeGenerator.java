package com.spring.backend.utils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Sinh mã hợp đồng / số seri tự động cho sản phẩm.
 *
 * <p>Định dạng: {@code P-<MMDDyy><random 6 chữ số>} — ví dụ {@code P-201126483920}.
 *
 * <p>Mã được sinh tự động khi admin tạo hợp đồng mới nên không còn cần nhập tay. Phần "Số seri"
 * (serial / IMEI của thiết bị) vẫn là thông tin do người dùng nhập nếu cần — vì vậy khi sửa hợp
 * đồng, mã hợp đồng đã sinh sẽ được giữ nguyên.
 */
public final class ContractCodeGenerator {

  /** Tiền tố của mã hợp đồng */
  public static final String CODE_PREFIX = "P-";

  private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyMMdd");

  /** Số chữ số ngẫu nhiên nối sau phần ngày */
  private static final int RANDOM_LENGTH = 6;

  private ContractCodeGenerator() {}

  /**
   * Sinh mã hợp đồng mới.
   *
   * @return mã dạng {@code P-201126483920}
   */
  public static String generate() {
    return CODE_PREFIX + LocalDateTime.now().format(DATE_FORMAT) + randomDigits();
  }

  /** Chuỗi chữ số ngẫu nhiên có độ dài cố định. */
  private static String randomDigits() {
    StringBuilder sb = new StringBuilder(RANDOM_LENGTH);
    ThreadLocalRandom random = ThreadLocalRandom.current();
    for (int i = 0; i < RANDOM_LENGTH; i++) {
      sb.append(random.nextInt(10));
    }
    return sb.toString();
  }
}
