import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

// Vite = development server + build tool.
export default defineConfig({
  plugins: [react()],

  server: {
    port: 5173,
    // In development React runs on 5173 and Spring Boot on 8080.
    // This proxy forwards /api requests to Spring Boot,
    // so the code never needs a full URL.
    proxy: {
      "/api": "http://localhost:8080",
    },
  },

  build: {
    // The build output goes straight into Spring Boot's static folder,
    // so one app (8080) serves both frontend and backend.
    outDir: "../src/main/resources/static",
    emptyOutDir: true,
  },
});
