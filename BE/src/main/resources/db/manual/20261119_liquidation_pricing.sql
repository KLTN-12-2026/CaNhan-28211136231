-- Existing MySQL databases: add columns for liquidation pricing.
--
-- products.liquidation_price : giá đăng thanh lý (giá bán cho khách hàng khác)
-- products.pawn_price        : giá thế chấp gốc (tiền gốc để tính tổng tiền chuộc)
--
-- Ghi chú: dữ liệu cũ được sao lưu từ price trước khi cập nhật giá sản phẩm,
-- nhờ đó công thức tính tổng tiền chuộc vẫn đúng sau khi đăng thanh lý.
ALTER TABLE products
    ADD COLUMN liquidation_price DOUBLE NULL DEFAULT NULL,
    ADD COLUMN pawn_price DOUBLE NULL DEFAULT NULL;

UPDATE products
SET pawn_price = price
WHERE pawn_price IS NULL;
