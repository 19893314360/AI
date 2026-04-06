<template>
  <section class="receivable-page">
    <section class="hero-panel">
      <div>
        <div class="hero-kicker">应收管理</div>
        <h2>应收管理</h2>
        <p>查看账单状态、剩余金额和逾期情况。</p>
      </div>
      <div class="hero-stats">
        <article class="stat-card">
          <span>当前列表</span>
          <strong>{{ rows.length }}</strong>
        </article>
        <article class="stat-card warm">
          <span>未结清账单</span>
          <strong>{{ unpaidCount }}</strong>
        </article>
        <article class="stat-card danger">
          <span>逾期账单</span>
          <strong>{{ overdueCount }}</strong>
        </article>
        <article class="stat-card">
          <span>剩余应收</span>
          <strong>{{ remainingAmountTotal }}</strong>
        </article>
      </div>
    </section>

    <section class="page-card table-card">
      <div class="page-header">
        <div>
          <h2>应收项管理</h2>
          <p>支持新增账单、批量生成租金和登记收款。</p>
        </div>
        <div class="header-actions">
          <el-button @click="openReceivableDialog()">手工新增</el-button>
          <el-button type="primary" @click="openRentGenerateDialog">批量生成租金</el-button>
        </div>
      </div>

      <div class="toolbar">
        <el-select v-model="filters.itemType" clearable placeholder="费用类型" style="width: 140px">
          <el-option label="租金" value="RENT" />
          <el-option label="水费" value="WATER" />
          <el-option label="电费" value="ELECTRIC" />
        </el-select>
        <el-select v-model="filters.status" clearable placeholder="状态" style="width: 140px">
          <el-option label="未缴费" value="UNPAID" />
          <el-option label="部分缴费" value="PARTIAL" />
          <el-option label="已缴费" value="PAID" />
        </el-select>
        <el-select v-model="filters.overdue" clearable placeholder="逾期状态" style="width: 140px">
          <el-option label="已逾期" value="true" />
          <el-option label="未逾期" value="false" />
        </el-select>
        <el-switch v-model="filters.includeHistory" inline-prompt active-text="含历史" inactive-text="当前租约" />
        <el-button @click="loadReceivables">查询</el-button>
      </div>

      <el-table v-loading="loading" :data="rows" style="width: 100%">
        <el-table-column label="账单信息" min-width="280">
          <template #default="{ row }">
            <div class="table-summary">
              <div class="table-primary">{{ row.propertyName }} / {{ row.roomNo }}</div>
              <div class="table-secondary">
                {{ row.tenantName }} / {{ receivableTypeLabel(row.itemType) }} / {{ leaseStatusLabel(row.leaseStatus) }}
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="费用周期" min-width="200">
          <template #default="{ row }">
            <div class="table-summary">
              <div class="table-primary">{{ row.periodStartDate }} ~ {{ row.periodEndDate }}</div>
              <div class="table-secondary">应缴日期：{{ row.dueDate }}</div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="金额" min-width="190">
          <template #default="{ row }">
            <div class="table-summary">
              <div class="table-primary">应缴：{{ row.amountDue }}</div>
              <div class="table-secondary">已缴：{{ row.amountPaid }} / 剩余：{{ row.remainingAmount }}</div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="状态" min-width="180">
          <template #default="{ row }">
            <div class="table-summary">
              <div>
                <el-tag :type="receivableStatusTagType(row.status)">{{ receivableStatusLabel(row.status) }}</el-tag>
                <el-tag v-if="row.isOverdue" type="danger" class="inline-tag">已逾期</el-tag>
              </div>
              <div class="table-secondary">{{ row.isVoid ? "已作废" : "正常账单" }}</div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="180" show-overflow-tooltip />
        <el-table-column label="操作" min-width="260">
          <template #default="{ row }">
            <div class="action-links">
              <el-button link type="primary" @click="openPaymentDialog(row)" :disabled="row.status === 'PAID'">
                收款登记
              </el-button>
              <el-button link @click="openEditDialog(row)">编辑</el-button>
              <el-button link @click="openPaymentHistory(row)">收款记录</el-button>
              <el-button link type="danger" @click="handleVoidReceivable(row)" :disabled="row.amountPaid !== '0'">
                作废
              </el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </section>

    <el-dialog v-model="receivableDialogVisible" :title="editingReceivable ? '编辑应收项' : '手工新增应收项'" width="560px">
      <el-form label-position="top">
        <template v-if="!editingReceivable">
          <el-form-item label="选择租约">
            <el-select v-model="receivableForm.leaseId" filterable placeholder="请选择租约" style="width: 100%">
              <el-option
                v-for="lease in leaseOptions"
                :key="lease.id"
                :label="`${lease.propertyName} / ${lease.roomNo} / ${lease.tenantName}`"
                :value="lease.id"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="租约信息">
            <div class="form-summary">
              <div>房屋：{{ selectedLease?.propertyName || "-" }}</div>
              <div>房号：{{ selectedLease?.roomNo || "-" }}</div>
              <div>租客：{{ selectedLease?.tenantName || "-" }}</div>
            </div>
          </el-form-item>
          <div class="form-grid">
            <el-form-item label="费用类型">
              <el-select v-model="receivableForm.itemType" style="width: 100%">
                <el-option label="租金" value="RENT" />
                <el-option label="水费" value="WATER" />
                <el-option label="电费" value="ELECTRIC" />
              </el-select>
            </el-form-item>
            <el-form-item label="应缴金额">
              <el-input v-model="receivableForm.amountDue" placeholder="请输入应缴金额" />
            </el-form-item>
          </div>
          <div class="form-grid">
            <el-form-item label="费用开始日期">
              <el-date-picker
                v-model="receivableForm.periodStartDate"
                type="date"
                value-format="YYYY-MM-DD"
                placeholder="请选择开始日期"
                style="width: 100%"
              />
            </el-form-item>
            <el-form-item label="费用结束日期">
              <el-date-picker
                v-model="receivableForm.periodEndDate"
                type="date"
                value-format="YYYY-MM-DD"
                placeholder="请选择结束日期"
                style="width: 100%"
              />
            </el-form-item>
          </div>
        </template>

        <template v-else>
          <el-form-item label="账单信息">
            <div class="form-summary">
              <div>{{ editingReceivable.propertyName }} / {{ editingReceivable.roomNo }} / {{ editingReceivable.tenantName }}</div>
              <div>{{ receivableTypeLabel(editingReceivable.itemType) }} / {{ editingReceivable.amountDue }}</div>
              <div>{{ editingReceivable.periodStartDate }} ~ {{ editingReceivable.periodEndDate }}</div>
            </div>
          </el-form-item>
        </template>

        <el-form-item label="应缴日期">
          <el-date-picker
            v-model="receivableForm.dueDate"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="请选择应缴日期"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="receivableForm.remark" type="textarea" :rows="3" placeholder="可选备注" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="receivableDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submittingReceivable" @click="submitReceivable">
          {{ editingReceivable ? "保存修改" : "创建账单" }}
        </el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="rentGenerateDialogVisible" title="批量生成租金应收项" width="560px">
      <el-form label-position="top">
        <el-form-item label="选择租约">
          <el-select v-model="rentGenerateForm.leaseIds" multiple filterable placeholder="请选择租约" style="width: 100%">
            <el-option
              v-for="lease in leaseOptions"
              :key="lease.id"
              :label="`${lease.propertyName} / ${lease.roomNo} / ${lease.tenantName}`"
              :value="lease.id"
            />
          </el-select>
        </el-form-item>
        <div class="form-grid">
          <el-form-item label="费用开始日期">
            <el-date-picker
              v-model="rentGenerateForm.periodStartDate"
              type="date"
              value-format="YYYY-MM-DD"
              placeholder="请选择开始日期"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="费用结束日期">
            <el-date-picker
              v-model="rentGenerateForm.periodEndDate"
              type="date"
              value-format="YYYY-MM-DD"
              placeholder="请选择结束日期"
              style="width: 100%"
            />
          </el-form-item>
        </div>
        <el-form-item label="应缴日期">
          <el-date-picker
            v-model="rentGenerateForm.dueDate"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="请选择应缴日期"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="rentGenerateDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submittingRentGenerate" @click="submitRentGenerate">
          确认生成
        </el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="paymentDialogVisible" title="收款登记" width="420px">
      <el-form label-position="top">
        <el-form-item label="当前账单">
          <div class="form-summary">
            <div>{{ currentReceivable?.tenantName }} / {{ currentReceivable?.roomNo }} / {{ receivableTypeLabel(currentReceivable?.itemType || "") }}</div>
            <div>剩余应缴：{{ currentReceivable?.remainingAmount }}</div>
          </div>
        </el-form-item>
        <el-form-item label="收款金额">
          <el-input v-model="paymentForm.payAmount" placeholder="请输入收款金额" />
        </el-form-item>
        <el-form-item label="收款方式">
          <el-select v-model="paymentForm.payMethod" style="width: 100%">
            <el-option label="微信转账" value="WECHAT_TRANSFER" />
            <el-option label="现金" value="CASH" />
            <el-option label="银行转账" value="BANK_TRANSFER" />
            <el-option label="其他" value="OTHER" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="paymentForm.remark" type="textarea" :rows="3" placeholder="可选备注" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="paymentDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submittingPayment" @click="submitPayment">确认登记</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="paymentHistoryVisible" title="收款记录" width="760px">
      <el-table v-loading="paymentHistoryLoading" :data="paymentRows" style="width: 100%">
        <el-table-column prop="payDate" label="收款时间" min-width="180" />
        <el-table-column prop="payAmount" label="收款金额" width="100" />
        <el-table-column prop="payMethod" label="收款方式" width="140" />
        <el-table-column prop="remark" label="备注" min-width="160" />
        <el-table-column label="操作" width="100">
          <template #default="{ row }">
            <el-button link type="danger" @click="handleDeletePayment(row.id)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>
  </section>
