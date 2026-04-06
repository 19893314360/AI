<template>
  <section class="log-page">
    <section class="hero-panel">
      <div>
        <div class="hero-kicker">操作日志</div>
        <h2>操作日志</h2>
        <p>查看关键业务操作记录，支持中文展示与可读化变更说明。</p>
      </div>
      <div class="hero-stats">
        <article class="stat-card">
          <span>当前页记录</span>
          <strong>{{ rows.length }}</strong>
        </article>
        <article class="stat-card warm">
          <span>业务类型数</span>
          <strong>{{ bizTypeCount }}</strong>
        </article>
        <article class="stat-card">
          <span>动作类型数</span>
          <strong>{{ actionCount }}</strong>
        </article>
        <el-button :loading="loading" @click="loadLogs()">刷新日志</el-button>
      </div>
    </section>

    <section class="page-card table-card">
      <div class="page-header">
        <div>
          <h2>操作日志</h2>
          <p>支持按业务类型、动作和关键词筛选。</p>
        </div>
      </div>

      <div class="filter-row">
        <el-input v-model="filters.keyword" placeholder="搜索业务类型、动作或变更内容" clearable @keyup.enter="handleSearch" />
        <el-select v-model="filters.bizType" clearable placeholder="业务类型">
          <el-option v-for="item in bizTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-select v-model="filters.action" clearable placeholder="动作">
          <el-option v-for="item in actionOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-button type="primary" @click="handleSearch">查询日志</el-button>
      </div>

      <el-table v-loading="loading" :data="rows" style="width: 100%">
        <el-table-column label="基础信息" min-width="280">
          <template #default="{ row }">
            <div class="table-summary">
              <div class="table-primary">{{ bizTypeLabel(row.bizType) }} / {{ actionLabel(row.action) }}</div>
              <div class="table-secondary">操作人：{{ row.operatorUsername || row.operatorUserId || "-" }}</div>
            </div>
          </template>
        </el-table-column>

        <el-table-column prop="createdAt" label="操作时间" width="170" />

        <el-table-column label="操作摘要" min-width="340">
          <template #default="{ row }">
            <div class="table-summary">
              <div class="table-primary">{{ getBusinessSummary(row) }}</div>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="变更说明" min-width="360">
          <template #default="{ row }">
            <div class="change-lines" v-if="getBusinessChangeLines(row).length > 0">
              <p class="change-line" v-for="(line, index) in getBusinessChangeLines(row).slice(0, 6)" :key="`${row.id}-biz-line-${index}`">
                <span class="field-after">{{ line }}</span>
              </p>
              <p class="table-secondary" v-if="getBusinessChangeLines(row).length > 6">
                其余 {{ getBusinessChangeLines(row).length - 6 }} 项请查看原始快照
              </p>
            </div>
            <span class="table-secondary" v-else>无字段变化</span>
          </template>
        </el-table-column>

        <el-table-column label="原始快照（前）" min-width="260">
          <template #default="{ row }">
            <pre class="json-block">{{ formatJson(row.beforeJson) }}</pre>
          </template>
        </el-table-column>
        <el-table-column label="原始快照（后）" min-width="260">
          <template #default="{ row }">
            <pre class="json-block">{{ formatJson(row.afterJson) }}</pre>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrap">
        <el-pagination
          background
          layout="prev, pager, next"
          :current-page="pager.pageNum"
          :page-size="pager.pageSize"
          :total="pager.total"
          @current-change="handlePageChange"
        />
      </div>
    </section>
  </section>
</template>

<script setup lang="ts">
import "@/styles/ep-manage.css";
import { computed, onMounted, reactive, ref } from "vue";
import { ElMessage } from "element-plus";
import { getOperationLogs, type OperationLogItem } from "@/api/operationLog";

type OptionItem = { label: string; value: string };
type ChangeEntry = { key: string; before: unknown; after: unknown };

