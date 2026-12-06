import {
    calcActualDays,
    calcAutoLiquidationPrice,
    calcBillableDays,
    calcDailyProfit,
    calcExtensionFee,
    calcRedemption,
    DAILY_INTEREST_RATE,
    DAILY_SERVICE_FEE_RATE,
    DEFAULT_EXTENSION_DAYS,
    isPawningStatus,
    LIQUIDATION_MARKUP_RATE,
    LIQUIDATION_MULTIPLIER,
    MIN_BILLABLE_DAYS
} from "@/lib/pawning";
import { describe, expect, it } from "vitest";

describe("pawning formulas", () => {
    describe("calcDailyProfit", () => {
        it("returns 0 for invalid or non-positive principal", () => {
            expect(calcDailyProfit(0)).toBe(0);
            expect(calcDailyProfit(-100)).toBe(0);
            expect(calcDailyProfit(Number.NaN)).toBe(0);
        });

        it("computes principal × 0,05% rounded to whole dong", () => {
            expect(calcDailyProfit(10_000_000)).toBe(5_000);
            expect(calcDailyProfit(15_000_000)).toBe(7_500);
            expect(calcDailyProfit(25_000_000)).toBe(12_500);
        });

        it("rounds to the nearest dong", () => {
            // 1.999.999 × 0,0005 = 999,9995 → 1.000
            expect(calcDailyProfit(1_999_999)).toBe(1_000);
        });
    });

    describe("calcBillableDays", () => {
        it("applies the 10-day minimum package", () => {
            expect(calcBillableDays(0)).toBe(MIN_BILLABLE_DAYS);
            expect(calcBillableDays(1)).toBe(MIN_BILLABLE_DAYS);
            expect(calcBillableDays(10)).toBe(MIN_BILLABLE_DAYS);
        });

        it("uses the actual number of days from day 11 onwards", () => {
            expect(calcBillableDays(11)).toBe(11);
            expect(calcBillableDays(45)).toBe(45);
            expect(calcBillableDays(365)).toBe(365);
        });
    });

    describe("calcRedemption", () => {
        it("charges the minimum 10-day service fee when N <= 10", () => {
            const result = calcRedemption(10_000_000, 5);

            expect(result.principal).toBe(10_000_000);
            expect(result.actualDays).toBe(5);
            expect(result.billableDays).toBe(10);
            // Tiền lãi = 10.000.000 × 0,05% × 5 = 25.000
            expect(result.interest).toBe(25_000);
            // Phí dịch vụ = 10.000.000 × 0,07% × 10 = 70.000
            expect(result.serviceFee).toBe(70_000);
            expect(result.total).toBe(10_000_000 + 25_000 + 70_000);
        });

        it("charges actual days for both interest and service fee when N >= 11", () => {
            const result = calcRedemption(10_000_000, 30);

            expect(result.billableDays).toBe(30);
            // Tiền lãi = 10.000.000 × 0,0005 × 30 = 150.000
            expect(result.interest).toBe(150_000);
            // Phí dịch vụ = 10.000.000 × 0,0007 × 30 = 210.000
            expect(result.serviceFee).toBe(210_000);
            expect(result.total).toBe(10_360_000);
        });

        it("matches the documented rate constants", () => {
            const result = calcRedemption(1_000_000, 100);

            expect(result.interest).toBe(Math.round(1_000_000 * DAILY_INTEREST_RATE * 100));
            expect(result.serviceFee).toBe(Math.round(1_000_000 * DAILY_SERVICE_FEE_RATE * 100));
        });

        it("handles zero principal and zero days safely", () => {
            const result = calcRedemption(0, 0);

            expect(result.principal).toBe(0);
            expect(result.interest).toBe(0);
            expect(result.serviceFee).toBe(0);
            expect(result.total).toBe(0);
            expect(result.billableDays).toBe(MIN_BILLABLE_DAYS);
        });

        it("treats negative values as zero", () => {
            const result = calcRedemption(-5_000, -3);

            expect(result.principal).toBe(0);
            expect(result.actualDays).toBe(0);
            expect(result.total).toBe(0);
        });
    });

    describe("calcExtensionFee", () => {
        it("computes P × (r_lãi + r_phí) × số ngày gia hạn", () => {
            // 10.000.000 × (0,0005 + 0,0007) × 30 = 360.000
            expect(calcExtensionFee(10_000_000, 30)).toBe(360_000);
        });

        it("defaults to 30 extension days", () => {
            expect(DEFAULT_EXTENSION_DAYS).toBe(30);
            expect(calcExtensionFee(10_000_000)).toBe(360_000);
        });

        it("scales linearly with the number of days", () => {
            expect(calcExtensionFee(10_000_000, 15)).toBe(180_000);
            expect(calcExtensionFee(10_000_000, 60)).toBe(720_000);
        });

        it("returns 0 for invalid principal or non-positive days", () => {
            expect(calcExtensionFee(0, 30)).toBe(0);
            expect(calcExtensionFee(-100, 30)).toBe(0);
            expect(calcExtensionFee(Number.NaN, 30)).toBe(0);
            expect(calcExtensionFee(10_000_000, 0)).toBe(0);
            expect(calcExtensionFee(10_000_000, -5)).toBe(0);
        });

        it("matches the combined rate constant", () => {
            const expected = Math.round(
                25_000_000 * (DAILY_INTEREST_RATE + DAILY_SERVICE_FEE_RATE) * 30
            );
            expect(calcExtensionFee(25_000_000, 30)).toBe(expected);
        });
    });

    describe("calcRedemption excludes the extension fee", () => {
        it("does not add the extension fee to the redemption total", () => {
            // Tiền gia hạn đã được thanh toán riêng nên KHÔNG cộng vào Tổng tiền chuộc
            const result = calcRedemption(10_000_000, 30);

            expect(result.interest).toBe(150_000);
            expect(result.serviceFee).toBe(210_000);
            expect(result.total).toBe(10_000_000 + 150_000 + 210_000);
        });

        it("has no extensionFee field in the breakdown", () => {
            const result = calcRedemption(10_000_000, 30);
            expect(result).not.toHaveProperty("extensionFee");
        });
    });

    describe("calcActualDays", () => {        it("returns 0 when startDate is missing or invalid", () => {
            expect(calcActualDays(undefined)).toBe(0);
            expect(calcActualDays(null)).toBe(0);
            expect(calcActualDays("not-a-date")).toBe(0);
        });

        it("counts days from startDate to today for a running contract", () => {
            const now = new Date("2024-03-01T00:00:00");
            expect(calcActualDays("2024-02-20", "2024-06-01", now)).toBe(10);
        });

        it("counts days to endDate when the contract already ended", () => {
            const now = new Date("2024-03-01T00:00:00");
            expect(calcActualDays("2024-02-20", "2024-02-25", now)).toBe(5);
        });

        it("never returns a negative number", () => {
            const now = new Date("2024-01-01T00:00:00");
            expect(calcActualDays("2024-05-01", "2024-06-01", now)).toBe(0);
        });
    });

    describe("isPawningStatus", () => {
        it("is true for products still held by the customer", () => {
            expect(isPawningStatus("NEW")).toBe(true);
            expect(isPawningStatus("IN_PROGRESS")).toBe(true);
            expect(isPawningStatus("EXPIRED")).toBe(true);
        });

        it("is false for liquidated or redeemed products", () => {
            expect(isPawningStatus("LIQUIDATION")).toBe(false);
            expect(isPawningStatus("SOLD_OUT")).toBe(false);
            expect(isPawningStatus("REDEEMED")).toBe(false);
            expect(isPawningStatus(undefined)).toBe(false);
        });
    });

    describe("calcAutoLiquidationPrice", () => {
        it("computes the valuation price plus 15%", () => {
            expect(calcAutoLiquidationPrice(10_000_000)).toBe(11_500_000);
            expect(calcAutoLiquidationPrice(20_000_000)).toBe(23_000_000);
        });

        it("uses the 15% markup rate and the 1,15 multiplier", () => {
            expect(LIQUIDATION_MARKUP_RATE).toBe(0.15);
            expect(LIQUIDATION_MULTIPLIER).toBe(1.15);
        });

        it("rounds to the nearest dong", () => {
            // 12.345.678 × 1,15 = 14.197.529,7 → 14.197.530
            expect(calcAutoLiquidationPrice(12_345_678)).toBe(14_197_530);
        });

        it("returns 0 for invalid or non-positive principal", () => {
            expect(calcAutoLiquidationPrice(0)).toBe(0);
            expect(calcAutoLiquidationPrice(-100)).toBe(0);
            expect(calcAutoLiquidationPrice(Number.NaN)).toBe(0);
        });
    });
});
