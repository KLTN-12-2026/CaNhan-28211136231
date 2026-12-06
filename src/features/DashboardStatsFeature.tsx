// [UI ONLY] Updated DashboardStatsFeature to use the redesigned StatisticCard
import statisticApi from "@/api/statisticApi";
import StatisticCard from "@/components/StatisticCard";
<<<<<<< HEAD
import { DashboardStatisticResponse, Statistic } from "@/type/statistic.type";
import { DesktopOutlined, ShoppingOutlined, UsergroupAddOutlined } from "@ant-design/icons";
import { useQuery } from "@tanstack/react-query";
import { Col, Row } from "antd";
import type { Dayjs } from "dayjs";

const STATISTICS_QUERY_KEY = ["statistics"];

interface DashboardStatsFeatureProps {
    /** Thống kê theo khoảng ngày đã chọn — khi có thì hiển thị số liệu theo khoảng ngày */
    dateStat?: DashboardStatisticResponse;
    /** Khoảng ngày đang chọn */
    dateRange?: [Dayjs, Dayjs] | null;
    /** Class CSS tuỳ chọn cho hàng thẻ thống kê */
    rowClassName?: string;
}

export default function DashboardStatsFeature({ dateStat, dateRange, rowClassName }: DashboardStatsFeatureProps) {
=======
import { Statistic } from "@/type/statistic.type";
import { DesktopOutlined, ShoppingOutlined, UsergroupAddOutlined } from "@ant-design/icons";
import { useQuery } from "@tanstack/react-query";
import { Col, Row } from "antd";

const STATISTICS_QUERY_KEY = ["statistics"];

export default function DashboardStatsFeature({ rowClassName }: { rowClassName?: string }) {
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
    const { data } = useQuery<Statistic>({
        queryKey: STATISTICS_QUERY_KEY,
        queryFn: statisticApi.getStatistics,
        retry: 1
    });

<<<<<<< HEAD
    // Khi đã chọn khoảng ngày -> lấy số liệu theo khoảng, ngược lại dùng số liệu toàn hệ thống
    const hasRange = !!dateRange && !!dateStat;
    const newUsers = hasRange ? dateStat.numberOfNewUser : 0;
    const newProducts = hasRange ? dateStat.numberOfNewProduct : 0;

=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
    return (
        <Row gutter={[24, 24]} className={rowClassName ?? "stats-cards"}>
            <Col xs={24} sm={12} lg={8}>
                <StatisticCard
<<<<<<< HEAD
                    title={hasRange ? "Khách hàng mới" : "Tổng khách hàng"}
                    value={hasRange ? newUsers : (data?.numberOfUser ?? 0)}
=======
                    title="Tổng khách hàng"
                    value={data?.numberOfUser ?? 0}
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
                    prefix={<UsergroupAddOutlined />}
                />
            </Col>
            <Col xs={24} sm={12} lg={8}>
<<<<<<< HEAD
                <StatisticCard
                    title={hasRange ? "Sản phẩm mới" : "Tổng sản phẩm"}
                    value={hasRange ? newProducts : (data?.numberOfProduct ?? 0)}
                    prefix={<ShoppingOutlined />}
                />
            </Col>
            <Col xs={24} sm={12} lg={8}>
                <StatisticCard
                    title={hasRange ? "Tài khoản hoạt động" : "Tài khoản hoạt động"}
=======
                <StatisticCard title="Tổng sản phẩm" value={data?.numberOfProduct ?? 0} prefix={<ShoppingOutlined />} />
            </Col>
            <Col xs={24} sm={12} lg={8}>
                <StatisticCard
                    title="Tài khoản hoạt động"
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
                    value={data?.numberOfUserActive ?? 0}
                    prefix={<DesktopOutlined />}
                />
            </Col>
        </Row>
    );
}
