export enum PaymentMethod {
    STRIPE = "STRIPE",
<<<<<<< HEAD
    /** Thanh toán qua QR ngân hàng (VietQR) — khách quét mã và chuyển khoản trực tiếp */
    BANK_QR = "BANK_QR",
=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
    COD = "COD"
}

export enum OrderStatus {
    PENDING = "PENDING",
    CONFIRMED = "CONFIRMED",
    SHIPPING = "SHIPPING",
    DELIVERED = "DELIVERED",
    CANCELLED = "CANCELLED",
    FAILED = "FAILED",
    // Keep older ones for backward compatibility if needed by other components temporarily
    PAID = "PAID",
    COMPLETED = "COMPLETED"
}

export interface CheckoutRequest {
    cartItemIds: number[];
    shippingName: string;
    shippingPhone: string;
    shippingAddress: string;
    note?: string;
    paymentMethod: PaymentMethod;
}

export interface CheckoutResponse {
    orderId: number;
    paymentUrl?: string;
    totalAmount: number;
    status: OrderStatus;
    message?: string;
}

export interface OrderStatusResponse {
    orderId: number;
<<<<<<< HEAD
    /** Trạng thái đơn hàng */
    orderStatus: OrderStatus;
    /** Trạng thái thanh toán */
    paymentStatus: "PENDING" | "SUCCESS" | "FAILED" | "REFUNDED";
}

/** Thông tin mã QR ngân hàng để khách quét và chuyển khoản */
export interface BankQrInfo {
    orderId: number;
    /** URL ảnh mã QR */
    qrImageUrl: string;
    /** Số tài khoản nhận tiền */
    accountNumber: string;
    /** Tên chủ tài khoản */
    accountName: string;
    /** Mã ngân hàng (theo mã SWIFT) */
    bankCode: string;
    /** Số tiền cần chuyển */
    amount: number;
    /** Nội dung chuyển khoản — dùng để đối soát */
    transferContent: string;
=======
    status: OrderStatus;
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
}

export interface OrderItemResponse {
    id: number;
    productId: number;
    productName: string;
    productImage: string;
    price: number;
    quantity: number;
}

export interface OrderDetailResponse {
    id: number;
    orderId?: number;
    orderCode: string;
    totalAmount: number;
    status: OrderStatus;
    orderStatus?: OrderStatus;
    shippingName: string;
    shippingPhone: string;
    shippingAddress: string;
    note?: string;
    paymentMethod: PaymentMethod;
    createdAt: string;
    items: OrderItemResponse[];
}

export interface PaginatedOrderResponse {
    data: OrderDetailResponse[];
    totalPages: number;
    totalElements: number;
    currentPage: number;
}

export interface OrderParams {
    page?: number;
    size?: number;
    status?: OrderStatus;
    orderId?: number;
    orderStatus?: OrderStatus; // Backup param name
}
