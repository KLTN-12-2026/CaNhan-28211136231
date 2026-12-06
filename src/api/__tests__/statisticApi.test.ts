import { beforeEach, describe, expect, it, vi } from "vitest";
import axiosClient from "../axiosClient";
import statisticApi from "../statisticApi";

// Mock axiosClient
vi.mock("../axiosClient", () => {
    const mockClient = {
        get: vi.fn()
    };
    return {
        default: mockClient
    };
});

describe("statisticApi", () => {
    beforeEach(() => {
        vi.clearAllMocks();
    });

    it("getStatistics calls /dashboard/statistic", async () => {
        const mockData = { totalUsers: 10, totalOrders: 5 };
        (axiosClient.get as any).mockResolvedValue({ data: mockData });

        const result = await statisticApi.getStatistics();

        expect(axiosClient.get).toHaveBeenCalledWith("/dashboard/statistic");
        expect(result).toEqual(mockData);
    });
<<<<<<< HEAD

    it("getStatisticsByDate calls /dashboard/statistic-by-date with range params", async () => {
        const mockData = {
            numberOfProduct: 3,
            numberOfUser: 4,
            numberOfUserActive: 2,
            numberOfNewUser: 1,
            numberOfNewProduct: 2,
            numberOfOrder: 5,
            totalRevenue: 1000000,
            totalExtensionRevenue: 200000,
            from: "2024-01-01",
            to: "2024-01-31",
            dailyTransactions: [],
            dailyRevenue: []
        };
        (axiosClient.get as any).mockResolvedValue({ data: mockData });

        const result = await statisticApi.getStatisticsByDate({ from: "2024-01-01", to: "2024-01-31" });

        expect(axiosClient.get).toHaveBeenCalledWith("/dashboard/statistic-by-date", {
            params: { from: "2024-01-01", to: "2024-01-31" }
        });
        expect(result).toEqual(mockData);
    });

    it("getStatisticsByDate works without params", async () => {
        (axiosClient.get as any).mockResolvedValue({ data: {} });

        await statisticApi.getStatisticsByDate();

        expect(axiosClient.get).toHaveBeenCalledWith("/dashboard/statistic-by-date", {
            params: undefined
        });
    });
=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
});
