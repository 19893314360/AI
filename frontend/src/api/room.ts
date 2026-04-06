import http from "./http";

export interface AdminRoomItem {
  id: number;
  propertyId: number;
  propertyName: string;
  roomNo: string;
  floorNo: number | null;
  area: string;
  roomType: string;
  status: string;
  auditStatus: string;
  auditRemark: string;
  coverImageUrl: string;
  coverThumbnailUrl: string;
  imageUrls: string[];
  yearOfferPrice: string;
  contactPhone: string;
  remark: string;
}

export interface RoomOfferPriceItem {
  id: number;
  roomId: number;
  rentMode: string;
  minPrice: string;
  maxPrice: string;
  isDefaultDisplay: number;
  status: string;
}

export interface PublicRoomOfferPrice {
  minPrice: string;
  maxPrice: string;
  label: string;
}

export interface PublicRoomDetailOfferPrice {
  rentMode: string;
  rentModeLabel: string;
  minPrice: string;
  maxPrice: string;
  label: string;
}

export interface PublicRoomItem {
  id: number;
  propertyId: number;
  propertyName: string;
  roomNo: string;
  roomType: string;
  area: string;
  status: string;
  coverImageUrl: string;
  coverThumbnailUrl: string;
  imageUrls: string[];
  yearOfferPrice: PublicRoomOfferPrice | null;
}

export interface PublicRoomDetail {
  id: number;
  propertyId: number;
  propertyName: string;
  propertyAddress: string;
  roomNo: string;
  floorNo: number | null;
  roomType: string;
  area: string;
  status: string;
  coverImageUrl: string;
  coverThumbnailUrl: string;
  imageUrls: string[];
  offerPrices: PublicRoomDetailOfferPrice[];
  contactPhone: string;
  remark: string;
}

export async function getAdminRooms(params?: Record<string, string | number>) {
  const response = await http.get<{
    code: number;
    message: string;
    data: {
      list: AdminRoomItem[];
      pageNum: number;
      pageSize: number;
      total: number;
    };
  }>("/admin/rooms", { params });
  return response.data;
}

export async function getPublicRooms(params?: Record<string, string | number | boolean>) {
  const response = await http.get<{
    code: number;
    message: string;
    data: {
      list: PublicRoomItem[];
      pageNum: number;
      pageSize: number;
      total: number;
    };
  }>("/public/rooms", { params });
  return response.data;
}

export async function getPublicRoomDetail(roomId: number) {
  const response = await http.get<{ code: number; message: string; data: PublicRoomDetail }>(`/public/rooms/${roomId}`);
  return response.data;
}

export async function createRoom(payload: {
  propertyId: number;
  roomNo: string;
  floorNo?: number;
  area?: number;
  roomType: string;
  status: string;
  coverImageUrl?: string;
  imageUrls?: string[];
  contactPhone?: string;
  remark?: string;
}) {
  const response = await http.post("/admin/rooms", payload);
  return response.data;
}

export async function updateRoom(
  roomId: number,
  payload: {
    propertyId: number;
    roomNo: string;
    floorNo?: number;
    area?: number;
    roomType: string;
    status: string;
    coverImageUrl?: string;
    imageUrls?: string[];
    contactPhone?: string;
    remark?: string;
  },
) {
  const response = await http.put(`/admin/rooms/${roomId}`, payload);
  return response.data;
}

export async function auditRoom(
  roomId: number,
  payload: {
    auditStatus: string;
    auditRemark?: string;
  },
) {
  const response = await http.put(`/admin/rooms/${roomId}/audit`, payload);
  return response.data;
}

export async function deleteRoom(roomId: number) {
  const response = await http.delete<{ code: number; message: string; data: null }>(`/admin/rooms/${roomId}`);
  return response.data;
}

export async function getRoomOfferPrices(roomId: number) {
  const response = await http.get<{ code: number; message: string; data: RoomOfferPriceItem[] }>(
    `/admin/rooms/${roomId}/offer-prices`,
  );
  return response.data;
}

export async function saveRoomOfferPrice(
  roomId: number,
  payload: {
    rentMode: string;
    minPrice: number;
    maxPrice: number;
    isDefaultDisplay: number;
    status?: string;
  },
) {
  const response = await http.post(`/admin/rooms/${roomId}/offer-prices`, payload);
  return response.data;
}
