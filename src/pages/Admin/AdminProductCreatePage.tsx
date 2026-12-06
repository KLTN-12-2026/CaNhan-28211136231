// [UI ONLY] Redesigned AdminProductCreatePage for better visual consistency
import fileApi from "@/api/filesApi";
import productsApi from "@/api/productsApi";
import ProductForm from "@/components/admin/ProductForm";
<<<<<<< HEAD
import { normalizeDescription } from "@/lib/description";
=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
import { useQueryClient } from "@tanstack/react-query";
import { Flex, message, UploadFile } from "antd";
import dayjs from "dayjs";
import React, { useState } from "react";
import { useNavigate } from "react-router-dom";

const AdminProductCreatePage: React.FC = () => {
    const navigate = useNavigate();
    const queryClient = useQueryClient();
    const [loading, setLoading] = useState(false);

    const handleFinish = async (values: any, fileList: UploadFile[]) => {
        try {
            if (fileList.length !== 4) {
                message.error("Vui lòng cung cấp đầy đủ 4 hình ảnh chi tiết");
                return;
            }

            setLoading(true);

            const imageIds = await Promise.all(
                fileList.map(async (f) => {
                    const res = await fileApi.upload(f.originFileObj as File);
                    return res.id;
                })
            );

            const payload = {
                name: values.name,
                price: Number(values.price),
                startDate: dayjs(values.startDate).format("YYYY-MM-DD"),
                endDate: dayjs(values.endDate).format("YYYY-MM-DD"),
                categoryId: Number(values.categoryId),
<<<<<<< HEAD
                // Mã hợp đồng được sinh tự động (giao diện + backend fallback)
=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
                code: values.code,
                customerId: values.customerId,
                type: values.type,
                dailyProfit: Number(values.dailyProfit),
<<<<<<< HEAD
                stockQty: Number(values.stockQty || 1),
                description: normalizeDescription(values.description),
=======
                stockQty: Number(values.stockQty),
                description: values.description || "",
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
                imageIds
            };

            await productsApi.create(payload);

            message.success("Tạo hợp đồng cầm cố mới thành công!");
            await queryClient.invalidateQueries({ queryKey: ["products"] });
            navigate("/admin/products", { replace: true });
        } catch (error: any) {
            // Handled globally
        } finally {
            setLoading(false);
        }
    };

    const handleCancel = () => {
        navigate("/admin/products", { replace: true });
    };

    return (
        <Flex vertical gap={24}>
            <ProductForm onFinish={handleFinish} onCancel={handleCancel} loading={loading} isEdit={false} />
        </Flex>
    );
};

export default AdminProductCreatePage;
