// [UI ONLY] Bảng quản lý gia hạn hợp đồng thế chấp — dùng trong Admin Dashboard
import { useExtensionManagement } from "@/hooks/useExtension";
import { NUMBER_FONT_FAMILY } from "@/lib/typography";
import { ExtensionFilter } from "@/type/extension.type";
import {
    CalendarOutlined,
    CheckCircleOutlined,
    ClockCircleOutlined,
    ExclamationCircleOutlined,
    ReloadOutlined,
    SearchOutlined
} from "@ant-design/icons";
import { Button, Card, Flex, Input, Select, Space, Table, Tag, Typography, theme } from "antd";
import dayjs from "dayjs";
import React, { useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";

const { Title, Text } = Typography;
const { Option } = Select;

interface ExtensionManagementFeatureProps {
    /** Số bản ghi mỗi trang */
    pageSize?: number;
    /** Hiển thị link tới trang quản lý gia hạn đầy đủ */
    showAllLink?: boolean;
}

/**
 * Quản lý gia hạn: theo dõi số lần gia hạn của mỗi hợp đồng, tiền gia hạn đã thu,
 * kỳ hạn hiện tại và trạng thái thanh toán.
 */
const ExtensionManagementFeature: React.FC<ExtensionManagementFeatureProps> = ({
    pageSize = 8,
    showAllLink = false
}) => {
    const { token } = theme.useToken();
    const navigate = useNavigate();

    const [filter, setFilter] = useState<ExtensionFilter>("ALL");
    const [searchText, setSearchText] = useState("");
    const [debouncedSearch, setDebouncedSearch] = useState("");
    const [page, setPage] = useState(0);

    // Debounce ô tìm kiếm
    useEffect(() => {
        const handler = setTimeout(() => {
            setDebouncedSearch(searchText);
            setPage(0);
        }, 400);
        return () => clearTimeout(handler);
    }, [searchText]);

    const { data, isLoading, isFetching, refetch } = useExtensionManagement({
        page,
        size: pageSize,
        filter,
        name: debouncedSearch || undefined
    });

    const rows = data?.data || [];
    const totalElements = data?.totalElements || 0;

    const formatCurrency = (value?: number) =>
        new Intl.NumberFormat("vi-VN", {
            style: "currency",
            currency: "VND",
            maximumFractionDigits: 0
        }).format(value ?? 0);

    /** Trạng thái thanh toán của lần gia hạn gần nhất */
    const paymentStatusTag = (status?: string) => {
        switch (status) {
            case "SUCCESS":
                return (
                    <Tag bordered={false} color="success" icon={<CheckCircleOutlined />}>
                        Đã thanh toán
                    </Tag>
                );
            case "PENDING":
                return (
                    <Tag bordered={false} color="processing" icon={<ClockCircleOutlined />}>
                        Chờ thanh toán
                    </Tag>
                );
            case "REFUNDED":
                return (
                    <Tag bordered={false} color="warning">
                        Đã hoàn tiền
                    </Tag>
                );
            case "FAILED":
                return (
                    <Tag bordered={false} color="error" icon={<ExclamationCircleOutlined />}>
                        Thất bại
                    </Tag>
                );
            default:
                return <Tag bordered={false}>Chưa gia hạn</Tag>;
        }
    };

    const columns = useMemo(
        () => [
            {
                title: "Sản phẩm",
                key: "product",
                render: (_: any, record: any) => (
                    <Flex vertical gap={2}>
                        <Text strong style={{ fontSize: 13, fontFamily: NUMBER_FONT_FAMILY }}>
                            {record.productName}
                        </Text>
                        <Text type="secondary" style={{ fontSize: 11 }}>
                            {record.productCode} · {record.customerName || "—"}
                        </Text>
                    </Flex>
                )
            },
            {
                title: "Kỳ hạn hiện tại",
                key: "period",
                render: (_: any, record: any) => (
                    <Flex vertical gap={2}>
                        <Text style={{ fontSize: 12 }}>
                            {record.startDate ? dayjs(record.startDate).format("DD/MM/YYYY") : "—"}
                            {" → "}
                            {record.endDate ? dayjs(record.endDate).format("DD/MM/YYYY") : "—"}
                        </Text>
                        {record.endDate && (
                            <Text type="secondary" style={{ fontSize: 11, fontFamily: NUMBER_FONT_FAMILY }}>
                                Còn {dayjs(record.endDate).diff(dayjs(), "day")} ngày
                            </Text>
                        )}
                    </Flex>
                )
            },
            {
                title: "Tiền gia hạn đã thu",
                key: "fee",
                align: "right" as const,
                render: (_: any, record: any) => (
                    <Text style={{ fontWeight: 600, color: token.colorSuccess, fontFamily: NUMBER_FONT_FAMILY }}>
                        {formatCurrency(record.totalExtensionFee)}
                    </Text>
                )
            },
            {
                title: "Tổng tiền chuộc",
                key: "redemption",
                align: "right" as const,
                render: (_: any, record: any) => (
                    <Text style={{ fontWeight: 600, fontFamily: NUMBER_FONT_FAMILY }}>
                        {formatCurrency(record.redemptionTotal)}
                    </Text>
                )
            },
            {
                title: "Thanh toán gần nhất",
                key: "payment",
                render: (_: any, record: any) => (
                    <Flex vertical gap={2}>
                        {paymentStatusTag(record.lastPaymentStatus)}
                        {record.lastExtensionDays && (
                            <Text type="secondary" style={{ fontSize: 11, fontFamily: NUMBER_FONT_FAMILY }}>
                                +{record.lastExtensionDays} ngày
                            </Text>
                        )}
                    </Flex>
                )
            }
        ],
        [token]
    );

    return (
        <Card
            style={{ boxShadow: "0 2px 8px rgba(0,0,0,0.04)" }}
            title={
                <Flex vertical gap={4}>
                    <Title level={5} style={{ margin: 0 }}>
                        Quản lý gia hạn hợp đồng
                    </Title>
                    <Text type="secondary" style={{ fontSize: 12 }}>
                        Theo dõi gia hạn hợp đồng thế chấp — không giới hạn số lần gia hạn
                    </Text>
                </Flex>
            }
            extra={
                <Space wrap>
                    {showAllLink && (
                        <Button type="link" onClick={() => navigate("/admin/extensions")}>
                            Xem tất cả →
                        </Button>
                    )}
                    <Input
                        placeholder="Tìm sản phẩm / khách hàng..."
                        prefix={<SearchOutlined style={{ color: token.colorTextDescription }} />}
                        style={{ width: 220, borderRadius: 8 }}
                        allowClear
                        value={searchText}
                        onChange={(e) => setSearchText(e.target.value)}
                    />
                    <Select
                        value={filter}
                        style={{ width: 190, borderRadius: 8 }}
                        onChange={(value) => {
                            setFilter(value);
                            setPage(0);
                        }}
                        options={[
                            { label: "Tất cả hợp đồng", value: "ALL" },
                            { label: "Đã gia hạn", value: "EXTENDED" }
                        ]}
                    />
                    <Button
                        icon={<ReloadOutlined />}
                        onClick={() => refetch()}
                        loading={isFetching}
                        aria-label="Làm mới"
                    />
                </Space>
            }
        >
            <Table
                rowKey="productId"
                columns={columns}
                dataSource={rows}
                loading={isLoading}
                size="middle"
                scroll={{ x: 800 }}
                pagination={{
                    current: page + 1,
                    total: totalElements,
                    pageSize,
                    showSizeChanger: false,
                    showTotal: (total) => `Tổng ${total} hợp đồng`,
                    onChange: (current) => setPage(current - 1)
                }}
                locale={{
                    emptyText: (
                        <Flex vertical align="center" gap={8} style={{ padding: "24px 0" }}>
                            <CalendarOutlined style={{ fontSize: 28, color: token.colorTextDisabled }} />
                            <Text type="secondary">Chưa có hợp đồng gia hạn nào</Text>
                        </Flex>
                    )
                }}
            />
        </Card>
    );
};

export default ExtensionManagementFeature;