const BIZ_TYPE_OPTIONS: OptionItem[] = [
  { value: "LEASE", label: "租约" },
  { value: "LEASE_CHECKOUT_SETTLEMENT", label: "退租结算" },
  { value: "RECEIVABLE", label: "应收账单" },
  { value: "PAYMENT", label: "收款记录" },
  { value: "UTILITY_PRICE", label: "水电单价" },
  { value: "METER_READING", label: "抄表记录" },
  { value: "VIEWING_APPOINTMENT", label: "看房预约" },
  { value: "ROOM", label: "房间" },
  { value: "PROPERTY", label: "房屋信息" },
  { value: "TENANT", label: "租客" },
];

const ACTION_OPTIONS: OptionItem[] = [
  { value: "CREATE", label: "新增" },
  { value: "UPDATE", label: "编辑" },
  { value: "DELETE", label: "删除" },
  { value: "VOID", label: "作废" },
  { value: "CHECKOUT_CONFIRM", label: "退租确认" },
  { value: "GENERATE_RENT", label: "生成租金账单" },
  { value: "GENERATE_UTILITY", label: "生成水电账单" },
  { value: "PAYMENT_APPLY", label: "登记收款" },
  { value: "PAYMENT_REVERT", label: "撤销收款" },
  { value: "STATUS_UPDATE", label: "状态变更" },
  { value: "CREATE_PUBLIC", label: "发布公开" },
];

const FIELD_LABEL_MAP: Record<string, string> = {
  roomNo: "房号",
  roomType: "房型",
  floorNo: "楼层",
  area: "面积",
  status: "状态",
  auditStatus: "审核状态",
  auditRemark: "审核备注",
  contactPhone: "联系电话",
  coverImageUrl: "封面图",
  remark: "备注",
  propertyId: "房屋ID",
  propertyName: "房屋名称",
  address: "地址",
  ownerUserId: "归属房东",
  tenantId: "租客ID",
  tenantName: "租客姓名",
  phone: "手机号",
  idCardNo: "身份证号",
  emergencyContact: "紧急联系人",
  username: "账号",
  accountStatus: "账号状态",
  roomId: "房间ID",
  leaseStartDate: "起租日期",
  leaseEndDate: "到期日期",
  checkoutDate: "退租日期",
  agreedRentMode: "成交计费方式",
  agreedRentAmount: "成交租金",
  depositAmount: "押金",
  rentDueDay: "租金日",
  itemType: "费用类型",
  periodStartDate: "费用开始",
  periodEndDate: "费用结束",
  dueDate: "应缴日期",
  amountDue: "应缴金额",
  amountPaid: "已缴金额",
  remainingAmount: "剩余金额",
  isOverdue: "是否逾期",
  isVoid: "是否作废",
  voidReason: "作废原因",
  readingDate: "抄表日期",
  lastReading: "上次读数",
  currentReading: "本次读数",
  usage: "用量",
  unitPrice: "单价",
  totalAmount: "总金额",
  photoUrl: "抄表照片",
};

const VALUE_LABEL_MAP: Record<string, string> = {
  VACANT: "空置",
  RESERVED: "已预订",
  OCCUPIED: "在租",
  PENDING: "待处理",
  ACTIVE: "生效中",
  ENDED: "正常结束",
  TERMINATED: "提前退租",
  APPROVED: "已通过",
  REJECTED: "已驳回",
  ENABLED: "启用",
  DISABLED: "停用",
  UNPAID: "未缴费",
  PARTIAL: "部分缴费",
  PAID: "已缴费",
  YEAR: "年租",
  MONTH: "月租",
  DAY: "日租",
  RENT: "租金",
  WATER: "水费",
  ELECTRIC: "电费",
  true: "是",
  false: "否",
};

