package com.spring.backend.adapter.bank;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Tạo URL ảnh mã QR ngân hàng theo chuẩn VietQR.
 *
 * <p>Cấu trúc URL: {@code
 * {base}/{bankCode}-{accountNumber}-{template}.jpg?amount={amount}&addInfo={transferContent}&accountName={accountName}}
 *
 * <p>Quan trọng: phải dùng định dạng query parameter ({@code ?amount=&addInfo=}) chứ không phải
 * định dạng đường dẫn ({@code -amount-content}). VietQR chỉ nhúng số tiền vào mã QR (EMVCo tag 54)
 * và nội dung chuyển khoản (EMVCo tag 62) khi nhận qua query parameter. Với định dạng đường dẫn, mã
 * QR sinh ra chỉ chứa thông tin người nhận — ứng dụng ngân hàng sẽ không tự động điền số tiền và
 * nội dung chuyển khoản.
 *
 * <p>Template {@code compact2} hiển thị logo ngân hàng, số tài khoản và số tiền — thuận tiện cho
 * khách quét và đối soát.
 */
public final class BankQrCodeBuilder {

  /** Mẫu QR gọn — có logo ngân hàng, số tài khoản và số tiền */
  public static final String TEMPLATE_COMPACT2 = "compact2";

  private BankQrCodeBuilder() {}

  /**
   * Tạo URL ảnh mã QR.
   *
   * @param properties cấu hình tài khoản nhận tiền
   * @param amount số tiền cần chuyển (VND) — có thể null nếu khách tự nhập
   * @param transferContent nội dung chuyển khoản (mã đơn hàng) — dùng để đối soát
   * @return URL ảnh QR
   */
  public static String buildQrImageUrl(
      BankQrProperties properties, Long amount, String transferContent) {
    StringBuilder url = new StringBuilder(properties.getImageBaseUrl().replaceAll("/+$", ""));
    url.append("/")
        .append(encode(properties.getBankCode()))
        .append("-")
        .append(encode(properties.getAccountNumber()))
        .append("-")
        .append(TEMPLATE_COMPACT2)
        .append(".jpg");

    StringBuilder query = new StringBuilder();
    if (amount != null && amount > 0) {
      appendParam(query, "amount", String.valueOf(amount));
    }
    if (transferContent != null && !transferContent.isBlank()) {
      appendParam(query, "addInfo", transferContent);
    }
    if (properties.getAccountName() != null && !properties.getAccountName().isBlank()) {
      appendParam(query, "accountName", properties.getAccountName());
    }

    if (!query.isEmpty()) {
      url.append("?").append(query);
    }
    return url.toString();
  }

  /** URL ảnh QR không kèm số tiền — dùng khi khách tự nhập số tiền trên app ngân hàng. */
  public static String buildQrImageUrl(BankQrProperties properties, String transferContent) {
    return buildQrImageUrl(properties, null, transferContent);
  }

  /**
   * Chuẩn hoá nội dung chuyển khoản để đối soát.
   *
   * <p>Giữ chữ in hoa và số, bỏ khoảng trắng — giúp so khớp với nội dung thực tế trên sao kê ngân
   * hàng.
   */
  public static String normalizeTransferContent(String content) {
    if (content == null) {
      return "";
    }
    return content.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
  }

  private static void appendParam(StringBuilder query, String key, String value) {
    if (query.length() > 0) {
      query.append("&");
    }
    query.append(key).append("=").append(encode(value));
  }

  private static String encode(String value) {
    if (value == null || value.isBlank()) {
      return "";
    }
    return URLEncoder.encode(value, StandardCharsets.UTF_8);
  }
}
