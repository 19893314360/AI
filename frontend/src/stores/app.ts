import { defineStore } from "pinia";
import { ref } from "vue";

export const useAppStore = defineStore("app", () => {
  const systemName = ref("租房系统");
  const currentRole = ref<"ADMIN" | "LANDLORD" | "TENANT">("ADMIN");
  const backendBase = ref("http://127.0.0.1:8080");

  return {
    backendBase,
    currentRole,
    systemName,
  };
});
