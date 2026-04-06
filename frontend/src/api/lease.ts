import http from "./http";

export interface LeaseItem {
  id: number;
  roomId: number;
  roomNo: string;
  propertyId: number | null;
  propertyName: string;
  tenantId: number;
  tenantName: string;
  tenantUsername: string;
  tenantPhone: string;
  leaseStartDate: string;
  leaseEndDate: string;
  agreedRentMode: string;
  agreedRentAmount: string;
  depositAmount: string;
  rentDueDay: number | null;
  status: string;
  checkoutDate: string;
  remark: string;
}

export interface LeaseCheckoutPreview {
  settlementId: number | null;
  leaseId: number;
  checkoutDate: string;
  actualStayDays: number;
  rentAmount: string;
  waterAmount: string;
  electricAmount: string;
  depositAmount: string;
  depositDeductAmount: string;
  finalAmount: string;
  remark: string;
  confirmed: boolean;
}

export interface TenantCurrentLease {
  leaseId: number;
  roomId: number;
  roomNo: string;
  roomType: string;
  area: string;
  coverImageUrl: string;
  propertyId: number | null;
  propertyName: string;
  propertyAddress: string;
  leaseStartDate: string;
  leaseEndDate: string;
  agreedRentMode: string;
  agreedRentAmount: string;
  depositAmount: string;
  rentDueDay: number | null;
  status: string;
  checkoutDate: string;
  remark: string;
}

export async function getAdminLeases(params?: Record<string, string | number | boolean>) {
  const response = await http.get<{
    code: number;
    message: string;
    data: {
      list: LeaseItem[];
      pageNum: number;
      pageSize: number;
      total: number;
    };
  }>("/admin/leases", { params });
  return response.data;
}

export async function createLease(payload: {
  roomId: number;
  tenantId: number;
  leaseStartDate: string;
  leaseEndDate: string;
  agreedRentMode: string;
  agreedRentAmount: number;
  depositAmount?: number;
  rentDueDay?: number;
  status: string;
  remark?: string;
}) {
  const response = await http.post<{ code: number; message: string; data: LeaseItem }>("/admin/leases", payload);
  return response.data;
}

export async function updateLease(
  leaseId: number,
  payload: {
    roomId: number;
    tenantId: number;
    leaseStartDate: string;
    leaseEndDate: string;
    agreedRentMode: string;
    agreedRentAmount: number;
    depositAmount?: number;
    rentDueDay?: number;
    status: string;
    remark?: string;
  },
) {
  const response = await http.put<{ code: number; message: string; data: LeaseItem }>(`/admin/leases/${leaseId}`, payload);
  return response.data;
}

export async function deleteLease(leaseId: number) {
  const response = await http.delete<{ code: number; message: string; data: null }>(`/admin/leases/${leaseId}`);
  return response.data;
}

export async function previewLeaseCheckout(leaseId: number, payload: { checkoutDate: string; depositDeductAmount?: number }) {
  const response = await http.post<{ code: number; message: string; data: LeaseCheckoutPreview }>(
    `/admin/leases/${leaseId}/checkout-preview`,
    payload,
  );
  return response.data;
}

export async function confirmLeaseCheckout(
  leaseId: number,
  payload: { checkoutDate: string; depositDeductAmount?: number; remark?: string },
) {
  const response = await http.post<{ code: number; message: string; data: LeaseCheckoutPreview }>(
    `/admin/leases/${leaseId}/checkout-confirm`,
    payload,
  );
  return response.data;
}

export async function getTenantCurrentLease() {
  const response = await http.get<{ code: number; message: string; data: TenantCurrentLease | null }>("/tenant/my/lease");
  return response.data;
}
