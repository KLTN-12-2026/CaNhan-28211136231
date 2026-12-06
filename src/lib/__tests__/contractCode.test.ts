import { describe, expect, it } from "vitest";
import { CONTRACT_CODE_PREFIX, generateContractCode, isValidContractCode } from "../contractCode";

describe("contractCode", () => {
    it("sinh mã hợp đồng đúng định dạng P-<12 chữ số>", () => {
        const code = generateContractCode();

        expect(code.startsWith(CONTRACT_CODE_PREFIX)).toBe(true);
        expect(code).toMatch(/^P-\d{12}$/);
    });

    it("sinh ra các mã khác nhau", () => {
        const codes = new Set<string>();

        for (let i = 0; i < 200; i++) {
            codes.add(generateContractCode());
        }

        // Ngày (6 số) + 6 số ngẫu nhiên => xác suất trùng rất thấp
        expect(codes.size).toBeGreaterThan(195);
    });

    it("nhúng ngày hiện tại vào mã", () => {
        const expected = new Date();
        const yy = String(expected.getFullYear()).slice(-2);
        const mm = String(expected.getMonth() + 1).padStart(2, "0");
        const dd = String(expected.getDate()).padStart(2, "0");

        expect(generateContractCode().startsWith(`P-${yy}${mm}${dd}`)).toBe(true);
    });

    it("kiểm tra mã hợp lệ", () => {
        expect(isValidContractCode("P-201126483920")).toBe(true);
        expect(isValidContractCode("P-ABC")).toBe(false);
        expect(isValidContractCode("PROD001")).toBe(false);
        expect(isValidContractCode("")).toBe(false);
        expect(isValidContractCode(null)).toBe(false);
        expect(isValidContractCode(undefined)).toBe(false);
    });
});
