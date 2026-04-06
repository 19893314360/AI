import { fileURLToPath, URL } from "node:url";
import { defineConfig } from "vite";
import vue from "@vitejs/plugin-vue";

export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      "@": fileURLToPath(new URL("./src", import.meta.url)),
    },
  },
  build: {
    rollupOptions: {
      output: {
        manualChunks(id) {
          if (id.includes("node_modules")) {
            if (id.includes("vue-router")) {
              return "router";
            }

            if (id.includes("pinia")) {
              return "store";
            }

            if (id.includes("axios")) {
              return "http";
            }

            if (id.includes("dayjs")) {
              return "dayjs";
            }

            if (id.includes("@floating-ui") || id.includes("@popperjs")) {
              return "floating-ui";
            }

            if (id.includes("async-validator")) {
              return "async-validator";
            }

            if (id.includes("lodash-unified") || id.includes("lodash-es")) {
              return "lodash";
            }

            if (id.includes("/vue/")) {
              return "vue-core";
            }
          }
        },
      },
    },
  },
  server: {
    port: 5173,
    host: "0.0.0.0",
    proxy: {
      "/api": {
        target: "http://127.0.0.1:8080",
        changeOrigin: true,
      },
      "/uploads": {
        target: "http://127.0.0.1:8080",
        changeOrigin: true,
      },
    },
  },
});
