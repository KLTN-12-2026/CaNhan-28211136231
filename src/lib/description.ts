/**
 * CAMDO LUXURY — Tiện ích cho "Mô tả sản phẩm" dạng gạch đầu dòng.
 *
 * <p>Mô tả sản phẩm được soạn theo dạng danh sách gạch đầu dòng, tối đa {@link
 * MAX_DESCRIPTION_BULLETS} mục. Mỗi dòng trong ô nhập được hiểu là một gạch đầu dòng; dấu "- "
 * ở đầu dòng là tuỳ chọn và được chuẩn hoá khi lưu.
 */

/** Số gạch đầu dòng tối đa cho mô tả sản phẩm. */
export const MAX_DESCRIPTION_BULLETS = 7;

/** Ký tự gạch đầu dòng. */
export const BULLET_PREFIX = "- ";

/**
 * Tách mô tả thô thành từng gạch đầu dòng.
 *
 * <p>Bỏ qua dòng trống và dấu gạch đầu dòng "- " ở đầu mỗi dòng.
 */
export const parseDescriptionBullets = (raw?: string | null): string[] => {
    if (!raw) return [];

    return raw
        .split(/\r?\n/)
        .map((line) => line.trim().replace(/^[-•*]\s*/, "").trim())
        .filter((line) => line.length > 0);
};

/** Đếm số gạch đầu dòng đã nhập. */
export const countDescriptionBullets = (raw?: string | null): number =>
    parseDescriptionBullets(raw).length;

/**
 * Chuẩn hoá mô tả thô thành chuỗi gạch đầu dòng thống nhất.
 *
 * <p>Mỗi mục nằm trên một dòng, bắt đầu bằng "- ". Dùng khi lưu xuống database để phía hiển thị
 * luôn trình bày đúng dạng danh sách.
 */
export const normalizeDescription = (raw?: string | null): string =>
    parseDescriptionBullets(raw)
        .slice(0, MAX_DESCRIPTION_BULLETS)
        .map((line) => `${BULLET_PREFIX}${line}`)
        .join("\n");
