package com.spring.backend.adapter.bank;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Cấu hình thanh toán QR ngân hàng.
 *
 * <p>Các giá trị được đọc từ {@code bank-qr.*} trong application.yml (có thể ghi đè bằng biến môi
 * trường).
 */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "bank-qr")
public class BankQrProperties {

  /** Số tài khoản nhận tiền */
  private String accountNumber = "";

  /** Tên chủ tài khoản hiển thị trên mã QR */
  private String accountName = "";

  /** Mã ngân hàng theo mã SWIFT — 970436 = Vietcombank, 970416 = ACB */
  private String bankCode = "970436";

  /** Base URL tạo ảnh QR */
  private String imageBaseUrl = "https://img.vietqr.io/image";

  /** Token API đối soát giao dịch của Thuê API Bank */
  private String thueApiToken = "";

  /** Phiên bản API lịch sử giao dịch: v1 | v2 | v3 */
  private String thueApiVersion = "v2";

  /** Base URL của Thuê API Bank */
  private String thueApiBaseUrl = "https://thueapibank.vn";

  /**
   * Kiểm tra cấu hình có đủ để tạo mã QR không.
   *
   * @return true nếu đã có số tài khoản và tên chủ tài khoản
   */
  public boolean isConfigured() {
    return accountNumber != null
        && !accountNumber.isBlank()
        && accountName != null
        && !accountName.isBlank();
  }
}
