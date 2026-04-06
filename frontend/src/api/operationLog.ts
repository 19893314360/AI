import http from "./http";

export interface OperationLogItem {
  id: number;
  operatorUserId: number | null;
  operatorUsername: string;
  bizType: string;
  bizId: number | null;
  action: string;
  beforeJson: string | null;
  afterJson: string | null;
  createdAt: string;
}

export async function getOperationLogs(params?: Record<string, string | number>) {
  const response = await http.get<{
    code: number;
    message: string;
    data: {
      list: OperationLogItem[];
      pageNum: number;
      pageSize: number;
      total: number;
    };
  }>("/admin/operation-logs", { params });
  return response.data;
}
