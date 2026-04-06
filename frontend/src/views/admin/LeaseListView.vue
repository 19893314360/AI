<template>
  <section class="lease-page">
    <section class="hero-panel">
      <div>
        <div class="hero-kicker">租约管理</div>
        <h2>{{ pageTitle }}</h2>
        <p>{{ pageDescription }}</p>
      </div>
      <div class="hero-stats">
        <article class="stat-card">
          <span>{{ activeTab === "current" ? "当前租约" : "历史租约" }}</span>
          <strong>{{ rows.length }}</strong>
        </article>
        <article class="stat-card warm">
          <span>生效中</span>
          <strong>{{ activeLeaseCount }}</strong>
        </article>
        <article class="stat-card">
          <span>待生效</span>
          <strong>{{ pendingLeaseCount }}</strong>
        </article>
        <el-button v-if="activeTab === 'current'" type="primary" @click="openLeaseDialog()">新增租约</el-button>
      </div>
    </section>

    <section class="page-card table-card">
      <div class="section-head">
        <el-tabs v-model="activeTab" @tab-change="handleTabChange">
          <el-tab-pane label="当前租约" name="current" />
          <el-tab-pane label="历史租约" name="history" />
        </el-tabs>
        <div class="head-hint">
          {{ activeTab === "current" ? "可新增、编辑和办理退租结算" : "历史租约仅支持查询和删除" }}
        </div>
      </div>

      <el-table v-loading="loading" :data="rows" style="width: 100%">
        <el-table-column label="租约信息" min-width="300">
          <template #default="{ row }">
            <div class="table-summary">
              <div class="table-primary">{{ row.propertyName }} / {{ row.roomNo }}</div>
              <div class="table-secondary">
                {{ row.tenantName }}
                <span v-if="row.tenantUsername">/ {{ row.tenantUsername }}</span>
                <span v-if="row.tenantPhone">/ {{ row.tenantPhone }}</span>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="租期" min-width="220">
          <template #default="{ row }">
            <div class="table-summary">
              <div class="table-primary">{{ row.leaseStartDate }} ~ {{ row.leaseEndDate }}</div>
              <div class="table-secondary">退租：{{ row.checkoutDate || "-" }}</div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="计费" min-width="220">
          <template #default="{ row }">
            <div class="table-summary">
              <div class="table-primary">{{ rentModeLabel(row.agreedRentMode) }} / {{ row.agreedRentAmount }}</div>
              <div class="table-secondary">押金：{{ row.depositAmount || "0" }} / 缴费日：{{ row.rentDueDay || "-" }}</div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="120">
          <template #default="{ row }">
            <el-tag :type="leaseStatusTagType(row.status)">{{ leaseStatusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="180" show-overflow-tooltip />
        <el-table-column label="操作" min-width="220">
          <template #default="{ row }">
            <div class="action-links">
              <template v-if="activeTab === 'current'">
                <el-button link type="primary" @click="openLeaseDialog(row)">编辑</el-button>
                <el-button link type="warning" @click="openCheckoutDialog(row)" :disabled="row.status !== 'ACTIVE'">
                  退租结算
                </el-button>
              </template>
              <el-button link type="danger" @click="removeLease(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </section>

    <el-dialog v-model="leaseDialogVisible" :title="editingLeaseId ? '编辑租约' : '新增租约'" width="560px">
      <el-form label-position="top">
        <el-form-item label="房间">
          <el-select
            v-model="leaseForm.roomId"
            filterable
            :disabled="isEditingLease"
            :placeholder="isEditingLease ? '租约创建后房间不可修改' : '请选择房间'"
            style="width: 100%"
          >
            <el-option
              v-for="room in roomOptions"
              :key="room.id"
              :label="`${room.propertyName} / ${room.roomNo} / ${room.roomType}`"
              :value="room.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item v-if="isAdmin" label="租客">
          <el-select
            v-model="leaseForm.tenantId"
            filterable
            :disabled="isEditingLease"
            :placeholder="isEditingLease ? '租约创建后租客不可修改' : '请选择租客'"
            style="width: 100%"
          >
            <el-option
              v-for="tenant in tenantOptions"
              :key="tenant.id"
              :label="tenant.username ? `${tenant.name} / ${tenant.username}` : tenant.name"
              :value="tenant.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item v-else label="租客账号">
          <div class="tenant-search-row">
            <el-input
              v-model="tenantLookupForm.username"
              :readonly="isEditingLease"
              :placeholder="isEditingLease ? '租约创建后租客不可修改' : '请输入已注册租客账号'"
            />
            <el-button :loading="tenantLookupLoading" :disabled="isEditingLease" @click="searchTenantByUsername">查询租客</el-button>
          </div>
          <div class="field-tip">
            {{ isEditingLease ? "编辑时仅可调整租期、金额、缴费日和备注。" : "请输入已注册的租客账号进行绑定。" }}
          </div>
        </el-form-item>
        <el-alert
          v-if="isEditingLease"
          type="info"
          :closable="false"
          class="immutable-alert"
          title="租约创建后不允许在编辑页直接更换房间或租客，如需调整请删除后重建。"
        />
        <el-form-item label="当前选择">
          <div class="form-summary">
            <div>房屋：{{ selectedRoom?.propertyName || "-" }}</div>
            <div>房间：{{ selectedRoom?.roomNo || "-" }}</div>
            <div>
              租客：{{ selectedTenant?.name || "-" }}
              <span v-if="selectedTenant?.username">/ {{ selectedTenant.username }}</span>
            </div>
          </div>
        </el-form-item>
        <div class="form-grid">
          <el-form-item label="起租日期">
            <el-date-picker
              v-model="leaseForm.leaseStartDate"
              type="date"
              value-format="YYYY-MM-DD"
              placeholder="请选择起租日期"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="到期日期">
            <el-date-picker
              v-model="leaseForm.leaseEndDate"
              type="date"
              value-format="YYYY-MM-DD"
              placeholder="请选择到期日期"
              style="width: 100%"
            />
          </el-form-item>
        </div>
        <div class="form-grid">
          <el-form-item label="计费方式">
            <el-select v-model="leaseForm.agreedRentMode" style="width: 100%">
              <el-option label="年租" value="YEAR" />
              <el-option label="月租" value="MONTH" />
              <el-option label="日租" value="DAY" />
            </el-select>
          </el-form-item>
          <el-form-item label="成交价">
            <el-input v-model="leaseForm.agreedRentAmount" placeholder="请输入成交价" />
          </el-form-item>
        </div>
        <div class="form-grid">
          <el-form-item label="押金">
            <el-input v-model="leaseForm.depositAmount" placeholder="默认 0" />
          </el-form-item>
          <el-form-item label="常规缴费日">
            <el-input-number v-model="leaseForm.rentDueDay" :min="1" :max="31" style="width: 100%" />
          </el-form-item>
        </div>
        <el-form-item label="租约状态">
          <el-select v-model="leaseForm.status" style="width: 100%">
            <el-option label="待生效" value="PENDING" />
            <el-option label="生效中" value="ACTIVE" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="leaseForm.remark" type="textarea" :rows="3" placeholder="可选备注" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="leaseDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submittingLease" @click="submitLease">
          {{ editingLeaseId ? "保存修改" : "创建租约" }}
        </el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="checkoutDialogVisible" title="退租结算" width="520px">
      <el-form label-position="top">
        <el-form-item label="租约信息">
          <div class="checkout-summary">
            <div>{{ currentLease?.propertyName }} / {{ currentLease?.roomNo }} / {{ currentLease?.tenantName }}</div>
            <div>租期：{{ currentLease?.leaseStartDate }} ~ {{ currentLease?.leaseEndDate }}</div>
            <div>计费：{{ rentModeLabel(currentLease?.agreedRentMode || "") }} / {{ currentLease?.agreedRentAmount }}</div>
          </div>
        </el-form-item>
        <el-form-item label="退租日期">
          <el-date-picker
            v-model="checkoutForm.checkoutDate"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="请选择退租日期"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="押金扣减">
          <el-input v-model="checkoutForm.depositDeductAmount" placeholder="默认 0" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="checkoutForm.remark" type="textarea" :rows="3" placeholder="例如：正常退租" />
        </el-form-item>
      </el-form>

      <div v-if="checkoutPreview" class="preview-card">
        <div class="preview-title">结算预览</div>
        <div class="preview-grid">
          <div>实际入住天数：{{ checkoutPreview.actualStayDays }}</div>
          <div>租金结算：{{ checkoutPreview.rentAmount }}</div>
          <div>水费结算：{{ checkoutPreview.waterAmount }}</div>
          <div>电费结算：{{ checkoutPreview.electricAmount }}</div>
          <div>押金：{{ checkoutPreview.depositAmount }}</div>
          <div>押金扣减：{{ checkoutPreview.depositDeductAmount }}</div>
        </div>
        <div class="preview-final">最终应结金额：{{ checkoutPreview.finalAmount }}</div>
      </div>

      <template #footer>
        <el-button @click="checkoutDialogVisible = false">取消</el-button>
        <el-button :loading="previewLoading" @click="loadCheckoutPreview">预览结算</el-button>
        <el-button type="primary" :loading="confirmLoading" :disabled="!checkoutPreview" @click="submitCheckoutConfirm">
          确认退租
        </el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup lang="ts">
import "@/styles/ep-manage.css";
import { computed, onMounted, reactive, ref, watch } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import {
  confirmLeaseCheckout,
  createLease,
  deleteLease,
  getAdminLeases,
  previewLeaseCheckout,
  updateLease,
  type LeaseCheckoutPreview,
  type LeaseItem,
} from "@/api/lease";
import { getAdminRooms, type AdminRoomItem } from "@/api/room";
import { getAdminTenantOptions, searchRegisteredTenantByUsername, type TenantOption } from "@/api/tenant";
import { useAuthStore } from "@/stores/auth";
import { leaseStatusLabel, leaseStatusTagType } from "@/utils/rentalLabels";

const authStore = useAuthStore();
const loading = ref(false);
const rows = ref<LeaseItem[]>([]);
const roomOptions = ref<AdminRoomItem[]>([]);
const tenantOptions = ref<TenantOption[]>([]);

const activeTab = ref<"current" | "history">("current");
const leaseDialogVisible = ref(false);
const checkoutDialogVisible = ref(false);
const previewLoading = ref(false);
const confirmLoading = ref(false);
const submittingLease = ref(false);
const tenantLookupLoading = ref(false);
const editingLeaseId = ref<number | null>(null);

const currentLease = ref<LeaseItem | null>(null);
const checkoutPreview = ref<LeaseCheckoutPreview | null>(null);
const landlordTenant = ref<TenantOption | null>(null);

const isAdmin = computed(() => authStore.user?.role === "ADMIN");
const isLandlord = computed(() => authStore.user?.role === "LANDLORD");
const isEditingLease = computed(() => editingLeaseId.value !== null);
const activeLeaseCount = computed(() => rows.value.filter((item) => item.status === "ACTIVE").length);
const pendingLeaseCount = computed(() => rows.value.filter((item) => item.status === "PENDING").length);
const pageTitle = computed(() => (isLandlord.value ? "我的租约" : "租约管理"));
  const pageDescription = computed(() => {
  if (activeTab.value === "history") {
    return "查看历史租约记录。";
  }
  return isLandlord.value
    ? "维护房间租约并绑定租客账号。"
    : "维护当前租约并处理退租结算。";
});

const leaseForm = reactive({
  roomId: undefined as number | undefined,
  tenantId: undefined as number | undefined,
  leaseStartDate: "",
  leaseEndDate: "",
  agreedRentMode: "MONTH",
  agreedRentAmount: "",
  depositAmount: "0",
  rentDueDay: undefined as number | undefined,
  status: "ACTIVE",
  remark: "",
});

const tenantLookupForm = reactive({
  username: "",
});

const checkoutForm = reactive({
  checkoutDate: "",
  depositDeductAmount: "0",
  remark: "",
});

const selectedRoom = computed(() => roomOptions.value.find((item) => item.id === leaseForm.roomId) ?? null);
const selectedTenant = computed(() => {
  if (isAdmin.value) {
    return tenantOptions.value.find((item) => item.id === leaseForm.tenantId) ?? null;
  }
  if (landlordTenant.value?.id === leaseForm.tenantId) {
    return landlordTenant.value;
  }
  return null;
});

onMounted(async () => {
  const tasks: Array<Promise<unknown>> = [loadLeases(), loadRoomOptions()];
  if (isAdmin.value) {
    tasks.push(loadTenantOptions());
  }
  await Promise.all(tasks);
});

watch(
  () => tenantLookupForm.username,
  (username) => {
    if (!isLandlord.value || !landlordTenant.value) {
      return;
    }
    if (username.trim() !== landlordTenant.value.username) {
      landlordTenant.value = null;
      leaseForm.tenantId = undefined;
    }
  },
);

async function handleTabChange() {
  await loadLeases();
}

async function loadLeases() {
  loading.value = true;
  try {
    const response = await getAdminLeases({
      pageSize: 500,
      history: activeTab.value === "history",
    });
    rows.value = response.data.list;
  } catch (error: unknown) {
    ElMessage.error(extractMessage(error, "获取租约列表失败"));
  } finally {
    loading.value = false;
  }
}

async function loadRoomOptions() {
  try {
    const response = await getAdminRooms({ pageSize: 500 });
    roomOptions.value = response.data.list;
  } catch (error: unknown) {
    ElMessage.error(extractMessage(error, "获取房间列表失败"));
  }
}

async function loadTenantOptions() {
  if (!isAdmin.value) {
    return;
  }
  try {
    const response = await getAdminTenantOptions();
    tenantOptions.value = response.data;
  } catch (error: unknown) {
    ElMessage.error(extractMessage(error, "获取租客列表失败"));
  }
}

function openLeaseDialog(row?: LeaseItem) {
  editingLeaseId.value = row?.id ?? null;
  leaseForm.roomId = row?.roomId;
  leaseForm.tenantId = row?.tenantId;
  leaseForm.leaseStartDate = row?.leaseStartDate ?? "";
  leaseForm.leaseEndDate = row?.leaseEndDate ?? "";
  leaseForm.agreedRentMode = row?.agreedRentMode ?? "MONTH";
  leaseForm.agreedRentAmount = row?.agreedRentAmount ?? "";
  leaseForm.depositAmount = row?.depositAmount || "0";
  leaseForm.rentDueDay = row?.rentDueDay ?? undefined;
  leaseForm.status = row?.status === "PENDING" ? "PENDING" : "ACTIVE";
  leaseForm.remark = row?.remark ?? "";
  landlordTenant.value = row ? buildTenantOption(row) : null;
  tenantLookupForm.username = landlordTenant.value?.username ?? "";
  leaseDialogVisible.value = true;
}

function buildTenantOption(row: LeaseItem): TenantOption {
  return {
    id: row.tenantId,
    name: row.tenantName,
    username: row.tenantUsername || row.tenantName,
    phone: row.tenantPhone,
  };
}

async function searchTenantByUsername() {
  if (isEditingLease.value) {
    return;
  }
  if (!tenantLookupForm.username.trim()) {
    ElMessage.warning("请输入租客账号");
    return;
  }

  tenantLookupLoading.value = true;
  try {
    const response = await searchRegisteredTenantByUsername(tenantLookupForm.username.trim());
    landlordTenant.value = response.data;
    leaseForm.tenantId = response.data.id;
    tenantLookupForm.username = response.data.username;
    ElMessage.success("租客匹配成功");
  } catch (error: unknown) {
    landlordTenant.value = null;
    leaseForm.tenantId = undefined;
    ElMessage.error(extractMessage(error, "查询租客失败"));
  } finally {
    tenantLookupLoading.value = false;
  }
}

async function submitLease() {
  if (!leaseForm.roomId || !leaseForm.tenantId) {
    ElMessage.warning(isLandlord.value ? "请选择房间并按账号绑定已注册租客" : "请选择房间和租客");
    return;
  }
  if (!leaseForm.leaseStartDate || !leaseForm.leaseEndDate || !leaseForm.agreedRentAmount) {
    ElMessage.warning("请填写完整的租约信息");
    return;
  }

  submittingLease.value = true;
  try {
    const payload = {
      roomId: leaseForm.roomId,
      tenantId: leaseForm.tenantId,
      leaseStartDate: leaseForm.leaseStartDate,
      leaseEndDate: leaseForm.leaseEndDate,
      agreedRentMode: leaseForm.agreedRentMode,
      agreedRentAmount: Number(leaseForm.agreedRentAmount),
      ...(leaseForm.depositAmount ? { depositAmount: Number(leaseForm.depositAmount) } : {}),
      ...(leaseForm.rentDueDay ? { rentDueDay: leaseForm.rentDueDay } : {}),
      status: leaseForm.status,
      ...(leaseForm.remark ? { remark: leaseForm.remark } : {}),
    };

    if (editingLeaseId.value) {
      await updateLease(editingLeaseId.value, payload);
      ElMessage.success("租约更新成功");
    } else {
      await createLease(payload);
      ElMessage.success("租约创建成功");
    }

    leaseDialogVisible.value = false;
    await Promise.all([loadLeases(), loadRoomOptions()]);
  } catch (error: unknown) {
    ElMessage.error(extractMessage(error, editingLeaseId.value ? "更新租约失败" : "创建租约失败"));
  } finally {
    submittingLease.value = false;
  }
}

function openCheckoutDialog(lease: LeaseItem) {
  currentLease.value = lease;
  checkoutPreview.value = null;
  checkoutForm.checkoutDate = lease.checkoutDate || lease.leaseEndDate || "";
  checkoutForm.depositDeductAmount = "0";
  checkoutForm.remark = "";
  checkoutDialogVisible.value = true;
}

async function loadCheckoutPreview() {
  if (!currentLease.value) {
    return;
  }
  if (!checkoutForm.checkoutDate) {
    ElMessage.warning("请选择退租日期");
    return;
  }

  previewLoading.value = true;
  try {
    const response = await previewLeaseCheckout(currentLease.value.id, {
      checkoutDate: checkoutForm.checkoutDate,
      depositDeductAmount: Number(normalizeAmount(checkoutForm.depositDeductAmount)),
    });
    checkoutPreview.value = { ...response.data, remark: checkoutForm.remark };
  } catch (error: unknown) {
    ElMessage.error(extractMessage(error, "租约操作失败"));
  } finally {
    previewLoading.value = false;
  }
}

async function submitCheckoutConfirm() {
  if (!currentLease.value) {
    return;
  }
  if (!checkoutPreview.value) {
    ElMessage.warning("请先预览结算结果");
    return;
  }

  confirmLoading.value = true;
  try {
    await confirmLeaseCheckout(currentLease.value.id, {
      checkoutDate: checkoutForm.checkoutDate,
      depositDeductAmount: Number(normalizeAmount(checkoutForm.depositDeductAmount)),
      remark: checkoutForm.remark,
    });
    ElMessage.success("退租结算已确认");
    checkoutDialogVisible.value = false;
    activeTab.value = "history";
    await Promise.all([loadLeases(), loadRoomOptions()]);
  } catch (error: unknown) {
    ElMessage.error(extractMessage(error, "租约操作失败"));
  } finally {
    confirmLoading.value = false;
  }
}

async function removeLease(row: LeaseItem) {
  try {
    await ElMessageBox.confirm(`确认删除租约 ${row.propertyName} / ${row.roomNo} / ${row.tenantName} 吗？`, "删除确认", {
      type: "warning",
    });
    await deleteLease(row.id);
    ElMessage.success("租约已删除");
    await Promise.all([loadLeases(), loadRoomOptions()]);
  } catch (error: unknown) {
    if (error === "cancel" || error === "close") {
      return;
    }
    ElMessage.error(extractMessage(error, "删除租约失败"));
  }
}

function rentModeLabel(mode: string) {
  const map: Record<string, string> = {
    YEAR: "年租",
    MONTH: "月租",
    DAY: "日租",
  };
  return map[mode] ?? mode;
}

function normalizeAmount(value: string) {
  const amount = Number(value || 0);
  if (Number.isNaN(amount)) {
    return "0";
  }
  return String(amount);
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
.lease-page {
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
  max-width: 700px;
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

.section-head {
  display: flex;
  justify-content: space-between;
  gap: 18px;
  align-items: center;
  flex-wrap: wrap;
}

.head-hint {
  color: var(--ink-soft);
  font-size: 14px;
}

.form-grid,
.preview-grid {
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

.table-secondary {
  color: var(--ink-soft);
}

.action-links {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 8px;
}

.tenant-search-row {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  gap: 12px;
  width: 100%;
}

.field-tip {
  margin-top: 8px;
  color: var(--ink-soft);
  font-size: 13px;
  line-height: 1.6;
}

.immutable-alert {
  margin-bottom: 18px;
}

.form-summary,
.checkout-summary {
  border-radius: 16px;
  padding: 14px 16px;
  background: rgba(248, 250, 252, 0.9);
  line-height: 1.8;
  color: #334155;
}

.preview-card {
  margin-top: 8px;
  border-radius: 18px;
  padding: 18px;
  background: linear-gradient(145deg, rgba(255, 247, 237, 0.9), rgba(255, 255, 255, 0.74));
}

.preview-title {
  margin-bottom: 12px;
  font-weight: 700;
  color: var(--ink-strong);
}

.preview-final {
  margin-top: 16px;
  font-size: 18px;
  font-weight: 800;
  color: #b45309;
}

@media (max-width: 1100px) {
  .hero-panel,
  .hero-stats {
    flex-direction: column;
  }

  .hero-stats {
    min-width: 0;
  }
}

@media (max-width: 768px) {
  .form-grid,
  .preview-grid,
  .tenant-search-row {
    grid-template-columns: 1fr;
  }

  .section-head {
    align-items: flex-start;
  }
}
</style>
