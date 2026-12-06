import { calcActualDays, calcRedemption, isPawningStatus } from "@/lib/pawning";

/** Loại giá áp dụng */
export type PriceType = "REDEMPTION" | "LIQUIDATION" | "ORIGINAL";

/** Thông tin sản phẩm tối thiểu cần để phân giá */
export interface PriceableProduct {
    /** Giá hiện tại của sản phẩm (sau khi đăng thanh lý thì là giá đăng thanh lý) */
    price: number;
    /** Trạng thái sản phẩm */
    status?: string | null;
    /** Giá đăng thanh lý (khi status = LIQUIDATION) */
    liquidationPrice?: number | null;
    /** Id của chủ thế chấp */
    customerId?: number | null;
    /** Giá thế chấp gốc — tiền gốc dùng để tính tổng tiền chuộc */
    pawnPrice?: number | null;
    startDate?: string | null;
    endDate?: string | null;
}

/** Sản phẩm đang được đăng thanh lý */
export const isLiquidationStatus = (status?: string | null): boolean => status === "LIQUIDATION";

/**
 * Người đang đăng nhập có phải chủ thế chấp (người cầm đồ) của sản phẩm không.
 *
 * @param customerId Id chủ thế chấp của sản phẩm
 * @param currentUserId Id người đang đăng nhập
 */
export const isMortgagor = (customerId?: number | null, currentUserId?: number | null): boolean => {
    if (customerId === null || customerId === undefined) return false;
    if (currentUserId === null || currentUserId === undefined) return false;
    return Number(customerId) === Number(currentUserId);
};

/**
 * Tiền gốc dùng để tính tiền lãi / phí dịch vụ.
 *
 * Ưu tiên giá thế chấp gốc (`pawnPrice`) vì sau khi đăng thanh lý, `price` đã đổi sang giá bán.
 */
export const getPrincipal = (product: PriceableProduct): number => {
    if (product.pawnPrice !== null && product.pawnPrice !== undefined && product.pawnPrice > 0) {
        return product.pawnPrice;
    }
    return product.price;
};

/**
 * Tổng tiền chuộc của sản phẩm (Tiền gốc + Tiền lãi + Phí dịch vụ).
 *
 * Tiền gia hạn KHÔNG cộng vào Tổng tiền chuộc — khách đã thanh toán riêng khi gia hạn.
 */
export const calcRedemptionPrice = (product: PriceableProduct): number =>
    calcRedemption(getPrincipal(product), calcActualDays(product.startDate, product.endDate))
        .total;

/**
 * Đơn giá áp dụng cho người đang đăng nhập.
 *
 * - Sản phẩm đang thế chấp (NEW / IN_PROGRESS / EXPIRED): Tổng tiền chuộc.
 * - Sản phẩm đã đăng thanh lý (LIQUIDATION): luôn dùng giá đăng thanh lý.
 * - Các trạng thái khác: giá gốc.
 */
export const getProductPrice = (
    product: PriceableProduct,
    currentUserId?: number | null
): number => {
    if (isLiquidationStatus(product.status)) {
        if (product.liquidationPrice !== null && product.liquidationPrice !== undefined) {
            return product.liquidationPrice;
        }
        return product.price;
    }

    if (isPawningStatus(product.status)) {
        return calcRedemptionPrice(product);
    }

    return product.price;
};

/**
 * Nhãn của đơn giá vừa tính — dùng để hiển thị tag giải thích.
 */
export const getProductPriceType = (
    product: PriceableProduct,
    currentUserId?: number | null
): PriceType => {
    if (isLiquidationStatus(product.status)) {
        return "LIQUIDATION";
    }
    if (isPawningStatus(product.status)) {
        return "REDEMPTION";
    }
    return "ORIGINAL";
};

/** Nhãn tiếng Việt của loại giá */
export const PRICE_TYPE_LABEL: Record<PriceType, string> = {
    REDEMPTION: "Tổng tiền chuộc",
    LIQUIDATION: "Giá đăng thanh lý",
    ORIGINAL: "Giá gốc"
};

/**
 * Font chữ dùng thống nhất cho mọi mức giá (Times New Roman).
 *
 * <p>Dùng chung để giá hiển thị đồng nhất trên trang chi tiết, danh sách sản phẩm, giỏ hàng và
 * checkout.
 */
export const PRICE_FONT_FAMILY = '"Times New Roman", Times, serif';
