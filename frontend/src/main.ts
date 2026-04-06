import { createApp } from "vue";
import { createPinia } from "pinia";
import App from "./App.vue";
import router from "./router";
import { installElementPlus } from "./plugins/element-plus";
import { useAuthStore } from "./stores/auth";
import { setupMobileTableCards } from "./utils/mobileTableCards";
import "./styles/index.css";

async function bootstrap() {
  const app = createApp(App);
  const pinia = createPinia();

  app.use(pinia);

  const authStore = useAuthStore(pinia);
  if (authStore.token) {
    try {
      await authStore.fetchCurrentUser();
    } catch {
      authStore.logout();
    }
  }

  app.use(router);
  installElementPlus(app);
  app.mount("#app");
  setupMobileTableCards();
}

void bootstrap();
