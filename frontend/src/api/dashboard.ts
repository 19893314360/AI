import http from "./http";
import type { LeaseItem } from "./lease";
import type { ReceivableItem } from "./receivable";

export interface DashboardOverview {
  roomTotalCount: number;
  vacantRoomCount: number;
  reservedRoomCount: number;
  occupiedRoomCount: number;
  currentMonthAmountDue: string;
  currentMonthAmountPaid: string;
  currentMonthAmountUnpaid: string;
  overdueReceivableCount: number;
  expiringLeaseCount: number;
}

export async function getDashboardOverview() {
  const response = await http.get<{ code: number; message: string; data: DashboardOverview }>("/admin/dashboard/overview");
  return response.data;
}

export async function getOverdueReceivables() {
  const response = await http.get<{ code: number; message: string; data: ReceivableItem[] }>("/admin/dashboard/overdue-receivables");
  return response.data;
}

export async function getExpiringLeases(days = 30) {
  const response = await http.get<{ code: number; message: string; data: LeaseItem[] }>("/admin/dashboard/expiring-leases", {
    params: { days },
  });
  return response.data;
}
