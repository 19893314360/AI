export function roomStatusLabel(status: string) {
  const map: Record<string, string> = {
    VACANT: "空置",
    RESERVED: "已预订",
    OCCUPIED: "在租",
  };
  return map[status] ?? status;
}

export function roomStatusTagType(status: string) {
  if (status === "OCCUPIED") {
    return "danger";
  }
  if (status === "RESERVED") {
    return "warning";
  }
  return "success";
}

export function auditStatusLabel(status: string) {
  const map: Record<string, string> = {
    PENDING: "待审核",
    APPROVED: "已通过",
    REJECTED: "已驳回",
  };
  return map[status] ?? status;
}

export function auditStatusTagType(status: string) {
  if (status === "APPROVED") {
    return "success";
  }
  if (status === "REJECTED") {
    return "danger";
  }
  return "warning";
}

export function leaseStatusLabel(status: string) {
  const map: Record<string, string> = {
    PENDING: "待生效",
    ACTIVE: "生效中",
    ENDED: "正常结束",
    TERMINATED: "提前退租",
  };
  return map[status] ?? status;
}

export function leaseStatusTagType(status: string) {
  if (status === "ACTIVE") {
    return "success";
  }
  if (status === "PENDING") {
    return "warning";
  }
  return "info";
}

export function rentModeLabel(mode: string) {
  const map: Record<string, string> = {
    YEAR: "年租",
    MONTH: "月租",
    DAY: "日租",
  };
  return map[mode] ?? mode;
}

export function receivableStatusLabel(status: string) {
  const map: Record<string, string> = {
    UNPAID: "未缴费",
    PARTIAL: "部分缴费",
    PAID: "已缴费",
  };
  return map[status] ?? status;
}

export function receivableStatusTagType(status: string) {
  if (status === "PAID") {
    return "success";
  }
  if (status === "PARTIAL") {
    return "warning";
  }
  return "info";
}

export function receivableTypeLabel(type: string) {
  const map: Record<string, string> = {
    RENT: "租金",
    WATER: "水费",
    ELECTRIC: "电费",
  };
  return map[type] ?? type;
}

export function utilityTypeLabel(type: string) {
  const map: Record<string, string> = {
    WATER: "水费",
    ELECTRIC: "电费",
  };
  return map[type] ?? type;
}

export function accountStatusLabel(status: string) {
  const map: Record<string, string> = {
    ENABLED: "启用",
    DISABLED: "停用",
  };
  return map[status] ?? status;
}
