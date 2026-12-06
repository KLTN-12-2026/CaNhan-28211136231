import { calcAutoLiquidationPrice, LIQUIDATION_MARKUP_RATE } from "@/lib/pawning";
import { NUMBER_FONT_FAMILY } from "@/lib/typography";
import { Alert, Form, InputNumber, Modal, Typography } from "antd";
import { useEffect } from "react";

const { Text } = Typography;

export interface LiquidationFormValues {
    liquidationPrice: number;
}

interface LiquidationModalProps {
    open: boolean;
    loading?: boolean;
    /** Giá đăng thanh lý gợi ý — mặc định = Giá trị định giá + 15% */
    suggestedPrice?: number | null;
    /** Giá trị định giá (tiền gốc) — dùng để hiển thị công thức +15% */
    valuationPrice?: number | null;
    productName?: string;
    onCancel: () => void;
    onSubmit: (values: LiquidationFormValues) => void;
}

/**
 * Modal nhập giá thanh lý sản phẩm.
 * Hiển thị khi admin bấm nút "Thanh lý sản phẩm" ở trang chi tiết sản phẩm.
 */
const LiquidationModal = ({
    open,
    loading = false,
    suggestedPrice,
    valuationPrice,
    productName,
    onCancel,
    onSubmit
}: LiquidationModalProps) => {
    const [form] = Form.useForm<LiquidationFormValues>();

    // Giá đăng thanh lý gợi ý: ưu tiên giá đã lưu, nếu chưa có thì = Giá trị định giá + 15%.
    const defaultPrice =
        suggestedPrice ??
        (valuationPrice ? calcAutoLiquidationPrice(valuationPrice) : undefined);

    useEffect(() => {
        if (open) {
            form.setFieldsValue({ liquidationPrice: defaultPrice ?? undefined });
        }
    }, [open, defaultPrice, form]);

    return (
        <Modal
            open={open}
            title="Đăng thanh lý sản phẩm"
            okText="Xác nhận thanh lý"
            cancelText="Hủy"
            confirmLoading={loading}
            okButtonProps={{ danger: true }}
            onCancel={onCancel}
            onOk={() => form.submit()}
            destroyOnHidden
        >
            <Text type="secondary" style={{ display: "block", marginBottom: 16 }}>
                {productName ? (
                    <>
                        Nhập giá bán cho sản phẩm <Text strong>{productName}</Text>. Sau khi xác nhận, sản phẩm
                        chuyển sang trạng thái <Text strong>đang thanh lý</Text> và giá sản phẩm được cập nhật
                        theo giá này.
                    </>
                ) : (
                    "Nhập giá bán cho sản phẩm đang thanh lý."
                )}
            </Text>

            <Alert
                type="info"
                showIcon
                style={{ marginBottom: 16 }}
                message="Cách áp dụng giá sau khi thanh lý"
                description={
                    <div>
                        <div>
                            Sản phẩm đã đăng thanh lý sẽ được bán với giá đăng thanh lý này cho mọi
                            khách hàng.
                        </div>
                        {valuationPrice ? (
                            <div style={{ marginTop: 6 }}>
                                Giá đăng thanh lý = Giá trị định giá{" "}
                                <Text strong>{valuationPrice.toLocaleString("vi-VN")}</Text> +{" "}
                                <Text strong>{LIQUIDATION_MARKUP_RATE * 100}%</Text> ={" "}
                                <Text strong>
                                    {calcAutoLiquidationPrice(valuationPrice).toLocaleString("vi-VN")} ₫
                                </Text>
                            </div>
                        ) : null}
                    </div>
                }
            />

            <Form form={form} layout="vertical" onFinish={onSubmit} requiredMark={false}>
                <Form.Item
                    name="liquidationPrice"
                    label="Giá thanh lý"
                    rules={[
                        { required: true, message: "Vui lòng nhập giá thanh lý" },
                        {
                            type: "number",
                            min: 1,
                            message: "Giá thanh lý phải lớn hơn 0"
                        }
                    ]}
                >
                    <InputNumber
                        style={{ width: "100%", fontFamily: NUMBER_FONT_FAMILY }}
                        size="large"
                        min={1}
                        step={100000}
                        placeholder="Nhập giá thanh lý (vnđ)"
                        formatter={(value) => `${value}`.replace(/\B(?=(\d{3})+(?!\d))/g, ",")}
                        parser={(value) => Number(`${value}`.replace(/,/g, "")) as any}
                    />
                </Form.Item>
            </Form>
        </Modal>
    );
};

export default LiquidationModal;
