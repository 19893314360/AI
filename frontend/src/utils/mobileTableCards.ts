const MOBILE_BREAKPOINT = "(max-width: 768px)";
const TABLE_SELECTOR = ".el-table";

type MobileFieldKind =
  | "selection"
  | "image"
  | "title"
  | "status"
  | "amount"
  | "time"
  | "id"
  | "raw"
  | "action"
  | "text";

type HeaderMeta = {
  label: string;
  kind: MobileFieldKind;
  order: number;
};

const TITLE_KEYWORDS = ["信息", "房源", "房屋", "房间", "租约", "账单", "邀请码", "抄表"];
const STATUS_KEYWORDS = ["状态", "审核"];
const AMOUNT_KEYWORDS = ["金额", "租金", "押金", "应收", "已收", "未收", "价格", "单价", "费用", "回款", "刻度"];
const TIME_KEYWORDS = ["时间", "日期", "周期", "到期", "创建", "过期", "生效", "结束", "缴费"];
const ID_KEYWORDS = ["房号", "手机号", "身份证", "账号", "类型", "角色", "编号", "电话"];
const RAW_KEYWORDS = ["快照", "摘要", "说明", "备注", "描述", "原因"];
const IMAGE_KEYWORDS = ["图片", "封面", "照片", "图"];

const KIND_ORDER_MAP: Record<MobileFieldKind, number> = {
  selection: 5,
  image: 10,
  title: 20,
  status: 30,
  amount: 40,
  time: 50,
  id: 60,
  raw: 70,
  text: 80,
  action: 90,
};

function normalizeText(raw: string) {
  return raw.replace(/\s+/g, " ").trim();
}

function includesKeyword(value: string, keywords: string[]) {
  return keywords.some((keyword) => value.includes(keyword));
}

function resolveHeaderLabel(cell: Element) {
  const text = normalizeText((cell as HTMLElement).innerText || cell.textContent || "");
  if (text) {
    return text;
  }
  if (cell.classList.contains("el-table-column--selection")) {
    return "Select";
  }
  return "";
}

function inferKindByLabel(label: string): MobileFieldKind {
  if (!label) {
    return "text";
  }
  if (label === "Select" || label.includes("选择")) {
    return "selection";
  }
  if (label.includes("操作")) {
    return "action";
  }
  if (includesKeyword(label, IMAGE_KEYWORDS)) {
    return "image";
  }
  if (includesKeyword(label, STATUS_KEYWORDS)) {
    return "status";
  }
  if (includesKeyword(label, AMOUNT_KEYWORDS)) {
    return "amount";
  }
  if (includesKeyword(label, TIME_KEYWORDS)) {
    return "time";
  }
  if (includesKeyword(label, ID_KEYWORDS)) {
    return "id";
  }
  if (includesKeyword(label, RAW_KEYWORDS)) {
    return "raw";
  }
  if (includesKeyword(label, TITLE_KEYWORDS)) {
    return "title";
  }
  return "text";
}

function inferKindByContent(cell: Element, currentKind: MobileFieldKind) {
  if (currentKind !== "text") {
    return currentKind;
  }
  if (cell.classList.contains("el-table-column--selection")) {
    return "selection";
  }
  if (cell.querySelector(".el-image, .el-image-viewer")) {
    return "image";
  }
  if (cell.querySelector(".el-button")) {
    return "action";
  }
  if (cell.querySelector(".el-tag")) {
    return "status";
  }
  return currentKind;
}

function resolveFieldMeta(cell: Element, index: number): HeaderMeta {
  const label = resolveHeaderLabel(cell);
  const kind = inferKindByLabel(label);
  const order = KIND_ORDER_MAP[kind] + index / 100;
  return { label, kind, order };
}

function getMainHeaderCells(tableEl: HTMLElement) {
  const wrappers = Array.from(tableEl.querySelectorAll(".el-table__header-wrapper"));
  const mainWrapper = wrappers.find(
    (wrapper) => !wrapper.closest(".el-table__fixed") && !wrapper.closest(".el-table__fixed-right"),
  );
  if (!mainWrapper) {
    return [];
  }
  return Array.from(mainWrapper.querySelectorAll("thead th.el-table__cell"));
}

function getMainBodyRows(tableEl: HTMLElement) {
  const wrappers = Array.from(tableEl.querySelectorAll(".el-table__body-wrapper"));
  const mainWrapper = wrappers.find(
    (wrapper) => !wrapper.closest(".el-table__fixed") && !wrapper.closest(".el-table__fixed-right"),
  );
  if (!mainWrapper) {
    return [];
  }
  return Array.from(mainWrapper.querySelectorAll("tbody > tr"));
}

function applyCardMeta(tableEl: HTMLElement) {
  const headers = getMainHeaderCells(tableEl).map((cell, index) => resolveFieldMeta(cell, index));
  const rows = getMainBodyRows(tableEl);

  tableEl.classList.add("mobile-card-table-enabled");
  rows.forEach((row) => {
    const cells = Array.from(row.querySelectorAll("td.el-table__cell"));
    cells.forEach((cell, index) => {
      const headerMeta = headers[index];
      const baseLabel = headerMeta?.label ?? `Field ${index + 1}`;
      const baseKind = headerMeta?.kind ?? (index === 0 ? "title" : "text");
      const kind = inferKindByContent(cell, baseKind);
      const order = (headerMeta?.order ?? KIND_ORDER_MAP[kind] + index / 100).toFixed(2);

      cell.setAttribute("data-mobile-label", baseLabel);
      cell.setAttribute("data-mobile-kind", kind);
      (cell as HTMLElement).style.setProperty("--mobile-order", order);
    });
  });
}

function clearCardMeta(tableEl: HTMLElement) {
  tableEl.classList.remove("mobile-card-table-enabled");
  const cells = tableEl.querySelectorAll("td.el-table__cell");
  cells.forEach((cell) => {
    cell.removeAttribute("data-mobile-label");
    cell.removeAttribute("data-mobile-kind");
    (cell as HTMLElement).style.removeProperty("--mobile-order");
  });
}

function syncTableMode() {
  const isMobile = window.matchMedia(MOBILE_BREAKPOINT).matches;
  const tableEls = Array.from(document.querySelectorAll(TABLE_SELECTOR)) as HTMLElement[];

  tableEls.forEach((tableEl) => {
    if (isMobile) {
      applyCardMeta(tableEl);
      return;
    }
    clearCardMeta(tableEl);
  });
}

export function setupMobileTableCards() {
  let queued = false;

  const scheduleSync = () => {
    if (queued) {
      return;
    }
    queued = true;
    window.requestAnimationFrame(() => {
      queued = false;
      syncTableMode();
    });
  };

  const observer = new MutationObserver(() => {
    scheduleSync();
  });

  const resizeHandler = () => {
    scheduleSync();
  };

  observer.observe(document.body, {
    childList: true,
    subtree: true,
    characterData: true,
  });

  window.addEventListener("resize", resizeHandler);
  scheduleSync();

  return () => {
    observer.disconnect();
    window.removeEventListener("resize", resizeHandler);
  };
}
