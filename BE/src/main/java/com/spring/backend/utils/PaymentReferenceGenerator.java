package com.spring.backend.utils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Sinh mã nội dung chuyển khoản cho thanh toán QR ngân hàng.
 *
 * <p>Định dạng: {@code DH<yyMMdd><random 6 chữ số>} — ví dụ {@code DH241126483920}.
 *
 * <p>Mã này được nhúng vào nội dung chuyển khoản và dùng để đối soát giao dịch với đơn hàng.
 */
public final class PaymentReferenceGenerator {

  /** Tiền tố mã nội dung chuyển khoản */
  public static final String REFERENCE_PREFIX = "DH";

  private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyMMdd");

  private static final int RANDOM_LENGTH = 6;

  private PaymentReferenceGenerator() {}

  /**
   * Sinh mã nội dung chuyển khoản mới.
   *
   * @return mã dạng {@code DH241126483920}
   */
  public static String generate() {
    return REFERENCE_PREFIX + LocalDateTime.now().format(DATE_FORMAT) + randomDigits();
  }

  private static String randomDigits() {
    StringBuilder sb = new StringBuilder(RANDOM_LENGTH);
    ThreadLocalRandom random = ThreadLocalRandom.current();
    for (int i = 0; i < RANDOM_LENGTH; i++) {
      sb.append(random.nextInt(10));
    }
    return sb.toString();
  }
}
