import axiosClient from "./axiosClient";
import { BankQrInfo } from "@/type/order.type";

/** API thanh toán QR ngân hàng (VietQR). */
const bankQrApi = {
    /** Lấy mã QR thanh toán cho một đơn hàng */
    getQrCode: async (orderId: number): Promise<BankQrInfo> => {
        const url = `/payment/bank-qr/${orderId}`;
        const res = await axiosClient.get<BankQrInfo>(url);
        return (res as any).data || res;
    },

    /** Đối soát thủ công — khách bấm nút "Tôi đã thanh toán" */
    reconcile: async (orderId: number): Promise<void> => {
        const url = `/payment/bank-qr/${orderId}/reconcile`;
        await axiosClient.post(url);
    }
};

export default bankQrApi;
