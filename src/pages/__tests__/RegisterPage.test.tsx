import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import React from "react";
import { BrowserRouter } from "react-router-dom";
import { beforeEach, describe, expect, it, vi } from "vitest";
import authApi from "@/api/authApi";
import RegisterPage from "../RegisterPage";

const mockNavigate = vi.fn();
vi.mock("react-router-dom", async () => {
    const actual = await vi.importActual("react-router-dom");
    return {
        ...actual,
        useNavigate: () => mockNavigate
    };
});

vi.mock("@/api/authApi", () => ({
    default: {
        register: vi.fn()
    }
}));

// DatePicker của antd không mở được panel lịch trong jsdom → thay bằng input đơn giản
vi.mock("antd", async () => {
    const actual = await vi.importActual<typeof import("antd")>("antd");
    const { Input } = actual;
    const MockDatePicker = ({
        value,
        onChange,
        id
    }: {
        value?: { format: (f: string) => string };
        onChange?: (v: unknown) => void;
        id?: string;
    }) => (
        <input
            id={id}
            aria-label="Ngày sinh"
            value={value ? value.format("DD/MM/YYYY") : ""}
            onChange={(e) => onChange?.(e.target.value ? { format: () => e.target.value } : null)}
        />
    );
    return { ...actual, DatePicker: MockDatePicker };
});

const mockedRegister = vi.mocked(authApi.register);

const fillRequiredFields = () => {
    fireEvent.change(screen.getByLabelText("Họ và tên"), { target: { value: "Bùi Gia Huy" } });
    fireEvent.change(screen.getByLabelText("Số CCCD (12 chữ số)"), { target: { value: "012345678901" } });
    fireEvent.change(screen.getByLabelText("Ngày sinh"), { target: { value: "01/01/1990" } });
    fireEvent.change(screen.getByLabelText("Nơi thường trú"), { target: { value: "Số 1 Đường ABC" } });
    fireEvent.change(screen.getByLabelText("Mật khẩu"), { target: { value: "matkhau123" } });
    fireEvent.change(screen.getByLabelText("Xác nhận mật khẩu"), { target: { value: "matkhau123" } });
    fireEvent.click(screen.getByRole("checkbox"));
};

const submit = () => fireEvent.click(screen.getByRole("button", { name: "Đăng ký tài khoản" }));

describe("RegisterPage — email và số điện thoại bắt buộc", () => {
    beforeEach(() => {
        vi.clearAllMocks();
        mockedRegister.mockResolvedValue({ username: "012345678901", message: "OK" });
    });

    const renderPage = () => render(<RegisterPage />, { wrapper: BrowserRouter });

    it("hiển thị email và số điện thoại là bắt buộc", () => {
        renderPage();

        expect(screen.getByText("Email")).toBeInTheDocument();
        expect(screen.getByText("Số điện thoại")).toBeInTheDocument();
        expect(screen.getByText(/Bắt buộc — dùng để khôi phục mật khẩu/)).toBeInTheDocument();
        expect(screen.getByText(/Bắt buộc — 10 chữ số/)).toBeInTheDocument();
    });

    it("không gửi request khi thiếu email và số điện thoại", async () => {
        renderPage();

        fillRequiredFields();
        submit();

        await waitFor(() => {
            expect(screen.getByText("Vui lòng nhập email!")).toBeInTheDocument();
            expect(screen.getByText("Vui lòng nhập số điện thoại!")).toBeInTheDocument();
        });
        expect(mockedRegister).not.toHaveBeenCalled();
    });

    it("gửi request kèm email và số điện thoại khi đã điền đủ", async () => {
        renderPage();

        fillRequiredFields();
        fireEvent.change(screen.getByLabelText("Email"), { target: { value: "huy@example.com" } });
        fireEvent.change(screen.getByLabelText("Số điện thoại"), { target: { value: "0900000000" } });
        submit();

        await waitFor(() => {
            expect(mockedRegister).toHaveBeenCalledWith(
                expect.objectContaining({
                    email: "huy@example.com",
                    phone: "0900000000",
                    cardId: "012345678901"
                })
            );
        });
    });

    it("từ chối số điện thoại không đúng định dạng", async () => {
        renderPage();

        fillRequiredFields();
        fireEvent.change(screen.getByLabelText("Email"), { target: { value: "huy@example.com" } });
        fireEvent.change(screen.getByLabelText("Số điện thoại"), { target: { value: "12345" } });
        submit();

        await waitFor(() => {
            expect(screen.getByText("Số điện thoại không hợp lệ!")).toBeInTheDocument();
        });
        expect(mockedRegister).not.toHaveBeenCalled();
    });

    it("từ chối email không đúng định dạng", async () => {
        renderPage();

        fillRequiredFields();
        fireEvent.change(screen.getByLabelText("Email"), { target: { value: "khong-phai-email" } });
        fireEvent.change(screen.getByLabelText("Số điện thoại"), { target: { value: "0900000000" } });
        submit();

        await waitFor(() => {
            expect(screen.getByText("Email không hợp lệ!")).toBeInTheDocument();
        });
        expect(mockedRegister).not.toHaveBeenCalled();
    });
});
