import extensionApi from "@/api/extensionApi";
import { ExtensionManagementParams } from "@/type/extension.type";
import { useQuery } from "@tanstack/react-query";

/**
 * Danh sách quản lý gia hạn hợp đồng (ADMIN).
 *
 * @param params Bộ lọc: trang, kích thước, loại lọc (ALL / EXTENDED), từ khoá
 */
export const useExtensionManagement = (params?: ExtensionManagementParams) => {
    return useQuery({
        queryKey: ["extensions", params],
        queryFn: () => extensionApi.getExtensionManagement(params),
        enabled: true,
        staleTime: 1000 * 30
    });
};

/** Lịch sử gia hạn của một sản phẩm (ADMIN). */
export const useProductExtensionHistory = (productId: number | null) => {
    return useQuery({
        queryKey: ["extensions", "product", productId],
        queryFn: () => extensionApi.getProductExtensionHistory(productId as number),
        enabled: !!productId
    });
};
