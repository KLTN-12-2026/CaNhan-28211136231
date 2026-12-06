import productsApi from "@/api/productsApi";
<<<<<<< HEAD
import { PaymentMethod } from "@/type/order.type";
import { Product } from "@/type/product.type";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
=======
import { Product } from "@/type/product.type";
import { useQuery } from "@tanstack/react-query";
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303

export const useProduct = (id: number) => {
    return useQuery<Product>({
        queryKey: ["product", id],
        queryFn: () => productsApi.getById(id),
        staleTime: 1000 * 60 * 5,
        retry: 1
    });
};

export const useRelatedProducts = (id: number, page: number = 1, size: number = 5) => {
    return useQuery({
        queryKey: ["related-products", id, page, size],
        queryFn: () => productsApi.getRelated(id, page, size),
        enabled: !!id,
        staleTime: 1000 * 60 * 5
    });
};

export const useGetActiveProducts = (page: number = 0, size: number = 5) => {
    return useQuery({
        queryKey: ["active-products", page, size],
        queryFn: () =>
            productsApi.search({
                page,
                size
            }),
        staleTime: 1000 * 60 * 5
    });
};
<<<<<<< HEAD

/**
 * Gia hạn hợp đồng thế chấp cho sản phẩm trạng thái NEW.
 *
 * Tiền gia hạn = P × (r_lãi + r_phí) × số ngày gia hạn (mặc định 30 ngày).
 *
 * Hàm này chỉ tạo đơn thanh toán và trả về `paymentUrl` — ngày hợp đồng chỉ được cập nhật
 * sau khi thanh toán thành công.
 */
export const useExtendContract = () => {
    const queryClient = useQueryClient();

    const mutation = useMutation({
        mutationFn: ({
            id,
            extensionDays,
            paymentMethod
        }: {
            id: number;
            extensionDays?: number;
            paymentMethod?: PaymentMethod;
        }) => productsApi.extendContract(id, extensionDays, paymentMethod),
        onSuccess: (_data, variables) => {
            // Làm mới sản phẩm, danh sách sản phẩm của tôi và giỏ hàng
            queryClient.invalidateQueries({ queryKey: ["product", variables.id] });
            queryClient.invalidateQueries({ queryKey: ["products"] });
            queryClient.invalidateQueries({ queryKey: ["my-products"] });
            queryClient.invalidateQueries({ queryKey: ["carts"] });
        }
    });

    return {
        extendContract: mutation.mutateAsync,
        isExtending: mutation.isPending
    };
};
=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
