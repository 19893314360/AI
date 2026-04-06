import http from "./http";

export interface UtilityPriceItem {
  id: number;
  type: string;
  typeLabel: string;
  unitPrice: string;
  remark: string;
  updatedAt: string;
}

export interface MeterReadingItem {
  id: number;
  roomId: number;
  roomNo: string;
  propertyId: number | null;
  propertyName: string;
  leaseId: number;
  tenantId: number | null;
  tenantName: string;
  tenantPhone: string;
  type: string;
  typeLabel: string;
  readingDate: string;
  currentReading: string;
  previousReading: string;
  usageAmount: string;
  unitPrice: string;
  totalAmount: string;
  lastPaidAt: string;
  photoUrl: string;
  remark: string;
  createdBy: number | null;
  createdAt: string;
  receivableGenerated: boolean;
  receivableId: number | null;
  receivableStatus: string;
}

export interface MeterReadingPayload {
  roomId: number;
  leaseId: number;
  type: string;
  readingDate: string;
  currentReading: number;
  previousReading: number;
  lastPaidAt?: string;
  photoUrl?: string;
  remark?: string;
}

export async function getUtilityPrices(params?: Record<string, string>) {
  const response = await http.get<{ code: number; message: string; data: UtilityPriceItem[] }>("/admin/utility-prices", {
    params,
  });
  return response.data;
}

export async function createUtilityPrice(payload: {
  type: string;
  unitPrice: number;
  remark?: string;
}) {
  const response = await http.post<{ code: number; message: string; data: UtilityPriceItem }>("/admin/utility-prices", payload);
  return response.data;
}

export async function getAdminMeterReadings(params?: Record<string, string | number>) {
  const response = await http.get<{
    code: number;
    message: string;
    data: {
      list: MeterReadingItem[];
      pageNum: number;
      pageSize: number;
      total: number;
    };
  }>("/admin/meter-readings", { params });
  return response.data;
}

export async function createMeterReading(payload: MeterReadingPayload) {
  const response = await http.post<{ code: number; message: string; data: MeterReadingItem }>("/admin/meter-readings", payload);
  return response.data;
}

export async function updateMeterReading(readingId: number, payload: MeterReadingPayload) {
  const response = await http.put<{ code: number; message: string; data: MeterReadingItem }>(
    `/admin/meter-readings/${readingId}`,
    payload,
  );
  return response.data;
}

export async function deleteMeterReading(readingId: number) {
  const response = await http.delete<{ code: number; message: string; data: null }>(`/admin/meter-readings/${readingId}`);
  return response.data;
}

export async function generateUtilityReceivables(readingIds: number[], dueDate: string) {
  const response = await http.post<{ code: number; message: string; data: unknown[] }>("/admin/receivables/utilities/generate", {
    readingIds,
    dueDate,
  });
  return response.data;
}

export async function getTenantMeterReadings(params?: Record<string, string | number>) {
  const response = await http.get<{
    code: number;
    message: string;
    data: {
      list: MeterReadingItem[];
      pageNum: number;
      pageSize: number;
      total: number;
    };
  }>("/tenant/my/meter-readings", { params });
  return response.data;
}

export async function getTenantMeterReadingDetail(readingId: number) {
  const response = await http.get<{ code: number; message: string; data: MeterReadingItem }>(
    `/tenant/my/meter-readings/${readingId}`,
  );
  return response.data;
}
