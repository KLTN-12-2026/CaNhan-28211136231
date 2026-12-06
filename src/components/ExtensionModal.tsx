import { calcExtensionFee } from "@/lib/pawning";
import { PaymentMethod } from "@/type/order.type";
import { Product } from "@/type/product.type";
import {
    CalendarOutlined,
    CreditCardOutlined,
    InfoCircleOutlined
} from "@ant-design/icons";
import { Alert, Button, InputNumber, Modal, Radio, Space, Typography } from "antd";
import dayjs from "dayjs";
import React, { useEffect, useState } from "react";

const { Text } = Typography;

/** Số ngày gia hạn mặc định */
const DEFAULT_EXTENSION_DAYS = 30;

interface ExtensionModalProps {
    open: boolean;
    product?: Product | null;
    loading?: boolean;
    onCancel: () => void;
    onConfirm: (extensionDays: number, paymentMethod: PaymentMethod) => void;
}

/**
 * Modal gia hạn hợp đồng thế chấp (chỉ dành cho sản phẩm trạng thái NEW).
 *
 * Tiền gia hạn = P × (r_lãi + r_phí) × số ngày gia hạn
 *
 * Sau khi xác nhận, khách sẽ được chuyển tới trang thanh toán phí gia hạn. Chỉ khi thanh toán
 * thành công thì ngày bắt đầu / ngày kết thúc của hợp đồng mới được cập nhật.
 */
const ExtensionModal: React.FC<ExtensionModalProps> = ({
    open,
    product,
    loading = false,
    onCancel,
    onConfirm
}) => {
    const [extensionDays, setExtensionDays] = useState<number>(DEFAULT_EXTENSION_DAYS);
    const [paymentMethod, setPaymentMethod] = useState<PaymentMethod>(PaymentMethod.STRIPE);

    useEffect(() => {
        if (open) {
            setExtensionDays(DEFAULT_EXTENSION_DAYS);
            setPaymentMethod(PaymentMethod.STRIPE);
        }
    }, [open]);

    if (!product) return null;

    // Tiền gốc = giá thế chấp gốc (giữ nguyên sau khi đăng thanh lý)
    const principal = product.pawnPrice ?? product.price;
    const extensionFee = calcExtensionFee(principal, extensionDays);

    // Số lần đã gia hạn — không giới hạn số lần gia hạn
    const extensionCount = product.extensionCount ?? 0;

    // Ngày bắt đầu mới = ngày kết thúc cũ (xoá lãi + phí dịch vụ của kỳ cũ)
    const currentEndDate = product.endDate ? dayjs(product.endDate) : null;
    const newStartDate = currentEndDate;
    const newEndDate = currentEndDate ? currentEndDate.add(extensionDays, "day") : null;

    const formatCurrency = (value: number) =>
        new Intl.NumberFormat("vi-VN", {
            style: "currency",
            currency: "VND"
        }).format(value);

    const formatDate = (date: dayjs.Dayjs | null) =>
        date && date.isValid() ? date.format("DD/MM/YYYY") : "—";

    return (
        <Modal
            open={open}
            title={
                <Space>
                    <CalendarOutlined />
                    Gia hạn hợp đồng
                </Space>
            }
            onCancel={onCancel}
            footer={[
                <Button key="cancel" onClick={onCancel} disabled={loading}>
                    Hủy bỏ
                </Button>,
                <Button
                    key="confirm"
                    type="primary"
                    loading={loading}
                    icon={<CreditCardOutlined />}
                    onClick={() => onConfirm(extensionDays, paymentMethod)}
                >
                    Xác nhận &amp; thanh toán
                </Button>
            ]}
            destroyOnHidden
        >
            <Space direction="vertical" size={16} style={{ width: "100%" }}>
                <Alert
                    type="info"
                    showIcon
                    icon={<InfoCircleOutlined />}
                    message={`Gia hạn hợp đồng "${product.name}"`}
                    description={
                        <div style={{ fontSize: 13, lineHeight: 1.9 }}>
                            <div>
                                Ngày kết thúc hiện tại:{" "}
                                <Text strong>{formatDate(currentEndDate)}</Text>
                            </div>
                            <div>
                                Ngày bắt đầu kỳ mới:{" "}
                                <Text strong>{formatDate(newStartDate)}</Text>
                            </div>
                            <div>
                                Ngày kết thúc mới:{" "}
                                <Text strong>{formatDate(newEndDate)}</Text>
                            </div>
                            <div>
                                Đã gia hạn:{" "}
                                <Text strong>{extensionCount} lần</Text>
                            </div>
                        </div>
                    }
                />

                <div>
                    <Text strong style={{ display: "block", marginBottom: 8 }}>
                        Số ngày gia hạn
                    </Text>
                    <InputNumber
                        min={1}
                        max={365}
                        value={extensionDays}
                        onChange={(val) => setExtensionDays(val || DEFAULT_EXTENSION_DAYS)}
                        style={{ width: "100%" }}
                        addonAfter="ngày"
                    />
                </div>

                <div>
                    <Text strong style={{ display: "block", marginBottom: 8 }}>
                        Phương thức thanh toán phí gia hạn
                    </Text>
                    <Radio.Group
                        value={paymentMethod}
                        onChange={(e) => setPaymentMethod(e.target.value)}
                        style={{ width: "100%" }}
                    >
                        <Space direction="vertical" style={{ width: "100%" }}>
                            <Radio.Button
                                value={PaymentMethod.STRIPE}
                                style={{
                                    width: "100%",
                                    height: "auto",
                                    padding: "12px",
                                    borderRadius: 12,
                                    display: "flex",
                                    alignItems: "center"
                                }}
                            >
                                <Space>
                                    <CreditCardOutlined />
                                    <Text strong>Thanh toán qua Stripe (Visa/Mastercard)</Text>
                                </Space>
                            </Radio.Button>
                            <Radio.Button
                                value={PaymentMethod.BANK_QR}
                                style={{
                                    width: "100%",
                                    height: "auto",
                                    padding: "12px",
                                    borderRadius: 12,
                                    display: "flex",
                                    alignItems: "center"
                                }}
                            >
                                <Space>
                                    <span>🏦</span>
                                    <Text strong>Thanh toán bằng QR ngân hàng (VietQR)</Text>
                                </Space>
                            </Radio.Button>
                        </Space>
                    </Radio.Group>
                </div>

                <div
                    style={{
                        background: "linear-gradient(135deg, #8d6b36 0%, #b08d4f 100%)",
                        padding: "12px 14px",
                        borderRadius: 10,
                        color: "#fff"
                    }}
                >
                    <Text style={{ color: "#fff", fontWeight: 600, fontSize: 13 }}>
                        Tiền gia hạn cần thanh toán
                    </Text>
                    <Text strong style={{ color: "#fff", fontSize: 20, display: "block" }}>
                        {formatCurrency(extensionFee)}
                    </Text>
                    <Text
                        style={{ color: "rgba(255,255,255,0.85)", fontSize: 11, display: "block", marginTop: 4 }}
                    >
                        P × (0,05% + 0,07%) × {extensionDays} ngày
                    </Text>
                </div>

                <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
                    <Text type="secondary">Tiền gốc (P)</Text>
                    <Text strong>{formatCurrency(principal)}</Text>
                </div>
            </Space>
        </Modal>
    );
};

export default ExtensionModal;