const DISPLAY_CHANGE_FIELDS = new Set<string>([
  "status",
  "auditStatus",
  "auditRemark",
  "roomNo",
  "roomType",
  "floorNo",
  "area",
  "contactPhone",
  "name",
  "phone",
  "idCardNo",
  "emergencyContact",
  "accountStatus",
  "leaseStartDate",
  "leaseEndDate",
  "checkoutDate",
  "agreedRentMode",
  "agreedRentAmount",
  "depositAmount",
  "rentDueDay",
  "itemType",
  "periodStartDate",
  "periodEndDate",
  "dueDate",
  "amountDue",
  "amountPaid",
  "remainingAmount",
  "isOverdue",
  "isVoid",
  "voidReason",
  "readingDate",
  "lastReading",
  "currentReading",
  "usage",
  "unitPrice",
  "totalAmount",
]);

const CHANGE_LABEL_MAP: Record<string, string> = {
  status: "状态",
  auditStatus: "审核状态",
  auditRemark: "审核意见",
  roomNo: "房号",
  roomType: "房型",
  floorNo: "楼层",
  area: "面积",
  contactPhone: "联系电话",
  name: "姓名",
  phone: "手机号",
  idCardNo: "身份证号",
  emergencyContact: "紧急联系人",
  accountStatus: "账号状态",
  leaseStartDate: "起租日期",
  leaseEndDate: "到期日期",
  checkoutDate: "退租日期",
  agreedRentMode: "计费方式",
  agreedRentAmount: "成交租金",
  depositAmount: "押金",
  rentDueDay: "租金日",
  itemType: "费用类型",
  periodStartDate: "费用开始日期",
  periodEndDate: "费用结束日期",
  dueDate: "应缴日期",
  amountDue: "应缴金额",
  amountPaid: "已缴金额",
  remainingAmount: "剩余金额",
  isOverdue: "逾期状态",
  isVoid: "作废状态",
  voidReason: "作废原因",
  readingDate: "抄表日期",
  lastReading: "上次读数",
  currentReading: "本次读数",
  usage: "用量",
  unitPrice: "单价",
  totalAmount: "总金额",
};

const loading = ref(false);
const rows = ref<OperationLogItem[]>([]);

const filters = reactive({
  keyword: "",
  bizType: "",
  action: "",
});

const pager = reactive({
  pageNum: 1,
  pageSize: 10,
  total: 0,
});

const bizTypeOptions = BIZ_TYPE_OPTIONS;
const actionOptions = ACTION_OPTIONS;

const bizTypeCount = computed(() => new Set(rows.value.map((item) => item.bizType)).size);
const actionCount = computed(() => new Set(rows.value.map((item) => item.action)).size);

onMounted(() => {
  void loadLogs();
});

async function loadLogs(pageNum = pager.pageNum) {
  loading.value = true;
  try {
    const response = await getOperationLogs({
      pageNum,
      pageSize: pager.pageSize,
      ...(filters.keyword ? { keyword: filters.keyword } : {}),
      ...(filters.bizType ? { bizType: filters.bizType } : {}),
      ...(filters.action ? { action: filters.action } : {}),
    });
    rows.value = response.data.list;
    pager.pageNum = response.data.pageNum;
    pager.pageSize = response.data.pageSize;
    pager.total = response.data.total;
  } catch (error: unknown) {
    ElMessage.error(extractMessage(error, "获取操作日志失败"));
  } finally {
    loading.value = false;
  }
}

function handleSearch() {
  pager.pageNum = 1;
  void loadLogs(1);
}

function handlePageChange(pageNum: number) {
  void loadLogs(pageNum);
}

function bizTypeLabel(value: string) {
  return bizTypeOptions.find((item) => item.value === value)?.label ?? value;
}

function actionLabel(value: string) {
  return actionOptions.find((item) => item.value === value)?.label ?? value;
}

function fieldLabel(key: string) {
  return FIELD_LABEL_MAP[key] ?? key;
}

function formatFieldValue(key: string, value: unknown) {
  if (value === null || value === undefined || value === "") {
    return "-";
  }
  if (typeof value === "boolean") {
    return value ? "是" : "否";
  }
  if (typeof value === "number") {
    return String(value);
  }
  if (typeof value === "string") {
    const trimmed = value.trim();
    if (!trimmed) {
      return "-";
    }
    return VALUE_LABEL_MAP[trimmed] ?? trimmed;
  }
  return JSON.stringify(value);
}

