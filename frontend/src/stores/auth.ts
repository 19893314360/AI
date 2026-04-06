import { defineStore } from "pinia";
import { ref } from "vue";
import { getCurrentUser, login, registerByInvite, type InviteRegisterPayload, type LoginPayload } from "@/api/auth";

const TOKEN_KEY = "rental-system-token";
const USER_KEY = "rental-system-user";

export type UserRole = "ADMIN" | "LANDLORD" | "TENANT";

export interface CurrentUser {
  id: number;
  username: string;
  phone: string | null;
  role: UserRole;
}

export function readStoredUser(): CurrentUser | null {
  const raw = localStorage.getItem(USER_KEY);
  if (!raw) {
    return null;
  }
  try {
    return JSON.parse(raw) as CurrentUser;
  } catch {
    return null;
  }
}

export function isManagementRole(role?: UserRole | null) {
  return role === "ADMIN" || role === "LANDLORD";
}

export function getDefaultRouteByRole(role?: UserRole | null) {
  if (role === "TENANT") {
    return "/tenant/lease";
  }
  if (isManagementRole(role)) {
    return "/admin/dashboard";
  }
  return "/visitor/rooms";
}

export const useAuthStore = defineStore("auth", () => {
  const token = ref(localStorage.getItem(TOKEN_KEY) ?? "");
  const user = ref<CurrentUser | null>(readStoredUser());

  function persistAuth(accessToken: string, currentUser: CurrentUser) {
    token.value = accessToken;
    user.value = currentUser;
    localStorage.setItem(TOKEN_KEY, accessToken);
    localStorage.setItem(USER_KEY, JSON.stringify(currentUser));
  }

  async function loginAction(payload: LoginPayload) {
    const { data } = await login(payload);
    persistAuth(data.accessToken, data.userInfo);
  }

  async function registerByInviteAction(payload: InviteRegisterPayload) {
    const { data } = await registerByInvite(payload);
    persistAuth(data.accessToken, data.userInfo);
  }

  async function fetchCurrentUser() {
    if (!token.value) {
      return null;
    }
    const { data } = await getCurrentUser();
    user.value = data;
    localStorage.setItem(USER_KEY, JSON.stringify(data));
    return data;
  }

  function logout() {
    token.value = "";
    user.value = null;
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
  }

  return {
    token,
    user,
    fetchCurrentUser,
    loginAction,
    logout,
    registerByInviteAction,
  };
});
