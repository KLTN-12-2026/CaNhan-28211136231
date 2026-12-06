// [UI ONLY] Redesigned AdminDashboardPage with modern layout and consistent typography
<<<<<<< HEAD
import StatisticCard from "@/components/StatisticCard";
import DashboardStatsFeature from "@/features/DashboardStatsFeature";
import ExtensionManagementFeature from "@/features/ExtensionManagementFeature";
import { useOrder } from "@/hooks/useOrder";
import { useGetActiveProducts } from "@/hooks/useProduct";
import { useDashboardStatisticByDate } from "@/hooks/useStatistic";
import { NUMBER_FONT_FAMILY } from "@/lib/typography";
import { DollarOutlined, ExportOutlined, ReloadOutlined, ShoppingCartOutlined } from "@ant-design/icons";
import { Button, Card, Col, DatePicker, Flex, Row, Table, Tabs, Tag, Typography, theme } from "antd";
import dayjs, { Dayjs } from "dayjs";
=======
import DashboardStatsFeature from "@/features/DashboardStatsFeature";
import { useOrder } from "@/hooks/useOrder";
import { useGetActiveProducts } from "@/hooks/useProduct";
import { ExportOutlined } from "@ant-design/icons";
import { Button, Card, Flex, Table, Tabs, Tag, Typography, theme } from "antd";
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
import React, { useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import { CartesianGrid, Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";

const { Title, Text } = Typography;
<<<<<<< HEAD
const { RangePicker } = DatePicker;
=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303

const statusColors: { [key: string]: string } = {
    PENDING: "orange",
    CONFIRMED: "blue",
    CANCELLED: "red",
    FAILED: "red"
};

const productStatusColors: { [key: string]: string } = {
    IN_PROGRESS: "processing",
    LIQUIDATION: "warning",
    SOLD_OUT: "error",
    COMPLETED: "success"
};

<<<<<<< HEAD
const formatCurrency = (value: number) =>
    new Intl.NumberFormat("vi-VN", {
        style: "currency",
        currency: "VND",
        maximumFractionDigits: 0
    }).format(value ?? 0);

=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
const AdminDashboardPage: React.FC = () => {
    const { token } = theme.useToken();
    const navigate = useNavigate();

    const [range, setRange] = useState("12");
<<<<<<< HEAD
    const [dateRange, setDateRange] = useState<[Dayjs, Dayjs] | null>(null);
=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303

    const orderHook = useOrder();
    const { data, isLoading } = orderHook.useGetOrdersAdminPaginated({
        page: 0,
        size: 1000
    });

    const orders = data?.data || [];
    const totalOrders = data?.totalElements || 0;

<<<<<<< HEAD
    // Thống kê theo khoảng ngày đã chọn (null = chưa chọn -> dùng số liệu toàn hệ thống)
    const from = dateRange?.[0]?.format("YYYY-MM-DD");
    const to = dateRange?.[1]?.format("YYYY-MM-DD");
    const {
        data: dateStat,
        isFetching: statLoading,
        refetch: refetchStat
    } = useDashboardStatisticByDate(from, to, !!dateRange);

    const chartData = useMemo(() => {
        // Khi đã chọn khoảng ngày -> dùng số liệu theo ngày từ backend
        if (dateRange && dateStat?.dailyTransactions?.length) {
            return dateStat.dailyTransactions.map((d) => ({
                name: d.label,
                value: d.transactions,
                revenue: d.revenue
            }));
        }

=======
    const chartData = useMemo(() => {
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
        const now = new Date();
        if (range === "30") {
            const result: any[] = [];
            for (let i = 29; i >= 0; i--) {
                const d = new Date();
                d.setDate(now.getDate() - i);
                let count = 0;
                for (const o of orders) {
                    const od = new Date(o.createdAt);
                    if (
                        od.getDate() === d.getDate() &&
                        od.getMonth() === d.getMonth() &&
                        od.getFullYear() === d.getFullYear()
                    ) {
                        count++;
                    }
                }
                result.push({
                    name: `${d.getDate()}/${d.getMonth() + 1}`,
                    value: count
                });
            }
            return result;
        }

        const months = range === "6" ? 6 : 12;
        const result: any[] = [];
        for (let i = months - 1; i >= 0; i--) {
            const d = new Date(now.getFullYear(), now.getMonth() - i, 1);
            const month = d.getMonth();
            const year = d.getFullYear();
            let count = 0;
            for (const o of orders) {
                const od = new Date(o.createdAt);
                if (od.getMonth() === month && od.getFullYear() === year) {
                    count++;
                }
            }
            result.push({
                name: `T${month + 1}`,
                value: count
            });
        }
        return result;
<<<<<<< HEAD
    }, [orders, range, dateRange, dateStat]);

    /** Doanh thu theo ngày trong khoảng đã chọn */
    const revenueData = useMemo(() => {
        if (dateRange && dateStat?.dailyRevenue?.length) {
            return dateStat.dailyRevenue.map((d) => ({
                name: d.label,
                value: d.revenue
            }));
        }
        return [];
    }, [dateRange, dateStat]);
=======
    }, [orders, range]);
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303

    const sortedOrders = [...orders].sort(
        (a: any, b: any) => new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime()
    );

    const recentOrders = sortedOrders.slice(0, 5).map((item: any) => ({
        key: item.id ?? item.orderId,
        name: item.orderId ?? "---",

        user: item.shippingName || "N/A",
        cccd: item.shippingPhone || "---",

        price: `${(item.totalAmount ?? 0).toLocaleString()} VND`,
        date: item.createdAt,
        status: item.orderStatus ?? item.status ?? "PENDING"
    }));

    const { data: productData, isLoading: productLoading } = useGetActiveProducts(0, 5);
    const products = productData?.data || [];

    const recentColumns = [
        {
            title: "Khách hàng",
            render: (_: any, record: any) => (
                <Flex vertical>
                    <Text strong>{record.user}</Text>
                    <Text type="secondary" style={{ fontSize: 11 }}>
                        {record.cccd}
                    </Text>
                </Flex>
            )
        },
        {
            title: "Giá",
<<<<<<< HEAD
            dataIndex: "price",
            render: (price: string) => (
                <Text style={{ fontFamily: NUMBER_FONT_FAMILY }}>{price}</Text>
            )
=======
            dataIndex: "price"
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
        },
        {
            title: "Trạng thái",
            dataIndex: "status",
            render: (status: string) => <Tag color={statusColors[status]}>{status}</Tag>
        }
    ];

    const productColumns = [
        {
            title: "Tên sản phẩm",
            dataIndex: "name",
<<<<<<< HEAD
            render: (text: string) => (
                <Text strong style={{ fontFamily: NUMBER_FONT_FAMILY }}>
                    {text}
                </Text>
            )
=======
            render: (text: string) => <Text strong>{text}</Text>
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
        },

        {
            title: "Giá",
            dataIndex: "price",
            render: (val: number) => (
<<<<<<< HEAD
                <Text style={{ color: token.colorError, fontWeight: 500, fontFamily: NUMBER_FONT_FAMILY }}>
                    {(val ?? 0).toLocaleString()} VND
                </Text>
=======
                <Text style={{ color: token.colorError, fontWeight: 500 }}>{(val ?? 0).toLocaleString()} VND</Text>
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
            )
        },
        {
            title: "Số lượng",
            dataIndex: "availableQty"
        },
        {
            title: "Trạng thái",
            dataIndex: "status",
            render: (status: string) => <Tag color={productStatusColors[status] || "default"}>{status}</Tag>
        }
    ];

    return (
        <Flex vertical gap={24}>
<<<<<<< HEAD
            <Flex align="center" justify="space-between" wrap="wrap" gap={16}>
                <Flex vertical gap={4}>
                    <Title level={4} style={{ margin: 0 }}>
                        Dashboard
                    </Title>
                    <Text type="secondary" style={{ fontSize: 12 }}>
                        Theo dõi hoạt động của hệ thống
                    </Text>
                </Flex>

                <Flex gap={12} wrap="wrap" align="center">
                    <RangePicker
                        value={dateRange}
                        onChange={(values) => {
                            if (values && values[0] && values[1]) {
                                setDateRange([values[0], values[1]]);
                            } else {
                                setDateRange(null);
                            }
                        }}
                        format="DD/MM/YYYY"
                        placeholder={["Ngày bắt đầu", "Ngày kết thúc"]}
                        allowClear={false}
                        presets={[
                            { label: "7 ngày gần nhất", value: [dayjs().subtract(6, "day"), dayjs()] },
                            { label: "30 ngày gần nhất", value: [dayjs().subtract(29, "day"), dayjs()] },
                            { label: "3 tháng gần nhất", value: [dayjs().subtract(89, "day"), dayjs()] },
                            { label: "Năm nay", value: [dayjs().startOf("year"), dayjs()] }
                        ]}
                        style={{ borderRadius: 8, width: 260 }}
                    />
                    <Button
                        icon={<ReloadOutlined />}
                        onClick={() => refetchStat()}
                        loading={statLoading}
                        style={{ borderRadius: 8 }}
                    >
                        Làm mới
                    </Button>
                </Flex>
            </Flex>

            <DashboardStatsFeature dateStat={dateStat} dateRange={dateRange} />

            {dateRange && dateStat && (
                <Row gutter={[24, 24]}>
                    <Col xs={24} sm={12} lg={8}>
                        <StatisticCard
                            title="Tổng đơn hàng"
                            value={dateStat.numberOfOrder ?? 0}
                            prefix={<ShoppingCartOutlined />}
                        />
                    </Col>
                    <Col xs={24} sm={12} lg={8}>
                        <StatisticCard
                            title="Doanh thu"
                            value={dateStat.totalRevenue ?? 0}
                            prefix={<DollarOutlined />}
                            isCurrency
                        />
                    </Col>
                    <Col xs={24} sm={12} lg={8}>
                        <StatisticCard
                            title="Tiền gia hạn đã thu"
                            value={dateStat.totalExtensionRevenue ?? 0}
                            prefix={<ReloadOutlined />}
                            isCurrency
                        />
                    </Col>
                </Row>
            )}
=======
            <DashboardStatsFeature />
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303

            <Flex gap={24} wrap="wrap">
                <Card
                    style={{ flex: "1 1 60%", boxShadow: "0 2px 8px rgba(0,0,0,0.04)" }}
                    title={
                        <Flex vertical gap={4}>
                            <Title level={5} style={{ margin: 0 }}>
<<<<<<< HEAD
                                Số lượng giao dịch
                                {dateRange ? (
                                    <span style={{ fontFamily: NUMBER_FONT_FAMILY }}>
                                        {" "}
                                        ({dateStat?.numberOfOrder ?? 0})
                                    </span>
                                ) : (
                                    <span style={{ fontFamily: NUMBER_FONT_FAMILY }}> ({totalOrders})</span>
                                )}
                            </Title>
                            <Text type="secondary" style={{ fontSize: 12 }}>
                                {dateRange
                                    ? `Từ ${dateRange[0].format("DD/MM/YYYY")} đến ${dateRange[1].format("DD/MM/YYYY")}`
                                    : "Thống kê theo thời gian"}
=======
                                Số lượng giao dịch ({totalOrders})
                            </Title>
                            <Text type="secondary" style={{ fontSize: 12 }}>
                                Thống kê theo thời gian
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
                            </Text>
                        </Flex>
                    }
                    extra={
                        <Flex gap={16} align="center">
<<<<<<< HEAD
                            {!dateRange && (
                                <Tabs
                                    activeKey={range}
                                    onChange={(key) => setRange(key)}
                                    size="small"
                                    items={[
                                        { label: "12 Months", key: "12" },
                                        { label: "6 Months", key: "6" },
                                        { label: "30 Days", key: "30" }
                                    ]}
                                />
                            )}
=======
                            <Tabs
                                activeKey={range}
                                onChange={(key) => setRange(key)}
                                size="small"
                                items={[
                                    { label: "12 Months", key: "12" },
                                    { label: "6 Months", key: "6" },
                                    { label: "30 Days", key: "30" }
                                ]}
                            />
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
                            <Button size="small" icon={<ExportOutlined />} type="dashed">
                                Export
                            </Button>
                        </Flex>
                    }
                >
                    <div style={{ padding: "16px 0" }}>
                        <ResponsiveContainer width="100%" height={300}>
                            <LineChart data={chartData}>
                                <CartesianGrid strokeDasharray="3 3" vertical={false} />
<<<<<<< HEAD
                                <XAxis dataKey="name" tick={{ fontFamily: NUMBER_FONT_FAMILY }} />
                                <YAxis allowDecimals={false} tick={{ fontFamily: NUMBER_FONT_FAMILY }} />
                                <Tooltip
                                    formatter={(value: number) => [value, "Số giao dịch"]}
                                    contentStyle={{ fontFamily: NUMBER_FONT_FAMILY }}
                                />
                                <Line type="monotone" dataKey="value" stroke={token.colorPrimary} strokeWidth={3} />
                            </LineChart>
                        </ResponsiveContainer>

                        {revenueData.length > 0 && (
                            <div style={{ paddingTop: 16 }}>
                                <Title level={5} style={{ margin: 0, fontSize: 14 }}>
                                    Doanh thu theo ngày
                                </Title>
                                <ResponsiveContainer width="100%" height={220}>
                                    <LineChart data={revenueData}>
                                        <CartesianGrid strokeDasharray="3 3" vertical={false} />
                                        <XAxis dataKey="name" tick={{ fontFamily: NUMBER_FONT_FAMILY }} />
                                        <YAxis
                                            allowDecimals={false}
                                            tick={{ fontFamily: NUMBER_FONT_FAMILY }}
                                            tickFormatter={(v: number) => `${Math.round(v / 1000000)}tr`}
                                        />
                                        <Tooltip
                                            formatter={(value: number) => [formatCurrency(value), "Doanh thu"]}
                                            contentStyle={{ fontFamily: NUMBER_FONT_FAMILY }}
                                        />
                                        <Line
                                            type="monotone"
                                            dataKey="value"
                                            stroke={token.colorSuccess}
                                            strokeWidth={3}
                                        />
                                    </LineChart>
                                </ResponsiveContainer>
                            </div>
                        )}
=======
                                <XAxis dataKey="name" />
                                <YAxis allowDecimals={false} />
                                <Tooltip formatter={(value: number) => [value, "Số giao dịch"]} />
                                <Line type="monotone" dataKey="value" stroke={token.colorPrimary} strokeWidth={3} />
                            </LineChart>
                        </ResponsiveContainer>
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
                    </div>
                </Card>

                <Card
                    style={{ flex: "1 1 35%", boxShadow: "0 2px 8px rgba(0,0,0,0.04)" }}
                    title={
                        <Title level={5} style={{ margin: 0 }}>
                            Giao dịch gần đây
                        </Title>
                    }
                    extra={
                        <Button type="link" onClick={() => navigate("/admin/orders")}>
                            Xem tất cả →
                        </Button>
                    }
                >
                    <Table
                        columns={recentColumns}
                        dataSource={recentOrders}
                        loading={isLoading}
                        pagination={false}
                        size="small"
                    />
                </Card>
            </Flex>
            <Card
                title="Danh sách cầm đồ đang hoạt động"
                extra={
                    <Button type="link" onClick={() => navigate("/admin/products")}>
                        Xem tất cả →
                    </Button>
                }
            >
                <Table
                    rowKey="id"
                    columns={productColumns}
                    dataSource={products}
                    loading={productLoading}
                    size="middle"
                    pagination={false}
                    onRow={(record: any) => ({
                        onClick: () => navigate(`/admin/products/${record.id}`)
                    })}
                />
            </Card>
<<<<<<< HEAD

            <ExtensionManagementFeature pageSize={5} showAllLink />
=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
        </Flex>
    );
};

export default AdminDashboardPage;