</template>

<script setup lang="ts">
import "@/styles/ep-manage.css";
import { computed, onMounted, reactive, ref } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import { createPayment, deletePayment } from "@/api/payment";
import {
  createReceivable,
  generateRentReceivables,
  getAdminReceivables,
  getReceivablePayments,
  updateReceivable,
  voidReceivable,
  type PaymentRecord,
  type ReceivableItem,
} from "@/api/receivable";
import { getAdminLeases, type LeaseItem } from "@/api/lease";
import { leaseStatusLabel, receivableStatusLabel, receivableStatusTagType, receivableTypeLabel } from "@/utils/rentalLabels";

const loading = ref(false);
const rows = ref<ReceivableItem[]>([]);
const leaseOptions = ref<LeaseItem[]>([]);
const paymentRows = ref<PaymentRecord[]>([]);

const currentReceivable = ref<ReceivableItem | null>(null);
const editingReceivable = ref<ReceivableItem | null>(null);

const receivableDialogVisible = ref(false);
const rentGenerateDialogVisible = ref(false);
const paymentDialogVisible = ref(false);
const paymentHistoryVisible = ref(false);

const paymentHistoryLoading = ref(false);
const submittingPayment = ref(false);
const submittingReceivable = ref(false);
const submittingRentGenerate = ref(false);

