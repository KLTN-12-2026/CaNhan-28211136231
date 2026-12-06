import { Product } from "@/type/product.type";
import { render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import ExtensionModal from "../ExtensionModal";

describe("ExtensionModal", () => {
    const baseProduct: Product = {
        id: 1,
        name: "Omega Seamaster",
        price: 10000000,
        status: "NEW",
        extensionCount: 0,
        startDate: "2024-01-01",
        endDate: "2024-02-01",
        code: "P001",
        category: { id: 1, name: "Đồng hồ" }
    } as any;

    const renderModal = (product: Product) =>
        render(
            <ExtensionModal
                open
                product={product}
                onCancel={vi.fn()}
                onConfirm={vi.fn()}
            />
        );

    it("hiển thị số lần đã gia hạn mà không có giới hạn", () => {
        renderModal({ ...baseProduct, extensionCount: 7 });

        expect(screen.getByText("7 lần")).toBeInTheDocument();
        expect(screen.queryByText(/còn được gia hạn/i)).not.toBeInTheDocument();
    });

    it("vẫn cho phép xác nhận gia hạn khi đã gia hạn nhiều lần", () => {
        renderModal({ ...baseProduct, extensionCount: 99 });

        const confirmButton = screen.getByRole("button", { name: /Xác nhận/i });
        expect(confirmButton).toBeInTheDocument();
        expect(confirmButton).not.toBeDisabled();
    });
});
