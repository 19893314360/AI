import http from "./http";

export type InviteRole = "LANDLORD" | "TENANT";
export type InviteStatus = "UNUSED" | "USED" | "EXPIRED";

export interface InviteCodeItem {
  id: number;
  code: string;
  role: InviteRole;
  status: InviteStatus;
  remark: string;
  createdBy: number | null;
  usedBy: number | null;
  expiresAt: string;
  usedAt: string;
  createdAt: string;
}

export interface InviteCodeCreatePayload {
  role: InviteRole;
  expireDays?: number;
  remark?: string;
}

export async function getInviteCodeList() {
  const response = await http.get<{ code: number; message: string; data: InviteCodeItem[] }>("/admin/invite-codes");
  return response.data;
}

export async function createInviteCode(payload: InviteCodeCreatePayload) {
  const response = await http.post<{ code: number; message: string; data: InviteCodeItem }>("/admin/invite-codes", payload);
  return response.data;
}