const filters = reactive({
  itemType: "",
  status: "",
  overdue: "",
  includeHistory: false,
});

const unpaidCount = computed(() => rows.value.filter((item) => item.status !== "PAID").length);
const overdueCount = computed(() => rows.value.filter((item) => item.isOverdue).length);
const remainingAmountTotal = computed(() =>
  rows.value
    .reduce((sum, item) => sum + (Number(item.remainingAmount) || 0), 0)
    .toFixed(0),
);

const receivableForm = reactive({
  leaseId: undefined as number | undefined,
  itemType: "RENT",
  periodStartDate: "",
  periodEndDate: "",
  dueDate: "",
  amountDue: "",
  remark: "",
});

const rentGenerateForm = reactive({
  leaseIds: [] as number[],
  periodStartDate: "",
  periodEndDate: "",
  dueDate: "",
});

const paymentForm = reactive({
  payAmount: "",
  payMethod: "WECHAT_TRANSFER",
  remark: "",
});

const selectedLease = computed(() => leaseOptions.value.find((item) => item.id === receivableForm.leaseId) ?? null);

onMounted(async () => {
  await Promise.all([loadReceivables(), loadLeaseOptions()]);
});

async function loadReceivables() {
  loading.value = true;
  try {
    const response = await getAdminReceivables({
      pageSize: 500,
      ...(filters.itemType ? { itemType: filters.itemType } : {}),
      ...(filters.status ? { status: filters.status } : {}),
      ...(filters.overdue ? { isOverdue: filters.overdue === "true" } : {}),
      includeHistory: filters.includeHistory,
    });
    rows.value = response.data.list;
  } catch (error: unknown) {
    ElMessage.error(extractMessage(error, "获取应收项失败"));
  } finally {
    loading.value = false;
  }
}

