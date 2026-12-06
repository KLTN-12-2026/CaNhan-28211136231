import authApi from "@/api/authApi";
import usersApi from "@/api/usersApi";
import { UserProfile } from "@/type/user.type";
import { act, fireEvent, render, screen, waitFor } from "@testing-library/react";
import React from "react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import MyProfilePage from "../MyProfilePage";

vi.mock("@/api/authApi", () => ({
    default: {
        getProfile: vi.fn(),
        updateProfile: vi.fn()
    }
}));

vi.mock("@/api/usersApi", () => ({
    default: {
        changeMyPassword: vi.fn()
    }
}));

vi.mock("@/api/filesApi", () => ({
    default: {
        upload: vi.fn()
    }
}));

const mockProfile: UserProfile = {
    id: 1,
    name: "Nguyễn Văn A",
    email: "khach@example.com",
    role: "CUSTOMER",
    phone: "0912345678",
    address: "Số 1, Hà Nội",
    cardId: "012345678901"
};

describe("MyProfilePage — Đổi mật khẩu", () => {
    beforeEach(() => {
        vi.clearAllMocks();
        vi.mocked(authApi.getProfile).mockResolvedValue(mockProfile);
    });

    const renderPage = () => render(<MyProfilePage />);

    it("hiển thị form đổi mật khẩu", async () => {
        renderPage();

        await waitFor(() => {
            expect(screen.getByRole("heading", { name: "Đổi mật khẩu" })).toBeInTheDocument();
        });

        expect(screen.getByLabelText("Mật khẩu hiện tại")).toBeInTheDocument();
        expect(screen.getByLabelText("Mật khẩu mới")).toBeInTheDocument();
        expect(screen.getByLabelText("Xác nhận mật khẩu mới")).toBeInTheDocument();
        expect(screen.getByRole("button", { name: /Đổi mật khẩu/i })).toBeInTheDocument();
    }, 20000);

    it("yêu cầu mật khẩu mới tối thiểu 8 ký tự", async () => {
        renderPage();

        await waitFor(() => {
            expect(screen.getByRole("heading", { name: "Đổi mật khẩu" })).toBeInTheDocument();
        });

        fireEvent.change(screen.getByLabelText("Mật khẩu hiện tại"), {
            target: { value: "old-password" }
        });
        fireEvent.change(screen.getByLabelText("Mật khẩu mới"), {
            target: { value: "abc" }
        });
        fireEvent.change(screen.getByLabelText("Xác nhận mật khẩu mới"), {
            target: { value: "abc" }
        });

        await act(async () => {
            fireEvent.click(screen.getByRole("button", { name: /Đổi mật khẩu/i }));
        });

        await waitFor(() => {
            expect(screen.getByText(/Mật khẩu mới tối thiểu 8 ký tự/i)).toBeInTheDocument();
        });

        expect(usersApi.changeMyPassword).not.toHaveBeenCalled();
    }, 20000);

    it("yêu cầu xác nhận mật khẩu khớp", async () => {
        renderPage();

        await waitFor(() => {
            expect(screen.getByRole("heading", { name: "Đổi mật khẩu" })).toBeInTheDocument();
        });

        fireEvent.change(screen.getByLabelText("Mật khẩu hiện tại"), {
            target: { value: "old-password" }
        });
        fireEvent.change(screen.getByLabelText("Mật khẩu mới"), {
            target: { value: "new-password" }
        });
        fireEvent.change(screen.getByLabelText("Xác nhận mật khẩu mới"), {
            target: { value: "different-password" }
        });

        await act(async () => {
            fireEvent.click(screen.getByRole("button", { name: /Đổi mật khẩu/i }));
        });

        await waitFor(() => {
            expect(screen.getByText("Mật khẩu không khớp!")).toBeInTheDocument();
        });

        expect(usersApi.changeMyPassword).not.toHaveBeenCalled();
    }, 20000);

    it("gửi yêu cầu đổi mật khẩu khi form hợp lệ", async () => {
        vi.mocked(usersApi.changeMyPassword).mockResolvedValue(mockProfile);

        renderPage();

        await waitFor(() => {
            expect(screen.getByRole("heading", { name: "Đổi mật khẩu" })).toBeInTheDocument();
        });

        fireEvent.change(screen.getByLabelText("Mật khẩu hiện tại"), {
            target: { value: "old-password" }
        });
        fireEvent.change(screen.getByLabelText("Mật khẩu mới"), {
            target: { value: "new-password" }
        });
        fireEvent.change(screen.getByLabelText("Xác nhận mật khẩu mới"), {
            target: { value: "new-password" }
        });

        await act(async () => {
            fireEvent.click(screen.getByRole("button", { name: /Đổi mật khẩu/i }));
        });

        await waitFor(() => {
            expect(usersApi.changeMyPassword).toHaveBeenCalledWith("old-password", "new-password");
        });
    }, 20000);
});
