import http from "./http";

export interface ReceivableItem {
  id: number;
  leaseId: number;
  leaseStatus: string;
  tenantId: number;
  tenantName: string;
  tenantPhone: string;
  roomId: number;
  roomNo: string;
  propertyId: number | null;
  propertyName: string;
  itemType: string;
  periodStartDate: string;
  periodEndDate: string;
  dueDate: string;
  amountDue: string;
  amountPaid: string;
  remainingAmount: string;
  status: string;
  isOverdue: boolean;
  isVoid: boolean;
  sourceType: string;
  remark: string;
}

export interface PaymentRecord {
  id: number;
  receivableItemId: number;
  payDate: string;
  payAmount: string;
  payMethod: string;
  remark: string;
  createdBy: number;
}

export async function getAdminReceivables(params?: Record<string, string | number | boolean>) {
  const response = await http.get<{
    code: number;
    message: string;
    data: {
      list: ReceivableItem[];
      pageNum: number;
      pageSize: number;
      total: number;
    };
  }>("/admin/receivables", { params });
  return response.data;
}

export async function createReceivable(payload: {
  leaseId: number;
  tenantId: number;
  roomId: number;
  itemType: string;
  periodStartDate: string;
  periodEndDate: string;
  dueDate: string;
  amountDue: number;
  remark?: string;
}) {
  const response = await http.post<{ code: number; message: string; data: ReceivableItem }>("/admin/receivables", payload);
  return response.data;
}

export async function updateReceivable(receivableId: number, payload: { dueDate: string; remark?: string }) {
  const response = await http.put<{ code: number; message: string; data: ReceivableItem }>(
    `/admin/receivables/${receivableId}`,
    payload,
  );
  return response.data;
}

export async function voidReceivable(receivableId: number, reason: string) {
  const response = await http.put<{ code: number; message: string; data: ReceivableItem }>(
    `/admin/receivables/${receivableId}/void`,
    { reason },
  );
  return response.data;
}

export async function generateRentReceivables(payload: {
  leaseIds: number[];
  periodStartDate: string;
  periodEndDate: string;
  dueDate: string;
}) {
  const response = await http.post<{ code: number; message: string; data: ReceivableItem[] }>(
    "/admin/receivables/rent/generate",
    payload,
  );
  return response.data;
}

export async function getReceivablePayments(receivableId: number) {
  const response = await http.get<{ code: number; message: string; data: PaymentRecord[] }>(
    `/admin/receivables/${receivableId}/payments`,
  );
  return response.data;
}

export async function getTenantReceivables(params?: Record<string, string | number | boolean>) {
  const response = await http.get<{
    code: number;
    message: string;
    data: {
      list: ReceivableItem[];
      pageNum: number;
      pageSize: number;
      total: number;
    };
  }>("/tenant/my/receivables", { params });
  return response.data;
}
