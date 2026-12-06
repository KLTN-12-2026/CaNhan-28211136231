import { useOrder } from "@/hooks/useOrder";
<<<<<<< HEAD
import { PRICE_FONT_FAMILY } from "@/lib/pricing";
=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
import { OrderDetailResponse, OrderStatus } from "@/type/order.type";
import { CalendarOutlined, EyeOutlined } from "@ant-design/icons";
import { Button, Card, Empty, Flex, Space, Table, Tag, Typography } from "antd";
import { useNavigate } from "react-router-dom";

const { Title, Text } = Typography;

const OrdersPage = () => {
    const { useGetOrders } = useOrder();
    const { data: orders, isLoading } = useGetOrders();
    const navigate = useNavigate();

    const getStatusColor = (status: OrderStatus) => {
        switch (status) {
            case OrderStatus.PAID:
            case OrderStatus.COMPLETED:
                return "success";
            case OrderStatus.PENDING:
                return "processing";
            case OrderStatus.CANCELLED:
            case OrderStatus.FAILED:
                return "error";
            case OrderStatus.SHIPPING:
                return "warning";
            default:
                return "default";
        }
    };

    const getStatusLabel = (status: OrderStatus) => {
        switch (status) {
            case OrderStatus.PAID:
                return "Đã thanh toán";
            case OrderStatus.COMPLETED:
                return "Hoàn thành";
            case OrderStatus.PENDING:
                return "Chờ thanh toán";
            case OrderStatus.CANCELLED:
                return "Đã hủy";
            case OrderStatus.FAILED:
                return "Thanh toán thất bại";
            case OrderStatus.SHIPPING:
                return "Đang giao hàng";
            default:
                return status;
        }
    };

    const columns = [
        {
            title: "Mã đơn hàng",
            key: "orderCode",
            render: (_: any, record: OrderDetailResponse) => (
                <Text strong>#{record.orderId || record.orderCode || record.id}</Text>
            )
        },
        {
            title: "Ngày đặt",
            dataIndex: "createdAt",
            key: "createdAt",
            render: (date: string) => (
                <Space>
                    <CalendarOutlined style={{ color: "#8c8c8c" }} />
                    {new Date(date).toLocaleDateString("vi-VN")}
                </Space>
            )
        },
        {
            title: "Số lượng sản phẩm",
            dataIndex: "items",
            key: "itemsCount",
            render: (items: any[]) => items?.length || 0
        },
        {
            title: "Tổng cộng",
            dataIndex: "totalAmount",
            key: "totalAmount",
            render: (amount: number) => (
<<<<<<< HEAD
                <Text strong style={{ color: "#8d6b36", fontFamily: PRICE_FONT_FAMILY }}>
=======
                <Text strong style={{ color: "#8d6b36" }}>
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
                    {amount?.toLocaleString()} vnd
                </Text>
            )
        },
        {
            title: "Trạng thái",
            key: "status",
            render: (_: any, record: OrderDetailResponse) => {
                const currentStatus = record.orderStatus || record.status;
                return (
                    <Tag color={getStatusColor(currentStatus)} style={{ borderRadius: 4 }}>
                        {getStatusLabel(currentStatus)}
                    </Tag>
                );
            }
        },
        {
            title: "Thao tác",
            key: "action",
            render: (_: any, record: OrderDetailResponse) => (
                <Button
                    type="link"
                    icon={<EyeOutlined />}
                    onClick={() => navigate(`/orders/${record.id || record.orderId}`)}
                >
                    Chi tiết
                </Button>
            )
        }
    ];

    return (
        <div style={{ padding: "40px 24px", maxWidth: 1200, margin: "0 auto" }}>
            <Flex vertical gap={6} style={{ marginBottom: 28 }}>
                <Text className="lux-eyebrow">Lịch sử</Text>
                <Title level={2} style={{ margin: 0, fontWeight: 600, fontFamily: "var(--lux-font-display)" }}>
                    Đơn hàng của bạn
                </Title>
            </Flex>

            <Card
                bordered={false}
                style={{
                    borderRadius: 18,
                    border: "1px solid rgba(20,17,15,0.08)",
                    boxShadow: "0 16px 44px -32px rgba(20,17,15,0.5)"
                }}
            >
                <Table
                    columns={columns}
                    dataSource={Array.isArray(orders) ? orders : (orders as any)?.data || []}
                    loading={isLoading}
                    rowKey={(record) => record.id || record.orderId || Math.random()}
                    locale={{
                        emptyText: (
                            <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="Bạn chưa có đơn hàng nào">
                                <Button type="primary" onClick={() => navigate("/products")}>
                                    Mua sắm ngay
                                </Button>
                            </Empty>
                        )
                    }}
                    pagination={{ pageSize: 10 }}
                />
            </Card>
        </div>
    );
};

export default OrdersPage;
