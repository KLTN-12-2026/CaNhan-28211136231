export type Statistic = {
    numberOfProduct: number;
    numberOfUser: number;
    numberOfUserActive: number;
};
<<<<<<< HEAD

/** Một điểm dữ liệu theo ngày trong khoảng lọc */
export type DailyTransaction = {
    /** Ngày (yyyy-MM-dd) */
    date: string;
    /** Nhãn hiển thị (dd/MM) */
    label: string;
    /** Số giao dịch */
    transactions: number;
    /** Doanh thu */
    revenue: number;
};

/** Thống kê dashboard theo khoảng ngày */
export type DashboardStatisticResponse = Statistic & {
    /** Khách hàng đăng ký mới trong khoảng ngày */
    numberOfNewUser: number;
    /** Sản phẩm tạo mới trong khoảng ngày */
    numberOfNewProduct: number;
    /** Tổng số đơn hàng trong khoảng ngày */
    numberOfOrder: number;
    /** Tổng doanh thu trong khoảng ngày */
    totalRevenue: number;
    /** Tổng tiền gia hạn đã thu trong khoảng ngày */
    totalExtensionRevenue: number;
    /** Ngày bắt đầu của khoảng lọc (null = toàn bộ) */
    from?: string | null;
    /** Ngày kết thúc của khoảng lọc (null = toàn bộ) */
    to?: string | null;
    /** Số giao dịch theo từng ngày */
    dailyTransactions: DailyTransaction[];
    /** Doanh thu theo từng ngày */
    dailyRevenue: DailyTransaction[];
};
=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
