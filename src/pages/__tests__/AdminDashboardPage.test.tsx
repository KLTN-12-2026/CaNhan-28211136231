import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import dayjs from "dayjs";
import { BrowserRouter } from "react-router-dom";
import { beforeEach, describe, expect, it, vi } from "vitest";
import AdminDashboardPage from "../Admin/AdminDashboardPage";

const mockUseDashboardStatisticByDate = vi.fn();
const mockRefetch = vi.fn();

vi.mock("@/hooks/useStatistic", () => ({
    useDashboardStatisticByDate: (...args: unknown[]) => mockUseDashboardStatisticByDate(...args)
}));

vi.mock("@/hooks/useOrder", () => ({
    useOrder: () => ({
        useGetOrdersAdminPaginated: () => ({
            data: { data: [], totalElements: 0 },
            isLoading: false
        })
    })
}));

vi.mock("@/hooks/useProduct", () => ({
    useGetActiveProducts: () => ({ data: { data: [] }, isLoading: false })
}));

vi.mock("@/features/ExtensionManagementFeature", () => ({
    default: () => <div data-testid="extension-management" />
}));

vi.mock("@/features/DashboardStatsFeature", () => ({
    default: () => <div data-testid="dashboard-stats" />
}));

vi.mock("@/api/statisticApi", () => ({
    default: {
        getStatistics: vi.fn().mockResolvedValue({
            numberOfProduct: 10,
            numberOfUser: 5,
            numberOfUserActive: 3
        })
    }
}));

const dailyTransactions = [
    { date: "2024-03-01", label: "01/03", transactions: 3, revenue: 5000000 },
    { date: "2024-03-02", label: "02/03", transactions: 4, revenue: 10000000 }
];

describe("AdminDashboardPage — bộ lọc theo ngày", () => {
    let queryClient: QueryClient;

    beforeEach(() => {
        vi.clearAllMocks();
        mockUseDashboardStatisticByDate.mockReturnValue({
            data: {
                numberOfProduct: 10,
                numberOfUser: 5,
                numberOfUserActive: 3,
                numberOfNewUser: 2,
                numberOfNewProduct: 4,
                numberOfOrder: 7,
                totalRevenue: 15000000,
                totalExtensionRevenue: 3000000,
                dailyTransactions,
                dailyRevenue: dailyTransactions
            },
            isFetching: false,
            refetch: mockRefetch
        });
        queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    });

    const renderPage = () =>
        render(
            <QueryClientProvider client={queryClient}>
                <BrowserRouter>
                    <AdminDashboardPage />
                </BrowserRouter>
            </QueryClientProvider>
        );

    it("hiển thị ô chọn khoảng ngày", () => {
        renderPage();

        expect(screen.getByPlaceholderText("Ngày bắt đầu")).toBeInTheDocument();
        expect(screen.getByPlaceholderText("Ngày kết thúc")).toBeInTheDocument();
    });

    it("gọi hook thống kê theo ngày khi chọn khoảng ngày", async () => {
        renderPage();

        // Mở bộ chọn và chọn preset "7 ngày gần nhất"
        fireEvent.click(screen.getByPlaceholderText("Ngày bắt đầu"));

        const preset = await screen.findByText("7 ngày gần nhất");
        fireEvent.click(preset);

        await waitFor(() => {
            const calls = mockUseDashboardStatisticByDate.mock.calls;
            const lastCall = calls[calls.length - 1];

            expect(lastCall[0]).toBe(dayjs().subtract(6, "day").format("YYYY-MM-DD"));
            expect(lastCall[1]).toBe(dayjs().format("YYYY-MM-DD"));
        });
    });

    it("hiển thị các thẻ thống kê theo khoảng ngày sau khi chọn", async () => {
        renderPage();

        fireEvent.click(screen.getByPlaceholderText("Ngày bắt đầu"));

        const preset = await screen.findByText("7 ngày gần nhất");
        fireEvent.click(preset);

        await waitFor(() => {
            expect(screen.getByText("Tổng đơn hàng")).toBeInTheDocument();
        });
        expect(screen.getByText("Doanh thu")).toBeInTheDocument();
        expect(screen.getByText("Tiền gia hạn đã thu")).toBeInTheDocument();
    });

    it("không hiển thị thẻ khoảng ngày khi chưa chọn ngày", () => {
        renderPage();

        expect(screen.queryByText("Tổng đơn hàng")).not.toBeInTheDocument();
    });
});
