export type LoginPayload = {
    username: string;
    password: string;
};

<<<<<<< HEAD
/** Yêu cầu quên mật khẩu — hệ thống gửi mật khẩu mới về email */
export type ForgotPasswordPayload = {
    email: string;
};

export type ForgotPasswordResponse = {
    message: string;
    /** Chỉ có khi hệ thống chưa cấu hình dịch vụ gửi email (môi trường local) */
    newPassword?: string | null;
};

export type RegisterPayload = {
    name: string;
    cardId: string;
    birthDate: string;
    gender: string;
    address: string;
    email: string;
    phone: string;
    password: string;
};

=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
export type LoginResponse = {
    accessToken: string;
    refreshToken: string;
    user: UserProfile;
};

export type UserProfile = {
<<<<<<< HEAD
    id: number;
=======
    id: string;
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
    name: string;
    email: string;
    role: string;
    avatarUrl?: string;
    avatar?: string;
    phone: string;
    address: string;
    gender?: string;
    cardId: string;
    age?: number;
<<<<<<< HEAD
    /** Mật khẩu — chỉ dùng khi ADMIN đặt lại mật khẩu cho khách hàng */
    password?: string;
    /** Khách hàng đã có mật khẩu hay chưa */
    hasPassword?: boolean;
=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
};

export type UserRole = UserProfile["role"];
