import { defineConfig } from "vite";

export default defineConfig({
  build: {
    outDir: "backend/src/main/resources/static",
    emptyOutDir: true
  },
  server: {
    host: "0.0.0.0",
    port: 5173,
    proxy: {
      "/api": {
        target: process.env.VITE_DEV_API_TARGET || "http://127.0.0.1:8080",
        changeOrigin: true,
        secure: false
      },
      "/uploads": {
        target: process.env.VITE_DEV_API_TARGET || "http://127.0.0.1:8080",
        changeOrigin: true,
        secure: false
      }
    }
  }
});
