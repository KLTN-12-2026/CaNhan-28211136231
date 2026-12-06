import { CartItem } from "@/type/cart.type";
import axiosClient from "./axiosClient";

<<<<<<< HEAD
/** Phản hồi giỏ hàng từ backend: { id, customerId, items[] } */
export interface CartResponse {
    id: number;
    customerId: number;
    items: CartItem[];
}

const cartApi = {
    async getMyCart(): Promise<CartResponse | null> {
        const { data } = await axiosClient.get<CartResponse>("/carts");
        return data ?? null;
=======
const cartApi = {
    async getMyCart(): Promise<CartItem[]> {
        const { data } = await axiosClient.get("/carts");
        return data;
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
    },

    async addToCart(payload: { productId: number; quantity: number }) {
        const { data } = await axiosClient.post("/carts", payload);
        return data;
    },

    async removeItem(productIds: number[]): Promise<void> {
        await axiosClient.delete("/carts", { data: productIds });
    }
};

export default cartApi;
