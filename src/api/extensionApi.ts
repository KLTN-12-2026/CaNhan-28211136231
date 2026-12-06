import { ExtensionManagement } from "@/type/extension.type";
import axiosClient from "./axiosClient";

const extensionApi = {
    /** Danh sách quản lý gia hạn (ADMIN) */
    getExtensionManagement: async (params?: {
        page?: number;
        size?: number;
        filter?: "ALL" | "EXTENDED";
        name?: string;
    }): Promise<{ data: ExtensionManagement[]; totalElements: number; totalPages: number; currentPage: number }> => {
        const url = "/extensions";
        const res = await axiosClient.get(url, { params });
        return (res as any).data || res;
    },

    /** Lịch sử gia hạn của một sản phẩm (ADMIN) */
    getProductExtensionHistory: async (productId: number): Promise<ExtensionManagement[]> => {
        const url = `/extensions/product/${productId}`;
        const res = await axiosClient.get<ExtensionManagement[]>(url);
        return (res as any).data || res;
    }
};

export default extensionApi;
