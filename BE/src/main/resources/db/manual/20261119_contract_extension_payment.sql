-- Gia hạn hợp đồng thế chấp qua thanh toán.
--
-- Đơn gia hạn hợp đồng được lưu như một order thông thường với order_type = CONTRACT_EXTENSION.
-- Chỉ khi thanh toán THÀNH CÔNG thì ngày bắt đầu / ngày kết thúc của sản phẩm mới được cập nhật:
--   ngày bắt đầu mới = previous_end_date  (xoá lãi + phí dịch vụ của kỳ cũ)
--   ngày kết thúc mới = previous_end_date + extension_days
--
-- Lưu ý: Tiền gia hạn KHÔNG cộng vào Tổng tiền chuộc (đã thanh toán riêng).

-- 1. Cột order_type trên bảng orders
ALTER TABLE orders
    ADD COLUMN order_type VARCHAR(30) NOT NULL DEFAULT 'PRODUCT_PURCHASE';

-- 2. Các cột mô tả lần gia hạn (chỉ dùng cho order_type = CONTRACT_EXTENSION)
ALTER TABLE orders
    ADD COLUMN extension_product_id BIGINT,
    ADD COLUMN extension_days INTEGER,
    ADD COLUMN previous_start_date DATE,
    ADD COLUMN previous_end_date DATE,
    ADD COLUMN extension_applied BOOLEAN NOT NULL DEFAULT FALSE;

-- 3. Khóa ngoại tới products
ALTER TABLE orders
    ADD CONSTRAINT fk_orders_extension_product
        FOREIGN KEY (extension_product_id) REFERENCES products (id);

-- 4. Index hỗ trợ tra cứu đơn gia hạn theo sản phẩm
CREATE INDEX idx_order_extension_product ON orders (extension_product_id);

-- 5. Đơn gia hạn không giao hàng → cho phép shipping_* để trống
--    (đơn mua sản phẩm vẫn được validate ở tầng DTO)
ALTER TABLE orders
    ALTER COLUMN shipping_name DROP NOT NULL,
    ALTER COLUMN shipping_phone DROP NOT NULL,
    ALTER COLUMN shipping_address DROP NOT NULL;