function getChangeEntries(row: OperationLogItem): ChangeEntry[] {
  const before = parseJsonObject(row.beforeJson);
  const after = parseJsonObject(row.afterJson);
  const keys = new Set<string>([...Object.keys(before), ...Object.keys(after)]);
  const entries: ChangeEntry[] = [];

  keys.forEach((key) => {
    if (!shouldDisplayChangeField(key)) {
      return;
    }
    const beforeValue = before[key];
    const afterValue = after[key];
    if (isSameValue(beforeValue, afterValue)) {
      return;
    }
    entries.push({ key, before: beforeValue, after: afterValue });
  });

  return entries.sort((a, b) => fieldLabel(a.key).localeCompare(fieldLabel(b.key), "zh-CN"));
}

function getBusinessChangeLines(row: OperationLogItem) {
  const before = parseJsonObject(row.beforeJson);
  const after = parseJsonObject(row.afterJson);
  const current = Object.keys(after).length > 0 ? after : before;
  const entries = getChangeEntries(row);
  const subject = resolveChangeSubject(row, current);
  const lines: string[] = [];

  if (row.action === "CREATE") {
    lines.push(`完成${subject}新增`);
  } else if (row.action === "DELETE") {
    lines.push(`完成${subject}删除`);
  } else if (row.action === "CHECKOUT_CONFIRM") {
    lines.push("已确认退租并完成结算");
  } else if (row.action === "VOID") {
    lines.push(`${subject}已作废`);
  } else if (row.action === "PAYMENT_APPLY") {
    lines.push("已登记收款");
  } else if (row.action === "PAYMENT_REVERT") {
    lines.push("已撤销收款");
  }

  entries.forEach((entry) => {
    const sentence = toBusinessChangeLine(subject, entry);
    if (sentence) {
      lines.push(sentence);
    }
  });

  const deduplicated = Array.from(new Set(lines));
  if (deduplicated.length > 0) {
    return deduplicated;
  }
  return entries.length > 0 ? [`${subject}信息已更新`] : [];
}

function resolveChangeSubject(row: OperationLogItem, state: Record<string, unknown>) {
  if (row.bizType === "ROOM") {
    const roomNo = toText(state.roomNo);
    return roomNo ? `房间${roomNo}` : "房间";
  }
  if (row.bizType === "LEASE") {
    const roomNo = toText(state.roomNo);
    return roomNo ? `房间${roomNo}租约` : "租约";
  }
  if (row.bizType === "RECEIVABLE") {
    return "应收账单";
  }
  if (row.bizType === "PAYMENT") {
    return "收款记录";
  }
  if (row.bizType === "METER_READING") {
    return "抄表记录";
  }
  if (row.bizType === "UTILITY_PRICE") {
    return "水电单价";
  }
  if (row.bizType === "TENANT") {
    const name = toText(state.name);
    return name ? `租客${name}` : "租客资料";
  }
  if (row.bizType === "PROPERTY") {
    const name = toText(state.name);
    return name ? `房屋${name}` : "房屋信息";
  }
  if (row.bizType === "LEASE_CHECKOUT_SETTLEMENT") {
    return "退租结算";
  }
  return bizTypeLabel(row.bizType);
}

function toBusinessChangeLine(subject: string, entry: ChangeEntry) {
  const label = CHANGE_LABEL_MAP[entry.key];
  if (!label) {
    return null;
  }
  const beforeText = formatFieldValue(entry.key, entry.before);
  const afterText = formatFieldValue(entry.key, entry.after);

  if (beforeText === "-" && afterText !== "-") {
    return `补充${subject}${label}为${afterText}`;
  }
  if (beforeText !== "-" && afterText === "-") {
    return `清空${subject}${label}`;
  }
  return `将${subject}${label}从${beforeText}调整为${afterText}`;
}

function parseJsonObject(value: string | null): Record<string, unknown> {
  if (!value) {
    return {};
  }
  try {
    const parsed = JSON.parse(value) as unknown;
    if (parsed && typeof parsed === "object" && !Array.isArray(parsed)) {
      return parsed as Record<string, unknown>;
    }
    return { value: parsed };
  } catch {
    return {};
  }
}

