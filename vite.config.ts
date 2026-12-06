import react from "@vitejs/plugin-react";
import path from "path";
import { defineConfig } from "vite";

// https://vitejs.dev/config/
export default defineConfig({
    plugins: [react()],
    resolve: {
        alias: {
            "@": path.resolve(__dirname, "./src")
        }
    },
    test: {
        globals: true,
        environment: "jsdom",
        setupFiles: "./src/setupTests.ts",
<<<<<<< HEAD
        // Ant Design render chậm khi chạy song song nhiều file test,
        // nên tăng timeout để tránh test fail do tải chậm chứ không phải do logic sai.
        testTimeout: 20000,
        hookTimeout: 20000,
=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
        coverage: {
            provider: "v8",
            reporter: ["text", "json", "html"],
            exclude: [
                "node_modules/",
                "src/setupTests.ts",
                "src/vite-env.d.ts",
                "src/env.d.ts",
                "eslint.config.js",
                "global.d.ts",
                "vite.config.ts",
                "coverage/"
            ]
        }
    }
});
