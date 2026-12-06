import "@testing-library/jest-dom";
import { vi } from "vitest";

// Mock matchMedia for Ant Design
Object.defineProperty(window, "matchMedia", {
    writable: true,
    value: vi.fn().mockImplementation((query) => ({
        matches: false,
        media: query,
        onchange: null,
        addListener: vi.fn(), // Deprecated
        removeListener: vi.fn(), // Deprecated
        addEventListener: vi.fn(),
        removeEventListener: vi.fn(),
        dispatchEvent: vi.fn()
    }))
});
<<<<<<< HEAD

// Mock ResizeObserver — cần cho Recharts (ResponsiveContainer) và một số component Ant Design
class ResizeObserverMock {
    observe() {}
    unobserve() {}
    disconnect() {}
}

globalThis.ResizeObserver = globalThis.ResizeObserver ?? (ResizeObserverMock as any);
window.ResizeObserver = window.ResizeObserver ?? (ResizeObserverMock as any);

// Mock matchMedia cho các API khác của jsdom
if (!window.matchMedia) {
    Object.defineProperty(window, "matchMedia", {
        writable: true,
        value: vi.fn().mockImplementation((query) => ({
            matches: false,
            media: query,
            onchange: null,
            addListener: vi.fn(),
            removeListener: vi.fn(),
            addEventListener: vi.fn(),
            removeEventListener: vi.fn(),
            dispatchEvent: vi.fn()
        }))
    });
}
=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
