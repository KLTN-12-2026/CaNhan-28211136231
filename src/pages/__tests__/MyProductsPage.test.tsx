import { useMyProducts } from "@/hooks/useProducts";
<<<<<<< HEAD
import { PaymentMethod } from "@/type/order.type";
import { Product } from "@/type/product.type";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import dayjs from "dayjs";
=======
import { Product } from "@/type/product.type";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { fireEvent, render, screen } from "@testing-library/react";
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
import { MemoryRouter } from "react-router-dom";
import { beforeEach, describe, expect, it, vi } from "vitest";
import MyProductsPage from "../MyProductsPage";

// Mock hooks
vi.mock("@/hooks/useProducts");
<<<<<<< HEAD

const mockExtendContract = vi.fn();
vi.mock("@/hooks/useProduct", () => ({
    useExtendContract: () => ({
        extendContract: mockExtendContract,
        isExtending: false
    })
}));
=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
const mockNavigate = vi.fn();
vi.mock("react-router-dom", async () => {
    const actual = await vi.importActual("react-router-dom");
    return {
        ...actual,
        useNavigate: () => mockNavigate
    };
});

describe("MyProductsPage", () => {
    let queryClient: QueryClient;

    beforeEach(() => {
        vi.clearAllMocks();
        queryClient = new QueryClient({
            defaultOptions: {
                queries: { retry: false }
            }
        });
    });

    const renderPage = () => {
        return render(
            <QueryClientProvider client={queryClient}>
                <MemoryRouter>
                    <MyProductsPage />
                </MemoryRouter>
            </QueryClientProvider>
        );
    };

    it("renders loading state correctly", () => {
        vi.mocked(useMyProducts).mockReturnValue({
            products: [],
            isLoading: true,
            isError: false,
            error: null
        });

        const { container } = renderPage();
        expect(container.querySelector(".ant-spin")).toBeInTheDocument();
    });

    it("renders error state correctly", () => {
        vi.mocked(useMyProducts).mockReturnValue({
            products: [],
            isLoading: false,
            isError: true,
            error: new Error("Failed to fetch products")
        });

        renderPage();
        expect(screen.getByText(/Failed to fetch products/i)).toBeInTheDocument();
    });

    it("renders empty state correctly", () => {
        vi.mocked(useMyProducts).mockReturnValue({
            products: [],
            isLoading: false,
            isError: false,
            error: null
        });

        renderPage();
        expect(screen.getByText(/Bạn chưa có sản phẩm nào/i)).toBeInTheDocument();

        const exploreBtn = screen.getByRole("button", { name: /Khám phá ngay/i });
        fireEvent.click(exploreBtn);
        expect(mockNavigate).toHaveBeenCalledWith("/");
    });

    it("renders products list correctly", () => {
        const mockProducts: Product[] = [
            {
                id: 1,
                name: "iPhone 13 Pro",
                price: 15000000,
                status: "ACTIVE",
                startDate: "2024-01-01",
                endDate: "2024-02-01",
                code: "P001",
                category: { id: 1, name: "Điện thoại" }
            } as any,
            {
                id: 2,
                name: "Honda SH 150i",
                price: 80000000,
                status: "EXPIRED",
                startDate: "2023-12-01",
                endDate: "2024-01-01",
                code: "P002",
                category: { id: 2, name: "Xe máy" }
            } as any
        ];

        vi.mocked(useMyProducts).mockReturnValue({
            products: mockProducts,
            isLoading: false,
            isError: false,
            error: null
        });

        renderPage();

        // Check header and count
<<<<<<< HEAD
        expect(screen.getByText("Sản phẩm đang thế chấp")).toBeInTheDocument();
=======
        expect(screen.getByText("Sản phẩm của tôi")).toBeInTheDocument();
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
        expect(screen.getByText("2")).toBeInTheDocument(); // Badge count

        // Check product details
        expect(screen.getByText("iPhone 13 Pro")).toBeInTheDocument();
        expect(screen.getByText("P001")).toBeInTheDocument();
        expect(screen.getByText("Đang cầm cố")).toBeInTheDocument();

        expect(screen.getByText("Honda SH 150i")).toBeInTheDocument();
        expect(screen.getByText("P002")).toBeInTheDocument();
        expect(screen.getByText("Đã quá hạn")).toBeInTheDocument();

        // Check currency formatting
        expect(screen.getByText(/15.000.000/)).toBeInTheDocument();

        // Check navigation to details
        const detailBtns = screen.getAllByText(/Xem chi tiết/i);
        fireEvent.click(detailBtns[0]);
        expect(mockNavigate).toHaveBeenCalledWith("/products/1");
    });
<<<<<<< HEAD

    it("hiển thị Tổng tiền chuộc cho sản phẩm đang thế chấp", () => {
        const start = dayjs().subtract(5, "day");
        const mockProducts: Product[] = [
            {
                id: 1,
                name: "iPhone 13 Pro",
                price: 10000000,
                status: "ACTIVE",
                startDate: start.format("YYYY-MM-DD"),
                endDate: start.add(1, "year").format("YYYY-MM-DD"),
                code: "P001",
                category: { id: 1, name: "Điện thoại" }
            } as any
        ];

        vi.mocked(useMyProducts).mockReturnValue({
            products: mockProducts,
            isLoading: false,
            isError: false,
            error: null
        });

        renderPage();

        expect(screen.getByText("Tổng tiền chuộc")).toBeInTheDocument();
        expect(screen.getByText(/Tiền gốc \+ Tiền lãi \+ Phí dịch vụ/i)).toBeInTheDocument();
        // 10.000.000 + 25.000 (lãi 5 ngày × 0,05%) + 70.000 (phí DV 10 ngày × 0,07%) = 10.095.000
        expect(screen.getByText(/10\.095\.000/)).toBeInTheDocument();
    });

    it("không hiển thị Tổng tiền chuộc cho sản phẩm đã thanh lý", () => {
        const mockProducts: Product[] = [
            {
                id: 2,
                name: "Honda SH 150i",
                price: 80000000,
                status: "SOLD_OUT",
                startDate: "2023-12-01",
                endDate: "2024-01-01",
                code: "P002",
                category: { id: 2, name: "Xe máy" }
            } as any
        ];

        vi.mocked(useMyProducts).mockReturnValue({
            products: mockProducts,
            isLoading: false,
            isError: false,
            error: null
        });

        renderPage();
        expect(screen.queryByText("Tổng tiền chuộc")).not.toBeInTheDocument();
    });

    it("không hiển thị Tổng tiền chuộc cho sản phẩm đã chuộc", () => {
        const mockProducts: Product[] = [
            {
                id: 3,
                name: "iPad Air",
                price: 12000000,
                status: "REDEEMED",
                startDate: "2023-12-01",
                endDate: "2024-01-01",
                code: "P003",
                category: { id: 1, name: "Điện thoại" }
            } as any
        ];

        vi.mocked(useMyProducts).mockReturnValue({
            products: mockProducts,
            isLoading: false,
            isError: false,
            error: null
        });

        renderPage();
        expect(screen.queryByText("Tổng tiền chuộc")).not.toBeInTheDocument();
    });

    it("hiển thị nút Gia hạn cho sản phẩm NEW", () => {
        const mockProducts: Product[] = [
            {
                id: 4,
                name: "iPhone 15 Pro",
                price: 10000000,
                status: "NEW",
                startDate: "2024-01-01",
                endDate: "2024-02-01",
                code: "P004",
                category: { id: 1, name: "Điện thoại" }
            } as any
        ];

        vi.mocked(useMyProducts).mockReturnValue({
            products: mockProducts,
            isLoading: false,
            isError: false,
            error: null
        });

        renderPage();

        expect(screen.getByRole("button", { name: /Gia hạn/i })).toBeInTheDocument();
    });

    it("vẫn hiển thị nút Gia hạn cho sản phẩm NEW đã gia hạn nhiều lần (không giới hạn)", () => {
        const mockProducts: Product[] = [
            {
                id: 40,
                name: "Omega Seamaster",
                price: 10000000,
                status: "NEW",
                extensionCount: 7,
                startDate: "2024-01-01",
                endDate: "2024-02-01",
                code: "P040",
                category: { id: 1, name: "Đồng hồ" }
            } as any
        ];

        vi.mocked(useMyProducts).mockReturnValue({
            products: mockProducts,
            isLoading: false,
            isError: false,
            error: null
        });

        renderPage();

        // Không còn giới hạn số lần gia hạn → vẫn gia hạn được
        expect(screen.getByRole("button", { name: /Gia hạn/i })).toBeInTheDocument();
        expect(screen.queryByText(/Đã gia hạn tối đa/i)).not.toBeInTheDocument();
    });

    it("không hiển thị nút Gia hạn cho sản phẩm không phải NEW", () => {
        const mockProducts: Product[] = [
            {
                id: 5,
                name: "Honda SH 150i",
                price: 80000000,
                status: "EXPIRED",
                startDate: "2023-12-01",
                endDate: "2024-01-01",
                code: "P005",
                category: { id: 2, name: "Xe máy" }
            } as any
        ];

        vi.mocked(useMyProducts).mockReturnValue({
            products: mockProducts,
            isLoading: false,
            isError: false,
            error: null
        });

        renderPage();

        expect(screen.queryByRole("button", { name: /Gia hạn/i })).not.toBeInTheDocument();
    });

    it("không cộng tiền gia hạn vào Tổng tiền chuộc", () => {
        const start = dayjs().subtract(5, "day");
        const mockProducts: Product[] = [
            {
                id: 6,
                name: "iPhone 13 Pro",
                price: 10000000,
                status: "NEW",
                extensionFee: 360000,
                extensionCount: 1,
                startDate: start.format("YYYY-MM-DD"),
                endDate: start.add(1, "year").format("YYYY-MM-DD"),
                code: "P006",
                category: { id: 1, name: "Điện thoại" }
            } as any
        ];

        vi.mocked(useMyProducts).mockReturnValue({
            products: mockProducts,
            isLoading: false,
            isError: false,
            error: null
        });

        renderPage();

        // Tiền gia hạn đã thanh toán riêng → không cộng vào Tổng tiền chuộc
        // 10.000.000 + 25.000 lãi + 70.000 phí DV = 10.095.000
        expect(screen.getByText(/10\.095\.000/)).toBeInTheDocument();
        expect(screen.queryByText(/10\.455\.000/)).not.toBeInTheDocument();
    });

    describe("Gia hạn qua thanh toán", () => {
        const newProduct: Product = {
            id: 7,
            name: "Omega Seamaster",
            price: 10000000,
            status: "NEW",
            startDate: "2024-01-01",
            endDate: "2024-02-01",
            code: "P007",
            category: { id: 1, name: "Đồng hồ" }
        } as any;

        beforeEach(() => {
            vi.mocked(useMyProducts).mockReturnValue({
                products: [newProduct],
                isLoading: false,
                isError: false,
                error: null
            });
        });

        it("mở modal gia hạn và hiển thị tiền gia hạn cần thanh toán", async () => {
            renderPage();

            fireEvent.click(screen.getByRole("button", { name: /Gia hạn/i }));

            // Tiền gia hạn = 10.000.000 × (0,05% + 0,07%) × 30 = 360.000
            await waitFor(() => {
                expect(screen.getByText(/360\.000/)).toBeInTheDocument();
            });
            expect(
                screen.getByRole("button", { name: /Xác nhận/i })
            ).toBeInTheDocument();
        });

        it("chuyển tới trang thanh toán khi xác nhận gia hạn", async () => {
            const assignMock = vi.fn();
            Object.defineProperty(window, "location", {
                value: { href: "", assign: assignMock },
                writable: true,
                configurable: true
            });

            mockExtendContract.mockResolvedValue({
                productId: 7,
                endDate: "2024-02-01",
                extensionDays: 30,
                extensionFee: 360000,
                totalExtensionFee: 360000,
                extensionCount: 0,
                redemptionTotal: 10000000,
                orderId: 42,
                paymentUrl: "http://stripe-extension-session"
            });

            renderPage();

            fireEvent.click(screen.getByRole("button", { name: /Gia hạn/i }));

            const confirmButton = await screen.findByRole("button", { name: /Xác nhận/i });
            fireEvent.click(confirmButton);

            await waitFor(() => {
                expect(mockExtendContract).toHaveBeenCalledWith({
                    id: 7,
                    extensionDays: 30,
                    paymentMethod: PaymentMethod.STRIPE
                });
            });

            // Khách được chuyển tới trang thanh toán phí gia hạn
            await waitFor(() => {
                expect(window.location.href).toBe("http://stripe-extension-session");
            });
        });

        it("không cộng tiền gia hạn vào Tổng tiền chuộc hiển thị", async () => {
            renderPage();

            // Tổng tiền chuộc = 10.000.000 + lãi + phí DV (không có tiền gia hạn)
            const total = screen.getByText(/Tổng tiền chuộc/);
            expect(total).toBeInTheDocument();
            expect(screen.queryByText(/Tiền gia hạn:/)).not.toBeInTheDocument();
        });
    });
=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
});
