import useAuth from "@/hooks/useAuth";
import { useCart } from "@/hooks/useCart";
import { useOrder } from "@/hooks/useOrder";
<<<<<<< HEAD
import { getEffectivePrice, getEffectivePriceType, sumEffectivePrice } from "@/lib/cartPricing";
import { PRICE_FONT_FAMILY, PRICE_TYPE_LABEL } from "@/lib/pricing";
=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
import { CartItem } from "@/type/cart.type";
import { PaymentMethod } from "@/type/order.type";
import {
    ArrowLeftOutlined,
    CreditCardOutlined,
    EnvironmentOutlined,
    PhoneOutlined,
    UserOutlined
} from "@ant-design/icons";
<<<<<<< HEAD
import { Button, Card, Col, Divider, Form, Input, Radio, Row, Space, Tag, Typography, message } from "antd";
=======
import { Button, Card, Col, Divider, Form, Input, Radio, Row, Space, Typography, message } from "antd";
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
import { useEffect } from "react";
import { useLocation, useNavigate } from "react-router-dom";

const { Title, Text, Paragraph } = Typography;

const CheckoutPage = () => {
    const location = useLocation();
    const navigate = useNavigate();
    const { cart } = useCart() as { cart: CartItem[] };
    const { currentUser } = useAuth();
    const { checkout, isCheckingOut } = useOrder();
    const [form] = Form.useForm();

    const cartItemIds = location.state?.cartItemIds as number[];

    useEffect(() => {
        if (currentUser) {
            form.setFieldsValue({
                shippingName: currentUser.name,
                shippingPhone: currentUser.phone,
                shippingAddress: currentUser.address
            });
        }
    }, [currentUser, form]);

    useEffect(() => {
        if (!cartItemIds || cartItemIds.length === 0) {
            message.warning("Vui lòng chọn sản phẩm để thanh toán");
            navigate("/mycart");
        }
    }, [cartItemIds, navigate]);

    const selectedItems = cart.filter((item) => cartItemIds?.includes(item.cartItemId));
<<<<<<< HEAD
    const subTotal = sumEffectivePrice(selectedItems, currentUser?.id);
=======
    const subTotal = selectedItems.reduce((sum, item) => sum + item.price * item.quantity, 0);
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
    const shippingFee = 0; // Free shipping for now
    const total = subTotal + shippingFee;

    const onFinish = (values: any) => {
        const request = {
            ...values,
            cartItemIds
        };

        checkout(request, {
            onSuccess: (res) => {
                if (res.paymentUrl) {
                    message.loading("Đang chuyển hướng đến cổng thanh toán...", 1.5);
                    window.location.href = res.paymentUrl;
<<<<<<< HEAD
                } else if (request.paymentMethod === PaymentMethod.BANK_QR) {
                    // Thanh toán QR ngân hàng — chuyển tới trang hiển thị mã QR
                    navigate(`/payment/bank-qr/${res.orderId}`);
=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
                } else {
                    message.success("Đặt hàng thành công!");
                    navigate("/orders/" + res.orderId);
                }
            },
            onError: (err: any) => {
                message.error(err?.response?.data?.message || "Có lỗi xảy ra khi tạo đơn hàng");
            }
        });
    };

    const formatCurrency = (value: number) => `${(value || 0).toLocaleString()} vnd`;

    return (
        <div
            style={{
                padding: "40px 24px",
                maxWidth: 1200,
                margin: "0 auto",
                minHeight: "100vh"
            }}
        >
            <Button
                icon={<ArrowLeftOutlined />}
                onClick={() => navigate("/mycart")}
                style={{ marginBottom: 24, borderRadius: 8 }}
            >
                Quay lại giỏ hàng
            </Button>

            <Row gutter={[32, 32]}>
                <Col xs={24} lg={15}>
                    <Title level={2} style={{ marginBottom: 32 }}>
                        Thanh toán
                    </Title>

                    <Form
                        form={form}
                        layout="vertical"
                        onFinish={onFinish}
                        initialValues={{ paymentMethod: PaymentMethod.STRIPE }}
                    >
                        <Card
                            title={
                                <Space>
                                    <EnvironmentOutlined /> Thông tin giao hàng
                                </Space>
                            }
                            bordered={false}
                            style={{
                                borderRadius: 18,
                                boxShadow: "0 16px 44px -32px rgba(20,17,15,0.5)",
                                marginBottom: 24
                            }}
                        >
                            <Row gutter={16}>
                                <Col span={12}>
                                    <Form.Item
                                        label="Họ và tên"
                                        name="shippingName"
                                        rules={[{ required: true, message: "Vui lòng nhập họ tên" }]}
                                    >
                                        <Input
                                            prefix={<UserOutlined />}
                                            placeholder="Nguyễn Văn A"
                                            size="large"
                                            style={{ borderRadius: 8 }}
                                        />
                                    </Form.Item>
                                </Col>
                                <Col span={12}>
                                    <Form.Item
                                        label="Số điện thoại"
                                        name="shippingPhone"
                                        rules={[
                                            {
                                                required: true,
                                                message: "Vui lòng nhập số điện thoại"
                                            },
                                            {
                                                pattern: /^[0-9]{10}$/,
                                                message: "Số điện thoại không hợp lệ"
                                            }
                                        ]}
                                    >
                                        <Input
                                            prefix={<PhoneOutlined />}
                                            placeholder="0123456789"
                                            size="large"
                                            style={{ borderRadius: 8 }}
                                        />
                                    </Form.Item>
                                </Col>
                            </Row>
                            <Form.Item
                                label="Địa chỉ giao hàng"
                                name="shippingAddress"
                                rules={[{ required: true, message: "Vui lòng nhập địa chỉ" }]}
                            >
                                <Input.TextArea
                                    placeholder="Số nhà, tên đường, phường/xã, quận/huyện, tỉnh/thành phố"
                                    rows={3}
                                    style={{ borderRadius: 8 }}
                                />
                            </Form.Item>
                            <Form.Item label="Ghi chú (tùy chọn)" name="note">
                                <Input.TextArea
                                    placeholder="Ghi chú về đơn hàng, ví dụ: Giao giờ hành chính"
                                    rows={2}
                                    style={{ borderRadius: 8 }}
                                />
                            </Form.Item>
                        </Card>

                        <Card
                            title={
                                <Space>
                                    <CreditCardOutlined /> Phương thức thanh toán
                                </Space>
                            }
                            bordered={false}
                            style={{
                                borderRadius: 18,
                                boxShadow: "0 16px 44px -32px rgba(20,17,15,0.5)"
                            }}
                        >
                            <Form.Item name="paymentMethod">
                                <Radio.Group style={{ width: "100%" }}>
                                    <Space direction="vertical" style={{ width: "100%" }}>
                                        <Radio.Button
                                            value={PaymentMethod.STRIPE}
                                            style={{
                                                width: "100%",
                                                height: "auto",
                                                padding: "16px",
                                                borderRadius: 12,
                                                display: "flex",
                                                alignItems: "center"
                                            }}
                                        >
                                            <Space>
                                                <img
                                                    src="https://upload.wikimedia.org/wikipedia/commons/b/ba/Stripe_Logo%2C_revised_2016.svg"
                                                    alt="Stripe"
                                                    height={20}
                                                />
                                                <Text strong>Thanh toán qua Stripe (Visa/Mastercard)</Text>
                                            </Space>
                                        </Radio.Button>
                                        <Radio.Button
<<<<<<< HEAD
                                            value={PaymentMethod.BANK_QR}
                                            style={{
                                                width: "100%",
                                                height: "auto",
                                                padding: "16px",
                                                borderRadius: 12,
                                                display: "flex",
                                                alignItems: "center"
                                            }}
                                        >
                                            <Space>
                                                <div
                                                    style={{
                                                        width: 20,
                                                        height: 20,
                                                        display: "flex",
                                                        alignItems: "center",
                                                        justifyContent: "center",
                                                        background: "#f0f0f0",
                                                        borderRadius: "50%"
                                                    }}
                                                >
                                                    🏦
                                                </div>
                                                <Text strong>
                                                    Thanh toán bằng QR ngân hàng (VietQR)
                                                </Text>
                                            </Space>
                                        </Radio.Button>
                                        <Radio.Button
=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
                                            value={PaymentMethod.COD}
                                            style={{
                                                width: "100%",
                                                height: "auto",
                                                padding: "16px",
                                                borderRadius: 12,
                                                display: "flex",
                                                alignItems: "center"
                                            }}
                                        >
                                            <Space>
                                                <div
                                                    style={{
                                                        width: 20,
                                                        height: 20,
                                                        display: "flex",
                                                        alignItems: "center",
                                                        justifyContent: "center",
                                                        background: "#f0f0f0",
                                                        borderRadius: "50%"
                                                    }}
                                                >
                                                    💵
                                                </div>
                                                <Text strong>Thanh toán khi nhận hàng (COD)</Text>
                                            </Space>
                                        </Radio.Button>
                                    </Space>
                                </Radio.Group>
                            </Form.Item>
                        </Card>
                    </Form>
                </Col>

                <Col xs={24} lg={9}>
                    <Card
                        bordered={false}
                        style={{
                            borderRadius: 20,
                            boxShadow: "0 22px 56px -34px rgba(20,17,15,0.55)",
                            position: "sticky",
                            top: 24
                        }}
                    >
                        <Title level={4} style={{ marginBottom: 24 }}>
                            Đơn hàng của bạn
                        </Title>
                        <div
                            style={{
                                maxHeight: "400px",
                                overflowY: "auto",
                                marginBottom: 24,
                                paddingRight: 8
                            }}
                        >
                            {selectedItems.map((item) => (
                                <div
                                    key={item.cartItemId}
                                    style={{
                                        display: "flex",
                                        gap: 16,
                                        marginBottom: 16,
                                        alignItems: "center"
                                    }}
                                >
                                    <img
                                        src={item.image || "https://via.placeholder.com/60"}
                                        alt={item.productName}
                                        style={{
                                            width: 60,
                                            height: 60,
                                            objectFit: "cover",
                                            borderRadius: 10,
                                            border: "1px solid #f0f0f0"
                                        }}
                                    />
                                    <div style={{ flex: 1 }}>
                                        <Text strong style={{ display: "block" }}>
                                            {item.productName || item.name}
                                        </Text>
<<<<<<< HEAD
                                        {(() => {
                                            const priceType = getEffectivePriceType(item, currentUser?.id);
                                            if (priceType === "ORIGINAL") return null;
                                            return (
                                                <Space size={4} wrap>
                                                    <Tag
                                                        color={priceType === "LIQUIDATION" ? "red" : "gold"}
                                                        bordered={false}
                                                    >
                                                        {PRICE_TYPE_LABEL[priceType]}
                                                    </Tag>
                                                </Space>
                                            );
                                        })()}
                                    </div>
                                    <Text strong style={{ fontFamily: PRICE_FONT_FAMILY }}>
                                        {formatCurrency(
                                            getEffectivePrice(item, currentUser?.id) * item.quantity
                                        )}
                                    </Text>
=======
                                        <Text type="secondary">Số lượng: {item.quantity}</Text>
                                    </div>
                                    <Text strong>{formatCurrency(item.price * item.quantity)}</Text>
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
                                </div>
                            ))}
                        </div>

                        <Divider />

                        <div style={{ marginBottom: 24 }}>
                            <div
                                style={{
                                    display: "flex",
                                    justifyContent: "space-between",
                                    marginBottom: 8
                                }}
                            >
                                <Text type="secondary">Tạm tính</Text>
<<<<<<< HEAD
                                <Text style={{ fontFamily: PRICE_FONT_FAMILY }}>{formatCurrency(subTotal)}</Text>
=======
                                <Text>{formatCurrency(subTotal)}</Text>
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
                            </div>
                            <div
                                style={{
                                    display: "flex",
                                    justifyContent: "space-between",
                                    marginBottom: 8
                                }}
                            >
                                <Text type="secondary">Phí vận chuyển</Text>
<<<<<<< HEAD
                                <Text style={{ fontFamily: PRICE_FONT_FAMILY }}>{formatCurrency(shippingFee)}</Text>
=======
                                <Text>{formatCurrency(shippingFee)}</Text>
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
                            </div>
                            <Divider dashed />
                            <div
                                style={{
                                    display: "flex",
                                    justifyContent: "space-between",
                                    alignItems: "center"
                                }}
                            >
                                <Title level={4} style={{ margin: 0 }}>
                                    Tổng cộng
                                </Title>
<<<<<<< HEAD
                                <Title level={3} style={{ margin: 0, color: "#8d6b36", fontFamily: PRICE_FONT_FAMILY }}>
=======
                                <Title level={3} style={{ margin: 0, color: "#8d6b36" }}>
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
                                    {formatCurrency(total)}
                                </Title>
                            </div>
                        </div>

                        <Button
                            type="primary"
                            size="large"
                            block
                            style={{
                                height: 56,
                                borderRadius: 999,
                                fontSize: 17,
                                fontWeight: 700,
                                letterSpacing: "0.03em",
                                background: "linear-gradient(135deg, #e3c68e, #b99256)",
                                color: "#14110f",
                                border: "none",
                                boxShadow: "0 14px 30px -16px rgba(185,146,86,0.9)"
                            }}
                            onClick={() => form.submit()}
                            loading={isCheckingOut}
                        >
                            Đặt hàng ngay
                        </Button>

                        <Paragraph
                            type="secondary"
                            style={{
                                textAlign: "center",
                                marginTop: 16,
                                fontSize: 12,
                                marginBottom: 0
                            }}
                        >
                            Bằng cách đặt hàng, bạn đồng ý với các Điều khoản & Chính sách của chúng tôi.
                        </Paragraph>
                    </Card>
                </Col>
            </Row>
        </div>
    );
};

export default CheckoutPage;
