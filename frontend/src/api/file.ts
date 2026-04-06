import http from "./http";
import { prepareUploadImageAssets } from "@/utils/uploadImageOptimizer";

export interface UploadedImage {
  url: string;
  thumbnailUrl: string;
  originalName: string;
  size: number;
}

export async function uploadImage(file: File, category: string) {
  const assets = await prepareUploadImageAssets(file, category);
  const formData = new FormData();
  formData.append("file", assets.file);
  if (assets.thumbnailFile) {
    formData.append("thumbnailFile", assets.thumbnailFile);
  }
  formData.append("category", category);
  const response = await http.post<{ code: number; message: string; data: UploadedImage }>("/admin/files/images", formData, {
    headers: {
      "Content-Type": "multipart/form-data",
    },
  });
  return response.data;
}
