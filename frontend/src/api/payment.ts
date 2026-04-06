import http from "./http";

export interface PaymentCreatePayload {
  receivableItemId: number;
  payAmount: number;
  payMethod: string;
  remark?: string;
}

export async function createPayment(payload: PaymentCreatePayload) {
  const response = await http.post("/admin/payments", payload);
  return response.data;
}

export async function deletePayment(paymentId: number) {
  const response = await http.delete<{ code: number; message: string; data: null }>(`/admin/payments/${paymentId}`);
  return response.data;
}
