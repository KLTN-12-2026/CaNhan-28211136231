// [UI ONLY] Redesigned ProductForm with premium fintech aesthetic
import { useCategories } from "@/hooks/useCategories";
import { useUsers } from "@/hooks/useUsers";
<<<<<<< HEAD
import { generateContractCode } from "@/lib/contractCode";
import {
    countDescriptionBullets,
    MAX_DESCRIPTION_BULLETS,
    normalizeDescription
} from "@/lib/description";
import { calcDailyProfit, calcRedemption, MIN_BILLABLE_DAYS } from "@/lib/pawning";
import { NUMBER_FONT_FAMILY } from "@/lib/typography";
import { CloseOutlined, InboxOutlined, InfoCircleOutlined, SaveOutlined } from "@ant-design/icons";
import {
    Alert,
=======
import { CloseOutlined, InboxOutlined, SaveOutlined } from "@ant-design/icons";
import {
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
    Button,
    Card,
    Col,
    DatePicker,
<<<<<<< HEAD
    Descriptions,
=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
    Flex,
    Form,
    Input,
    InputNumber,
    Row,
    Select,
    theme,
<<<<<<< HEAD
    Tooltip,
=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
    Typography,
    Upload,
    UploadFile
} from "antd";
import dayjs from "dayjs";
<<<<<<< HEAD
import React, { useEffect, useMemo, useState } from "react";
=======
import React, { useEffect, useRef, useState } from "react";
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303

const { Title, Text } = Typography;

interface ProductFormProps {
    initialData?: any;
    loading?: boolean;
    onFinish: (values: any, fileList: UploadFile[]) => Promise<void>;
    onCancel: () => void;
    isEdit?: boolean;
    readOnly?: boolean;
}

const SaveButton = ({ form, loading, fileList }: { form: any; loading: boolean; fileList: any[] }) => {
    const values = Form.useWatch([], form);
    const { token } = theme.useToken();

    // The button is enabled as long as it's not read-only.
    // We use isFieldsTouched to track if any changes were made.
    const isTouched = form.isFieldsTouched(true) || fileList.length > 0;
    const isReadOnly = (form as any)._readOnly;

    return (
        <Button
            type="primary"
            size="large"
            htmlType="submit"
            loading={loading}
            disabled={isReadOnly}
            icon={<SaveOutlined />}
            style={{
                minWidth: 120,
                borderRadius: 8,
                background: !isReadOnly ? token.colorSuccess : undefined,
                borderColor: !isReadOnly ? token.colorSuccess : undefined,
                opacity: isTouched || !isReadOnly ? 1 : 0.5
            }}
        >
            Lưu tài sản
        </Button>
    );
};

const ProductForm: React.FC<ProductFormProps> = ({
    initialData,
    loading,
    onFinish,
    onCancel,
    isEdit = false,
    readOnly = false
}) => {
    const [form] = Form.useForm();
    const [fileList, setFileList] = useState<UploadFile[]>([]);
    const { categories } = useCategories();
    const { users } = useUsers();
    const { token } = theme.useToken();
<<<<<<< HEAD

    // Theo dõi giá trị định giá & ngày để tính lợi nhuận mỗi ngày + bảng tổng tiền chuộc
    const priceValue = Form.useWatch("price", form);
    const startDateValue = Form.useWatch("startDate", form);
    const endDateValue = Form.useWatch("endDate", form);
    const descriptionValue = Form.useWatch("description", form);

    /** Số gạch đầu dòng đã nhập trong mô tả sản phẩm */
    const bulletCount = countDescriptionBullets(descriptionValue);

    const priceNumber = Number(priceValue) || 0;

    /** Ngày giải ngân (ngày bắt đầu) */
    const disbursementDate = useMemo(() => (startDateValue ? dayjs(startDateValue) : null), [startDateValue]);

    /**
     * Ngày khách đến chuộc:
     * - Nếu hợp đồng đã kết thúc → dùng ngày kết thúc
     * - Nếu hợp đồng đang chạy → dùng ngày hôm nay
     */
    const redemptionDate = useMemo(() => {
        if (!disbursementDate) return null;
        if (endDateValue) {
            const end = dayjs(endDateValue);
            return end.isBefore(dayjs()) ? end : dayjs();
        }
        return dayjs();
    }, [disbursementDate, endDateValue]);

    /** Số ngày thực tế khách cầm đồ (N) */
    const actualDays = useMemo(() => {
        if (!disbursementDate || !redemptionDate) return 0;
        return Math.max(0, redemptionDate.diff(disbursementDate, "day"));
    }, [disbursementDate, redemptionDate]);

    /** Bóc tách khoản thanh toán khi chuộc */
    const breakdown = useMemo(() => calcRedemption(priceNumber, actualDays), [priceNumber, actualDays]);
=======
    const initialStartDate = useRef<dayjs.Dayjs | null>(null);
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303

    const fillCustomerFields = (userId: any) => {
        if (!userId || !users) return;
        const user = users.find((u: any) => Number(u.id) === Number(userId));
        if (user) {
            form.setFieldsValue({
                address: user.address,
                phone: user.phone,
                idCard: user.cardId
            });
        }
    };

    useEffect(() => {
        console.log("initialData", initialData);

        if (initialData) {
            (form as any)._readOnly = readOnly;

            const customerId = initialData.user?.id ?? initialData.customerId;
            const categoryId = initialData.category?.id ?? initialData.categoryId;

            const formattedData = {
                ...initialData,
<<<<<<< HEAD
                // "Giá trị định giá" là giá thế chấp gốc (pawnPrice). Sau khi sản phẩm được đăng
                // thanh lý, `price` đã đổi sang giá bán nên phải lấy từ `pawnPrice` để không
                // hiển thị nhầm và không ghi đè giá bán khi admin lưu.
                price: initialData.pawnPrice ?? initialData.price,
=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
                startDate: initialData.startDate ? dayjs(initialData.startDate) : null,
                endDate: initialData.endDate ? dayjs(initialData.endDate) : null,
                customerId: customerId ? Number(customerId) : undefined,
                categoryId: categoryId ? Number(categoryId) : 1,
                stockQty: initialData.stockQty ?? 1,
                address: initialData.user?.address,
                phone: initialData.user?.phone,
                idCard: initialData.user?.cardId
            };

<<<<<<< HEAD
=======
            if (initialData.startDate) {
                initialStartDate.current = dayjs(initialData.startDate);
            }

>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
            form.setFieldsValue(formattedData);

            if (initialData.images) {
                const formattedFiles = initialData.images.map((img: any) => ({
                    uid: img.id.toString(),
                    name: img.name || `Image-${img.id}`,
                    status: "done",
                    url: img.url
                }));
                setFileList(formattedFiles);
                form.setFieldsValue({ images: formattedFiles });
            }
        }
    }, [initialData, form]);

<<<<<<< HEAD
    // Tạo hợp đồng mới: mã hợp đồng được sinh tự động, admin không cần nhập tay.
    // Backend cũng tự sinh mã nếu giao diện không gửi lên (fallback an toàn).
    useEffect(() => {
        if (isEdit || readOnly) return;

        const current = form.getFieldValue("code");
        if (!current) {
            form.setFieldValue("code", generateContractCode());
        }
    }, [isEdit, readOnly, form]);

=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
    const handleUploadChange = ({ fileList: newFileList }: any) => {
        setFileList(newFileList);
        form.setFieldsValue({ images: newFileList });
        form.validateFields(["images"]);
    };

    return (
        <Form
            form={form}
            layout="vertical"
            onFinish={(values) => {
                const payload = {
                    ...values,
                    startDate: values.startDate ? values.startDate.format("YYYY-MM-DD") : null,
                    endDate: values.endDate ? values.endDate.format("YYYY-MM-DD") : null,
                    stockQty: values.stockQty || 1,
<<<<<<< HEAD
                    // Mô tả được lưu theo dạng gạch đầu dòng chuẩn hoá (tối đa 7 mục).
                    description: normalizeDescription(values.description),
=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303

                    imageIds: fileList
                        .map((f) => f.response?.id || f.uid)
                        .filter((id) => !isNaN(Number(id)))
                        .map((id) => Number(id))
                };

                console.log("PAYLOAD:", payload);

                return onFinish(payload, fileList);
            }}
            validateTrigger={["onChange", "onBlur"]}
            requiredMark="optional"
            initialValues={{ stockQty: 1 }}
        >
            <Flex vertical gap={24}>
                <Card
                    style={{ boxShadow: "0 2px 8px rgba(0,0,0,0.04)", borderRadius: 12 }}
                    title={
                        <Flex vertical gap={4}>
                            <Title level={4} style={{ margin: 0 }}>
<<<<<<< HEAD
                                Thông tin khách hàng
                            </Title>
                            <Text type="secondary" style={{ fontSize: 12 }}>
                                Xác thực chủ sở hữu tài sản
                            </Text>
                        </Flex>
                    }
                >
                    <Row gutter={[24, 0]}>
                        <Col xs={24} md={12}>
                            <Form.Item label="Họ tên khách hàng" name="customerId" rules={[{ required: true }]}>
                                <Select
                                    showSearch
                                    placeholder="Tìm kiếm khách hàng"
                                    onChange={fillCustomerFields}
                                    optionFilterProp="label"
                                    options={users?.map((u: any) => ({
                                        label: u.name,
                                        value: u.id
                                    }))}
                                    disabled={readOnly}
                                />
                            </Form.Item>
                        </Col>
                        <Col xs={24} md={12}>
                            <Form.Item label="Số điện thoại" name="phone">
                                <Input readOnly />
                            </Form.Item>
                        </Col>
                        <Col xs={24} md={12}>
                            <Form.Item label="Số CCCD" name="idCard">
                                <Input readOnly />
                            </Form.Item>
                        </Col>
                        <Col xs={24} md={12}>
                            <Form.Item label="Địa chỉ" name="address">
                                <Input readOnly />
                            </Form.Item>
                        </Col>
                    </Row>
                </Card>

                <Card
                    style={{ boxShadow: "0 2px 8px rgba(0,0,0,0.04)", borderRadius: 12 }}
                    title={
                        <Flex vertical gap={4}>
                            <Title level={4} style={{ margin: 0 }}>
=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
                                {isEdit ? "Cập nhật sản phẩm" : "Tạo hợp đồng mới"}
                            </Title>
                            <Text type="secondary" style={{ fontSize: 12 }}>
                                Thông tin chi tiết về tài sản và điều khoản cầm cố
                            </Text>
                        </Flex>
                    }
                >
                    <Row gutter={[24, 0]}>
                        <Col xs={24} md={12}>
                            <Form.Item
                                label="Tên sản phẩm"
                                name="name"
                                rules={[{ required: true, message: "Vui lòng nhập tên" }]}
                            >
                                <Input placeholder="Ví dụ: iPhone 15 Pro Max" disabled={readOnly} />
                            </Form.Item>
                        </Col>

                        <Col xs={24} md={12}>
                            <Form.Item
                                label="Danh mục cụ thể"
                                name="categoryId"
                                rules={[{ required: true, message: "Vui lòng chọn danh mục" }]}
                            >
                                <Select
                                    placeholder="Chọn danh mục con"
                                    options={categories
                                        ?.filter((cat: any) => cat.isActive !== false)
                                        .map((u: any) => ({
                                            label: u.name,
                                            value: u.id
                                        }))}
                                    disabled={readOnly}
                                />
                            </Form.Item>
                        </Col>

                        <Col xs={24} md={12}>
                            <Form.Item
                                label="Mã hợp đồng / Số seri"
                                name="code"
                                rules={[{ required: true, message: "Vui lòng nhập mã" }]}
                            >
<<<<<<< HEAD
                                <Input
                                    placeholder="P-XXXXXX"
                                    // Tạo mới: mã được sinh tự động nên không nhập tay được.
                                    // Chỉnh sửa: giữ mã cũ, admin có thể sửa nếu cần.
                                    readOnly={!isEdit}
                                    disabled={readOnly}
                                />
=======
                                <Input placeholder="P-XXXXXX" disabled={readOnly} />
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
                            </Form.Item>
                        </Col>

                        <Col xs={24} md={12}>
                            <Form.Item
                                label="Giá trị định giá"
                                name="price"
                                rules={[{ required: true, message: "Nhập giá trị" }]}
                            >
                                <InputNumber
                                    min={0}
                                    style={{ width: "100%" }}
                                    addonAfter="VNĐ"
                                    formatter={(value) => `${value}`.replace(/\B(?=(\d{3})+(?!\d))/g, ",")}
                                    disabled={readOnly}
<<<<<<< HEAD
                                    onChange={(value) => {
                                        // Tự động tính lợi nhuận mỗi ngày = Tiền gốc × 0,05%
                                        if (!readOnly) {
                                            form.setFieldValue("dailyProfit", calcDailyProfit(Number(value) || 0));
                                        }
                                    }}
=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
                                />
                            </Form.Item>
                        </Col>

                        <Col xs={24} md={12}>
<<<<<<< HEAD
                            <Form.Item
                                label={
                                    <Flex align="center" gap={6}>
                                        <span>Lợi nhuận mỗi ngày</span>
                                        <Tooltip
                                            title={`Tự động tính = Giá trị định giá × 0,05%/ngày. Có thể chỉnh tay nếu cần.`}
                                        >
                                            <InfoCircleOutlined style={{ color: "#b99256" }} />
                                        </Tooltip>
                                    </Flex>
                                }
                                name="dailyProfit"
                                rules={[{ required: true, message: "Vui lòng nhập lợi nhuận mỗi ngày" }]}
                            >
=======
                            <Form.Item label="Lợi nhuận mỗi ngày" name="dailyProfit" rules={[{ required: true }]}>
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
                                <InputNumber
                                    min={0}
                                    style={{ width: "100%" }}
                                    addonAfter="VNĐ"
                                    formatter={(value) => `${value}`.replace(/\B(?=(\d{3})+(?!\d))/g, ",")}
                                    disabled={readOnly}
                                />
                            </Form.Item>
                        </Col>

<<<<<<< HEAD
                        {(initialData as any)?.status === "LIQUIDATION" && (
                            <Col xs={24} md={12}>
                                <Form.Item
                                    label={
                                        <Flex align="center" gap={6}>
                                            <span>Giá đăng thanh lý</span>
                                            <Tooltip title="Giá bán cho khách hàng khác. Chủ thế chấp vẫn mua lại với giá chuộc.">
                                                <InfoCircleOutlined style={{ color: "#b99256" }} />
                                            </Tooltip>
                                        </Flex>
                                    }
                                >
                                    <InputNumber
                                        min={0}
                                        style={{ width: "100%" }}
                                        addonAfter="VNĐ"
                                        value={(initialData as any)?.liquidationPrice ?? undefined}
                                        formatter={(value) => `${value}`.replace(/\B(?=(\d{3})+(?!\d))/g, ",")}
                                        disabled
                                    />
                                </Form.Item>
                            </Col>
                        )}
=======
                        <Col xs={24} md={12}>
                            <Form.Item
                                label="Số lượng sản phẩm"
                                name="stockQty"
                                rules={[
                                    { required: true, message: "Vui lòng nhập số lượng" },
                                    {
                                        type: "number",
                                        min: 1,
                                        message: "Số lượng phải lớn hơn 0"
                                    }
                                ]}
                            >
                                <InputNumber
                                    min={1}
                                    style={{ width: "100%" }}
                                    placeholder="Nhập số lượng"
                                    disabled={readOnly}
                                />
                            </Form.Item>
                        </Col>
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303

                        <Col xs={24} md={6}>
                            <Form.Item
                                label="Ngày bắt đầu"
                                name="startDate"
                                rules={[{ required: true, message: "Vui lòng chọn ngày bắt đầu" }]}
                            >
                                <DatePicker
                                    style={{ width: "100%" }}
                                    format="DD/MM/YYYY"
                                    placeholder="Chọn ngày"
                                    disabled={readOnly}
<<<<<<< HEAD
                                    // Admin được sửa ngày bắt đầu của các tháng trước
                                    // (kể cả ngày trong quá khứ) khi chỉnh sửa hợp đồng.
                                    // Khi tạo mới thì không cho chọn ngày quá khứ.
                                    disabledDate={(current) => {
                                        if (!current) return false;
                                        if (!isEdit) {
                                            return current < dayjs().startOf("day");
=======
                                    disabledDate={(current) => {
                                        if (!current) return false;
                                        const today = dayjs().startOf("day");

                                        if (!isEdit) {
                                            return current < today;
                                        }
                                        if (isEdit && initialStartDate.current) {
                                            return current < initialStartDate.current.startOf("day");
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
                                        }
                                        return false;
                                    }}
                                    onChange={() => form.setFieldValue("endDate", null)}
                                />
                            </Form.Item>
                        </Col>

                        <Col xs={24} md={6}>
                            <Form.Item
                                label="Ngày kết thúc (Dự kiến)"
                                name="endDate"
                                dependencies={["startDate"]}
                                rules={[
                                    { required: true, message: "Vui lòng chọn ngày kết thúc" },
                                    ({ getFieldValue }) => ({
                                        validator(_, value) {
                                            const start = getFieldValue("startDate");

                                            if (!value || !start) return Promise.resolve();

                                            if (value.isBefore(start, "day")) {
                                                return Promise.reject(
                                                    new Error("Ngày kết thúc phải sau hoặc bằng ngày bắt đầu")
                                                );
                                            }

                                            return Promise.resolve();
                                        }
                                    })
                                ]}
                            >
                                <DatePicker
                                    style={{ width: "100%" }}
                                    format="DD/MM/YYYY"
                                    placeholder="Chọn ngày"
                                    disabled={readOnly}
<<<<<<< HEAD
                                    // Ngày kết thúc KHÔNG bị giới hạn:
                                    // admin được chọn bất kỳ ngày nào (quá khứ, hiện tại
                                    // hay tương lai xa). Chỉ còn kiểm tra logic ở form
                                    // bên dưới (ngày kết thúc phải sau hoặc bằng ngày bắt đầu).
                                    disabledDate={() => false}
=======
                                    disabledDate={(current) => {
                                        if (!current) return false;

                                        const start = form.getFieldValue("startDate");
                                        const today = dayjs().startOf("day");

                                        if (!isEdit && current < today) return true;

                                        if (start && current < start.startOf("day")) return true;

                                        return false;
                                    }}
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
                                />
                            </Form.Item>
                        </Col>

                        <Col xs={24}>
<<<<<<< HEAD
                            <Form.Item
                                label={
                                    <Flex align="center" gap={6}>
                                        <span>Mô tả sản phẩm</span>
                                        <Tooltip title={`Tối đa ${MAX_DESCRIPTION_BULLETS} gạch đầu dòng. Mỗi dòng là một gạch đầu dòng.`}>
                                            <InfoCircleOutlined style={{ color: "#b99256" }} />
                                        </Tooltip>
                                    </Flex>
                                }
                                name="description"
                                extra={
                                    <Flex justify="flex-end" style={{ fontSize: 12, marginTop: 4 }}>
                                        <Text
                                            type={bulletCount >= MAX_DESCRIPTION_BULLETS ? "warning" : "secondary"}
                                            style={{ fontSize: 12 }}
                                        >
                                            {bulletCount}/{MAX_DESCRIPTION_BULLETS} gạch đầu dòng
                                        </Text>
                                    </Flex>
                                }
                                rules={[
                                    {
                                        validator: (_, value) => {
                                            if (countDescriptionBullets(value) > MAX_DESCRIPTION_BULLETS) {
                                                return Promise.reject(
                                                    new Error(
                                                        `Tối đa ${MAX_DESCRIPTION_BULLETS} gạch đầu dòng cho mô tả sản phẩm`
                                                    )
                                                );
                                            }
                                            return Promise.resolve();
                                        }
                                    }
                                ]}
                            >
                                <Input.TextArea
                                    rows={7}
                                    placeholder={
                                        "Mỗi dòng là một gạch đầu dòng:\n" +
                                        "- Ngoại quan: 95% mới, không trầy xước\n" +
                                        "- Phụ kiện đầy đủ: hộp, sạc, cáp\n" +
                                        "- Pin còn 87% công suất\n" +
                                        "- Bảo hành chính hãng còn 11 tháng"
                                    }
=======
                            <Form.Item label="Mô tả hiện trạng tài sản" name="description">
                                <Input.TextArea
                                    rows={3}
                                    placeholder="Mô tả chi tiết ngoại quan, lỗi (nếu có)..."
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
                                    disabled={readOnly}
                                />
                            </Form.Item>
                        </Col>

                        <Col xs={24}>
                            <Form.Item
                                label="Hình ảnh hiện trạng (Phải có đúng 4 ảnh)"
                                name="images"
                                rules={[
                                    {
                                        validator: (_, value) => {
                                            const currentFiles = form.getFieldValue("images") || [];
                                            if (currentFiles.length === 4) return Promise.resolve();
                                            return Promise.reject(new Error("Vui lòng chụp đúng 4 góc của sản phẩm!"));
                                        }
                                    }
                                ]}
                            >
                                <Upload.Dragger
                                    multiple
                                    listType="picture"
                                    fileList={fileList}
                                    beforeUpload={() => false}
                                    onChange={handleUploadChange}
                                    style={{ borderRadius: 12, background: token.colorFillAlter }}
                                    disabled={readOnly}
                                >
                                    <p className="ant-upload-drag-icon">
                                        <InboxOutlined style={{ color: token.colorPrimary }} />
                                    </p>
                                    <p className="ant-upload-text">Kéo thả hoặc nhấn để chọn 4 ảnh thực tế</p>
                                    <p className="ant-upload-hint">Yêu cầu ảnh chụp rõ nét, không bị lóa</p>
                                </Upload.Dragger>
                            </Form.Item>
                        </Col>
<<<<<<< HEAD

                        {/* ------- Bảng tính tiền chuộc ------- */}
                        <Col xs={24}>
                            <Card
                                size="small"
                                title={
                                    <Flex vertical gap={4}>
                                        <Title level={5} style={{ margin: 0 }}>
                                            Bảng tính tiền khi khách chuộc
                                        </Title>
                                        <Text type="secondary" style={{ fontSize: 12 }}>
                                            Lãi 0,05%/ngày trên tiền gốc · Phí dịch vụ 0,07%/ngày · Tối thiểu{" "}
                                            {MIN_BILLABLE_DAYS} ngày
                                        </Text>
                                    </Flex>
                                }
                                style={{
                                    marginTop: 8,
                                    borderRadius: 12,
                                    background: "linear-gradient(135deg, #fdfaf4 0%, #f7f1e6 100%)",
                                    border: "1px solid rgba(185,146,86,0.28)"
                                }}
                            >
                                <Descriptions
                                    size="small"
                                    column={{ xs: 1, sm: 2 }}
                                    items={[
                                        {
                                            key: "principal",
                                            label: "Tiền gốc (giá trị định giá)",
                                            children: (
                                                <Text strong style={{ fontFamily: NUMBER_FONT_FAMILY }}>
                                                    {breakdown.principal.toLocaleString("vi-VN")} ₫
                                                </Text>
                                            )
                                        },
                                        {
                                            key: "actualDays",
                                            label: "Số ngày thực tế (N)",
                                            children: (
                                                <Text strong style={{ fontFamily: NUMBER_FONT_FAMILY }}>
                                                    {breakdown.actualDays} ngày
                                                </Text>
                                            )
                                        },
                                        {
                                            key: "billableDays",
                                            label: "Số ngày tính tiền (D)",
                                            children: (
                                                <Text strong style={{ color: "#8d6b36", fontFamily: NUMBER_FONT_FAMILY }}>
                                                    {breakdown.billableDays} ngày
                                                    {breakdown.actualDays > 0 &&
                                                        breakdown.actualDays <= MIN_BILLABLE_DAYS && (
                                                            <Text
                                                                type="secondary"
                                                                style={{ fontWeight: 400, fontSize: 12 }}
                                                            >
                                                                {" "}
                                                                (tối thiểu {MIN_BILLABLE_DAYS} ngày)
                                                            </Text>
                                                        )}
                                                </Text>
                                            )
                                        },
                                        {
                                            key: "interest",
                                            label: "Tiền lãi (0,05% × N)",
                                            children: (
                                                <Text strong style={{ fontFamily: NUMBER_FONT_FAMILY }}>
                                                    {breakdown.interest.toLocaleString("vi-VN")} ₫
                                                </Text>
                                            )
                                        },
                                        {
                                            key: "serviceFee",
                                            label: "Phí dịch vụ (0,07% × D)",
                                            children: (
                                                <Text strong style={{ fontFamily: NUMBER_FONT_FAMILY }}>
                                                    {breakdown.serviceFee.toLocaleString("vi-VN")} ₫
                                                </Text>
                                            )
                                        },
                                        {
                                            key: "total",
                                            label: "Tổng tiền khách phải thanh toán",
                                            children: (
                                                <Text
                                                    strong
                                                    style={{ fontSize: 15, color: "#8d6b36", fontFamily: NUMBER_FONT_FAMILY }}
                                                >
                                                    {breakdown.total.toLocaleString("vi-VN")} ₫
                                                </Text>
                                            )
                                        }
                                    ]}
                                />

                                {actualDays === 0 && (
                                    <Alert
                                        type="info"
                                        showIcon
                                        style={{ marginTop: 12, borderRadius: 8 }}
                                        message="Chọn ngày bắt đầu (ngày giải ngân) để xem bảng tính tiền khi khách chuộc."
                                    />
                                )}
                            </Card>
=======
                    </Row>
                </Card>

                <Card
                    style={{ boxShadow: "0 2px 8px rgba(0,0,0,0.04)", borderRadius: 12 }}
                    title={
                        <Flex vertical gap={4}>
                            <Title level={4} style={{ margin: 0 }}>
                                Thông tin khách hàng
                            </Title>
                            <Text type="secondary" style={{ fontSize: 12 }}>
                                Xác thực chủ sở hữu tài sản
                            </Text>
                        </Flex>
                    }
                >
                    <Row gutter={[24, 0]}>
                        <Col xs={24} md={12}>
                            <Form.Item label="Họ tên khách hàng" name="customerId" rules={[{ required: true }]}>
                                <Select
                                    showSearch
                                    placeholder="Tìm kiếm khách hàng"
                                    onChange={fillCustomerFields}
                                    optionFilterProp="label"
                                    options={users?.map((u: any) => ({
                                        label: u.name,
                                        value: u.id
                                    }))}
                                    disabled={readOnly}
                                />
                            </Form.Item>
                        </Col>
                        <Col xs={24} md={12}>
                            <Form.Item label="Số điện thoại" name="phone">
                                <Input readOnly />
                            </Form.Item>
                        </Col>
                        <Col xs={24} md={12}>
                            <Form.Item label="Số CCCD" name="idCard">
                                <Input readOnly />
                            </Form.Item>
                        </Col>
                        <Col xs={24} md={12}>
                            <Form.Item label="Địa chỉ" name="address">
                                <Input readOnly />
                            </Form.Item>
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
                        </Col>
                    </Row>
                </Card>

                <Flex justify="flex-end" gap={12} style={{ marginBottom: 24 }}>
                    <Button
                        size="large"
                        onClick={onCancel}
                        icon={<CloseOutlined />}
                        style={{ borderRadius: 8, minWidth: 100 }}
                    >
                        Hủy bỏ
                    </Button>
                    <SaveButton form={form} loading={!!loading} fileList={fileList} />
                </Flex>
            </Flex>
        </Form>
    );
};

export default ProductForm;
