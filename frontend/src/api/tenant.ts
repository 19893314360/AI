import http from "./http";

export interface TenantOption {
  id: number;
  name: string;
  username: string;
  phone: string;
}

export interface TenantItem {
  id: number;
  userId: number | null;
  name: string;
  phone: string;
  idCardNo: string;
  emergencyContact: string;
  remark: string;
  hasAccount: boolean;
  username: string;
  accountStatus: string;
  createdAt: string;
  updatedAt: string;
}

export interface TenantProfile {
  id: number;
  name: string;
  phone: string;
  idCardNo: string;
  emergencyContact: string;
  remark: string;
  username: string;
  createdAt: string;
  updatedAt: string;
}

export interface TenantAccountBindResponse {
  tenantId: number;
  userId: number;
  username: string;
  role: string;
  status: string;
  accountCreated: boolean;
  passwordUpdated: boolean;
}

export async function getAdminTenantPage(params?: Record<string, string | number>) {
  const response = await http.get<{
    code: number;
    message: string;
    data: {
      list: TenantItem[];
      pageNum: number;
      pageSize: number;
      total: number;
    };
  }>("/admin/tenants", { params });
  return response.data;
}

export async function getAdminTenantOptions() {
  const response = await http.get<{ code: number; message: string; data: TenantOption[] }>("/admin/tenants/options");
  return response.data;
}

export async function searchRegisteredTenantByUsername(username: string) {
  const response = await http.get<{ code: number; message: string; data: TenantOption }>(
    "/admin/tenants/search-by-username",
    {
      params: { username },
    },
  );
  return response.data;
}

export async function createTenant(payload: {
  name: string;
  phone: string;
  idCardNo?: string;
  emergencyContact?: string;
  remark?: string;
}) {
  const response = await http.post<{ code: number; message: string; data: TenantItem }>("/admin/tenants", payload);
  return response.data;
}

export async function updateTenant(
  tenantId: number,
  payload: {
    name: string;
    phone: string;
    idCardNo?: string;
    emergencyContact?: string;
    remark?: string;
  },
) {
  const response = await http.put<{ code: number; message: string; data: TenantItem }>(`/admin/tenants/${tenantId}`, payload);
  return response.data;
}

export async function bindTenantAccount(
  tenantId: number,
  payload: {
    username?: string;
    password?: string;
  },
) {
  const response = await http.post<{ code: number; message: string; data: TenantAccountBindResponse }>(
    `/admin/tenants/${tenantId}/account`,
    payload,
  );
  return response.data;
}

export async function deleteTenant(tenantId: number) {
  const response = await http.delete<{ code: number; message: string; data: null }>(`/admin/tenants/${tenantId}`);
  return response.data;
}

export async function getTenantMyProfile() {
  const response = await http.get<{ code: number; message: string; data: TenantProfile }>("/tenant/my/profile");
  return response.data;
}

export async function updateTenantMyProfile(payload: {
  name: string;
  phone: string;
  idCardNo?: string;
  emergencyContact?: string;
  remark?: string;
}) {
  const response = await http.put<{ code: number; message: string; data: TenantProfile }>("/tenant/my/profile", payload);
  return response.data;
}