async function loadLeaseOptions() {
  try {
    const response = await getAdminLeases({ pageSize: 500, history: false });
    leaseOptions.value = response.data.list;
  } catch (error: unknown) {
    ElMessage.error(extractMessage(error, "获取租约列表失败"));
  }
}

function resetReceivableForm() {
  receivableForm.leaseId = undefined;
  receivableForm.itemType = "RENT";
  receivableForm.periodStartDate = "";
  receivableForm.periodEndDate = "";
  receivableForm.dueDate = "";
  receivableForm.amountDue = "";
  receivableForm.remark = "";
}

function openReceivableDialog() {
  editingReceivable.value = null;
  resetReceivableForm();
  receivableDialogVisible.value = true;
}

function openEditDialog(row: ReceivableItem) {
  editingReceivable.value = row;
  receivableForm.leaseId = row.leaseId;
  receivableForm.itemType = row.itemType;
  receivableForm.periodStartDate = row.periodStartDate;
  receivableForm.periodEndDate = row.periodEndDate;
  receivableForm.dueDate = row.dueDate;
  receivableForm.amountDue = row.amountDue;
  receivableForm.remark = row.remark ?? "";
  receivableDialogVisible.value = true;
}

async function submitReceivable() {
  if (!receivableForm.dueDate) {
    ElMessage.warning("请选择应缴日期");
    return;
  }

  submittingReceivable.value = true;
  try {
    if (editingReceivable.value) {
      await updateReceivable(editingReceivable.value.id, {
        dueDate: receivableForm.dueDate,
        remark: receivableForm.remark,
      });
      ElMessage.success("应收项更新成功");
    } else {
      if (!selectedLease.value) {
        ElMessage.warning("请选择租约");
        return;
      }
      if (!receivableForm.periodStartDate || !receivableForm.periodEndDate || !receivableForm.amountDue) {
        ElMessage.warning("请填写完整的应收信息");
        return;
      }
      await createReceivable({
        leaseId: selectedLease.value.id,
        tenantId: selectedLease.value.tenantId,
        roomId: selectedLease.value.roomId,
        itemType: receivableForm.itemType,
        periodStartDate: receivableForm.periodStartDate,
        periodEndDate: receivableForm.periodEndDate,
        dueDate: receivableForm.dueDate,
        amountDue: Number(receivableForm.amountDue),
        ...(receivableForm.remark ? { remark: receivableForm.remark } : {}),
      });
      ElMessage.success("应收项创建成功");
    }

    receivableDialogVisible.value = false;
    await loadReceivables();
  } catch (error: unknown) {
    ElMessage.error(extractMessage(error, editingReceivable.value ? "更新应收项失败" : "创建应收项失败"));
  } finally {
    submittingReceivable.value = false;
  }
}

function openRentGenerateDialog() {
  rentGenerateForm.leaseIds = [];
  rentGenerateForm.periodStartDate = "";
  rentGenerateForm.periodEndDate = "";
  rentGenerateForm.dueDate = "";
  rentGenerateDialogVisible.value = true;
}

async function submitRentGenerate() {
  if (rentGenerateForm.leaseIds.length === 0) {
    ElMessage.warning("请选择至少一个租约");
    return;
  }
  if (!rentGenerateForm.periodStartDate || !rentGenerateForm.periodEndDate || !rentGenerateForm.dueDate) {
    ElMessage.warning("请填写完整的生成条件");
    return;
  }

  submittingRentGenerate.value = true;
  try {
    await generateRentReceivables({
      leaseIds: rentGenerateForm.leaseIds,
      periodStartDate: rentGenerateForm.periodStartDate,
      periodEndDate: rentGenerateForm.periodEndDate,
      dueDate: rentGenerateForm.dueDate,
    });
    ElMessage.success(`成功生成 ${rentGenerateForm.leaseIds.length} 条租金账单`);
    rentGenerateDialogVisible.value = false;
    await loadReceivables();
  } catch (error: unknown) {
    ElMessage.error(extractMessage(error, "生成租金应收项失败"));
  } finally {
    submittingRentGenerate.value = false;
  }
}

