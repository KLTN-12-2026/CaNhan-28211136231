import authApi from "@/api/authApi";
import fileApi from "@/api/filesApi";
<<<<<<< HEAD
import usersApi from "@/api/usersApi";
import { getImageUrl } from "@/lib/imageUtils";
import { UserProfile } from "@/type/user.type";
import {
    EditOutlined,
    EyeInvisibleOutlined,
    EyeTwoTone,
    LockOutlined,
    MailOutlined,
    SaveOutlined,
    UploadOutlined,
    UserOutlined
} from "@ant-design/icons";
import {
    Avatar,
    Button,
    Card,
    Col,
    Flex,
    Form,
    Input,
    message,
    Row,
    Select,
    Spin,
    Typography,
    Upload
} from "antd";
=======
import { getImageUrl } from "@/lib/imageUtils";
import { UserProfile } from "@/type/user.type";
import { EditOutlined, MailOutlined, SaveOutlined, UploadOutlined, UserOutlined } from "@ant-design/icons";
import { Avatar, Button, Card, Col, Form, Input, message, Row, Select, Spin, Typography, Upload } from "antd";
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
import React, { useEffect, useState } from "react";

const { Title, Text } = Typography;
const { Option } = Select;

<<<<<<< HEAD
/** Trường đổi mật khẩu */
interface ChangePasswordValues {
    currentPassword: string;
    newPassword: string;
    confirmPassword: string;
}