function isSameValue(beforeValue: unknown, afterValue: unknown) {
  return JSON.stringify(beforeValue) === JSON.stringify(afterValue);
}

function shouldDisplayChangeField(key: string) {
  return DISPLAY_CHANGE_FIELDS.has(key);
}

function getBusinessSummary(row: OperationLogItem) {
  const before = parseJsonObject(row.beforeJson);
  const after = parseJsonObject(row.afterJson);
  const current = Object.keys(after).length > 0 ? after : before;
  const statusChange = resolveFieldChange(before, after, "status");

  if (row.bizType === "ROOM") {
    const roomNo = toText(current.roomNo);
    if (statusChange) {
      if (roomNo) {
        return `房间 ${roomNo} 状态由 ${formatFieldValue("status", statusChange.before)} 改为 ${formatFieldValue("status", statusChange.after)}`;
      }
      return `房间状态由 ${formatFieldValue("status", statusChange.before)} 改为 ${formatFieldValue("status", statusChange.after)}`;
    }
    if (row.action === "CREATE") {
      return roomNo ? `新增房间 ${roomNo}` : "新增房间";
    }
    if (row.action === "DELETE") {
      return roomNo ? `删除房间 ${roomNo}` : "删除房间";
    }
    if (row.action === "CREATE_PUBLIC") {
      return roomNo ? `房间 ${roomNo} 已发布公开` : "房间已发布公开";
    }
    return roomNo ? `房间 ${roomNo} 已${actionLabel(row.action)}` : `房间已${actionLabel(row.action)}`;
  }

  if (row.bizType === "LEASE") {
    const roomNo = toText(current.roomNo);
    if (row.action === "CHECKOUT_CONFIRM") {
      return "租约已完成退租确认";
    }
    if (statusChange) {
      return `租约状态由 ${formatFieldValue("status", statusChange.before)} 改为 ${formatFieldValue("status", statusChange.after)}`;
    }
    if (roomNo) {
      return `房间 ${roomNo} 的租约已${actionLabel(row.action)}`;
    }
    return `租约已${actionLabel(row.action)}`;
  }

  if (row.bizType === "RECEIVABLE") {
    const itemType = formatFieldValue("itemType", current.itemType);
    return `应收账单（${itemType}）已${actionLabel(row.action)}`;
  }

  if (row.bizType === "PAYMENT") {
    const amount = formatFieldValue("amountPaid", current.amountPaid ?? current.amountDue);
    return `收款记录已${actionLabel(row.action)}（金额 ${amount}）`;
  }

  if (row.bizType === "METER_READING") {
    const readingDate = toText(current.readingDate);
    if (readingDate) {
      return `抄表记录（${readingDate}）已${actionLabel(row.action)}`;
    }
    return `抄表记录已${actionLabel(row.action)}`;
  }

  if (row.bizType === "UTILITY_PRICE") {
    const rentMode = formatFieldValue("agreedRentMode", current.rentMode);
    return `水电单价（${rentMode}）已${actionLabel(row.action)}`;
  }

  if (row.bizType === "TENANT") {
    const tenantName = toText(current.name);
    return tenantName ? `租客 ${tenantName} 已${actionLabel(row.action)}` : `租客已${actionLabel(row.action)}`;
  }

  if (row.bizType === "PROPERTY") {
    const propertyName = toText(current.name);
    return propertyName ? `房屋 ${propertyName} 已${actionLabel(row.action)}` : `房屋信息已${actionLabel(row.action)}`;
  }

  if (row.bizType === "LEASE_CHECKOUT_SETTLEMENT") {
    return `退租结算已${actionLabel(row.action)}`;
  }

  return `${bizTypeLabel(row.bizType)}已${actionLabel(row.action)}`;
}

