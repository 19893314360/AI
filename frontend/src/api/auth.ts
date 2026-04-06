import http from "./http";

export interface LoginPayload {
  username: string;
  password: string;
}

export interface InviteRegisterPayload {
  username: string;
  password: string;
  inviteCode: string;
}

export interface LoginResponseData {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
  userInfo: {
    id: number;
    username: string;
    phone: string | null;
    role: "ADMIN" | "LANDLORD" | "TENANT";
  };
}

export async function login(payload: LoginPayload) {
  const response = await http.post<{ code: number; message: string; data: LoginResponseData }>("/auth/login", payload);
  return response.data;
}

export async function registerByInvite(payload: InviteRegisterPayload) {
  const response = await http.post<{ code: number; message: string; data: LoginResponseData }>(
    "/auth/invite-register",
    payload,
  );
  return response.data;
}

export async function getCurrentUser() {
  const response = await http.get<{
    code: number;
    message: string;
    data: { id: number; username: string; phone: string | null; role: "ADMIN" | "LANDLORD" | "TENANT" };
  }>("/auth/me");
  return response.data;
}
