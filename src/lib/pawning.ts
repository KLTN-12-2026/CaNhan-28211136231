/**
 * Công thức tính tiền cầm đồ — Camdo Luxury
 *
 * Gọi:
 *   P = Tiền gốc (giá trị định giá)
 *   N = Số ngày thực tế khách cầm đồ (từ ngày giải ngân đến ngày khách đến chuộc)
 *
 * Số ngày tính tiền:
 *   N <= 10  →  D = 10 ngày (gói dịch vụ tối thiểu 10 ngày trong hợp đồng)
 *   N >= 11  →  D = N ngày (tính chính xác theo từng ngày thực tế)
 *
 * Tiền lãi        = P × 0,05% × N
 * Phí dịch vụ     = P × 0,07% × D
 * Tổng tiền chuộc = P + Tiền lãi + Phí dịch vụ
 */
import dayjs from "dayjs";

/** Lãi suất tiền lãi mỗi ngày: 0,05% trên tiền gốc */
export const DAILY_INTEREST_RATE = 0.0005;

/** Phí dịch vụ mỗi ngày: 0,07% trên tiền gốc */
export const DAILY_SERVICE_FEE_RATE = 0.0007;

/** Gói dịch vụ tối thiểu áp dụng khi khách cầm dưới 10 ngày */
export const MIN_BILLABLE_DAYS = 10;

/** Số ngày gia hạn mặc định của mỗi lần gia hạn hợp đồng */
export const DEFAULT_EXTENSION_DAYS = 30;

/** Lợi nhuận mỗi ngày = Tiền gốc × 0,05% (làm tròn về đồng) */
export const calcDailyProfit = (principal: number): number => {
    if (!Number.isFinite(principal) || principal <= 0) return 0;
    return Math.round(principal * DAILY_INTEREST_RATE);
};

/** Số ngày tính tiền D — tối thiểu 10 ngày */
export const calcBillableDays = (actualDays: number): number => {
    if (!Number.isFinite(actualDays) || actualDays <= 0) return MIN_BILLABLE_DAYS;
    return actualDays <= MIN_BILLABLE_DAYS ? MIN_BILLABLE_DAYS : actualDays;
};

export interface RedemptionBreakdown {
    /** Tiền gốc */
    principal: number;
    /** Số ngày thực tế khách cầm đồ (N) */
    actualDays: number;
    /** Số ngày tính tiền (D) */
    billableDays: number;
    /** Tiền lãi = P × 0,05% × N */
    interest: number;
    /** Phí dịch vụ = P × 0,07% × D */
    serviceFee: number;
    /** Tổng tiền khách phải thanh toán khi chuộc */
    total: number;
}

/**
 * Bóc tách chi tiết khoản thanh toán khi khách chuộc tài sản.
 *
 * Tổng tiền chuộc = Tiền gốc + Tiền lãi + Phí dịch vụ.
 * Tiền gia hạn KHÔNG cộng vào Tổng tiền chuộc — khách đã thanh toán riêng khi gia hạn.
 *
 * @param principal Tiền gốc (giá trị định giá)
 * @param actualDays Số ngày thực tế khách cầm đồ (N)
 */
export const calcRedemption = (
    principal: number,
    actualDays: number
): RedemptionBreakdown => {
    const safePrincipal = Number.isFinite(principal) && principal > 0 ? principal : 0;
    const safeActualDays = Number.isFinite(actualDays) && actualDays > 0 ? actualDays : 0;
    const billableDays = calcBillableDays(safeActualDays);

    const interest = Math.round(safePrincipal * DAILY_INTEREST_RATE * safeActualDays);
    const serviceFee = Math.round(safePrincipal * DAILY_SERVICE_FEE_RATE * billableDays);

    return {
        principal: safePrincipal,
        actualDays: safeActualDays,
        billableDays,
        interest,
        serviceFee,
        total: safePrincipal + interest + serviceFee
    };
};

/**
 * Tiền gia hạn của một lần gia hạn hợp đồng.
 *
 * Công thức: Tiền gia hạn = P × (r_lãi + r_phí) × số ngày gia hạn
 * với r_lãi = 0,05%/ngày và r_phí = 0,07%/ngày ⇒ hệ số chung 0,12%/ngày.
 *
 * @param principal Tiền gốc (giá trị định giá)
 * @param extensionDays Số ngày gia hạn (mặc định 30 ngày)
 */
export const calcExtensionFee = (
    principal: number,
    extensionDays: number = DEFAULT_EXTENSION_DAYS
): number => {
    const safePrincipal = Number.isFinite(principal) && principal > 0 ? principal : 0;
    const safeDays = Number.isFinite(extensionDays) && extensionDays > 0 ? extensionDays : 0;
    if (safePrincipal === 0 || safeDays === 0) return 0;

    return Math.round(safePrincipal * (DAILY_INTEREST_RATE + DAILY_SERVICE_FEE_RATE) * safeDays);
};

/**
 * Tính số ngày khách thực sự cầm đồ dựa trên ngày giải ngân và ngày kết thúc hợp đồng.
 *
 * - Nếu hợp đồng đã kết thúc (endDate <= hôm nay) → N = endDate − startDate
 * - Nếu hợp đồng đang chạy → N = hôm nay − startDate
 *
 * @param startDate Ngày giải ngân (ISO string hoặc Date)
 * @param endDate Ngày kết thúc hợp đồng (ISO string hoặc Date) — có thể undefined
 * @param now Mốc thời gian hiện tại (mặc định lấy hôm nay), dùng để test
 */export const calcActualDays = (
    startDate?: string | Date | null,
    endDate?: string | Date | null,
    now: Date = new Date()
): number => {
    if (!startDate) return 0;

    const start = dayjs(startDate).startOf("day");
    if (!start.isValid()) return 0;

    const today = dayjs(now).startOf("day");
    const end = endDate ? dayjs(endDate).startOf("day") : null;

    // Ngày khách đến chuộc: ngày kết thúc nếu đã qua, nếu không thì hôm nay
    const redemption = end && end.isValid() && end.isBefore(today) ? end : today;

    return Math.max(0, redemption.diff(start, "day"));
};

/** Các trạng thái sản phẩm đang được khách thế chấp (chưa thanh lý, chưa chuộc) */
export const PAWNING_STATUSES = ["NEW", "IN_PROGRESS", "EXPIRED"] as const;

/**
 * Kiểm tra sản phẩm có đang trong trạng thái thế chấp hay không.
 * Sản phẩm đã thanh lý (SOLD_OUT) hoặc đã chuộc (REDEEMED) thì không còn tính tiền chuộc.
 */
export const isPawningStatus = (status?: string | null): boolean =>
    !!status && (PAWNING_STATUSES as readonly string[]).includes(status);

/** Tỉ lệ cộng thêm vào giá trị định giá để tính giá đăng thanh lý: 15%. */
export const LIQUIDATION_MARKUP_RATE = 0.15;

/** Hệ số nhân của giá trị định giá để tính giá đăng thanh lý: 1,15. */
export const LIQUIDATION_MULTIPLIER = 1 + LIQUIDATION_MARKUP_RATE;

/**
 * Giá đăng thanh lý = Giá trị định giá + 15% (làm tròn về đồng).
 *
 * <p>Ví dụ: giá trị định giá 10.000.000 ⇒ giá đăng thanh lý 11.500.000.
 *
 * @param principal Giá trị định giá (tiền gốc)
 */
export const calcAutoLiquidationPrice = (principal: number): number => {
    if (!Number.isFinite(principal) || principal <= 0) return 0;
    return Math.round(principal * LIQUIDATION_MULTIPLIER);
};
