export interface CartItem {
    cartItemId: number;
    productId: number;
    oldPrice: number | null;
    images: string[];
    category: string;
    image: string;
    id: number;
    name: string;
    price: number;
<<<<<<< HEAD

    /** Tổng tiền chuộc (P + tiền lãi + phí dịch vụ) — null nếu sản phẩm không còn hiệu lực tính lãi */
    redemptionPrice?: number | null;

    /** Giá đăng thanh lý — người mua không phải chủ thế chấp sẽ mua với giá này */
    liquidationPrice?: number | null;

    /** Đơn giá áp dụng cho người đang đăng nhập (do backend tính sẵn) */
    effectivePrice?: number | null;

    /** Nhãn đơn giá: REDEMPTION (giá chuộc) / LIQUIDATION (giá thanh lý) / ORIGINAL (giá gốc) */
    priceType?: "REDEMPTION" | "LIQUIDATION" | "ORIGINAL" | null;

    /** Id của chủ thế chấp — người này mua lại với giá chuộc */
    customerId?: number | null;

    /** Giá thế chấp gốc — tiền gốc dùng để tính tổng tiền chuộc */
    pawnPrice?: number | null;

    /** Tổng tiền gia hạn đã phát sinh — đã cộng vào Tổng tiền chuộc */
    extensionFee?: number | null;

    /** Số lần khách đã gia hạn hợp đồng */
    extensionCount?: number | null;

=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
    description?: string;
    quantity: number;
    startDate: string;
    endDate: string;
    type: string;
    productName?: string;
    status?: string;
<<<<<<< HEAD

    /** Trạng thái của sản phẩm (NEW / IN_PROGRESS / EXPIRED / LIQUIDATION / SOLD_OUT) */
    productStatus?: string;
=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
    isActived?: boolean;
}

export interface AddToCartRequest {
    productId: number;
    quantity: number;
}

export interface UpdateCartRequest {
    productId: number;
    quantity: number;
}
