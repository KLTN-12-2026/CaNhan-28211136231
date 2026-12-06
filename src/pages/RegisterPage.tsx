<<<<<<< HEAD
// [UI ONLY] Camdo Luxury — RegisterPage (đăng ký tài khoản theo CCCD)
import authApi from "@/api/authApi";
import {
    ArrowLeftOutlined,
    EyeInvisibleOutlined,
    EyeTwoTone,
    FacebookFilled,
    IdcardOutlined,
    LockOutlined,
    MailOutlined,
    PhoneOutlined,
    SafetyCertificateOutlined,
    UserOutlined
} from "@ant-design/icons";
import { Button, Card, Checkbox, DatePicker, Divider, Flex, Form, Input, Result, Select, Typography } from "antd";
import dayjs, { type Dayjs } from "dayjs";
import { useMemo, useState } from "react";
import { Link as RouterLink, useNavigate } from "react-router-dom";
import googleIcon from "../assets/icons/google.svg";
import logoImage from "../assets/images/logo.png";

const { Title, Text, Link } = Typography;

const BIRTH_DATE_FORMAT = "DD/MM/YYYY";

export interface RegisterFormValues {
    name: string;
    cardId: string;
    birthDate: Dayjs;
    gender: string;
    email: string;
    phone: string;
    address?: string;
    password: string;
    confirmPassword: string;
    terms: boolean;
}

const PASSWORD_LEVELS = [
    { label: "Rất yếu", color: "#9a3b2f" },
    { label: "Yếu", color: "#b4673c" },
    { label: "Trung bình", color: "#c08a3e" },
    { label: "Tốt", color: "#7a9455" },
    { label: "Rất mạnh", color: "#4f7a52" }
];

const scorePassword = (value?: string) => {
    const password = value ?? "";
    let score = 0;
    if (password.length >= 8) score += 1;
    if (password.length >= 12) score += 1;
    if (/[A-Z]/.test(password) && /[a-z]/.test(password)) score += 1;
    if (/\d/.test(password) && /[^A-Za-z0-9]/.test(password)) score += 1;
    return Math.min(score, PASSWORD_LEVELS.length - 1);
};

const REGISTER_HIGHLIGHTS = [
    {
        icon: <IdcardOutlined style={{ fontSize: 20 }} />,
        title: "Định danh bằng CCCD",
        desc: "Số CCCD 12 chữ số chính là tên đăng nhập của bạn — không cần nhớ thêm mật khẩu phức tạp."
    },
    {
        icon: <SafetyCertificateOutlined style={{ fontSize: 20 }} />,
        title: "Thẩm định minh bạch",
        desc: "Định giá theo thị trường, hợp đồng rõ ràng và bảo hiểm tài sản đến 100% giá trị."
    },
    {
        icon: <LockOutlined style={{ fontSize: 20 }} />,
        title: "Bảo mật tuyệt đối",
        desc: "Thông tin được mã hóa đầu cuối, lưu trữ an toàn theo tiêu chuẩn ngân hàng."
    }
];

