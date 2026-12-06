// [UI ONLY] Trang quản lý gia hạn hợp đồng thế chấp (ADMIN)
import ExtensionManagementFeature from "@/features/ExtensionManagementFeature";
import { useExtensionManagement } from "@/hooks/useExtension";
import { NUMBER_FONT_FAMILY } from "@/lib/typography";
import { ReloadOutlined } from "@ant-design/icons";
import { Button, Card, Col, Flex, Row, Statistic, theme, Typography } from "antd";
import React from "react";

const { Title, Text } = Typography;

/**
 * Quản lý gia hạn: thống kê tổng quan + bảng chi tiết các hợp đồng thế chấp.
 */
const AdminExtensionsPage: React.FC = () => {
    const { token } = theme.useToken();

    // Lấy toàn bộ để tính thống kê tổng quan
    const { data, isFetching, refetch } = useExtensionManagement({
        page: 0,
        size: 1000,
        filter: "ALL"
    });

    const rows = data?.data || [];

    const stats = rows.reduce(
        (acc, item) => {
            acc.totalFee += item.totalExtensionFee ?? 0;
            acc.totalRedemption += item.redemptionTotal ?? 0;
            if ((item.extensionCount ?? 0) > 0) acc.extended += 1;
            return acc;
        },
        { totalFee: 0, totalRedemption: 0, extended: 0 }
    );

    const formatCurrency = (value: number) =>
        new Intl.NumberFormat("vi-VN", {
            style: "currency",
            currency: "VND",
            maximumFractionDigits: 0
        }).format(value);

    return (
        <Flex vertical gap={24}>
            <Flex align="center" justify="space-between" wrap="wrap" gap={16}>
                <Flex vertical gap={4}>
                    <Title level={4} style={{ margin: 0 }}>
                        Quản lý gia hạn
                    </Title>
                    <Text type="secondary" style={{ fontSize: 12 }}>
                        Theo dõi gia hạn hợp đồng thế chấp — không giới hạn số lần gia hạn
                    </Text>
                </Flex>
                <Button icon={<ReloadOutlined />} onClick={() => refetch()} loading={isFetching}>
                    Làm mới
                </Button>
            </Flex>

            <Row gutter={[16, 16]}>
                <Col xs={24} sm={12} lg={8}>
                    <Card style={{ boxShadow: "0 2px 8px rgba(0,0,0,0.04)" }}>
                        <Statistic
                            title="Hợp đồng đang thế chấp"
                            value={rows.length}
                            valueStyle={{ color: token.colorPrimary, fontFamily: NUMBER_FONT_FAMILY }}
                        />
                    </Card>
                </Col>
                <Col xs={24} sm={12} lg={8}>
                    <Card style={{ boxShadow: "0 2px 8px rgba(0,0,0,0.04)" }}>
                        <Statistic
                            title="Hợp đồng đã gia hạn"
                            value={stats.extended}
                            valueStyle={{ color: token.colorSuccess, fontFamily: NUMBER_FONT_FAMILY }}
                        />
                    </Card>
                </Col>
                <Col xs={24} sm={12} lg={8}>
                    <Card style={{ boxShadow: "0 2px 8px rgba(0,0,0,0.04)" }}>
                        <Statistic
                            title="Tiền gia hạn đã thu"
                            value={stats.totalFee}
                            precision={0}
                            prefix="₫"
                            valueStyle={{
                                color: token.colorSuccess,
                                fontSize: 20,
                                fontFamily: NUMBER_FONT_FAMILY
                            }}
                        />
                    </Card>
                </Col>
            </Row>

            <ExtensionManagementFeature pageSize={10} />

            <Text type="secondary" style={{ fontSize: 12 }}>
                Tổng tiền chuộc hiện tại của các hợp đồng:{" "}
                <Text strong style={{ fontFamily: NUMBER_FONT_FAMILY }}>
                    {formatCurrency(stats.totalRedemption)}
                </Text>{" "}
                (không bao gồm tiền gia hạn — tiền gia hạn đã thanh toán riêng qua Stripe).
            </Text>
        </Flex>
    );
};

export default AdminExtensionsPage;
