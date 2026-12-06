import bankQrApi from "@/api/bankQrApi";
import { useOrder } from "@/hooks/useOrder";
import { BankQrInfo } from "@/type/order.type";
import { CheckCircleOutlined, CopyOutlined, QrcodeOutlined } from "@ant-design/icons";
import { Alert, Button, Card, Result, Space, Spin, Typography, message } from "antd";
import { useCallback, useEffect, useRef, useState } from "react";
import { useNavigate, useParams, useSearchParams } from "react-router-dom";

const { Text, Title } = Typography;

/** Khoảng thời gian giữa các lần đối soát (ms) */
const POLL_INTERVAL = 5000;

interface BankQrPaymentPageProps {
    /** "extension" khi thanh toán phí gia hạn hợp đồng */
    type?: "extension" | "purchase";
}

/**
 * Trang thanh toán bằng QR ngân hàng.
 *
 * <p>Hiển thị mã QR để khách quét và chuyển khoản, đồng thời tự động đối soát với ngân hàng
 * để xác nhận thanh toán thành công.
 */
const BankQrPaymentPage = ({ type = "purchase" }: BankQrPaymentPageProps) => {
    const { orderId } = useParams();
    const navigate = useNavigate();
    const [searchParams] = useSearchParams();
    const [messageApi, contextHolder] = message.useMessage();

    const [qr, setQr] = useState<BankQrInfo | null>(null);
    const [isLoading, setIsLoading] = useState(true);
    const [isChecking, setIsChecking] = useState(false);
    const [isSuccess, setIsSuccess] = useState(false);
    const [error, setError] = useState<string | null>(null);

    const numericOrderId = Number(orderId);
    const successRef = useRef(false);

    const { useGetOrderStatus } = useOrder();
    const { data: statusData } = useGetOrderStatus(numericOrderId);

    // Đơn đã thanh toán thành công (poll trạng thái đơn hàng)
    useEffect(() => {
        if (statusData?.paymentStatus === "SUCCESS" && !successRef.current) {
            successRef.current = true;
            setIsSuccess(true);
        }
    }, [statusData]);

    const formatCurrency = (value: number) =>
        new Intl.NumberFormat("vi-VN").format(value || 0) + " vnd";

    /** Kiểm tra trạng thái thanh toán — đối soát với lịch sử giao dịch ngân hàng. */
    const checkPayment = useCallback(async () => {
        if (!numericOrderId || successRef.current) return;

        try {
            await bankQrApi.reconcile(numericOrderId);
        } catch {
            // Lỗi đối soát tạm thời — vòng lặp polling sẽ thử lại
        }
    }, [numericOrderId]);

    // Tải mã QR
    useEffect(() => {
        let cancelled = false;

        const loadQr = async () => {
            if (!numericOrderId) return;
            try {
                const data = await bankQrApi.getQrCode(numericOrderId);
                if (!cancelled) {
                    setQr(data);
                    setError(null);
                }
            } catch (err: any) {
                if (!cancelled) {
                    setError(
                        err?.response?.data?.message ||
                            "Không tải được mã QR. Vui lòng tải lại trang hoặc liên hệ hỗ trợ."
                    );
                }
            } finally {
                if (!cancelled) setIsLoading(false);
            }
        };

        loadQr();
        return () => {
            cancelled = true;
        };
    }, [numericOrderId]);

    // Polling đối soát thanh toán
    useEffect(() => {
        if (isSuccess) return;

        const timer = setInterval(checkPayment, POLL_INTERVAL);
        // Kiểm tra ngay lập tức sau khi tải QR
        const initial = setTimeout(checkPayment, 1500);

        return () => {
            clearInterval(timer);
            clearTimeout(initial);
        };
    }, [checkPayment, isSuccess]);

    const handleCopy = (text: string, label: string) => {
        navigator.clipboard
            .writeText(text)
            .then(() => messageApi.success(`Đã sao chép ${label}`))
            .catch(() => messageApi.error("Không sao chép được"));
    };

    const handleManualCheck = async () => {
        setIsChecking(true);
        try {
            await checkPayment();
            messageApi.info("Đã kiểm tra giao dịch, vui lòng đợi thêm chút nếu chưa thấy");
        } finally {
            setIsChecking(false);
        }
    };

    if (isLoading) {
        return (
            <div
                style={{
                    display: "flex",
                    justifyContent: "center",
                    alignItems: "center",
                    minHeight: "60vh",
                    flexDirection: "column",
                    gap: 16
                }}
            >
                <Spin size="large" />
                <Text type="secondary">Đang tạo mã QR thanh toán...</Text>
            </div>
        );
    }

    if (error) {
        return (
            <div style={{ padding: "40px 20px", maxWidth: 720, margin: "0 auto" }}>
                <Card bordered={false} style={{ borderRadius: 20 }}>
                    <Result status="warning" title="Không tạo được mã QR" subTitle={error} />
                </Card>
            </div>
        );
    }

    if (isSuccess) {
        return (
            <div style={{ padding: "40px 20px", maxWidth: 720, margin: "0 auto" }}>
                {contextHolder}
                <Card bordered={false} style={{ borderRadius: 20 }}>
                    <Result
                        status="success"
                        icon={<CheckCircleOutlined style={{ color: "#52c41a" }} />}
                        title={
                            <span style={{ fontSize: 26, fontWeight: 600 }}>Thanh toán thành công!</span>
                        }
                        subTitle={
                            type === "extension"
                                ? "Phí gia hạn đã được thanh toán. Ngày hợp đồng đã được cập nhật."
                                : "Cảm ơn bạn đã mua sắm. Đơn hàng của bạn đang được hệ thống xử lý."
                        }
                        extra={[
                            <Button
                                key="home"
                                type="primary"
                                size="large"
                                onClick={() =>
                                    navigate(type === "extension" ? "/my-products" : `/orders/${numericOrderId}`)
                                }
                                style={{ borderRadius: 999, height: 46, fontWeight: 700 }}
                            >
                                {type === "extension" ? "Về sản phẩm của tôi" : "Xem đơn hàng"}
                            </Button>
                        ]}
                    />
                </Card>
            </div>
        );
    }

    return (
        <div style={{ padding: "40px 20px", maxWidth: 720, margin: "0 auto" }}>
            {contextHolder}
            <Card
                bordered={false}
                style={{
                    borderRadius: 20,
                    boxShadow: "0 20px 56px -36px rgba(20,17,15,0.55)",
                    border: "1px solid rgba(20,17,15,0.08)"
                }}
            >
                <Space direction="vertical" size={18} style={{ width: "100%" }}>
                    <div style={{ textAlign: "center" }}>
                        <Space>
                            <QrcodeOutlined />
                            <Title level={4} style={{ margin: 0 }}>
                                Thanh toán bằng QR ngân hàng
                            </Title>
                        </Space>
                    </div>

                    <Alert
                        type="info"
                        showIcon
                        message="Quét mã QR bằng app ngân hàng để chuyển khoản"
                        description={
                            <Text style={{ fontSize: 13 }}>
                                Hệ thống sẽ tự động kiểm tra giao dịch. Vui lòng chuyển đúng số tiền
                                và giữ nguyên nội dung chuyển khoản để đơn hàng được xác nhận nhanh
                                chóng.
                            </Text>
                        }
                    />

                    <div
                        style={{
                            display: "flex",
                            flexDirection: "column",
                            alignItems: "center",
                            gap: 12
                        }}
                    >
                        {qr && (
                            <img
                                src={qr.qrImageUrl}
                                alt="Mã QR thanh toán ngân hàng"
                                width={280}
                                height={280}
                                style={{
                                    borderRadius: 12,
                                    border: "1px solid rgba(20,17,15,0.08)",
                                    background: "#fff"
                                }}
                            />
                        )}
                        {qr && (
                            <Text type="secondary" style={{ fontSize: 12 }}>
                                Mã QR tự động cập nhật — quét bằng ứng dụng ngân hàng
                            </Text>
                        )}
                    </div>

                    {qr && (
                        <div
                            style={{
                                background: "#faf7f2",
                                borderRadius: 14,
                                padding: "16px 18px",
                                border: "1px solid rgba(20,17,15,0.06)"
                            }}
                        >
                            <Space direction="vertical" size={12} style={{ width: "100%" }}>
                                <div
                                    style={{
                                        display: "flex",
                                        justifyContent: "space-between",
                                        alignItems: "center"
                                    }}
                                >
                                    <Text type="secondary">Số tiền</Text>
                                    <Text
                                        strong
                                        copyable={{
                                            text: String(qr.amount),
                                            icon: <CopyOutlined />
                                        }}
                                        style={{ fontSize: 17, color: "#8d6b36" }}
                                    >
                                        {formatCurrency(qr.amount)}
                                    </Text>
                                </div>

                                <div
                                    style={{
                                        display: "flex",
                                        justifyContent: "space-between",
                                        alignItems: "center"
                                    }}
                                >
                                    <Text type="secondary">Số tài khoản</Text>
                                    <Text
                                        strong
                                        copyable={{
                                            text: qr.accountNumber,
                                            icon: <CopyOutlined />
                                        }}
                                    >
                                        {qr.accountNumber}
                                    </Text>
                                </div>

                                <div
                                    style={{
                                        display: "flex",
                                        justifyContent: "space-between",
                                        alignItems: "center"
                                    }}
                                >
                                    <Text type="secondary">Chủ tài khoản</Text>
                                    <Text strong>{qr.accountName}</Text>
                                </div>

                                <div
                                    style={{
                                        display: "flex",
                                        justifyContent: "space-between",
                                        alignItems: "center"
                                    }}
                                >
                                    <Text type="secondary">Nội dung chuyển khoản</Text>
                                    <Text
                                        strong
                                        copyable={{
                                            text: qr.transferContent,
                                            icon: <CopyOutlined />
                                        }}
                                    >
                                        {qr.transferContent}
                                    </Text>
                                </div>
                            </Space>
                        </div>
                    )}

                    <Button
                        type="primary"
                        size="large"
                        block
                        loading={isChecking}
                        onClick={handleManualCheck}
                        style={{ borderRadius: 999, height: 46, fontWeight: 700 }}
                    >
                        Tôi đã thanh toán — kiểm tra ngay
                    </Button>

                    <Text type="secondary" style={{ textAlign: "center", fontSize: 12 }}>
                        Mã đơn hàng: #{numericOrderId}
                        {searchParams.get("type") ? ` · ${searchParams.get("type")}` : ""}
                    </Text>
                </Space>
            </Card>
        </div>
    );
};

export default BankQrPaymentPage;
