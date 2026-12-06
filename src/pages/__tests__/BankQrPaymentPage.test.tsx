import bankQrApi from "@/api/bankQrApi";
import { render, screen, waitFor } from "@testing-library/react";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { beforeEach, describe, expect, it, vi } from "vitest";
import BankQrPaymentPage from "../BankQrPaymentPage";

vi.mock("@/api/bankQrApi", () => ({
    default: {
        getQrCode: vi.fn(),
        reconcile: vi.fn()
    }
}));

const mockGetQrCode = vi.mocked(bankQrApi.getQrCode);
const mockReconcile = vi.mocked(bankQrApi.reconcile);

/** Mock hook useOrder — cấu trúc bản phản tích trạng thái đơn hàng */
let mockPaymentStatus: "PENDING" | "SUCCESS" | "FAILED" = "PENDING";

vi.mock("@/hooks/useOrder", () => ({
    useOrder: () => ({
        useGetOrderStatus: () => ({
            data: { paymentStatus: mockPaymentStatus },
            isLoading: false
        })
    })
}));

const qrInfo = {
    orderId: 42,
    qrImageUrl: "https://img.vietqr.io/image/970436-1234567890-compact2-360000-DH241126483920.jpg",
    accountNumber: "1234567890",
    accountName: "NGUYEN VAN A",
    bankCode: "970436",
    amount: 360000,
    transferContent: "DH241126483920"
};

const renderPage = () =>
    render(
        <MemoryRouter initialEntries={["/payment/bank-qr/42"]}>
            <Routes>
                <Route path="/payment/bank-qr/:orderId" element={<BankQrPaymentPage />} />
            </Routes>
        </MemoryRouter>
    );

describe("BankQrPaymentPage", () => {
    beforeEach(() => {
        vi.clearAllMocks();
        mockPaymentStatus = "PENDING";
        mockGetQrCode.mockResolvedValue(qrInfo);
        mockReconcile.mockResolvedValue(undefined);
    });

    it("hiển thị mã QR và thông tin tài khoản nhận tiền", async () => {
        renderPage();

        await waitFor(() => {
            expect(screen.getByAltText(/Mã QR thanh toán ngân hàng/i)).toBeInTheDocument();
        });

        expect(screen.getByText("1234567890")).toBeInTheDocument();
        expect(screen.getByText("NGUYEN VAN A")).toBeInTheDocument();
        expect(screen.getByText("DH241126483920")).toBeInTheDocument();
        expect(screen.getByText(/360\.000 vnd/)).toBeInTheDocument();
    });

    it("gọi API lấy mã QR theo đúng đơn hàng", async () => {
        renderPage();

        await waitFor(() => {
            expect(mockGetQrCode).toHaveBeenCalledWith(42);
        });
    });

    it("hiển thị thông báo thành công khi trạng thái thanh toán là SUCCESS", async () => {
        mockPaymentStatus = "SUCCESS";
        renderPage();

        await waitFor(() => {
            expect(screen.getByText(/Thanh toán thành công/i)).toBeInTheDocument();
        });
    });

    it("hiển thị lỗi khi không tải được mã QR", async () => {
        mockGetQrCode.mockRejectedValue({ response: { data: { message: "Đơn hàng không tồn tại" } } });
        renderPage();

        await waitFor(() => {
            expect(screen.getByText("Đơn hàng không tồn tại")).toBeInTheDocument();
        });
    });
});
