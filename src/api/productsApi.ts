import { Page } from "@/type/page.type";
<<<<<<< HEAD
import { PaymentMethod } from "@/type/order.type";
import { ExtensionResult, Product, ProductCreateRequest } from "@/type/product.type";
=======
import { Product, ProductCreateRequest } from "@/type/product.type";
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
import axiosClient from "./axiosClient";

const productsApi = {
    async getAll(): Promise<Product[]> {
        const { data } = await axiosClient.get<Product[]>("/products");
        return data ?? [];
    },

    async getById(id: number): Promise<Product> {
        const { data } = await axiosClient.get<Product>(`/products/${id}`);
        if (!data) throw new Error("Product not found");
        return data;
    },

    async create(payload: ProductCreateRequest) {
        const { data } = await axiosClient.post("/products", payload);
        return data;
    },

    async update(id: number, payload: Partial<ProductCreateRequest>) {
        const { data } = await axiosClient.put(`/products/${id}`, payload);
        return data;
    },

    async delete(id: number): Promise<void> {
        await axiosClient.delete(`/products/${id}`);
    },

    async search(query: {
        page: number;
        size: number;
        name?: string;
        categoryIds?: number[];
        status?: string;
        customerId?: number;
    }): Promise<Page<Product>> {
        const { data } = await axiosClient.get<Page<Product>>("/products/search", {
            params: query
        });

        return data;
    },

<<<<<<< HEAD
    async liquidation(id: number, liquidationPrice: number): Promise<void> {
        await axiosClient.patch(`/products/${id}/liquidation`, { liquidationPrice });
    },

    /**
     * Gia hạn hợp đồng thế chấp (chỉ dành cho sản phẩm trạng thái NEW).
     * Tiền gia hạn = P × (r_lãi + r_phí) × số ngày gia hạn.
     */
    async extendContract(
        id: number,
        extensionDays: number = 30,
        paymentMethod: PaymentMethod = PaymentMethod.STRIPE
    ): Promise<ExtensionResult> {
        const { data } = await axiosClient.patch<ExtensionResult>(`/products/${id}/extension`, {
            extensionDays,
            paymentMethod
        });
        return data;
=======
    async liquidation(id: number): Promise<void> {
        await axiosClient.patch(`/products/${id}/liquidation`);
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
    },
    async getRelated(id: number, page: number = 1, size: number = 5): Promise<Page<Product>> {
        const { data } = await axiosClient.get<Page<Product>>(`/products/${id}/related`, {
            params: { page, size }
        });
        return data;
    },
    async getMyProducts(): Promise<Product[]> {
        const { data } = await axiosClient.get<Product[]>("/products/me");
        return data ?? [];
    }
};

export default productsApi;
