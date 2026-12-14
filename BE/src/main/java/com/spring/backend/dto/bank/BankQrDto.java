package com.spring.backend.dto.bank;

import lombok.Builder;
import lombok.Data;

/** Thông tin mã QR ngân hàng để hiển thị cho khách hàng quét và chuyển khoản. */
@Data
@Builder
public class BankQrDto {

  /** Id đơn hàng cần thanh toán */
  private Long orderId;

  /** URL ảnh mã QR */
  private String qrImageUrl;

  /** Số tài khoản nhận tiền */
  private String accountNumber;

  /** Tên chủ tài khoản */
  private String accountName;

  /** Mã ngân hàng (theo mã SWIFT) */
  private String bankCode;

  /** Số tiền cần chuyển */
  private Long amount;

  /** Nội dung chuyển khoản — dùng để đối soát */
  private String transferContent;
}
