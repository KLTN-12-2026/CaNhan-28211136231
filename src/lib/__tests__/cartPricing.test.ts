import { getEffectivePrice, getEffectivePriceType, sumEffectivePrice } from "@/lib/cartPricing";
import { CartItem } from "@/type/cart.type";
import dayjs from "dayjs";
import { describe, expect, it } from "vitest";

const buildItem = (overrides: Partial<CartItem> = {}): CartItem =>
    ({
        cartItemId: 1,
        productId: 1,
        productName: "iPhone 16 Pro",
        price: 10_000_000,
        quantity: 1,
        startDate: "2024-01-01",
        endDate: "2024-12-31",
        productStatus: "NEW",
        ...overrides
    }) as CartItem;

describe("cartPricing", () => {
    describe("getEffectivePrice", () => {
        it("prefers the backend effectivePrice when provided", () => {
            const item = buildItem({ effectivePrice: 10_105_000 });
            expect(getEffectivePrice(item)).toBe(10_105_000);
        });

        it("prefers the backend redemptionPrice when provided", () => {
            const item = buildItem({ redemptionPrice: 10_105_000 });
            expect(getEffectivePrice(item)).toBe(10_105_000);
        });

        it("falls back to the original price for sold out products", () => {
            const item = buildItem({ productStatus: "SOLD_OUT", redemptionPrice: null });
            expect(getEffectivePrice(item)).toBe(10_000_000);
        });

        it("excludes the extension fee from the client-side redemption price", () => {
            // Tiền gia hạn đã thanh toán riêng → không cộng vào Tổng tiền chuộc
            const today = dayjs().format("YYYY-MM-DD");
            const item = buildItem({
                productStatus: "IN_PROGRESS",
                redemptionPrice: null,
                extensionFee: 360_000,
                startDate: today,
                endDate: "2099-12-31"
            });
            // 10.000.000 + 0 lãi + 70.000 phí DV
            expect(getEffectivePrice(item)).toBe(10_070_000);
        });

        it("computes the redemption price client-side when the backend omits it", () => {
            // Hợp đồng vừa giải ngân hôm nay: N = 0 ngày, D = 10 ngày (gói tối thiểu)
            const today = dayjs().format("YYYY-MM-DD");
            const item = buildItem({
                productStatus: "IN_PROGRESS",
                redemptionPrice: null,
                startDate: today,
                endDate: "2099-12-31"
            });
            const price = getEffectivePrice(item);
            expect(price).toBeGreaterThan(item.price);
            // 10.000.000 + 0 lãi + 10.000.000 × 0,07% × 10 = 10.070.000
            expect(price).toBe(10_000_000 + 70_000);
        });

        it("uses the liquidation price for a liquidated product bought by someone else", () => {
            const item = buildItem({
                productStatus: "LIQUIDATION",
                redemptionPrice: null,
                liquidationPrice: 8_000_000,
                customerId: 42
            });
            expect(getEffectivePrice(item, 7)).toBe(8_000_000);
        });

        it("uses the liquidation price for a liquidated product bought by the mortgagor", () => {
            const today = dayjs().format("YYYY-MM-DD");
            const item = buildItem({
                productStatus: "LIQUIDATION",
                redemptionPrice: null,
                liquidationPrice: 8_000_000,
                customerId: 42,
                startDate: today,
                endDate: "2099-12-31"
            });
            // Đã đăng thanh lý → mọi khách đều mua theo giá đăng thanh lý
            expect(getEffectivePrice(item, 42)).toBe(8_000_000);
        });
    });

    describe("getEffectivePriceType", () => {
        it("reports REDEMPTION for pawning products", () => {
            expect(getEffectivePriceType(buildItem({ productStatus: "NEW" }))).toBe("REDEMPTION");
        });

        it("reports LIQUIDATION for a liquidated product bought by someone else", () => {
            const item = buildItem({ productStatus: "LIQUIDATION", customerId: 42 });
            expect(getEffectivePriceType(item, 7)).toBe("LIQUIDATION");
        });

        it("reports LIQUIDATION for a liquidated product bought by the mortgagor", () => {
            const item = buildItem({ productStatus: "LIQUIDATION", customerId: 42 });
            expect(getEffectivePriceType(item, 42)).toBe("LIQUIDATION");
        });

        it("reports ORIGINAL for sold out products", () => {
            expect(getEffectivePriceType(buildItem({ productStatus: "SOLD_OUT" }))).toBe("ORIGINAL");
        });
    });

    describe("sumEffectivePrice", () => {
        it("multiplies the effective price by the quantity", () => {
            const items = [buildItem({ effectivePrice: 10_000_000, quantity: 2 })];
            expect(sumEffectivePrice(items)).toBe(20_000_000);
        });

        it("sums a mixed list of items", () => {
            const items = [
                buildItem({ cartItemId: 1, effectivePrice: 10_000_000, quantity: 1 }),
                buildItem({
                    cartItemId: 2,
                    productStatus: "LIQUIDATION",
                    redemptionPrice: null,
                    liquidationPrice: 8_000_000,
                    customerId: 42,
                    quantity: 3
                })
            ];
            expect(sumEffectivePrice(items, 7)).toBe(10_000_000 + 24_000_000);
        });

        it("returns 0 for an empty list", () => {
            expect(sumEffectivePrice([])).toBe(0);
        });
    });
});
