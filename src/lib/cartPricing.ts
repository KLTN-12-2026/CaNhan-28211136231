import { calcActualDays, calcRedemption, isPawningStatus } from "@/lib/pawning";
import { getProductPrice, getProductPriceType, PriceType } from "@/lib/pricing";
import { CartItem } from "@/type/cart.type";

/**
 * Giá áp dụng cho một mục trong giỏ hàng / checkout.
 *
 * - Sản phẩm đang thế chấp (NEW / IN_PROGRESS / EXPIRED): dùng Tổng tiền chuộc
 *   = Tiền gốc + Tiền lãi + Phí dịch vụ.
 * - Sản phẩm đang thanh lý (LIQUIDATION):
 *   - Chủ thế chấp mua lại với Tổng tiền chuộc.
 *   - Người khác mua với Giá đăng thanh lý.
 * - Các trạng thái khác: dùng giá gốc.
 *
 * Ưu tiên giá trị `effectivePrice` do backend tính sẵn; nếu không có thì tính lại tại client
 * để dữ liệu cũ vẫn hiển thị đúng.
 */
export const getEffectivePrice = (item: CartItem, currentUserId?: number | null): number => {
    // Backend đã tính sẵn đơn giá theo vai trò người mua → ưu tiên dùng giá này
    if (item.effectivePrice !== null && item.effectivePrice !== undefined) {
        return item.effectivePrice;
    }

    // Sản phẩm đang thế chấp: dùng tổng tiền chuộc do backend tính sẵn
    if (isPawningStatus(item.productStatus)) {
        if (item.redemptionPrice !== null && item.redemptionPrice !== undefined) {
            return item.redemptionPrice;
        }
        return calcRedemption(item.price, calcActualDays(item.startDate, item.endDate)).total;
    }

    return getProductPrice(
        {
            price: item.price,
            status: item.productStatus,
            liquidationPrice: item.liquidationPrice,
            customerId: item.customerId,
            pawnPrice: item.pawnPrice,
            startDate: item.startDate,
            endDate: item.endDate
        },
        currentUserId
    );
};

/** Nhãn của đơn giá đang áp dụng cho mục giỏ hàng. */
export const getEffectivePriceType = (item: CartItem, currentUserId?: number | null): PriceType => {
    if (item.priceType) {
        return item.priceType;
    }
    if (isPawningStatus(item.productStatus)) {
        return "REDEMPTION";
    }
    return getProductPriceType(
        {
            price: item.price,
            status: item.productStatus,
            liquidationPrice: item.liquidationPrice,
            customerId: item.customerId,
            pawnPrice: item.pawnPrice,
            startDate: item.startDate,
            endDate: item.endDate
        },
        currentUserId
    );
};

/** Tổng tiền của danh sách mục đã chọn (đã nhân số lượng). */
export const sumEffectivePrice = (items: CartItem[], currentUserId?: number | null): number =>
    items.reduce(
        (sum, item) => sum + getEffectivePrice(item, currentUserId) * (item.quantity || 0),
        0
    );