=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
const MyProfilePage: React.FC = () => {
    const [isEditing, setIsEditing] = useState(false);
    const [avatarUrl, setAvatarUrl] = useState<string>("https://via.placeholder.com/150");
    const [cccdImage, setCccdImage] = useState<any[]>([]);
    const [form] = Form.useForm();
<<<<<<< HEAD
    const [passwordForm] = Form.useForm<ChangePasswordValues>();
    const [userProfile, setUserProfile] = useState<UserProfile | null>(null);
    const [loading, setLoading] = useState(true);
    const [saving, setSaving] = useState(false);
    const [changingPassword, setChangingPassword] = useState(false);
=======
    const [userProfile, setUserProfile] = useState<UserProfile | null>(null);
    const [loading, setLoading] = useState(true);
    const [saving, setSaving] = useState(false);
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303

    useEffect(() => {
        const fetchProfile = async () => {
            try {
                const profile = await authApi.getProfile();
                setUserProfile(profile);
                form.setFieldsValue(profile);
                const initialAvatar =
                    getImageUrl(profile.avatar) || profile.avatarUrl || "https://via.placeholder.com/150";
                setAvatarUrl(initialAvatar);
                if (profile.avatar || profile.avatarUrl) {
                    setAvatarFileList([
                        {
                            uid: "-1",
                            name: "avatar",
                            status: "done",
                            url: initialAvatar
                        }
                    ]);
                }
            } catch (error) {
                message.error("Không thể tải thông tin người dùng");
            } finally {
                setLoading(false);
            }
        };

        fetchProfile();
    }, []);

    const [avatarFileList, setAvatarFileList] = useState<any[]>([]);

    const handleAvatarChange = ({ fileList }: any) => {
        setAvatarFileList(fileList);

        if (fileList.length > 0 && fileList[0].originFileObj) {
            const file = fileList[0].originFileObj;
            const previewUrl = URL.createObjectURL(file);
            setAvatarUrl(previewUrl);
            form.setFieldValue("avatarFile", file);
        }
    };

    const handleCccdChange = ({ fileList }: any) => setCccdImage(fileList);

    const handleEditToggle = () => setIsEditing((prev) => !prev);

<<<<<<< HEAD
    const handleChangePassword = async (values: ChangePasswordValues) => {
        setChangingPassword(true);
        try {
            await usersApi.changeMyPassword(values.currentPassword, values.newPassword);
            message.success("Đổi mật khẩu thành công!");
            passwordForm.resetFields();
        } catch (err: any) {
            const errorText =
                err?.response?.data?.message ||
                err?.message ||
                "Đổi mật khẩu thất bại. Vui lòng thử lại.";
            message.error(errorText);
        } finally {
            setChangingPassword(false);
        }
    };

=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
    const handleSave = async () => {
        try {
            const values = await form.validateFields();
            setSaving(true);

            let finalAvatar = userProfile?.avatar;
            if (cccdImage.length > 0 && cccdImage[0].originFileObj) {
                const res = await fileApi.upload(cccdImage[0].originFileObj as File);
                finalAvatar = res.url;
            }

            // Remove cccd fields from payload
            const { cccdImage: _, ...otherValues } = values;

            const payload = {
                ...otherValues,
                avatar: finalAvatar
            };

            const updated = await authApi.updateProfile(payload);
            setUserProfile(updated);
            message.success("Cập nhật hồ sơ thành công!");
            setIsEditing(false);
        } catch (err) {
            console.error(err);
            message.error("Vui lòng kiểm tra lại thông tin!");
        } finally {
            setSaving(false);
        }
    };

    if (loading)
        return (
            <div style={{ textAlign: "center", padding: "100px 0" }}>
                <Spin size="large" />
            </div>
        );

    if (!userProfile) return <div>Không thể tải hồ sơ người dùng!</div>;

    return (
        <div className="my-profile-page" style={{ padding: 20 }}>
            <Card
                style={{
                    borderRadius: 20,
                    maxWidth: 900,
                    margin: "0 auto",
                    border: "1px solid rgba(20,17,15,0.08)",
                    boxShadow: "0 20px 56px -36px rgba(20,17,15,0.55)"
                }}
            >
                <Row gutter={[32, 32]} align="middle" justify="center">
                    <Col xs={24} sm={8} md={6} style={{ textAlign: "center" }}>
                        <Upload
                            showUploadList={false}
                            beforeUpload={() => false}
                            fileList={avatarFileList}
                            onChange={handleAvatarChange}
                            disabled={!isEditing}
                        >
                            <Avatar
                                size={100}
                                src={avatarUrl}
                                icon={<UserOutlined />}
                                style={{ cursor: isEditing ? "pointer" : "default" }}
                            />
                        </Upload>
                        <div style={{ marginTop: 12 }}>
                            <Title level={5} style={{ marginBottom: 0, fontWeight: 600 }}>
                                {userProfile.name}
                            </Title>
                            <Text type="secondary">{userProfile.email}</Text>
                        </div>
                    </Col>

                    <Col xs={24} sm={16} md={18}>
                        <div style={{ textAlign: "right", marginBottom: 16 }}>
                            {isEditing ? (
                                <Button type="primary" icon={<SaveOutlined />} loading={saving} onClick={handleSave}>
                                    Lưu Thay Đổi
                                </Button>
                            ) : (
                                <Button type="primary" icon={<EditOutlined />} onClick={handleEditToggle}>
                                    Sửa
                                </Button>
                            )}
                        </div>

                        <Form form={form} layout="vertical" disabled={!isEditing}>
                            <Row gutter={[24, 8]}>
                                <Col xs={24} md={12}>
                                    <Form.Item
                                        label="Họ và tên"
                                        name="name"
                                        rules={[{ required: true, message: "Vui lòng nhập tên" }]}
                                    >
                                        <Input placeholder="Nhập tên" />
                                    </Form.Item>
                                </Col>

                                <Col xs={24} md={12}>
                                    <Form.Item
                                        label="Giới tính"
                                        name="gender"
                                        rules={[{ required: true, message: "Vui lòng chọn giới tính" }]}
                                    >
                                        <Select placeholder="Chọn giới tính">
                                            <Option value="male">Nam</Option>
                                            <Option value="female">Nữ</Option>
                                            <Option value="other">Khác</Option>
                                        </Select>
                                    </Form.Item>
                                </Col>

                                <Col xs={24} md={12}>
                                    <Form.Item
                                        label="Số điện thoại"
                                        name="phone"
                                        rules={[
                                            {
                                                required: true,
                                                message: "Vui lòng nhập số điện thoại"
                                            },
                                            {
                                                pattern: /^0\d{9}$/,
                                                message: "Số điện thoại không hợp lệ (VD: 0912345678)"
                                            }
                                        ]}
                                    >
                                        <Input placeholder="Nhập số điện thoại" />
                                    </Form.Item>
                                </Col>

                                <Col xs={24} md={12}>
                                    <Form.Item
                                        label="CCCD"
                                        name="cardId"
                                        rules={[
                                            { required: true, message: "Vui lòng nhập số CCCD" },
                                            {
                                                pattern: /^\d{9,12}$/,
                                                message: "Số CCCD không hợp lệ"
                                            }
                                        ]}
                                    >
                                        <Input placeholder="Nhập CCCD" />
                                    </Form.Item>
                                </Col>

                                <Col xs={24} md={12}>
                                    <Form.Item
                                        label="Email"
                                        name="email"
                                        rules={[
                                            { required: true, message: "Vui lòng nhập email" },
                                            { type: "email", message: "Email không hợp lệ" }
                                        ]}
                                    >
                                        <Input prefix={<MailOutlined />} placeholder="Nhập email" />
                                    </Form.Item>
                                </Col>

                                <Col xs={24} md={12}>
                                    <Form.Item label="Địa chỉ" name="address">
                                        <Input placeholder="Nhập địa chỉ" />
                                    </Form.Item>
                                </Col>

                                <Col xs={24}>
                                    <Form.Item label="Ảnh đại diện" name="cccdImage">
                                        <Upload
                                            listType="picture-card"
                                            fileList={cccdImage}
                                            beforeUpload={() => false}
                                            onChange={handleCccdChange}
                                            disabled={!isEditing}
                                        >
                                            {cccdImage.length >= 1 ? null : (
                                                <div>
                                                    <UploadOutlined />
                                                    <div style={{ marginTop: 8 }}>Tải ảnh</div>
                                                </div>
                                            )}
                                        </Upload>
                                    </Form.Item>
                                </Col>
                            </Row>
                        </Form>
                    </Col>
                </Row>
            </Card>
<<<<<<< HEAD

            {/* Đổi mật khẩu */}
            <Card
                style={{
                    borderRadius: 20,
                    maxWidth: 900,
                    margin: "24px auto 0",
                    border: "1px solid rgba(20,17,15,0.08)",
                    boxShadow: "0 20px 56px -36px rgba(20,17,15,0.55)"
                }}
            >
                <Row gutter={[32, 24]} align="middle">
                    <Col xs={24} md={7}>
                        <Flex vertical gap={8}>
                            <Flex align="center" gap={10}>
                                <span className="my-profile-page__lock-icon">
                                    <LockOutlined />
                                </span>
                                <Title level={5} style={{ margin: 0, fontWeight: 600 }}>
                                    Đổi mật khẩu
                                </Title>
                            </Flex>
                            <Text type="secondary" style={{ fontSize: 13, lineHeight: 1.7 }}>
                                Mật khẩu được lưu ở dạng mã hoá BCrypt. Hãy dùng mật khẩu mạnh và không
                                chia sẻ cho bất kỳ ai.
                            </Text>
                        </Flex>
                    </Col>

                    <Col xs={24} md={17}>
                        <Form<ChangePasswordValues>
                            form={passwordForm}
                            layout="vertical"
                            requiredMark={false}
                            onFinish={handleChangePassword}
                        >
                            <Row gutter={[16, 0]}>
                                <Col xs={24} lg={8}>
                                    <Form.Item
                                        label="Mật khẩu hiện tại"
                                        name="currentPassword"
                                        rules={[
                                            {
                                                required: true,
                                                message: "Vui lòng nhập mật khẩu hiện tại"
                                            }
                                        ]}
                                    >
                                        <Input.Password
                                            prefix={<LockOutlined />}
                                            placeholder="••••••••"
                                            iconRender={(visible) =>
                                                visible ? <EyeTwoTone /> : <EyeInvisibleOutlined />
                                            }
                                        />
                                    </Form.Item>
                                </Col>

                                <Col xs={24} lg={8}>
                                    <Form.Item
                                        label="Mật khẩu mới"
                                        name="newPassword"
                                        rules={[
                                            {
                                                required: true,
                                                message: "Vui lòng nhập mật khẩu mới"
                                            },
                                            {
                                                min: 8,
                                                message: "Mật khẩu mới tối thiểu 8 ký tự!"
                                            }
                                        ]}
                                    >
                                        <Input.Password
                                            prefix={<LockOutlined />}
                                            placeholder="••••••••"
                                            iconRender={(visible) =>
                                                visible ? <EyeTwoTone /> : <EyeInvisibleOutlined />
                                            }
                                        />
                                    </Form.Item>
                                </Col>

                                <Col xs={24} lg={8}>
                                    <Form.Item
                                        label="Xác nhận mật khẩu mới"
                                        name="confirmPassword"
                                        dependencies={["newPassword"]}
                                        rules={[
                                            {
                                                required: true,
                                                message: "Vui lòng xác nhận mật khẩu mới"
                                            },
                                            ({ getFieldValue }) => ({
                                                validator(_, value) {
                                                    if (!value || getFieldValue("newPassword") === value) {
                                                        return Promise.resolve();
                                                    }
                                                    return Promise.reject(
                                                        new Error("Mật khẩu không khớp!")
                                                    );
                                                }
                                            })
                                        ]}
                                    >
                                        <Input.Password
                                            prefix={<LockOutlined />}
                                            placeholder="••••••••"
                                            iconRender={(visible) =>
                                                visible ? <EyeTwoTone /> : <EyeInvisibleOutlined />
                                            }
                                        />
                                    </Form.Item>
                                </Col>
                            </Row>

                            <Button
                                type="primary"
                                htmlType="submit"
                                icon={<LockOutlined />}
                                loading={changingPassword}
                                style={{ borderRadius: 999, fontWeight: 600, paddingInline: 24 }}
                            >
                                Đổi mật khẩu
                            </Button>
                        </Form>
                    </Col>
                </Row>
            </Card>
=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
        </div>
    );
};

export default MyProfilePage;
