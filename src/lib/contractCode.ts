/**
 * Sinh mã hợp đồng / số seri tự động cho sản phẩm.
 *
 * <p>Định dạng: `P-<MMDDyy><random 6 chữ số>` — ví dụ `P-201126483920`.
 *
 * <p>Mã hiển thị sẵn trong form ngay khi mở trang "Tạo hợp đồng mới" để admin không phải nhập tay.
 * Backend cũng có bước sinh mã riêng (fallback) nên kể cả khi giao diện không sinh được thì sản
 * phẩm vẫn có mã hợp lệ.
 */
import dayjs from "dayjs";

/** Tiền tố của mã hợp đồng */
export const CONTRACT_CODE_PREFIX = "P-";

/** Số chữ số ngẫu nhiên nối sau phần ngày */
const RANDOM_LENGTH = 6;

/**
 * Sinh một mã hợp đồng mới.
 *
 * @returns mã dạng `P-201126483920`
 */
export const generateContractCode = (): string => {
    const datePart = dayjs().format("YYMMDD");
    let randomPart = "";

    for (let i = 0; i < RANDOM_LENGTH; i++) {
        randomPart += Math.floor(Math.random() * 10).toString();
    }

    return `${CONTRACT_CODE_PREFIX}${datePart}${randomPart}`;
};

/**
 * Kiểm tra một mã hợp đồng có hợp lệ không (dùng khi admin muốn ghi đè mã cũ).
 *
 * @param code Mã cần kiểm tra
 * @returns true nếu mã khớp định dạng `P-<6 chữ số><6 chữ số>`
 */
export const isValidContractCode = (code?: string | null): boolean => {
    if (!code) return false;
    return new RegExp(`^${CONTRACT_CODE_PREFIX}\\d{12}$`).test(code.trim());
};
