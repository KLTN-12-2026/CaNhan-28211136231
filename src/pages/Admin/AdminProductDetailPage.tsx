import fileApi from "@/api/filesApi";
import productsApi from "@/api/productsApi";
<<<<<<< HEAD
import LiquidationModal from "@/components/admin/LiquidationModal";
import ProductForm from "@/components/admin/ProductForm";
import { useProduct } from "@/hooks/useProduct";
import { calcAutoLiquidationPrice } from "@/lib/pawning";
import { ArrowLeftOutlined, ShoppingOutlined } from "@ant-design/icons";
import { useQueryClient } from "@tanstack/react-query";
import { Button, Flex, message, Spin, Typography, UploadFile } from "antd";
=======
import ProductForm from "@/components/admin/ProductForm";
import { useProduct } from "@/hooks/useProduct";
import { ArrowLeftOutlined, ShoppingOutlined } from "@ant-design/icons";
import { useQueryClient } from "@tanstack/react-query";
import { Button, Flex, message, Popconfirm, Spin, Typography, UploadFile } from "antd";
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
import React, { useState } from "react";
import { useNavigate, useParams } from "react-router-dom";

const AdminProductDetailPage: React.FC = () => {
    const navigate = useNavigate();
    const queryClient = useQueryClient();
    const { id } = useParams<{ id: string }>();
    const productId = Number(id);
    const [loading, setLoading] = useState(false);
<<<<<<< HEAD
    const [liquidationOpen, setLiquidationOpen] = useState(false);
=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303

    // 1. Fetch dữ liệu sản phẩm từ API
    const { data: product, isLoading, isError, refetch } = useProduct(productId);

    // 2. Hàm xử lý Update (giữ nguyên logic upload ảnh nếu có thay đổi)
    const handleUpdate = async (values: any, fileList: UploadFile[]) => {
        console.info("handleUpdate");
        try {
            setLoading(true);

            // Phân loại: Ảnh nào đã có ID (cũ), ảnh nào là File Object (mới)
            const oldImageIds = fileList.filter((f) => !f.originFileObj && f.uid).map((f) => Number(f.uid));

            const newFiles = fileList.filter((f) => f.originFileObj);

            const newImageIds = await Promise.all(
                newFiles.map(async (f) => {
                    const res = await fileApi.upload(f.originFileObj as File);
                    return res.id;
                })
            );

            const payload = {
                ...values,
                price: Number(values.price),
                categoryId: Number(values.categoryId),
                dailyProfit: Number(values.dailyProfit || 0),
<<<<<<< HEAD
                stockQty: Number(values.stockQty || 1),
=======
                stockQty: Number(values.stockQty || 0),
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
                startDate: values.startDate,
                endDate: values.endDate,
                imageIds: [...oldImageIds, ...newImageIds]
            };

            await productsApi.update(productId, payload);
            message.success("Cập nhật sản phẩm thành công!");
            await queryClient.invalidateQueries({ queryKey: ["products"] });
            navigate("/admin/products");
            await refetch();
        } catch (error) {
            console.error(error);
            // Handled globally
        } finally {
            setLoading(false);
        }
    };

<<<<<<< HEAD
    const handleLiquidation = async (liquidationPrice: number) => {
        try {
            setLoading(true);
            await productsApi.liquidation(productId, liquidationPrice);
            message.success("Thanh lý sản phẩm thành công!");
            setLiquidationOpen(false);
            await queryClient.invalidateQueries({ queryKey: ["products"] });
            await queryClient.invalidateQueries({ queryKey: ["product", productId] });
            await queryClient.invalidateQueries({ queryKey: ["my-products"] });
            await refetch();
=======
    const handleLiquidation = async () => {
        try {
            setLoading(true);
            await productsApi.liquidation(productId);
            message.success("Thanh lý sản phẩm thành công!");
            await queryClient.invalidateQueries({ queryKey: ["products"] });
            navigate("/admin/products");
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
        } catch (error) {
            // Handled globally
        } finally {
            setLoading(false);
        }
    };

    if (isLoading)
        return (
            <div style={{ textAlign: "center", padding: "50px" }}>
                <Spin size="large" tip="Đang tải dữ liệu..." />
            </div>
        );

    if (isError) return <div>Đã xảy ra lỗi khi tải sản phẩm!</div>;

    const isReadOnly = product?.isActived === false || product?.status === "SOLD_OUT";

<<<<<<< HEAD
    /**
     * Giá trị định giá (tiền gốc) của sản phẩm.
     *
     * Ưu tiên `pawnPrice` vì sau khi đăng thanh lý, `price` đã đổi sang giá bán.
     */
    const valuationPrice = product?.pawnPrice ?? product?.price ?? 0;

    /**
     * Giá đăng thanh lý gợi ý = Giá trị định giá + 15%.
     *
     * Trùng với quy tắc backend tự động thanh lý sản phẩm quá hạn.
     */
    const suggestedLiquidationPrice =
        product?.liquidationPrice ?? calcAutoLiquidationPrice(valuationPrice);

=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
    return (
        <Flex vertical gap={24} style={{ padding: "24px" }}>
            <Flex align="center" justify="space-between">
                <Flex align="center" gap={16}>
                    <Button icon={<ArrowLeftOutlined />} onClick={() => navigate("/admin/products")} type="text" />
                    <Typography.Title level={4} style={{ margin: 0 }}>
                        Chi tiết sản phẩm
                    </Typography.Title>
                </Flex>

                {!isReadOnly && (
<<<<<<< HEAD
                    <Button
                        danger
                        icon={<ShoppingOutlined />}
                        size="large"
                        onClick={() => setLiquidationOpen(true)}
                        style={{ borderRadius: 8, fontWeight: 600 }}
                    >
                        Thanh lý sản phẩm
                    </Button>
=======
                    <Popconfirm
                        title="Thanh lý sản phẩm"
                        description="Bạn có chắc chắn muốn thanh lý sản phẩm này không? Hành động này không thể hoàn tác."
                        onConfirm={handleLiquidation}
                        okText="Thanh lý"
                        cancelText="Hủy"
                        okButtonProps={{ danger: true, loading: loading }}
                    >
                        <Button
                            danger
                            icon={<ShoppingOutlined />}
                            size="large"
                            style={{ borderRadius: 8, fontWeight: 600 }}
                        >
                            Thanh lý sản phẩm
                        </Button>
                    </Popconfirm>
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
                )}
            </Flex>

            <ProductForm
                isEdit={true}
                readOnly={isReadOnly}
                initialData={product}
                onFinish={handleUpdate}
                onCancel={() => navigate("/admin/products")}
                loading={loading}
            />
<<<<<<< HEAD

            <LiquidationModal
                open={liquidationOpen}
                loading={loading}
                suggestedPrice={suggestedLiquidationPrice}
                valuationPrice={valuationPrice}
                productName={product?.name}
                onCancel={() => setLiquidationOpen(false)}
                onSubmit={(values) => handleLiquidation(values.liquidationPrice)}
            />
=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
        </Flex>
    );
};

export default AdminProductDetailPage;
