-- Sửa dữ liệu cột orders.order_type bị gán nhầm.
--
-- Vấn đề: khi cột order_type được thêm vào bảng orders, các đơn hàng MUA SẢN PHẨM
-- (PRODUCT_PURCHASE) đã bị gán nhầm thành CONTRACT_EXTENSION. Hậu quả:
--   - Báo cáo "Tiền gia hạn đã thu" trên dashboard hiển thị sai (bằng tổng doanh thu)
--   - Bảng "Quản lý gia hạn" liệt kê nhầm đơn mua sản phẩm
--
-- Cách xác định đơn gia hạn hợp đồng: có extension_product_id (trỏ tới sản phẩm được gia hạn).
-- Đơn mua sản phẩm thì extension_product_id luôn NULL.
--
-- LƯU Ý: Chỉ chạy script này MỘT LẦN.

UPDATE orders
SET order_type = 'PRODUCT_PURCHASE'
WHERE order_type = 'CONTRACT_EXTENSION'
  AND extension_product_id IS NULL;

-- Kiểm tra kết quả
SELECT order_type, COUNT(*) AS total
FROM orders
GROUP BY order_type;
