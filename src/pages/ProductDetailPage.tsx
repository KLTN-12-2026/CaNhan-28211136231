import { useCart } from "@/hooks/useCart";
<<<<<<< HEAD
import useAuth from "@/hooks/useAuth";
import { useProduct, useRelatedProducts } from "@/hooks/useProduct";
import { parseDescriptionBullets } from "@/lib/description";
import { PRICE_FONT_FAMILY, PRICE_TYPE_LABEL, getProductPrice, getProductPriceType } from "@/lib/pricing";
import {
    ArrowLeftOutlined,
    CheckCircleOutlined,
    InfoCircleOutlined,
=======
import { useProduct, useRelatedProducts } from "@/hooks/useProduct";
import {
    ArrowLeftOutlined,
    CheckCircleOutlined,
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
    SafetyCertificateOutlined,
    ShoppingCartOutlined,
    ThunderboltOutlined
} from "@ant-design/icons";
import {
<<<<<<< HEAD
=======
    Badge,
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
    Breadcrumb,
    Button,
    Col,
    Descriptions,
    Flex,
<<<<<<< HEAD
=======
    InputNumber,
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
    message,
    Row,
    Spin,
    Tag,
    theme,
    Typography
} from "antd";
import React, { useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";

<<<<<<< HEAD
const { Title, Text } = Typography;
=======
const { Title, Text, Paragraph } = Typography;
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303

const ProductDetailPage: React.FC = () => {
    const { id } = useParams();
    const navigate = useNavigate();
<<<<<<< HEAD
=======
    const [quantity, setQuantity] = useState(1);
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
    const [selectedImage, setSelectedImage] = useState<string | null>(null);
    const [messageApi, contextHolder] = message.useMessage();
    const { token } = theme.useToken();

    const { data: product, isLoading, isError } = useProduct(Number(id));
    const { data: relatedPage, isLoading: isLoadingRelated } = useRelatedProducts(Number(id), 1, 5);
    const { addToCart, isAdding } = useCart();
<<<<<<< HEAD
    const { currentUser } = useAuth();

    /** Mô tả sản phẩm tách thành từng gạch đầu dòng */
    const descriptionBullets = parseDescriptionBullets(product?.description);
=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303

    const handleAddToCart = () => {
        if (!product) return;
        const avail = product.availableQty ?? product.stockQty;
        if (avail <= 0 || product.status === "SOLD_OUT") {
            messageApi.warning("Sản phẩm này đã hết hàng.");
            return;
        }
        addToCart(
<<<<<<< HEAD
            { productId: product.id, quantity: 1 },
            {
                onSuccess: () => {
                    messageApi.success(`Đã thêm ${product.name} vào giỏ hàng!`);
=======
            { productId: product.id, quantity },
            {
                onSuccess: () => {
                    messageApi.success(`Đã thêm ${quantity} ${product.name} vào giỏ hàng!`);
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
                },
                onError: () => {
                    messageApi.error("Có lỗi xảy ra, vui lòng thử lại sau.");
                }
            }
        );
    };

    const handleBuyNow = async () => {
        if (!product) return;
        const avail = product.availableQty ?? product.stockQty;
        if (avail <= 0 || product.status === "SOLD_OUT") {
            messageApi.warning("Sản phẩm này đã hết hàng.");
            return;
        }

        try {
<<<<<<< HEAD
            await addToCart({ productId: product.id, quantity: 1 });
=======
            await addToCart({ productId: product.id, quantity });
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
            navigate("/checkout");
        } catch (error) {
            // Error is handled by axiosClient/errorEmitter already, but we can add specific handling here if needed
            messageApi.error("Có lỗi xảy ra khi thêm vào giỏ hàng.");
        }
    };

    if (isLoading)
        return (
            <div style={{ textAlign: "center", padding: "100px" }}>
                <Spin size="large" />
            </div>
        );
    if (isError || !product)
        return (
            <div style={{ textAlign: "center", padding: "100px" }}>
                <Title level={4}>Không tìm thấy sản phẩm</Title>
                <Button icon={<ArrowLeftOutlined />} onClick={() => navigate("/products")}>
                    Quay lại danh sách
                </Button>
            </div>
        );

    const isOutOfStock = (product.availableQty ?? product.stockQty) <= 0 || product.status === "SOLD_OUT";
    const mainImageUrl = selectedImage || product?.images?.[0]?.url || product?.image;

<<<<<<< HEAD
    // Giá hiển thị phụ thuộc vào trạng thái sản phẩm và vai trò người đang xem:
    // - Đang thế chấp: Tổng tiền chuộc
    // - Đang thanh lý: chủ thế chấp mua với giá chuộc, người khác mua với giá đăng thanh lý
    const displayPrice = getProductPrice(product, currentUser?.id);
    const priceType = getProductPriceType(product, currentUser?.id);
    const priceLabel = PRICE_TYPE_LABEL[priceType];

    return (
        <div
            className="product-detail-container"
            style={{ maxWidth: 1400, margin: "0 auto", padding: "24px" }}
        >
=======
    return (
        <div className="product-detail-container" style={{ maxWidth: 1400, margin: "0 auto", padding: "24px" }}>
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
            {contextHolder}

            {/* Breadcrumb Navigation */}
            <Breadcrumb
                style={{ marginBottom: 24 }}
                items={[
                    { title: <a onClick={() => navigate("/")}>Trang chủ</a> },
                    { title: <a onClick={() => navigate("/products")}>Sản phẩm</a> },
                    { title: product.name }
                ]}
            />

            <Row gutter={[48, 48]}>
                {/* Left Column: Image Gallery */}
                <Col xs={24} lg={12}>
                    <Row gutter={[16, 16]}>
                        <Col span={4}>
                            <Flex vertical gap={12}>
                                {(product?.images || []).map((img: any, index: number) => {
                                    const isActive = selectedImage === img.url || (!selectedImage && index === 0);
                                    return (
                                        <div
                                            key={img.id || index}
                                            onClick={() => setSelectedImage(img.url)}
                                            style={{
                                                border: isActive
<<<<<<< HEAD
                                                    ? `2px solid ${token.colorPrimary}`
                                                    : "1px solid rgba(20,17,15,0.1)",
=======
                                    ? `2px solid ${token.colorPrimary}`
                                    : "1px solid rgba(20,17,15,0.1)",
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
                                                borderRadius: 12,
                                                cursor: "pointer",
                                                overflow: "hidden",
                                                padding: 2,
                                                transition: "all 0.3s cubic-bezier(0.4, 0, 0.2, 1)",
                                                boxShadow: isActive ? `0 0 12px ${token.colorPrimary}40` : "none",
                                                transform: isActive ? "scale(1.05)" : "scale(1)"
                                            }}
                                        >
                                            <img
                                                src={img.url}
                                                alt={`thumb-${index}`}
                                                style={{
                                                    width: "100%",
                                                    height: 75,
                                                    objectFit: "cover",
                                                    borderRadius: 10
                                                }}
                                            />
                                        </div>
                                    );
                                })}
                            </Flex>
                        </Col>

                        <Col span={20}>
                            <div
                                style={{
                                    background: "#fffdfa",
                                    borderRadius: 20,
                                    padding: 20,
                                    textAlign: "center",
                                    boxShadow: "0 20px 60px -36px rgba(20,17,15,0.55)",
                                    border: "1px solid rgba(20,17,15,0.08)",
                                    position: "relative",
                                    overflow: "hidden",
                                    minHeight: 500,
                                    display: "flex",
                                    alignItems: "center",
                                    justifyContent: "center"
                                }}
                            >
                                {product.status === "LIQUIDATION" && (
                                    <Tag
                                        color="red"
                                        style={{
                                            position: "absolute",
                                            top: 20,
                                            right: 20,
                                            padding: "4px 12px",
                                            borderRadius: 20,
                                            fontSize: 14,
                                            fontWeight: 600
                                        }}
                                    >
                                        Thanh lý
                                    </Tag>
                                )}
                                {isOutOfStock && (
                                    <div
                                        style={{
                                            position: "absolute",
                                            top: 0,
                                            left: 0,
                                            right: 0,
                                            bottom: 0,
                                            background: "rgba(0,0,0,0.35)",
                                            borderRadius: 20,
                                            display: "flex",
                                            alignItems: "center",
                                            justifyContent: "center"
                                        }}
                                    >
                                        <span
                                            style={{
<<<<<<< HEAD
                                                background: "#14110f",
                                                color: "#d8b978",
                                                fontSize: 22,
                                                fontWeight: 900,
                                                padding: "10px 28px",
                                                borderRadius: 14,
                                                letterSpacing: "0.14em",
                                                textTransform: "uppercase",
                                                boxShadow: "0 4px 20px rgba(0,0,0,0.4)"
=======
                                            background: "#14110f",
                                            color: "#d8b978",
                                            fontSize: 22,
                                            fontWeight: 900,
                                            padding: "10px 28px",
                                            borderRadius: 14,
                                            letterSpacing: "0.14em",
                                            textTransform: "uppercase",
                                            boxShadow: "0 4px 20px rgba(0,0,0,0.4)"
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
                                            }}
                                        >
                                            Hết hàng
                                        </span>
                                    </div>
                                )}
                                <img
                                    src={mainImageUrl}
                                    alt={product.name}
                                    style={{
                                        maxWidth: "100%",
                                        maxHeight: 600,
                                        borderRadius: 12,
                                        transition: "transform 0.5s"
                                    }}
                                />
                            </div>
                        </Col>
                    </Row>
                </Col>

                {/* Right Column: Product Info */}
                <Col xs={24} lg={12}>
<<<<<<< HEAD
                    <div className="product-header product-detail-typography">
=======
                    <div className="product-header">
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
                        <Tag color="blue" style={{ marginBottom: 12, borderRadius: 20 }}>
                            {product.category?.name || "Chưa phân loại"}
                        </Tag>
                        <Title
                            level={1}
                            style={{
                                fontSize: 32,
                                fontWeight: 600,
                                color: "#1b1714",
                                marginBottom: 16,
<<<<<<< HEAD
                                fontFamily: PRICE_FONT_FAMILY,
=======
                                fontFamily: "var(--lux-font-display)",
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
                                letterSpacing: "-0.02em"
                            }}
                        >
                            {product.name}
                        </Title>

<<<<<<< HEAD
                        <Flex align="center" gap={16} style={{ marginBottom: 24 }} wrap>
=======
                        <Flex align="center" gap={16} style={{ marginBottom: 24 }}>
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
                            <Text
                                style={{
                                    fontSize: 36,
                                    fontWeight: 700,
                                    color: "#8d6b36",
<<<<<<< HEAD
                                    fontFamily: PRICE_FONT_FAMILY,
                                    letterSpacing: "-0.02em"
                                }}
                            >
                                {displayPrice.toLocaleString()} <small>vnđ</small>
                            </Text>
                            {priceType !== "ORIGINAL" && (
                                <Tag
                                    color={priceType === "LIQUIDATION" ? "red" : "gold"}
                                    icon={<InfoCircleOutlined />}
                                    style={{ borderRadius: 999, padding: "2px 12px", marginInlineEnd: 0 }}
                                >
                                    {priceLabel}
                                </Tag>
                            )}
                        </Flex>

=======
                                    fontFamily: "var(--lux-font-display)",
                                    letterSpacing: "-0.02em"
                                }}
                            >
                                {product.price.toLocaleString()} <small>vnđ</small>
                            </Text>
                        </Flex>

                        <Paragraph
                            style={{
                                fontSize: 16,
                                color: "#6d6459",
                                marginBottom: 24,
                                lineHeight: 1.75
                            }}
                        >
                            {product.description ||
                                "Sản phẩm chính hãng với mức giá cạnh tranh nhất trên thị trường. Bảo hành uy tín từ hệ thống Camdo Luxury."}
                        </Paragraph>

>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
                        <Descriptions
                            title="Thông tin chi tiết"
                            bordered
                            column={1}
                            size="small"
                            style={{ marginBottom: 32 }}
                            styles={{
                                label: { width: 140, fontWeight: 600, background: "#f2ece1" }
                            }}
                        >
                            <Descriptions.Item label="Mã sản phẩm">
                                <Text strong code>
                                    {product.code}
                                </Text>
                            </Descriptions.Item>
<<<<<<< HEAD
                            <Descriptions.Item label="Mô tả sản phẩm">
                                {descriptionBullets.length > 0 ? (
                                    <ul
                                        style={{
                                            margin: 0,
                                            paddingInlineStart: 20,
                                            lineHeight: 1.85,
                                            color: "#6d6459"
                                        }}
                                    >
                                        {descriptionBullets.map((line, index) => (
                                            <li key={index} style={{ wordBreak: "break-word" }}>
                                                {line}
                                            </li>
                                        ))}
                                    </ul>
                                ) : (
                                    <Text type="secondary">
                                        Sản phẩm chính hãng với mức giá cạnh tranh nhất trên thị trường. Bảo
                                        hành uy tín từ hệ thống Camdo Luxury.
                                    </Text>
                                )}
                            </Descriptions.Item>
                        </Descriptions>

=======
                            <Descriptions.Item label="Tình trạng">
                                <Badge
                                    status={!isOutOfStock ? "success" : "error"}
                                    text={
                                        !isOutOfStock
                                            ? `Còn hàng (${product.availableQty ?? product.stockQty})`
                                            : product.status === "SOLD_OUT"
                                              ? "Đã bán"
                                              : "Hết hàng"
                                    }
                                />
                            </Descriptions.Item>
                        </Descriptions>

                        <Flex vertical gap={16} style={{ marginBottom: 32 }}>
                            <Flex align="center" gap={12}>
                                <Text strong style={{ minWidth: 100 }}>
                                    Số lượng:
                                </Text>
                                <InputNumber
                                    min={1}
                                    max={product.availableQty ?? product.stockQty}
                                    value={quantity}
                                    onChange={(val) => setQuantity(val || 1)}
                                    style={{ width: 80, borderRadius: 8 }}
                                    disabled={isOutOfStock}
                                />
                            </Flex>
                        </Flex>

>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
                        <Flex gap={16}>
                            <Button
                                type="primary"
                                size="large"
                                icon={<ShoppingCartOutlined />}
                                style={{
                                    height: 56,
                                    flex: 1,
                                    fontSize: 17,
                                    fontWeight: 700,
                                    borderRadius: 999,
                                    letterSpacing: "0.03em",
                                    background: "linear-gradient(135deg, #e3c68e, #b99256)",
                                    color: "#14110f",
                                    border: "none",
                                    boxShadow: isOutOfStock ? "none" : "0 14px 30px -16px rgba(185,146,86,0.9)"
                                }}
                                onClick={handleAddToCart}
                                loading={isAdding}
                                disabled={isOutOfStock}
                            >
                                {isOutOfStock ? "Hết hàng" : "Thêm vào giỏ hàng"}
                            </Button>
                            <Button
                                size="large"
                                type="primary"
                                style={{
                                    height: 56,
                                    flex: 1,
                                    fontSize: 17,
                                    fontWeight: 700,
                                    borderRadius: 999,
                                    letterSpacing: "0.03em",
                                    background: "#14110f",
                                    color: "#d8b978",
                                    border: "1px solid rgba(185,146,86,0.5)",
                                    boxShadow: isOutOfStock ? "none" : "0 14px 30px -16px rgba(20,17,15,0.8)"
                                }}
                                disabled={isOutOfStock}
                                onClick={handleBuyNow}
                                loading={isAdding}
                            >
                                Mua ngay
                            </Button>
                        </Flex>

                        {/* Trust Signals */}
                        <div
                            style={{
                                marginTop: 40,
                                borderTop: "1px solid rgba(20,17,15,0.09)",
                                paddingTop: 24
                            }}
                        >
                            <Row gutter={[16, 16]}>
                                <Col span={8}>
                                    <Flex vertical align="center" gap={8}>
                                        <SafetyCertificateOutlined style={{ fontSize: 24, color: "#b99256" }} />
                                        <Text style={{ fontSize: 12, textAlign: "center" }}>Cam kết chính hãng</Text>
                                    </Flex>
                                </Col>
                                <Col span={8}>
                                    <Flex vertical align="center" gap={8}>
                                        <ThunderboltOutlined style={{ fontSize: 24, color: "#c08a3e" }} />
                                        <Text style={{ fontSize: 12, textAlign: "center" }}>Giao hàng nhanh</Text>
                                    </Flex>
                                </Col>
                                <Col span={8}>
                                    <Flex vertical align="center" gap={8}>
                                        <CheckCircleOutlined style={{ fontSize: 24, color: "#8d6b36" }} />
                                        <Text style={{ fontSize: 12, textAlign: "center" }}>Bảo hành uy tín</Text>
                                    </Flex>
                                </Col>
                            </Row>
                        </div>
                    </div>
                </Col>
            </Row>

            {/* Related Products Section */}
            <div style={{ marginTop: 80 }}>
                <Flex justify="space-between" align="center" style={{ marginBottom: 32 }}>
                    <Title level={2} style={{ margin: 0, fontWeight: 600, fontFamily: "var(--lux-font-display)" }}>
                        Sản phẩm liên quan
                    </Title>
                    <Button type="link" onClick={() => navigate("/products")}>
                        Xem tất cả
                    </Button>
                </Flex>

                {isLoadingRelated ? (
                    <Flex justify="center" style={{ padding: "40px 0" }}>
                        <Spin />
                    </Flex>
                ) : (
                    <Row gutter={[24, 24]}>
                        {relatedPage?.data?.map((item: any) => (
                            <Col xs={12} sm={8} md={6} lg={4.8} key={item.id} style={{ display: "flex" }}>
                                <Link
                                    to={`/products/${item.id}`}
                                    style={{ textDecoration: "none", width: "100%" }}
                                    onClick={() => {
                                        setSelectedImage(null);
                                        window.scrollTo(0, 0);
                                    }}
                                    className="product-card-hover"
                                >
                                    <div
                                        style={{
                                            background: "#fffdfa",
                                            borderRadius: 16,
                                            overflow: "hidden",
                                            transition: "all 0.3s ease",
                                            boxShadow: "0 12px 36px -26px rgba(20,17,15,0.5)",
                                            height: "100%",
                                            display: "flex",
                                            flexDirection: "column",
                                            border: "1px solid rgba(20,17,15,0.08)"
                                        }}
                                    >
                                        <div
                                            style={{
                                                padding: "12px",
                                                background: "#f2ece1",
                                                height: 160,
                                                display: "flex",
                                                alignItems: "center",
                                                justifyContent: "center"
                                            }}
                                        >
                                            <img
                                                src={
                                                    item.image && item.image !== "string"
                                                        ? item.image
                                                        : item.images?.[0]?.url ||
                                                          "https://via.placeholder.com/400?text=No+Image"
                                                }
                                                alt={item.name}
                                                style={{
                                                    maxWidth: "100%",
                                                    maxHeight: "100%",
                                                    objectFit: "contain"
                                                }}
                                            />
                                        </div>
                                        <div
                                            style={{
                                                padding: "16px",
                                                flex: 1,
                                                display: "flex",
                                                flexDirection: "column"
                                            }}
                                        >
                                            <Text
                                                type="secondary"
                                                style={{
                                                    fontSize: 11,
                                                    marginBottom: 4,
                                                    textTransform: "uppercase"
                                                }}
                                            >
                                                {item.type}
                                            </Text>
                                            <Text
                                                strong
                                                style={{
                                                    fontSize: 14,
                                                    marginBottom: 12,
                                                    display: "block",
                                                    minHeight: 40
                                                }}
                                            >
                                                {item.name}
                                            </Text>
                                            <div
                                                style={{
                                                    marginTop: "auto",
                                                    color: token.colorPrimary,
                                                    fontWeight: 700,
                                                    fontSize: 16
                                                }}
                                            >
                                                {item.price.toLocaleString()} đ
                                            </div>
                                        </div>
                                    </div>
                                </Link>
                            </Col>
                        ))}
                    </Row>
                )}
            </div>
        </div>
    );
};

export default ProductDetailPage;
