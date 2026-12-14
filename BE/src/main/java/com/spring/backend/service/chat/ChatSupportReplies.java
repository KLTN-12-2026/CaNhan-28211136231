package com.spring.backend.service.chat;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Set;

public final class ChatSupportReplies {
  private ChatSupportReplies() {}

  public static String forMessage(String message) {
    String text =
        Normalizer.normalize(message, Normalizer.Form.NFD)
            .replaceAll("\\p{M}", "")
            .replace('đ', 'd')
            .replace('Đ', 'D')
            .toLowerCase(Locale.ROOT)
            .replaceAll("[^a-z0-9\\s]", " ")
            .trim()
            .replaceAll("\\s+", " ");
    if (Set.of("chao", "chao b", "chao ban", "xin chao", "hello", "hi", "alo").contains(text)) {
      return "Xin chào! Tôi có thể hướng dẫn mua hàng, thanh toán, xem đơn hàng và cập nhật hồ sơ. Bạn cần hỗ trợ việc nào?";
    }
    if (Set.of(
            "ho tro",
            "help",
            "tro giup",
            "giup toi",
            "huong dan",
            "ban giup duoc gi",
            "ban co the lam gi")
        .contains(text)) {
      return "Tôi có thể hướng dẫn bạn mua hàng, thanh toán, xem đơn hàng và cập nhật thông tin cá nhân. "
          + "Để mua hàng: chọn sản phẩm, thêm vào giỏ hàng, kiểm tra thông tin đơn rồi tiến hành thanh toán. "
          + "Bạn đang cần hỗ trợ ở bước nào?";
    }
    if (Set.of(
            "huong dan mua hang",
            "huong dan dat hang",
            "huong dan quy trinh dat hang",
            "cach dat hang",
            "cach mua hang")
        .contains(text)) {
      return "Để đặt hàng: chọn sản phẩm muốn mua, thêm vào giỏ hàng, kiểm tra số lượng và thông tin nhận hàng, "
          + "sau đó tiến hành thanh toán. Sau khi đặt hàng, bạn có thể xem tiến độ trong mục đơn hàng của mình.";
    }
    return null;
  }
}
