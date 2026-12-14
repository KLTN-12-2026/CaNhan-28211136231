-- Gia hạn hợp đồng thế chấp cho sản phẩm NEW.
--
-- products.extension_fee    : tổng tiền gia hạn đã phát sinh (cộng vào Tổng tiền chuộc)
-- products.extension_count : số lần khách đã gia hạn hợp đồng
--
-- Công thức mỗi lần gia hạn:
--   Tiền gia hạn = P × (r_lãi + r_phí) × số ngày gia hạn
--   với r_lãi = 0,05%/ngày, r_phí = 0,07%/ngày → hệ số chung 0,12%/ngày
ALTER TABLE products
    ADD COLUMN extension_fee DOUBLE NOT NULL DEFAULT 0,
    ADD COLUMN extension_count INTEGER NOT NULL DEFAULT 0;