function resolveFieldChange(before: Record<string, unknown>, after: Record<string, unknown>, key: string) {
  if (!(key in before) && !(key in after)) {
    return null;
  }
  const beforeValue = before[key];
  const afterValue = after[key];
  if (isSameValue(beforeValue, afterValue)) {
    return null;
  }
  return {
    before: beforeValue,
    after: afterValue,
  };
}

function toText(value: unknown) {
  if (value === null || value === undefined) {
    return "";
  }
  const text = String(value).trim();
  return text;
}

function formatJson(value: string | null) {
  if (!value) {
    return "-";
  }
  try {
    return JSON.stringify(JSON.parse(value), null, 2);
  } catch {
    return value;
  }
}

function extractMessage(error: unknown, fallback: string) {
  if (typeof error === "object" && error && "response" in error) {
    const response = (error as { response?: { data?: { message?: string } } }).response;
    return response?.data?.message ?? fallback;
  }
  return fallback;
}
</script>

<style scoped>
.log-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.hero-panel {
  display: flex;
  justify-content: space-between;
  gap: 22px;
  padding: 28px;
  border-radius: 30px;
  border: 1px solid rgba(148, 163, 184, 0.16);
  background:
    radial-gradient(circle at top left, rgba(214, 160, 75, 0.16), transparent 22%),
    linear-gradient(145deg, rgba(255, 255, 255, 0.84), rgba(255, 255, 255, 0.72));
  box-shadow: 0 18px 46px rgba(32, 43, 58, 0.08);
}

.hero-kicker {
  color: #8a683b;
  font-size: 13px;
  font-weight: 800;
  letter-spacing: 0.12em;
  text-transform: uppercase;
}

.hero-panel h2 {
  margin: 16px 0 12px;
  font-size: clamp(28px, 4vw, 42px);
}

.hero-panel p {
  margin: 0;
  max-width: 720px;
  color: var(--ink-soft);
  line-height: 1.9;
}

.hero-stats {
  display: flex;
  gap: 14px;
  align-items: stretch;
  min-width: 430px;
}

.stat-card {
  display: flex;
  flex-direction: column;
  justify-content: center;
  min-width: 120px;
  padding: 18px;
  border-radius: 22px;
  background: rgba(255, 255, 255, 0.72);
  border: 1px solid rgba(148, 163, 184, 0.16);
}

.stat-card.warm {
  background: linear-gradient(145deg, rgba(255, 247, 237, 0.92), rgba(255, 237, 213, 0.82));
}

.stat-card span {
  color: var(--ink-soft);
  font-size: 13px;
}

.stat-card strong {
  margin-top: 10px;
  font-size: 28px;
  color: var(--ink-strong);
}

.table-card {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.page-header h2 {
  margin: 0 0 8px;
}

.page-header p,
.table-secondary {
  color: var(--ink-soft);
}

.filter-row {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 220px 220px 140px;
  gap: 12px;
}

.table-summary {
  display: flex;
  flex-direction: column;
  gap: 4px;
  line-height: 1.6;
}

.table-primary {
  font-weight: 800;
  color: var(--ink-strong);
}

.change-lines {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.change-line {
  margin: 0;
  font-size: 13px;
  line-height: 1.6;
}

.field-name {
  font-weight: 700;
  color: var(--ink-strong);
}

.field-arrow {
  color: var(--ink-soft);
}

.field-before {
  color: #64748b;
}

.field-after {
  color: #0f766e;
  font-weight: 700;
}

.json-block {
  margin: 0;
  max-height: 220px;
  overflow: auto;
  white-space: pre-wrap;
  word-break: break-word;
  border-radius: 14px;
  padding: 12px;
  background: rgba(248, 250, 252, 0.92);
  color: #334155;
  font-size: 12px;
  line-height: 1.6;
}

.pagination-wrap {
  display: flex;
  justify-content: center;
}

@media (max-width: 1180px) {
  .hero-panel,
  .hero-stats {
    flex-direction: column;
  }

  .hero-stats {
    min-width: 0;
  }
}

@media (max-width: 900px) {
  .filter-row {
    grid-template-columns: 1fr;
  }
}
</style>
