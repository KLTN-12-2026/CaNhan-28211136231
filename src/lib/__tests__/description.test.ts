import { describe, expect, it } from "vitest";
import {
    BULLET_PREFIX,
    countDescriptionBullets,
    MAX_DESCRIPTION_BULLETS,
    normalizeDescription,
    parseDescriptionBullets
} from "../description";

describe("parseDescriptionBullets", () => {
    it("tách mỗi dòng thành một gạch đầu dòng", () => {
        expect(parseDescriptionBullets("A\nB\nC")).toEqual(["A", "B", "C"]);
    });

    it("bỏ dấu gạch đầu dòng ở đầu dòng", () => {
        expect(parseDescriptionBullets("- A\n- B")).toEqual(["A", "B"]);
        expect(parseDescriptionBullets("• A\n* B")).toEqual(["A", "B"]);
    });

    it("bỏ qua dòng trống", () => {
        expect(parseDescriptionBullets("- A\n\n   \n- B")).toEqual(["A", "B"]);
    });

    it("trả về mảng rỗng khi không có mô tả", () => {
        expect(parseDescriptionBullets(undefined)).toEqual([]);
        expect(parseDescriptionBullets(null)).toEqual([]);
        expect(parseDescriptionBullets("")).toEqual([]);
    });
});

describe("countDescriptionBullets", () => {
    it("đếm số gạch đầu dòng", () => {
        expect(countDescriptionBullets("- A\n- B\n- C")).toBe(3);
    });

    it("không đếm dòng trống", () => {
        expect(countDescriptionBullets("A\n\n\nB")).toBe(2);
    });
});

describe("normalizeDescription", () => {
    it("chuẩn hoá về dạng '- ' ở đầu mỗi dòng", () => {
        expect(normalizeDescription("A\nB")).toBe(`${BULLET_PREFIX}A\n${BULLET_PREFIX}B`);
    });

    it("loại bỏ gạch đầu dòng bị lặp", () => {
        expect(normalizeDescription("- A\n- B")).toBe(`${BULLET_PREFIX}A\n${BULLET_PREFIX}B`);
    });

    it("giới hạn tối đa 7 gạch đầu dòng", () => {
        const raw = Array.from({ length: 12 }, (_, i) => `Dòng ${i + 1}`).join("\n");
        const result = normalizeDescription(raw);

        expect(countDescriptionBullets(result)).toBe(MAX_DESCRIPTION_BULLETS);
        expect(result).not.toContain("Dòng 8");
    });

    it("trả về chuỗi rỗng khi không có mô tả", () => {
        expect(normalizeDescription(undefined)).toBe("");
        expect(normalizeDescription("   ")).toBe("");
    });
});
