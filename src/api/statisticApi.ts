<<<<<<< HEAD
import { DashboardStatisticResponse, StatisticResponse } from "@/type/statistic.type";
=======
import { StatisticResponse } from "@/type/statistic.type";
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
import axiosClient from "./axiosClient";

const statisticApi = {
    async getStatistics(): Promise<StatisticResponse> {
        const { data } = await axiosClient.get<StatisticResponse>("/dashboard/statistic");

        return data;
<<<<<<< HEAD
    },

    /** Thống kê dashboard theo khoảng ngày */
    async getStatisticsByDate(params?: { from?: string; to?: string }): Promise<DashboardStatisticResponse> {
        const { data } = await axiosClient.get<DashboardStatisticResponse>("/dashboard/statistic-by-date", {
            params
        });

        return data;
=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
    }
};

export default statisticApi;
