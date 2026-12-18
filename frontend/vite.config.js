import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

// Vite = development server + build tool.
export default defineConfig({
  plugins: [react()],

  server: {
    port: 5173,
    // Development me React 5173 par hai aur Spring Boot 8080 par.
    // Ye proxy /api wali request Spring Boot ko bhej deta hai,
    // isliye code me poora URL likhne ki zaroorat nahi padti.
    proxy: {
      "/api": "http://localhost:8080",
    },
  },

  build: {
    // Build hui files seedha Spring Boot ke static folder me jati hain,
    // taaki ek hi app (8080) se frontend + backend dono chalein.
    outDir: "../src/main/resources/static",
    emptyOutDir: true,
  },
});
