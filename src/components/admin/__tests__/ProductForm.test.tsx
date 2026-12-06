import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import dayjs from "dayjs";
import { describe, expect, it, vi } from "vitest";
import ProductForm from "../ProductForm";

vi.mock("@/hooks/useCategories", () => ({
    useCategories: () => ({ categories: [] })
}));

vi.mock("@/hooks/useUsers", () => ({
    useUsers: () => ({ users: [] })
}));

/** Mở panel lịch của DatePicker theo vị trí (0 = ngày bắt đầu, 1 = ngày kết thúc) */
const openPicker = async (index: number) => {
    const inputs = document.querySelectorAll<HTMLInputElement>(
        ".ant-picker-input input"
    );
    const input = inputs[index];
    fireEvent.click(input);
    fireEvent.focus(input);

    return waitFor(() => {
        const dropdown = document.querySelector(
            ".ant-picker-dropdown:not(.ant-picker-dropdown-hidden)"
        );
        expect(dropdown).not.toBeNull();
        return dropdown as HTMLElement;
    });
};

/** Click vào một ô ngày trong panel lịch theo tiêu đề (YYYY-MM-DD) */
const clickDay = async (dropdown: HTMLElement, title: string) => {
    const cell = dropdown.querySelector<HTMLElement>(
        `.ant-picker-cell[title="${title}"]`
    );
    expect(cell).not.toBeNull();
    fireEvent.click(cell!);
};

describe("ProductForm — Ngày kết thúc không bị giới hạn", () => {
    const renderForm = () => {
        const queryClient = new QueryClient({
            defaultOptions: {
                queries: { retry: false },
                mutations: { retry: false }
            }
        });

        return render(
            <QueryClientProvider client={queryClient}>
                <ProductForm
                    onFinish={vi.fn()}
                    onCancel={vi.fn()}
                    isEdit={false}
                />
            </QueryClientProvider>
        );
    };

    it("không disable bất kỳ ngày nào trong lịch ngày kết thúc", async () => {
        renderForm();

        const dropdown = await openPicker(1);

        const disabledCells = dropdown.querySelectorAll(
            ".ant-picker-cell-disabled"
        );

        // Không ngày nào bị làm mờ — kể cả các ngày trong quá khứ
        expect(disabledCells.length).toBe(0);
    }, 30000);

    it("vẫn cho chọn được ngày kết thúc ở tương lai xa (không có trần trên)", async () => {
        renderForm();

        const dropdown = await openPicker(1);

        // Điều hướng tới năm 2040 — vẫn không ngày nào bị disable
        for (let i = 0; i < 14; i++) {
            const nextYear = dropdown.querySelector<HTMLButtonElement>(
                'button[aria-label="Next year (Control + right)"]'
            );
            expect(nextYear).not.toBeNull();
            fireEvent.click(nextYear!);

            // Chờ render lại sau mỗi lần bấm để trạng thái React được flush
            await waitFor(() => {
                const view = dropdown.querySelector(".ant-picker-header-view");
                expect(view?.textContent).toBeTruthy();
            });
        }

        await waitFor(() => {
            const view = dropdown.querySelector(".ant-picker-header-view");
            expect(view?.textContent).toMatch(/204\d/);
        });

        const disabledCells = dropdown.querySelectorAll(
            ".ant-picker-cell-disabled"
        );
        expect(disabledCells.length).toBe(0);
    }, 30000);

    it("vẫn hiển thị lỗi khi ngày kết thúc trước ngày bắt đầu", async () => {
        renderForm();

        // Ngày bắt đầu: 25/11/2026 (tương lai)
        const startDropdown = await openPicker(0);
        await clickDay(startDropdown, "2026-11-25");

        // Ngày kết thúc: 22/11/2026 (trước ngày bắt đầu)
        const endDropdown = await openPicker(1);
        await clickDay(endDropdown, "2026-11-22");

        await waitFor(
            () => {
                expect(
                    screen.getByText(
                        /Ngày kết thúc phải sau hoặc bằng ngày bắt đầu/i
                    )
                ).toBeInTheDocument();
            },
            { timeout: 15000 }
        );
    }, 30000);

    it("cho phép chọn ngày kết thúc nằm trong quá khứ", async () => {
        renderForm();

        const endDropdown = await openPicker(1);

        // Ngày trong quá khứ vẫn chọn được (không bị disable)
        await clickDay(endDropdown, "2026-11-10");

        const input = document.querySelectorAll<HTMLInputElement>(
            ".ant-picker-input input"
        )[1];

        await waitFor(() => {
            expect(input.value).toBe("10/11/2026");
        });
    }, 30000);
});

describe("ProductForm — Mã hợp đồng sinh tự động", () => {
    const renderForm = (props: Partial<React.ComponentProps<typeof ProductForm>> = {}) => {
        const queryClient = new QueryClient({
            defaultOptions: {
                queries: { retry: false },
                mutations: { retry: false }
            }
        });

        return render(
            <QueryClientProvider client={queryClient}>
                <ProductForm
                    onFinish={vi.fn()}
                    onCancel={vi.fn()}
                    isEdit={false}
                    {...props}
                />
            </QueryClientProvider>
        );
    };

    /** Lấy giá trị của ô nhập mã hợp đồng */
    const getCodeInput = () =>
        document.querySelector<HTMLInputElement>(
            'input[id$="code"], .ant-form-item-has-feedback input'
        ) ??
        (Array.from(
            document.querySelectorAll<HTMLInputElement>(".ant-input")
        ).find((el) => el.value.startsWith("P-")) as HTMLInputElement);

    it("tự động điền mã hợp đồng khi tạo hợp đồng mới", async () => {
        renderForm();

        await waitFor(() => {
            const input = getCodeInput();
            expect(input).toBeTruthy();
            expect(input!.value).toMatch(/^P-\d{12}$/);
        });
    }, 30000);

    it("ô mã hợp đồng bị khoá lại (readOnly) khi tạo mới", async () => {
        renderForm();

        await waitFor(() => {
            expect(getCodeInput()).toBeTruthy();
        });

        expect(getCodeInput()!.readOnly).toBe(true);
    }, 30000);

    it("giữ nguyên mã hợp đồng cũ khi chỉnh sửa hợp đồng", async () => {
        renderForm({
            isEdit: true,
            initialData: {
                id: 1,
                name: "iPhone 15 Pro Max",
                price: 20000000,
                code: "P-3123124143552",
                stockQty: 1,
                startDate: "2026-11-01",
                endDate: "2026-12-01",
                categoryId: 1,
                customerId: 1
            }
        });

        await waitFor(() => {
            const input = getCodeInput();
            expect(input).toBeTruthy();
            expect(input!.value).toBe("P-3123124143552");
        });
    }, 30000);
});