function openPaymentDialog(row: ReceivableItem) {
  currentReceivable.value = row;
  paymentForm.payAmount = row.remainingAmount;
  paymentForm.payMethod = "WECHAT_TRANSFER";
  paymentForm.remark = "";
  paymentDialogVisible.value = true;
}

async function submitPayment() {
  if (!currentReceivable.value) {
    return;
  }
  if (!paymentForm.payAmount) {
    ElMessage.warning("请输入收款金额");
    return;
  }

  submittingPayment.value = true;
  try {
    await createPayment({
      receivableItemId: currentReceivable.value.id,
      payAmount: Number(paymentForm.payAmount),
      payMethod: paymentForm.payMethod,
      remark: paymentForm.remark,
    });
    ElMessage.success("收款登记成功");
    paymentDialogVisible.value = false;
    await loadReceivables();
  } catch (error: unknown) {
    ElMessage.error(extractMessage(error, "收款登记失败"));
  } finally {
    submittingPayment.value = false;
  }
}

async function openPaymentHistory(row: ReceivableItem) {
  currentReceivable.value = row;
  paymentHistoryVisible.value = true;
  paymentHistoryLoading.value = true;
  try {
    const response = await getReceivablePayments(row.id);
    paymentRows.value = response.data;
  } catch (error: unknown) {
    ElMessage.error(extractMessage(error, "获取收款记录失败"));
  } finally {
    paymentHistoryLoading.value = false;
  }
}

async function handleDeletePayment(paymentId: number) {
  if (!currentReceivable.value) {
    return;
  }
  try {
    await ElMessageBox.confirm("删除该收款记录后会重新回算账单状态，确认继续吗？", "删除确认", {
      type: "warning",
    });
    await deletePayment(paymentId);
    ElMessage.success("收款记录已删除");
    await Promise.all([openPaymentHistory(currentReceivable.value), loadReceivables()]);
  } catch (error: unknown) {
    if (error === "cancel" || error === "close") {
      return;
    }
    ElMessage.error(extractMessage(error, "删除收款记录失败"));
  }
}

async function handleVoidReceivable(row: ReceivableItem) {
  try {
    await ElMessageBox.confirm("确认作废该应收项吗？", "作废确认", {
      type: "warning",
    });
    await voidReceivable(row.id, "手动作废");
    ElMessage.success("应收项已作废");
    await loadReceivables();
  } catch (error: unknown) {
    if (error === "cancel" || error === "close") {
      return;
    }
    ElMessage.error(extractMessage(error, "作废应收项失败"));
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
.receivable-page {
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
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
  min-width: 520px;
}

.stat-card {
  display: flex;
  flex-direction: column;
  justify-content: center;
  padding: 18px;
  border-radius: 22px;
  background: rgba(255, 255, 255, 0.72);
  border: 1px solid rgba(148, 163, 184, 0.16);
}

.stat-card.warm {
  background: linear-gradient(145deg, rgba(255, 247, 237, 0.92), rgba(255, 237, 213, 0.82));
}

.stat-card.danger {
  background: linear-gradient(145deg, rgba(255, 241, 242, 0.92), rgba(254, 226, 226, 0.82));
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

.page-header,
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16px;
  flex-wrap: wrap;
}

.page-header h2 {
  margin: 0 0 8px;
}

.page-header p,
.table-secondary {
  color: var(--ink-soft);
}

.header-actions,
.toolbar {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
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

.inline-tag {
  margin-left: 8px;
}

.action-links {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 8px;
}

.form-summary {
  border-radius: 16px;
  padding: 14px 16px;
  background: rgba(248, 250, 252, 0.9);
  line-height: 1.8;
  color: #334155;
}

@media (max-width: 1180px) {
  .hero-panel,
  .hero-stats {
    grid-template-columns: 1fr;
    flex-direction: column;
  }

  .hero-stats {
    min-width: 0;
  }
}

@media (max-width: 768px) {
  .form-grid {
    grid-template-columns: 1fr;
  }
}
</style>
