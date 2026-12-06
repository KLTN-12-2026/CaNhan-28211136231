import {
    calcRedemptionPrice,
    getProductPrice,
    getProductPriceType,
    isLiquidationStatus,
    isMortgagor
} from "@/lib/pricing";
import dayjs from "dayjs";
import { describe, expect, it } from "vitest";

describe("pricing", () => {
    describe("isMortgagor", () => {
        it("returns true when the current user is the owner", () => {
            expect(isMortgagor(42, 42)).toBe(true);
        });

        it("returns false when the current user is someone else", () => {
            expect(isMortgagor(42, 7)).toBe(false);
        });

        it("returns false when either id is missing", () => {
            expect(isMortgagor(null, 7)).toBe(false);
            expect(isMortgagor(42, null)).toBe(false);
        });
    });

    describe("isLiquidationStatus", () => {
        it("detects the liquidation status", () => {
            expect(isLiquidationStatus("LIQUIDATION")).toBe(true);
            expect(isLiquidationStatus("NEW")).toBe(false);
        });
    });

    describe("getProductPrice", () => {
        const today = dayjs().format("YYYY-MM-DD");

        it("returns the redemption total for a pawning product", () => {
            const price = getProductPrice({
                price: 10_000_000,
                status: "IN_PROGRESS",
                startDate: today,
                endDate: "2099-12-31"
            });
            // 10.000.000 + 0 lãi + 10.000.000 × 0,07% × 10 = 10.070.000
            expect(price).toBe(10_070_000);
        });

        it("returns the liquidation price for other buyers", () => {
            const price = getProductPrice(
                {
                    price: 10_000_000,
                    status: "LIQUIDATION",
                    liquidationPrice: 8_000_000,
                    customerId: 42,
                    startDate: today,
                    endDate: "2099-12-31"
                },
                7
            );
            expect(price).toBe(8_000_000);
        });

        it("returns the liquidation price for the mortgagor as well", () => {
            const price = getProductPrice(
                {
                    price: 10_000_000,
                    status: "LIQUIDATION",
                    liquidationPrice: 8_000_000,
                    customerId: 42,
                    startDate: today,
                    endDate: "2099-12-31"
                },
                42
            );
            expect(price).toBe(8_000_000);
        });

        it("ignores the original pawn price once a product is liquidated", () => {
            // Sau khi đăng thanh lý, price = giá đăng thanh lý; pawnPrice không còn dùng để tính lãi
            const price = getProductPrice(
                {
                    price: 8_000_000,
                    status: "LIQUIDATION",
                    liquidationPrice: 8_000_000,
                    pawnPrice: 10_000_000,
                    customerId: 42,
                    startDate: today,
                    endDate: "2099-12-31"
                },
                42
            );
            expect(price).toBe(8_000_000);
        });

        it("falls back to the original price when a liquidation price is missing", () => {
            const price = getProductPrice(
                { price: 10_000_000, status: "LIQUIDATION", customerId: 42 },
                7
            );
            expect(price).toBe(10_000_000);
        });

        it("returns the original price for sold out products", () => {
            expect(getProductPrice({ price: 10_000_000, status: "SOLD_OUT" })).toBe(10_000_000);
        });
    });

    describe("getProductPriceType", () => {
        it("labels the price by role", () => {
            const base = { price: 10_000_000, customerId: 42 };
            expect(getProductPriceType({ ...base, status: "NEW" })).toBe("REDEMPTION");
            expect(getProductPriceType({ ...base, status: "LIQUIDATION" }, 7)).toBe("LIQUIDATION");
            expect(getProductPriceType({ ...base, status: "LIQUIDATION" }, 42)).toBe("LIQUIDATION");
            expect(getProductPriceType({ ...base, status: "SOLD_OUT" })).toBe("ORIGINAL");
        });
    });

    describe("calcRedemptionPrice", () => {
        it("adds interest and service fee to the principal", () => {
            const price = calcRedemptionPrice({
                price: 10_000_000,
                startDate: "2024-01-01",
                endDate: "2099-12-31"
            });
            expect(price).toBeGreaterThan(10_000_000);
        });

        it("prefers the pawn price over the current price as principal", () => {
            const price = calcRedemptionPrice({
                price: 8_000_000,
                pawnPrice: 10_000_000,
                startDate: dayjs().format("YYYY-MM-DD"),
                endDate: "2099-12-31"
            });
            // 10.000.000 + 0 lãi + 10.000.000 × 0,07% × 10 = 10.070.000
            expect(price).toBe(10_070_000);
        });

        it("does not add the extension fee to the redemption total", () => {
            // Tiền gia hạn đã thanh toán riêng → không cộng vào Tổng tiền chuộc
            const price = calcRedemptionPrice({
                price: 10_000_000,
                startDate: dayjs().format("YYYY-MM-DD"),
                endDate: "2099-12-31"
            });
            // 10.000.000 + 0 lãi + 70.000 phí DV
            expect(price).toBe(10_070_000);
        });
    });
});
