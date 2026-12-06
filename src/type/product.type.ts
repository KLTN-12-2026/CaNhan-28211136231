export interface Category {
    id: number;
    name: string;
}

export interface Product {
    id: number;
    code: string;

    name: string;
    price: number;

    image?: string;
    images?: {
        id: number;
        url: string;
    }[];

    description?: string;

    stockQty: number;
    availableQty?: number;

    startDate: string;
    endDate: string;

    status?: string;
    isActived?: boolean;

    dailyProfit?: number;

<<<<<<< HEAD
    /** Giá bán dự kiến khi sản phẩm được đăng thanh lý */
    liquidationPrice?: number | null;

    /** Id của chủ thế chấp (người cầm đồ) — chủ mua lại với giá chuộc */
    customerId?: number | null;

    /** Giá thế chấp gốc — tiền gốc dùng để tính tổng tiền chuộc sau khi đăng thanh lý */
    pawnPrice?: number | null;

    /** Tổng tiền gia hạn đã phát sinh — cộng vào Tổng tiền chuộc */
    extensionFee?: number | null;

    /** Số lần khách đã gia hạn hợp đồng */
    extensionCount?: number | null;

    category?: Category;
}

/** Kết quả gia hạn hợp đồng thế chấp */
/**
 * Kết quả gia hạn hợp đồng thế chấp.
 *
 * Gia hạn chỉ được áp dụng sau khi thanh toán phí gia hạn thành công.
 */
export interface ExtensionResult {
    productId: number;
    /** Ngày kết thúc hợp đồng hiện tại (trước khi áp dụng gia hạn) */
    endDate: string;
    extensionDays: number;
    /** Tiền gia hạn của lần gia hạn này — số tiền khách phải thanh toán */
    extensionFee: number;
    totalExtensionFee: number;
    extensionCount: number;
    /** Tổng tiền chuộc (KHÔNG bao gồm tiền gia hạn) */
    redemptionTotal: number;
    /** Id đơn hàng thanh toán phí gia hạn */
    orderId?: number;
    /** Link thanh toán — khách được chuyển tới đây sau khi xác nhận */
    paymentUrl?: string;
}

=======
    category?: Category;
}

>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
export interface ProductCreateRequest {
    name: string;
    price: number;

    startDate: string;
    endDate: string;

    categoryId: number;

<<<<<<< HEAD
    /** Mã hợp đồng / số seri — được sinh tự động khi tạo mới (không bắt buộc gửi lên) */
    code?: string;
=======
    code: string;
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
    customerId: number;

    dailyProfit: number;
    stockQty: number;

    description: string;

    imageIds: number[];
}
