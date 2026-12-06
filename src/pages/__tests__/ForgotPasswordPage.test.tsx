import authApi from "@/api/authApi";
import { act, fireEvent, render, screen, waitFor } from "@testing-library/react";
import React from "react";
import { BrowserRouter } from "react-router-dom";
import { beforeEach, describe, expect, it, vi } from "vitest";
import ForgotPasswordPage from "../ForgotPasswordPage";

vi.mock("@/api/authApi", () => ({
    default: {
        forgotPassword: vi.fn()
    }
}));

const mockNavigate = vi.fn();
vi.mock("react-router-dom", async () => {
    const actual = await vi.importActual("react-router-dom");
    return {
        ...actual,
        useNavigate: () => mockNavigate
    };
});

describe("ForgotPasswordPage", () => {
    beforeEach(() => {
        vi.clearAllMocks();
    });

    const renderPage = () =>
        render(
            <BrowserRouter>
                <ForgotPasswordPage />
            </BrowserRouter>
        );

    it("renders the email form", () => {
        renderPage();

        expect(screen.getByText("Quên mật khẩu?")).toBeInTheDocument();
        expect(screen.getByLabelText("Email đã đăng ký")).toBeInTheDocument();
        expect(screen.getByRole("button", { name: /Gửi mật khẩu mới/i })).toBeInTheDocument();
    });

    it("requires a valid email", async () => {
        renderPage();

        fireEvent.change(screen.getByLabelText("Email đã đăng ký"), {
            target: { value: "khong-hop-le" }
        });

        await act(async () => {
            fireEvent.click(screen.getByRole("button", { name: /Gửi mật khẩu mới/i }));
        });

        await waitFor(() => {
            expect(screen.getByText(/Email không hợp lệ/i)).toBeInTheDocument();
        });

        expect(authApi.forgotPassword).not.toHaveBeenCalled();
    });

    it("requests a new password and shows the confirmation", async () => {
        vi.mocked(authApi.forgotPassword).mockResolvedValue({
            message: "Đã gửi mật khẩu mới tới email của bạn.",
            newPassword: null
        });

        renderPage();

        fireEvent.change(screen.getByLabelText("Email đã đăng ký"), {
            target: { value: "khach@example.com" }
        });

        await act(async () => {
            fireEvent.click(screen.getByRole("button", { name: /Gửi mật khẩu mới/i }));
        });

        await waitFor(() => {
            expect(authApi.forgotPassword).toHaveBeenCalledWith({ email: "khach@example.com" });
        });

        await waitFor(() => {
            expect(screen.getByText("Đã gửi mật khẩu mới")).toBeInTheDocument();
        });

        expect(screen.getByRole("button", { name: /Về trang đăng nhập/i })).toBeInTheDocument();
    });

    it("shows the generated password when mail is not configured", async () => {
        vi.mocked(authApi.forgotPassword).mockResolvedValue({
            message: "Đã tạo mật khẩu mới.",
            newPassword: "aB3xY7zQ9m"
        });

        renderPage();

        fireEvent.change(screen.getByLabelText("Email đã đăng ký"), {
            target: { value: "khach@example.com" }
        });

        await act(async () => {
            fireEvent.click(screen.getByRole("button", { name: /Gửi mật khẩu mới/i }));
        });

        await waitFor(() => {
            expect(screen.getByText("aB3xY7zQ9m")).toBeInTheDocument();
        });
    });

    it("shows an error message when the request fails", async () => {
        vi.mocked(authApi.forgotPassword).mockRejectedValue({
            response: { data: { message: "Không gửi được email. Vui lòng thử lại sau." } }
        });

        renderPage();

        fireEvent.change(screen.getByLabelText("Email đã đăng ký"), {
            target: { value: "khach@example.com" }
        });

        await act(async () => {
            fireEvent.click(screen.getByRole("button", { name: /Gửi mật khẩu mới/i }));
        });

        await waitFor(() => {
            expect(screen.getByText(/Không gửi được email/i)).toBeInTheDocument();
        });
    });

    it("navigates back to the login page", async () => {
        vi.mocked(authApi.forgotPassword).mockResolvedValue({
            message: "Đã gửi mật khẩu mới tới email của bạn.",
            newPassword: null
        });

        renderPage();

        fireEvent.change(screen.getByLabelText("Email đã đăng ký"), {
            target: { value: "khach@example.com" }
        });

        await act(async () => {
            fireEvent.click(screen.getByRole("button", { name: /Gửi mật khẩu mới/i }));
        });

        await waitFor(() => {
            expect(screen.getByRole("button", { name: /Về trang đăng nhập/i })).toBeInTheDocument();
        });

        fireEvent.click(screen.getByRole("button", { name: /Về trang đăng nhập/i }));
        expect(mockNavigate).toHaveBeenCalledWith("/login");
    });
});
