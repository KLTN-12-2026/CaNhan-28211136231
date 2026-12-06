/** Thông tin quản lý gia hạn hợp đồng thế chấp (ADMIN) */

export type ExtensionFilter = "ALL" | "EXTENDED";

export interface ExtensionManagement {
    /** Id sản phẩm được gia hạn */
    productId: number;
    /** Mã sản phẩm */
    productCode?: string;
    /** Tên sản phẩm */
    productName: string;
    /** Tên chủ thế chấp */
    customerName?: string;
    customerId?: number;
    /** Tiền gốc (giá thế chấp) */
    principal?: number;

    /** Ngày bắt đầu kỳ hạn hiện tại */
    startDate?: string;
    /** Ngày kết thúc kỳ hạn hiện tại */
    endDate?: string;

    /** Số lần đã gia hạn */
    extensionCount: number;

    /** Tổng tiền gia hạn đã thu */
    totalExtensionFee?: number;
    /** Tổng tiền chuộc hiện tại (KHÔNG bao gồm tiền gia hạn) */
    redemptionTotal?: number;

    /** Id đơn hàng thanh toán phí gia hạn gần nhất */
    lastOrderId?: number;
    /** Số ngày gia hạn của lần gần nhất */
    lastExtensionDays?: number;
    /** Trạng thái thanh toán của lần gia hạn gần nhất */
    lastPaymentStatus?: "PENDING" | "SUCCESS" | "FAILED" | "REFUNDED";
    /** Trạng thái đơn hàng gia hạn gần nhất */
    lastOrderStatus?: string;
    /** Thời điểm thanh toán thành công lần gần nhất */
    lastPaidAt?: string;

    /** Trạng thái sản phẩm */
    productStatus?: string;
}

export interface ExtensionManagementParams {
    page?: number;
    size?: number;
    filter?: ExtensionFilter;
    name?: string;
}
