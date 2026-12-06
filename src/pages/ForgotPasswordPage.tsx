// [UI ONLY] Camdo Luxury — ForgotPasswordPage (quên mật khẩu)
import authApi from "@/api/authApi";
import { ArrowLeftOutlined, LockOutlined, MailOutlined, SafetyCertificateOutlined } from "@ant-design/icons";
import { Alert, Button, Card, Flex, Form, Input, Typography } from "antd";
import React, { useState } from "react";
import { Link as RouterLink, useNavigate } from "react-router-dom";
import logoImage from "../assets/images/logo.png";

const { Title, Text, Link } = Typography;

interface ForgotPasswordFormValues {
    email: string;
}

const ForgotPasswordPage = () => {
    const [form] = Form.useForm<ForgotPasswordFormValues>();
    const navigate = useNavigate();
    const [submitting, setSubmitting] = useState(false);
    const [sent, setSent] = useState(false);
    const [newPassword, setNewPassword] = useState<string | null>(null);
    const [error, setError] = useState<string | null>(null);

    const handleFinish = async (values: ForgotPasswordFormValues) => {
        setSubmitting(true);
        setError(null);

        try {
            const result = await authApi.forgotPassword({ email: values.email.trim() });
            setSent(true);
            setNewPassword(result?.newPassword ?? null);
        } catch (err: any) {
            setError(
                err?.response?.data?.message ||
                err?.message ||
                "Không gửi được mật khẩu mới. Vui lòng thử lại sau."
            );
        } finally {
            setSubmitting(false);
        }
    };

    return (
        <div className="lux-auth">
            {/* Decorative editorial panel */}
            <aside className="lux-auth__aside">
                <div className="lux-auth__aside-grain" />
                <Flex vertical gap={26} style={{ position: "relative", zIndex: 1 }}>
                    <Flex align="center" gap={12}>
                        <img src={logoImage} alt="Camdo Luxury" style={{ height: 40, width: "auto" }} />
                        <Text
                            style={{
                                fontSize: 19,
                                fontWeight: 800,
                                color: "#f3ede3",
                                letterSpacing: "-0.01em"
                            }}
                        >
                            Camdo <span style={{ color: "#d8b978" }}>Luxury</span>
                        </Text>
                    </Flex>

                    <Title
                        level={2}
                        style={{
                            color: "#f7f3ec",
                            margin: 0,
                            fontWeight: 600,
                            fontSize: "clamp(28px, 3.2vw, 42px)",
                            lineHeight: 1.12
                        }}
                    >
                        Khôi phục
                        <br />
                        <span style={{ color: "#d8b978", fontStyle: "italic" }}>tài khoản của bạn.</span>
                    </Title>

                    <Text style={{ color: "rgba(243,237,227,0.6)", fontSize: 15, lineHeight: 1.75, maxWidth: 380 }}>
                        Nhập email đã đăng ký — chúng tôi sẽ gửi mật khẩu mới tới hộp thư của bạn trong
                        vài phút.
                    </Text>

                    <div className="lux-rule" style={{ width: 140, margin: "6px 0" }} />

                    <Flex vertical gap={14}>
                        {[
                            "Mật khẩu mới được mã hóa BCrypt trước khi lưu",
                            "Không chia sẻ mật khẩu với bất kỳ ai",
                            "Liên hệ quản trị viên nếu bạn không nhận được email"
                        ].map((item) => (
                            <Flex key={item} align="center" gap={12}>
                                <span className="lux-auth__dot" />
                                <Text style={{ color: "rgba(243,237,227,0.82)", fontSize: 14 }}>{item}</Text>
                            </Flex>
                        ))}
                    </Flex>
                </Flex>
            </aside>

            {/* Form panel */}
            <div className="lux-auth__panel">
                <Card
                    bordered={false}
                    style={{
                        width: "100%",
                        maxWidth: 430,
                        borderRadius: 22,
                        boxShadow: "0 30px 70px -40px rgba(20,17,15,0.55)",
                        background: "#fffdfa"
                    }}
                    styles={{ body: { padding: "42px 38px" } }}
                >
                    <Flex vertical align="center" gap={20} style={{ marginBottom: 30 }}>
                        <img src={logoImage} alt="Logo" style={{ height: 46 }} />
                        <Flex vertical align="center" gap={6}>
                            <Title level={3} style={{ margin: 0, fontWeight: 600 }}>
                                Quên mật khẩu?
                            </Title>
                            <Text type="secondary" style={{ fontSize: 14 }}>
                                Chúng tôi sẽ gửi mật khẩu mới tới email của bạn
                            </Text>
                        </Flex>
                    </Flex>

                    {error && (
                        <Alert
                            type="error"
                            showIcon
                            message={error}
                            style={{ marginBottom: 20, borderRadius: 12 }}
                        />
                    )}

                    {sent ? (
                        <Flex vertical gap={18}>
                            <Alert
                                type="success"
                                showIcon
                                icon={<SafetyCertificateOutlined />}
                                message="Đã gửi mật khẩu mới"
                                description={
                                    newPassword ? (
                                        <Flex vertical gap={8}>
                                            <Text type="secondary" style={{ fontSize: 13 }}>
                                                Hệ thống chưa cấu hình dịch vụ email, nên mật khẩu mới được
                                                hiển thị tại đây:
                                            </Text>
                                            <Text
                                                strong
                                                copyable={{
                                                    text: newPassword,
                                                    toolTipContent: "Sao chép mật khẩu"
                                                }}
                                                style={{
                                                    fontSize: 18,
                                                    letterSpacing: "0.08em",
                                                    padding: "10px 14px",
                                                    background: "#f7f3ec",
                                                    borderRadius: 12,
                                                    display: "inline-block"
                                                }}
                                            >
                                                {newPassword}
                                            </Text>
                                            <Text type="secondary" style={{ fontSize: 12 }}>
                                                Hãy đăng nhập bằng mật khẩu này và đổi mật khẩu ngay.
                                            </Text>
                                        </Flex>
                                    ) : (
                                        "Vui lòng kiểm tra hộp thư (kể cả thư rác) của bạn để lấy mật khẩu mới."
                                    )
                                }
                                style={{ borderRadius: 12 }}
                            />

                            <Button
                                type="primary"
                                size="large"
                                block
                                style={{
                                    height: 50,
                                    borderRadius: 999,
                                    fontWeight: 700,
                                    fontSize: 15,
                                    letterSpacing: "0.05em",
                                    background: "linear-gradient(135deg, #e3c68e, #b99256)",
                                    color: "#14110f",
                                    border: "none"
                                }}
                                onClick={() => navigate("/login")}
                            >
                                Về trang đăng nhập
                            </Button>

                            <Button
                                block
                                size="large"
                                style={{ height: 48, borderRadius: 999 }}
                                onClick={() => {
                                    setSent(false);
                                    setNewPassword(null);
                                    form.resetFields();
                                }}
                            >
                                Gửi lại email khác
                            </Button>
                        </Flex>
                    ) : (
                        <Form<ForgotPasswordFormValues>
                            layout="vertical"
                            form={form}
                            onFinish={handleFinish}
                            requiredMark={false}
                            size="large"
                        >
                            <Form.Item
                                label="Email đã đăng ký"
                                name="email"
                                rules={[
                                    { required: true, message: "Vui lòng nhập email!" },
                                    { type: "email", message: "Email không hợp lệ!" }
                                ]}
                            >
                                <Input
                                    prefix={<MailOutlined />}
                                    placeholder="email@example.com"
                                    style={{ borderRadius: 12 }}
                                />
                            </Form.Item>

                            <Button
                                type="primary"
                                htmlType="submit"
                                block
                                loading={submitting}
                                style={{
                                    height: 50,
                                    borderRadius: 999,
                                    fontWeight: 700,
                                    fontSize: 15,
                                    letterSpacing: "0.05em",
                                    background: "linear-gradient(135deg, #e3c68e, #b99256)",
                                    color: "#14110f",
                                    border: "none"
                                }}
                            >
                                Gửi mật khẩu mới
                            </Button>

                            <div style={{ textAlign: "center", marginTop: 26 }}>
                                <Flex vertical gap={8}>
                                    <Flex align="center" justify="center" gap={8}>
                                        <Text type="secondary">Đã nhớ mật khẩu?</Text>
                                        <Link onClick={() => navigate("/login")} style={{ fontWeight: 600 }}>
                                            Đăng nhập
                                        </Link>
                                    </Flex>
                                    <RouterLink
                                        to="/"
                                        style={{
                                            fontSize: 13,
                                            display: "flex",
                                            alignItems: "center",
                                            justifyContent: "center",
                                            gap: 4
                                        }}
                                    >
                                        <ArrowLeftOutlined style={{ fontSize: 11 }} /> Quay về trang chủ
                                    </RouterLink>
                                </Flex>
                            </div>
                        </Form>
                    )}

                    {!sent && (
                        <Flex
                            align="center"
                            justify="center"
                            gap={8}
                            style={{
                                marginTop: 20,
                                padding: "12px 14px",
                                background: "#f7f3ec",
                                borderRadius: 12
                            }}
                        >
                            <LockOutlined style={{ color: "#b99256" }} />
                            <Text type="secondary" style={{ fontSize: 12.5 }}>
                                Tài khoản dùng số CCCD làm tên đăng nhập — nhớ kiểm tra đúng email đã
                                đăng ký.
                            </Text>
                        </Flex>
                    )}
                </Card>
            </div>
        </div>
    );
};

export default ForgotPasswordPage;
