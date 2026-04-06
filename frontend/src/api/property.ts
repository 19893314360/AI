import http from "./http";

export interface PropertyItem {
  id: number;
  name: string;
  address: string;
  remark: string;
}

export interface PropertyUpsertPayload {
  name: string;
  address: string;
  remark?: string;
}

export async function getAdminProperties() {
  const response = await http.get<{ code: number; message: string; data: PropertyItem[] }>("/admin/properties");
  return response.data;
}

export async function createProperty(payload: PropertyUpsertPayload) {
  const response = await http.post<{ code: number; message: string; data: PropertyItem }>("/admin/properties", payload);
  return response.data;
}

export async function updateProperty(propertyId: number, payload: PropertyUpsertPayload) {
  const response = await http.put<{ code: number; message: string; data: PropertyItem }>(
    `/admin/properties/${propertyId}`,
    payload,
  );
  return response.data;
}

export async function deleteProperty(propertyId: number) {
  const response = await http.delete<{ code: number; message: string; data: null }>(`/admin/properties/${propertyId}`);
  return response.data;
}
