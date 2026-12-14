package com.spring.backend.enums;

/** Loại đơn hàng — quyết định luồng xử lý khi thanh toán thành công. */
public enum OrderType {
  /** Mua sản phẩm (mua chuộc / mua thanh lý) */
  PRODUCT_PURCHASE,

  /** Gia hạn hợp đồng thế chấp — thanh toán phí gia hạn */
  CONTRACT_EXTENSION
}
