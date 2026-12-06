import { UserProfile } from "@/type/user.type";
import axiosClient from "./axiosClient";

const usersApi = {
    async getAll(): Promise<UserProfile[]> {
        const { data } = await axiosClient.get<any[]>("/users");

        return (data ?? []).map((u) => ({
            ...u,
            cardId: u.cardId || ""
        }));
    },

    async getById(id: number): Promise<UserProfile> {
        const { data } = await axiosClient.get<any>(`/users/${id}`);
        if (!data) throw new Error("User not found");

        return {
            ...data,
            cardId: data.cardId || ""
        };
    },

    async uploadAvatar(file: File): Promise<any> {
        const formData = new FormData();
        formData.append("file", file);

        const { data } = await axiosClient.post<any>("/users/avatar", formData, {
            headers: { "Content-Type": "multipart/form-data" }
        });

        return data;
    },

    update: async (id: number, payload: any) => {
        const newPayload = {
            ...payload,
            cardId: payload.cardId || ""
        };

        return axiosClient.put(`/users/${id}`, newPayload);
    },

<<<<<<< HEAD
    /** Đặt lại mật khẩu cho khách hàng (ADMIN) */
    resetPassword: async (id: number, password: string) => {
        return axiosClient.put(`/users/${id}/password`, { password });
    },

    /** Đổi mật khẩu của người dùng đang đăng nhập */
    changeMyPassword: async (currentPassword: string, newPassword: string) => {
        return axiosClient.put<UserProfile>("/users/me/password", {
            currentPassword,
            newPassword
        });
    },

=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
    delete: async (id: number) => {
        return axiosClient.delete(`/users/${id}`);
    }
};

export default usersApi;
