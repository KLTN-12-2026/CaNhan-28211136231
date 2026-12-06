<<<<<<< HEAD
import { ForgotPasswordPayload, ForgotPasswordResponse, LoginPayload, LoginResponse, RegisterPayload, UserProfile } from "@/type/user.type";
=======
import { LoginPayload, LoginResponse, UserProfile } from "@/type/user.type";
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
import axiosClient, { axiosRefresh } from "./axiosClient";

const authApi = {
    login: async (payload: LoginPayload): Promise<LoginResponse> => {
        const res = await axiosClient.post<LoginResponse>("/auth/token", payload);
        return res.data;
    },

<<<<<<< HEAD
    /**
     * Quên mật khẩu — gửi mật khẩu mới tới email của khách hàng.
     */
    forgotPassword: async (payload: ForgotPasswordPayload): Promise<ForgotPasswordResponse> => {
        const { data } = await axiosClient.post<ForgotPasswordResponse>("/auth/forgot-password", payload);
        return data;
    },

    register: async (payload: RegisterPayload): Promise<{ username: string; message: string }> => {
        const { data } = await axiosClient.post<{ username: string; message: string }>("/auth/register", payload);
        return data;
    },

=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
    logout: async (): Promise<void> => {
        await axiosClient.post("/auth/logout");
    },

    getProfile: async (): Promise<UserProfile> => {
        const res = await axiosClient.get<UserProfile>("/users/me");
        return res.data;
    },

    updateProfile: async (payload: Partial<UserProfile>): Promise<UserProfile> => {
        const { data } = await axiosClient.put<UserProfile>("/users/me", payload);
        return data;
    },

    refreshToken: async (refreshToken: string): Promise<{ accessToken: string; refreshToken?: string }> => {
        const res = await axiosRefresh.post<{ accessToken: string; refreshToken?: string }>(
            "/auth/refresh-token",
            { refreshToken },
            { headers: { "Content-Type": "application/json" } }
        );
        return res.data;
    }
};

export default authApi;