const RegisterPage = () => {
    const [form] = Form.useForm<RegisterFormValues>();
    const navigate = useNavigate();
    const [submitting, setSubmitting] = useState(false);
    const [created, setCreated] = useState<{ username: string } | null>(null);
    const [password, setPassword] = useState("");

    const level = useMemo(() => PASSWORD_LEVELS[scorePassword(password)], [password]);

    const handleFinish = async (values: RegisterFormValues) => {
        setSubmitting(true);
        const payload = {
            name: values.name.trim(),
            cardId: values.cardId.trim(),
            birthDate: values.birthDate.format(BIRTH_DATE_FORMAT),
            gender: values.gender,
            address: values.address?.trim() || "",
            email: values.email.trim(),
            phone: values.phone.trim(),
            password: values.password
        };

        try {
            const result = await authApi.register(payload);
            setCreated({ username: result?.username || payload.cardId });
            form.resetFields();
            setPassword("");
        } catch {
            // Lỗi đã được hiển thị qua ErrorToast (errorEmitter) trong axiosClient
        } finally {
            setSubmitting(false);
        }
    };

    if (created) {
        return (
            <div className="lux-register lux-register--centered">
                <Card
                    bordered={false}
                    style={{
                        width: "100%",
                        maxWidth: 520,
                        borderRadius: 22,
                        boxShadow: "0 30px 70px -40px rgba(20,17,15,0.55)",
                        background: "#fffdfa"
                    }}
                    styles={{ body: { padding: "42px 38px" } }}
                >
                    <Result
                        status="success"
                        title="Tạo tài khoản thành công"
                        subTitle={
                            <Text type="secondary">
                                Tên đăng nhập của bạn là <Text strong>{created.username}</Text>. Hãy dùng tên này để
                                đăng nhập.
                            </Text>
                        }
                        extra={
                            <Flex justify="center" gap={12}>
                                <Button
                                    type="primary"
                                    size="large"
                                    style={{
                                        height: 48,
                                        borderRadius: 999,
                                        fontWeight: 700,
                                        background: "linear-gradient(135deg, #e3c68e, #b99256)",
                                        color: "#14110f",
                                        border: "none"
                                    }}
                                    onClick={() => navigate("/login")}
                                >
                                    Đăng nhập ngay
                                </Button>
                                <Button
                                    size="large"
                                    style={{ height: 48, borderRadius: 999 }}
                                    onClick={() => navigate("/")}
                                >
                                    Về trang chủ
                                </Button>
                            </Flex>
                        }
                    />
                </Card>
            </div>
        );
    }

    return (
        <div className="lux-register">
            {/* Decorative editorial panel */}
            <aside className="lux-register__aside">
                <div className="lux-register__aside-grain" />
                <Flex vertical gap={28} style={{ position: "relative", zIndex: 1 }}>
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
                        Gia nhập cộng đồng
                        <br />
                        <span style={{ color: "#d8b978", fontStyle: "italic" }}>chủ nhân tài sản giá trị.</span>
                    </Title>

                    <Text style={{ color: "rgba(243,237,227,0.6)", fontSize: 15, lineHeight: 1.75, maxWidth: 400 }}>
                        Một tài khoản duy nhất để cầm tài sản, theo dõi định giá và nhận tiền trong 24 giờ.
                    </Text>

                    <div className="lux-rule" style={{ width: 140, margin: "4px 0" }} />

                    <Flex vertical gap={20}>
                        {REGISTER_HIGHLIGHTS.map((item) => (
                            <Flex key={item.title} gap={14} align="flex-start">
                                <span className="lux-register__icon">{item.icon}</span>
                                <Flex vertical gap={2}>
                                    <Text style={{ color: "#f3ede3", fontWeight: 700, fontSize: 14.5 }}>
                                        {item.title}
                                    </Text>
                                    <Text style={{ color: "rgba(243,237,227,0.55)", fontSize: 13, lineHeight: 1.65 }}>
                                        {item.desc}
                                    </Text>
                                </Flex>
                            </Flex>
                        ))}
                    </Flex>
                </Flex>
            </aside>

            {/* Form panel */}
            <div className="lux-register__panel">
                <Card
                    bordered={false}
                    style={{
                        width: "100%",
                        maxWidth: 620,
                        borderRadius: 22,
                        boxShadow: "0 30px 70px -40px rgba(20,17,15,0.55)",
                        background: "#fffdfa"
                    }}
                    styles={{ body: { padding: "38px 40px" } }}
                >
                    <Flex vertical align="center" gap={6} style={{ marginBottom: 26 }}>
                        <Text className="lux-eyebrow">Bước 1 · Hồ sơ cá nhân</Text>
                        <Title level={3} style={{ margin: 0, fontWeight: 600 }}>
                            Tạo tài khoản mới
                        </Title>
                        <Text type="secondary" style={{ fontSize: 14 }}>
                            Vui lòng nhập thông tin theo CCCD để tiếp tục
                        </Text>
                    </Flex>

                    <Form<RegisterFormValues>
                        layout="vertical"
                        form={form}
                        onFinish={handleFinish}
                        requiredMark={false}
                        size="large"
                        initialValues={{ gender: "MALE" }}
                    >
                        <div className="lux-register__grid">
                            <Form.Item
                                label="Họ và tên"
                                name="name"
                                rules={[
                                    { required: true, message: "Vui lòng nhập họ tên!" },
                                    { min: 2, message: "Họ tên quá ngắn!" }
                                ]}
                            >
                                <Input
                                    prefix={<UserOutlined />}
                                    placeholder="Nguyễn Văn A"
                                    style={{ borderRadius: 12 }}
                                />
                            </Form.Item>

                            <Form.Item
                                label="Số CCCD (12 chữ số)"
                                name="cardId"
                                rules={[
                                    { required: true, message: "Vui lòng nhập số CCCD!" },
                                    { pattern: /^\d{12}$/, message: "Số CCCD phải gồm đúng 12 chữ số!" }
                                ]}
                            >
                                <Input
                                    prefix={<IdcardOutlined />}
                                    placeholder="001203012345"
                                    maxLength={12}
                                    style={{ borderRadius: 12 }}
                                />
                            </Form.Item>

                            <Form.Item
                                label="Ngày sinh"
                                name="birthDate"
                                rules={[{ required: true, message: "Vui lòng chọn ngày sinh!" }]}
                            >
                                <DatePicker
                                    format={BIRTH_DATE_FORMAT}
                                    style={{ width: "100%", borderRadius: 12 }}
                                    maxDate={dayjs()}
                                    placeholder="dd/mm/yyyy"
                                />
                            </Form.Item>

                            <Form.Item
                                label="Giới tính"
                                name="gender"
                                rules={[{ required: true, message: "Vui lòng chọn giới tính!" }]}
                            >
                                <Select
                                    style={{ width: "100%" }}
                                    options={[
                                        { value: "MALE", label: "Nam" },
                                        { value: "FEMALE", label: "Nữ" },
                                        { value: "OTHER", label: "Khác" }
                                    ]}
                                />
                            </Form.Item>

                            <Form.Item
                                label="Email"
                                name="email"
                                rules={[
                                    { required: true, message: "Vui lòng nhập email!" },
                                    { type: "email", message: "Email không hợp lệ!" }
                                ]}
                                extra="Bắt buộc — dùng để khôi phục mật khẩu và nhận thông báo"
                            >
                                <Input
                                    prefix={<MailOutlined />}
                                    placeholder="email@example.com"
                                    style={{ borderRadius: 12 }}
                                />
                            </Form.Item>

                            <Form.Item
                                label="Số điện thoại"
                                name="phone"
                                rules={[
                                    { required: true, message: "Vui lòng nhập số điện thoại!" },
                                    { pattern: /^0\d{9}$/, message: "Số điện thoại không hợp lệ!" }
                                ]}
                                extra="Bắt buộc — 10 chữ số, bắt đầu bằng 0"
                            >
                                <Input
                                    prefix={<PhoneOutlined />}
                                    placeholder="0912345678"
                                    maxLength={10}
                                    style={{ borderRadius: 12 }}
                                />
                            </Form.Item>
                        </div>

                        <Form.Item
                            label="Nơi thường trú"
                            name="address"
                            rules={[{ required: true, message: "Vui lòng nhập nơi thường trú!" }]}
                        >
                            <Input
                                placeholder="Số nhà, đường, phường/xã, quận/huyện, tỉnh/thành"
                                style={{ borderRadius: 12 }}
                            />
                        </Form.Item>

                        <Form.Item
                            label="Mật khẩu"
                            name="password"
                            rules={[
                                { required: true, message: "Vui lòng nhập mật khẩu!" },
                                { min: 8, message: "Mật khẩu tối thiểu 8 ký tự!" }
                            ]}
                        >
                            <Input.Password
                                prefix={<LockOutlined />}
                                placeholder="••••••••"
                                style={{ borderRadius: 12 }}
                                iconRender={(visible) => (visible ? <EyeTwoTone /> : <EyeInvisibleOutlined />)}
                                onChange={(event) => setPassword(event.target.value)}
                            />
                        </Form.Item>

                        {password.length > 0 && (
                            <Flex align="center" gap={10} style={{ marginTop: -12, marginBottom: 18 }}>
                                <div className="lux-register__meter" aria-hidden="true">
                                    {[0, 1, 2, 3].map((index) => (
                                        <span
                                            key={index}
                                            style={{
                                                background:
                                                    index <= scorePassword(password)
                                                        ? level.color
                                                        : "rgba(20,17,15,0.1)"
                                            }}
                                        />
                                    ))}
                                </div>
                                <Text style={{ fontSize: 12, fontWeight: 600, color: level.color }}>{level.label}</Text>
                            </Flex>
                        )}

                        <Form.Item
                            label="Xác nhận mật khẩu"
                            name="confirmPassword"
                            dependencies={["password"]}
                            rules={[
                                { required: true, message: "Vui lòng xác nhận mật khẩu!" },
                                ({ getFieldValue }) => ({
                                    validator(_, value) {
                                        if (!value || getFieldValue("password") === value) {
                                            return Promise.resolve();
                                        }
                                        return Promise.reject(new Error("Mật khẩu không khớp!"));
                                    }
                                })
                            ]}
                        >
                            <Input.Password
                                prefix={<LockOutlined />}
                                placeholder="••••••••"
                                style={{ borderRadius: 12 }}
                                iconRender={(visible) => (visible ? <EyeTwoTone /> : <EyeInvisibleOutlined />)}
                            />
                        </Form.Item>

                        <Form.Item
                            name="terms"
                            valuePropName="checked"
                            rules={[
                                {
                                    validator: (_, value) =>
                                        value
                                            ? Promise.resolve()
                                            : Promise.reject(new Error("Bạn cần đồng ý với điều khoản!"))
                                }
                            ]}
                            style={{ marginBottom: 14 }}
                        >
                            <Checkbox>
                                <Text style={{ fontSize: 13 }}>
                                    Tôi đồng ý với{" "}
                                    <Link href="#" style={{ fontWeight: 600 }}>
                                        Điều khoản sử dụng
                                    </Link>{" "}
                                    và{" "}
                                    <Link href="#" style={{ fontWeight: 600 }}>
                                        Chính sách bảo mật
                                    </Link>
                                </Text>
                            </Checkbox>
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
                            Đăng ký tài khoản
                        </Button>

                        <Divider plain style={{ margin: "24px 0" }}>
                            <Text type="secondary" style={{ fontSize: 12 }}>
                                Hoặc đăng ký bằng
                            </Text>
                        </Divider>

                        <Flex gap={12}>
                            <Button
                                block
                                style={{
                                    height: 48,
                                    borderRadius: 999,
                                    display: "flex",
                                    alignItems: "center",
                                    justifyContent: "center"
                                }}
                                onClick={() => console.info("Đăng ký bằng Google")}
                            >
                                <img src={googleIcon} alt="Google" style={{ width: 20, marginRight: 8 }} />
                                Google
                            </Button>
                            <Button
                                block
                                style={{
                                    height: 48,
                                    borderRadius: 999,
                                    color: "#1877F2",
                                    borderColor: "rgba(24,119,242,0.45)",
                                    display: "flex",
                                    alignItems: "center"
                                }}
                                icon={<FacebookFilled />}
                                onClick={() => console.info("Đăng ký bằng Facebook")}
                            >
                                Facebook
                            </Button>
                        </Flex>

                        <div style={{ textAlign: "center", marginTop: 28 }}>
                            <Flex vertical gap={8}>
                                <Flex align="center" justify="center" gap={8}>
                                    <Text type="secondary">Bạn đã có tài khoản?</Text>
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
                </Card>
            </div>
        </div>
=======
import UserAuthForm from "@/components/UserAuthForm";

const RegisterPage = () => {
    const handleRegister = (values: any) => {
        console.info("Register:", values);
    };

    const handleRegisterGoogle = () => {
        console.info("handleRegisterGoogle");
    };

    const handleRegisterFacebook = () => {
        console.info("handleRegisterFacebook");
    };
    return (
        <UserAuthForm
            mode="register"
            onSubmit={handleRegister}
            handleRegisterGoogle={handleRegisterGoogle}
            handleRegisterFacebook={handleRegisterFacebook}
            isLoading={false}
        />
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
    );
};

export default RegisterPage;
