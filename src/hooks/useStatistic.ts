import statisticApi from "@/api/statisticApi";
import { DashboardStatisticResponse } from "@/type/statistic.type";
import { useQuery } from "@tanstack/react-query";

/**
 * Thống kê dashboard theo khoảng ngày (ADMIN).
 *
 * @param from Ngày bắt đầu (yyyy-MM-dd) — bỏ trống = từ đầu năm
 * @param to Ngày kết thúc (yyyy-MM-dd) — bỏ trống = hôm nay
 * @param enabled Chỉ gọi API khi đang bật (mặc định: có khoảng ngày)
 */
export const useDashboardStatisticByDate = (from?: string, to?: string, enabled: boolean = true) => {
    return useQuery<DashboardStatisticResponse>({
        queryKey: ["statistics", "by-date", from, to],
        queryFn: () => statisticApi.getStatisticsByDate({ from, to }),
        enabled,
        placeholderData: (prev) => prev,
        staleTime: 1000 * 30
    });
};
