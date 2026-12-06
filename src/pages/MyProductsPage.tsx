<<<<<<< HEAD
import { useExtendContract } from "@/hooks/useProduct";
import { useMyProducts } from "@/hooks/useProducts";
import { calcActualDays, calcRedemption } from "@/lib/pawning";
import { PaymentMethod } from "@/type/order.type";
import { Product } from "@/type/product.type";
import {
    CalendarOutlined,
    DollarOutlined,
    InfoCircleOutlined,
    ReloadOutlined
} from "@ant-design/icons";
import { Alert, Badge, Button, Card, Col, Empty, Row, Space, Spin, Tag, Tooltip, Typography, message } from "antd";
import dayjs from "dayjs";
import { useState } from "react";
import { useNavigate } from "react-router-dom";
import ExtensionModal from "@/components/ExtensionModal";
=======
import { useMyProducts } from "@/hooks/useProducts";
import { Product } from "@/type/product.type";
import { CalendarOutlined, DollarOutlined } from "@ant-design/icons";
import { Alert, Badge, Button, Card, Col, Empty, Row, Space, Spin, Tag, Typography } from "antd";
import dayjs from "dayjs";
import { useNavigate } from "react-router-dom";
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303

const { Title, Text } = Typography;

const MyProductsPage = () => {
    const { products, isLoading, isError, error } = useMyProducts();
<<<<<<< HEAD
    const { extendContract, isExtending } = useExtendContract();
    const navigate = useNavigate();
    const [extensionTarget, setExtensionTarget] = useState<Product | null>(null);
    const [messageApi, contextHolder] = message.useMessage();
=======
    const navigate = useNavigate();
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303

    const formatCurrency = (value: number) => {
        return new Intl.NumberFormat("vi-VN", {
            style: "currency",
            currency: "VND"
        }).format(value);
    };

    const getStatusTag = (status?: string) => {
        switch (status) {
            case "ACTIVE":
                return <Tag color="processing">Đang cầm cố</Tag>;
<<<<<<< HEAD
            case "NEW":
                return <Tag color="cyan">Mới</Tag>;
=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
            case "EXPIRED":
                return <Tag color="error">Đã quá hạn</Tag>;
            case "LIQUIDATION":
                return <Tag color="warning">Đang thanh lý</Tag>;
            case "SOLD_OUT":
                return <Tag color="default">Đã thanh lý</Tag>;
            case "REDEEMED":
                return <Tag color="success">Đã chuộc</Tag>;
            default:
                return <Tag color="blue">{status}</Tag>;
        }
    };

<<<<<<< HEAD
    const handleExtend = async (extensionDays: number, paymentMethod: PaymentMethod) => {
        if (!extensionTarget) return;
        try {
            const result = await extendContract({
                id: extensionTarget.id,
                extensionDays,
                paymentMethod
            });
            setExtensionTarget(null);

            // Chuyển khách tới trang thanh toán phí gia hạn.
            // Ngày hợp đồng chỉ được cập nhật sau khi thanh toán thành công.
            if (result.paymentUrl) {
                messageApi.loading({
                    content: "Đang chuyển tới trang thanh toán phí gia hạn...",
                    key: "extension"
                });
                window.location.href = result.paymentUrl;
                return;
            }

            // Thanh toán bằng QR ngân hàng — chuyển tới trang hiển thị mã QR
            if (paymentMethod === PaymentMethod.BANK_QR && result.orderId) {
                messageApi.loading({
                    content: "Đang tạo mã QR thanh toán...",
                    key: "extension"
                });
                navigate(`/payment/bank-qr/${result.orderId}?type=extension`);
                return;
            }

            messageApi.success(
                `Gia hạn thành công ${result.extensionDays} ngày. Ngày kết thúc mới: ${dayjs(
                    result.endDate
                ).format("DD/MM/YYYY")}`
            );
        } catch (err: any) {
            messageApi.error(err?.response?.data?.message || "Gia hạn thất bại, vui lòng thử lại");
        }
    };

=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
    if (isLoading) {
        return (
            <div style={{ display: "flex", justifyContent: "center", alignItems: "center", minHeight: "60vh" }}>
                <Spin size="large" tip="Đang tải danh sách sản phẩm..." />
            </div>
        );
    }

    if (isError) {
        return (
            <div style={{ padding: "24px" }}>
                <Alert message="Lỗi" description={(error as Error).message} type="error" showIcon />
            </div>
        );
    }

    return (
        <div style={{ padding: "40px 24px", maxWidth: 1200, margin: "0 auto" }}>
<<<<<<< HEAD
            {contextHolder}
=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
            <div style={{ marginBottom: 32, display: "flex", justifyContent: "space-between", alignItems: "flex-end" }}>
                <div>
                    <Text className="lux-eyebrow">Hồ sơ tài sản</Text>
                    <Title
                        level={2}
                        style={{ margin: "6px 0 4px", fontWeight: 600, fontFamily: "var(--lux-font-display)" }}
                    >
<<<<<<< HEAD
                        Sản phẩm đang thế chấp
                    </Title>
                    <Text type="secondary">Danh sách các tài sản bạn đang thế chấp tại hệ thống</Text>
=======
                        Sản phẩm của tôi
                    </Title>
                    <Text type="secondary">Danh sách các tài sản bạn đã cầm cố tại hệ thống</Text>
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
                </div>
                <Badge count={products.length} overflowCount={999} color="#b99256">
                    <div
                        style={{
                            padding: "8px 16px",
                            background: "#fffdfa",
                            borderRadius: 999,
                            border: "1px solid rgba(20,17,15,0.08)",
                            boxShadow: "0 10px 28px -22px rgba(20,17,15,0.5)",
                            fontSize: 13,
                            fontWeight: 600
                        }}
                    >
                        Tổng số tài sản
                    </div>
                </Badge>
            </div>

            {products.length === 0 ? (
                <Card
                    style={{
                        textAlign: "center",
                        padding: "60px 0",
                        borderRadius: 18,
                        border: "1px solid rgba(20,17,15,0.08)"
                    }}
                >
                    <Empty
                        image={Empty.PRESENTED_IMAGE_SIMPLE}
                        description={
                            <Space direction="vertical">
                                <Text strong style={{ fontSize: 18 }}>
                                    Bạn chưa có sản phẩm nào
                                </Text>
                                <Text type="secondary">Các sản phẩm bạn cầm cố sẽ xuất hiện tại đây</Text>
                            </Space>
                        }
                    >
                        <Button
                            type="primary"
                            size="large"
                            onClick={() => navigate("/")}
                            style={{ marginTop: 16, borderRadius: 999, fontWeight: 700 }}
                        >
                            Khám phá ngay
                        </Button>
                    </Empty>
                </Card>
            ) : (
                <Row gutter={[24, 24]}>
<<<<<<< HEAD
                    {products.map((product: Product) => {
                        // Sản phẩm đã bán (SOLD_OUT), đã chuộc (REDEEMED) hoặc đang thanh lý
                        // (LIQUIDATION) thì không hiển thị tổng tiền chuộc
                        const isPawning =
                            product.status !== "SOLD_OUT" &&
                            product.status !== "REDEEMED" &&
                            product.status !== "LIQUIDATION";
                        const actualDays = calcActualDays(product.startDate, product.endDate);
                        // Tiền gốc = giá thế chấp gốc (giữ nguyên sau khi đăng thanh lý)
                        const principal = product.pawnPrice ?? product.price;
                        const redemption = calcRedemption(principal, actualDays);
                        const isLiquidation = product.status === "LIQUIDATION";
                        // Chỉ sản phẩm NEW mới được gia hạn — không giới hạn số lần
                        const canExtend = product.status === "NEW";

                        return (
                            <Col xs={24} sm={12} lg={8} key={product.id}>
                                <Card
                                    hoverable
                                    className="my-product-card"
                                    style={{
                                        borderRadius: 18,
                                        overflow: "hidden",
                                        border: "1px solid rgba(20,17,15,0.08)",
                                        transition: "all 0.3s cubic-bezier(0.23, 1, 0.32, 1)"
                                    }}
                                    bodyStyle={{ padding: 20 }}
                                    cover={
                                        <div
                                            style={{
                                                height: 200,
                                                overflow: "hidden",
                                                position: "relative",
                                                background: "#f2ece1"
                                            }}
                                        >
                                            <img
                                                alt={product.name}
                                                src={
                                                    product.image ||
                                                    "https://placehold.co/400x300/f5f5f7/b0b0b0?text=No+Image"
                                                }
                                                style={{ width: "100%", height: "100%", objectFit: "cover" }}
                                            />
                                            <div style={{ position: "absolute", top: 12, right: 12 }}>
                                                {getStatusTag(product.status)}
                                            </div>
                                        </div>
                                    }
                                >
                                    <div style={{ marginBottom: 16 }}>
                                        <Tag color="blue" style={{ marginBottom: 8, borderRadius: 4 }}>
                                            {product.category?.name || "Khác"}
                                        </Tag>
                                        <Title
                                            level={4}
                                            style={{ margin: "0 0 8px 0", fontSize: 18, fontWeight: 700 }}
                                            ellipsis={{ rows: 1 }}
                                        >
                                            {product.name}
                                        </Title>
                                        <Text type="secondary" style={{ fontSize: 12 }}>
                                            Mã sản phẩm: <Text code>{product.code}</Text>
                                        </Text>
                                    </div>

                                    <Space direction="vertical" style={{ width: "100%", marginBottom: 16 }} size={12}>
                                        <div
                                            style={{
                                                display: "flex",
                                                justifyContent: "space-between",
                                                alignItems: "center"
                                            }}
                                        >
                                            <Space size={8}>
                                                <CalendarOutlined style={{ color: "#1890ff" }} />
                                                <Text type="secondary">Ngày bắt đầu</Text>
                                            </Space>
                                            <Text strong>{dayjs(product.startDate).format("DD/MM/YYYY")}</Text>
                                        </div>
                                        <div
                                            style={{
                                                display: "flex",
                                                justifyContent: "space-between",
                                                alignItems: "center"
                                            }}
                                        >
                                            <Space size={8}>
                                                <CalendarOutlined style={{ color: "#ff4d4f" }} />
                                                <Text type="secondary">Ngày kết thúc</Text>
                                            </Space>
                                            <Text strong>{dayjs(product.endDate).format("DD/MM/YYYY")}</Text>
                                        </div>
                                        <div
                                            style={{
                                                display: "flex",
                                                justifyContent: "space-between",
                                                alignItems: "center",
                                                background: "#faf7f1",
                                                padding: "8px 12px",
                                                borderRadius: 8
                                            }}
                                        >
                                            <Space size={8}>
                                                <DollarOutlined style={{ color: "#8d6b36" }} />
                                                <Text type="secondary">Định giá</Text>
                                            </Space>
                                            <Text strong style={{ fontSize: 16, color: "#8d6b36" }}>
                                                {formatCurrency(product.price)}
                                            </Text>
                                        </div>

                                        {isPawning && (
                                            <div
                                                style={{
                                                    background: "linear-gradient(135deg, #8d6b36 0%, #b08d4f 100%)",
                                                    padding: "12px 14px",
                                                    borderRadius: 10,
                                                    color: "#fff"
                                                }}
                                            >
                                                <div
                                                    style={{
                                                        display: "flex",
                                                        justifyContent: "space-between",
                                                        alignItems: "center",
                                                        marginBottom: 8
                                                    }}
                                                >
                                                    <Text style={{ color: "#fff", fontWeight: 600, fontSize: 13 }}>
                                                        Tổng tiền chuộc
                                                    </Text>
                                                    <Tooltip
                                                        title={
                                                            <div style={{ fontSize: 12, lineHeight: 1.8 }}>
                                                                <div>
                                                                    Tiền gốc: {formatCurrency(redemption.principal)}
                                                                </div>
                                                                <div>
                                                                    Tiền lãi (0,05% × {redemption.actualDays} ngày):{" "}
                                                                    {formatCurrency(redemption.interest)}
                                                                </div>
                                                                <div>
                                                                    Phí dịch vụ (0,07% × {redemption.billableDays}{" "}
                                                                    ngày): {formatCurrency(redemption.serviceFee)}
                                                                </div>
                                                            </div>
                                                        }
                                                    >
                                                        <InfoCircleOutlined style={{ color: "#fff", cursor: "help" }} />
                                                    </Tooltip>
                                                </div>
                                                <Text strong style={{ color: "#fff", fontSize: 20, display: "block" }}>
                                                    {formatCurrency(redemption.total)}
                                                </Text>
                                                <Text
                                                    style={{
                                                        color: "rgba(255,255,255,0.85)",
                                                        fontSize: 11,
                                                        display: "block",
                                                        marginTop: 4
                                                    }}
                                                >
                                                    "Tiền gốc + Tiền lãi + Phí dịch vụ"
                                                </Text>
                                            </div>
                                        )}

                                        {isLiquidation && (
                                            <div
                                                style={{
                                                    background: "linear-gradient(135deg, #b0392e 0%, #d1604f 100%)",
                                                    padding: "12px 14px",
                                                    borderRadius: 10,
                                                    color: "#fff"
                                                }}
                                            >
                                                <Text style={{ color: "#fff", fontWeight: 600, fontSize: 13 }}>
                                                    Giá đăng thanh lý
                                                </Text>
                                                <Text strong style={{ color: "#fff", fontSize: 20, display: "block" }}>
                                                    {formatCurrency(product.liquidationPrice ?? product.price)}
                                                </Text>
                                                <Text
                                                    style={{
                                                        color: "rgba(255,255,255,0.85)",
                                                        fontSize: 11,
                                                        display: "block",
                                                        marginTop: 4
                                                    }}
                                                >
                                                    Sản phẩm đang được bán với giá này
                                                </Text>
                                            </div>
                                        )}
                                    </Space>

                                    <div
                                        style={{
                                            paddingTop: 16,
                                            borderTop: "1px solid rgba(20,17,15,0.08)",
                                            display: "flex",
                                            justifyContent: "flex-end",
                                            alignItems: "center",
                                            gap: 12
                                        }}
                                    >
                                        {canExtend && (
                                            <Button
                                                type="primary"
                                                icon={<ReloadOutlined />}
                                                onClick={() => setExtensionTarget(product)}
                                                style={{
                                                    borderRadius: 999,
                                                    fontWeight: 600,
                                                    background: "linear-gradient(135deg, #e3c68e, #b99256)",
                                                    color: "#14110f",
                                                    border: "none"
                                                }}
                                            >
                                                Gia hạn
                                            </Button>
                                        )}
                                        <Button
                                            type="link"
                                            onClick={() => navigate(`/products/${product.id}`)}
                                            style={{ padding: 0, fontWeight: 600 }}
                                        >
                                            Xem chi tiết →
                                        </Button>
                                    </div>
                                </Card>
                            </Col>
                        );
                    })}
=======
                    {products.map((product: Product) => (
                        <Col xs={24} sm={12} lg={8} key={product.id}>
                            <Card
                                hoverable
                                className="my-product-card"
                                style={{
                                    borderRadius: 18,
                                    overflow: "hidden",
                                    border: "1px solid rgba(20,17,15,0.08)",
                                    transition: "all 0.3s cubic-bezier(0.23, 1, 0.32, 1)"
                                }}
                                bodyStyle={{ padding: 20 }}
                                cover={
                                    <div
                                        style={{
                                            height: 200,
                                            overflow: "hidden",
                                            position: "relative",
                                            background: "#f2ece1"
                                        }}
                                    >
                                        <img
                                            alt={product.name}
                                            src={
                                                product.image ||
                                                "https://placehold.co/400x300/f5f5f7/b0b0b0?text=No+Image"
                                            }
                                            style={{ width: "100%", height: "100%", objectFit: "cover" }}
                                        />
                                        <div style={{ position: "absolute", top: 12, right: 12 }}>
                                            {getStatusTag(product.status)}
                                        </div>
                                    </div>
                                }
                            >
                                <div style={{ marginBottom: 16 }}>
                                    <Tag color="blue" style={{ marginBottom: 8, borderRadius: 4 }}>
                                        {product.category?.name || "Khác"}
                                    </Tag>
                                    <Title
                                        level={4}
                                        style={{ margin: "0 0 8px 0", fontSize: 18, fontWeight: 700 }}
                                        ellipsis={{ rows: 1 }}
                                    >
                                        {product.name}
                                    </Title>
                                    <Text type="secondary" style={{ fontSize: 12 }}>
                                        Mã sản phẩm: <Text code>{product.code}</Text>
                                    </Text>
                                </div>

                                <Space direction="vertical" style={{ width: "100%", marginBottom: 16 }} size={12}>
                                    <div
                                        style={{
                                            display: "flex",
                                            justifyContent: "space-between",
                                            alignItems: "center"
                                        }}
                                    >
                                        <Space size={8}>
                                            <CalendarOutlined style={{ color: "#1890ff" }} />
                                            <Text type="secondary">Ngày bắt đầu</Text>
                                        </Space>
                                        <Text strong>{dayjs(product.startDate).format("DD/MM/YYYY")}</Text>
                                    </div>
                                    <div
                                        style={{
                                            display: "flex",
                                            justifyContent: "space-between",
                                            alignItems: "center"
                                        }}
                                    >
                                        <Space size={8}>
                                            <CalendarOutlined style={{ color: "#ff4d4f" }} />
                                            <Text type="secondary">Ngày kết thúc</Text>
                                        </Space>
                                        <Text strong>{dayjs(product.endDate).format("DD/MM/YYYY")}</Text>
                                    </div>
                                    <div
                                        style={{
                                            display: "flex",
                                            justifyContent: "space-between",
                                            alignItems: "center",
                                            background: "#faf7f1",
                                            padding: "8px 12px",
                                            borderRadius: 8
                                        }}
                                    >
                                        <Space size={8}>
                                            <DollarOutlined style={{ color: "#8d6b36" }} />
                                            <Text type="secondary">Định giá</Text>
                                        </Space>
                                        <Text strong style={{ fontSize: 16, color: "#8d6b36" }}>
                                            {formatCurrency(product.price)}
                                        </Text>
                                    </div>
                                </Space>

                                <div
                                    style={{
                                        paddingTop: 16,
                                        borderTop: "1px solid rgba(20,17,15,0.08)",
                                        display: "flex",
                                        justifyContent: "flex-end"
                                    }}
                                >
                                    <Button
                                        type="link"
                                        onClick={() => navigate(`/products/${product.id}`)}
                                        style={{ padding: 0, fontWeight: 600 }}
                                    >
                                        Xem chi tiết →
                                    </Button>
                                </div>
                            </Card>
                        </Col>
                    ))}
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
                </Row>
            )}

            <style>{`
                .my-product-card:hover {
                    transform: translateY(-8px);
                    box-shadow: 0 12px 24px rgba(0,0,0,0.1) !important;
                }
                .my-product-card .ant-card-cover img {
                    transition: transform 0.5s ease;
                }
                .my-product-card:hover .ant-card-cover img {
                    transform: scale(1.05);
                }
            `}</style>
<<<<<<< HEAD

            <ExtensionModal
                open={!!extensionTarget}
                product={extensionTarget}
                loading={isExtending}
                onCancel={() => setExtensionTarget(null)}
                onConfirm={handleExtend}
            />
=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
        </div>
    );
};

export default MyProductsPage;
