<template>
  <section class="dashboard-page">
    <section class="summary-hero">
      <div class="summary-copy">
        <div class="summary-kicker">经营概览</div>
        <h2>经营概览</h2>
        <p>查看房态、回款、逾期和到期租约。</p>
      </div>
      <div class="summary-actions">
        <div class="hero-stat">
          <span>出租率</span>
          <strong>{{ occupancyRate }}</strong>
        </div>
        <div class="hero-stat">
          <span>本月回款率</span>
          <strong>{{ collectionRate }}</strong>
        </div>
        <el-button :loading="loading" @click="loadDashboard">刷新数据</el-button>
      </div>
    </section>

    <div class="metric-grid primary-grid">
      <article class="metric-card">
        <span class="metric-label">房间总数</span>
        <strong>{{ overview?.roomTotalCount ?? 0 }}</strong>
        <small>当前房间总数</small>
      </article>
      <article class="metric-card warm">
        <span class="metric-label">空置房间</span>
        <strong>{{ overview?.vacantRoomCount ?? 0 }}</strong>
        <small>当前空置房间数</small>
      </article>
      <article class="metric-card">
        <span class="metric-label">预订中</span>
        <strong>{{ overview?.reservedRoomCount ?? 0 }}</strong>
        <small>已预订未入住的房间</small>
      </article>
      <article class="metric-card success">
        <span class="metric-label">在租房间</span>
        <strong>{{ overview?.occupiedRoomCount ?? 0 }}</strong>
        <small>当前在租房间数</small>
      </article>
    </div>

    <div class="metric-grid finance-grid">
      <article class="metric-card">
        <span class="metric-label">本月应收</span>
        <strong>{{ overview?.currentMonthAmountDue ?? "0" }}</strong>
        <small>本月应收金额</small>
      </article>
      <article class="metric-card success">
        <span class="metric-label">本月已收</span>
        <strong>{{ overview?.currentMonthAmountPaid ?? "0" }}</strong>
        <small>本月已收金额</small>
      </article>
      <article class="metric-card danger">
        <span class="metric-label">本月未收</span>
        <strong>{{ overview?.currentMonthAmountUnpaid ?? "0" }}</strong>
        <small>本月未收金额</small>
      </article>
      <article class="metric-card danger-soft">
        <span class="metric-label">逾期笔数</span>
        <strong>{{ overview?.overdueReceivableCount ?? 0 }}</strong>
        <small>当前逾期账单数</small>
      </article>
      <article class="metric-card">
        <span class="metric-label">30 天内到期</span>
        <strong>{{ overview?.expiringLeaseCount ?? 0 }}</strong>
        <small>30 天内到期的租约</small>
      </article>
    </div>

    <div class="dashboard-grid">
      <section class="page-card data-card">
        <div class="section-header">
          <div>
            <h3>逾期应收</h3>
            <p>按应缴日期排序。</p>
          </div>
          <div class="section-badge">逾期</div>
        </div>
        <el-table v-loading="loading" :data="overdueRows" style="width: 100%">
          <el-table-column label="账单" min-width="230">
            <template #default="{ row }">
              <div class="table-summary">
                <div class="table-primary">{{ row.propertyName }} / {{ row.roomNo }}</div>
                <div class="table-secondary">{{ row.tenantName }} / {{ receivableTypeLabel(row.itemType) }}</div>
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="dueDate" label="应缴日期" width="120" />
          <el-table-column prop="remainingAmount" label="剩余金额" width="110" />
          <el-table-column prop="status" label="状态" width="110">
            <template #default="{ row }">
              <el-tag :type="receivableStatusTagType(row.status)">{{ receivableStatusLabel(row.status) }}</el-tag>
            </template>
          </el-table-column>
        </el-table>
      </section>

      <section class="page-card data-card">
        <div class="section-header">
          <div>
            <h3>即将到期租约</h3>
            <p>查看近期到期的租约。</p>
          </div>
          <el-select v-model="expiringDays" class="days-select" @change="loadExpiringLeases">
            <el-option label="7 天内" :value="7" />
            <el-option label="15 天内" :value="15" />
            <el-option label="30 天内" :value="30" />
          </el-select>
        </div>
        <el-table v-loading="loading" :data="expiringRows" style="width: 100%">
          <el-table-column label="租约" min-width="250">
            <template #default="{ row }">
              <div class="table-summary">
                <div class="table-primary">{{ row.propertyName }} / {{ row.roomNo }}</div>
                <div class="table-secondary">{{ row.tenantName }} / {{ row.tenantPhone || "未留手机号" }}</div>
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="leaseEndDate" label="到期日期" width="120" />
          <el-table-column prop="status" label="状态" width="110">
            <template #default="{ row }">
              <el-tag :type="leaseStatusTagType(row.status)">{{ leaseStatusLabel(row.status) }}</el-tag>
            </template>
          </el-table-column>
        </el-table>
      </section>
    </div>
  </section>
</template>

<script setup lang="ts">
import "@/styles/ep-manage.css";
import { computed, onMounted, ref } from "vue";
import { ElMessage } from "element-plus";
import { getDashboardOverview, getExpiringLeases, getOverdueReceivables, type DashboardOverview } from "@/api/dashboard";
import type { LeaseItem } from "@/api/lease";
import type { ReceivableItem } from "@/api/receivable";
import {
  leaseStatusLabel,
  leaseStatusTagType,
  receivableStatusLabel,
  receivableStatusTagType,
  receivableTypeLabel,
} from "@/utils/rentalLabels";

const loading = ref(false);
const expiringDays = ref(30);
const overview = ref<DashboardOverview | null>(null);
const overdueRows = ref<ReceivableItem[]>([]);
const expiringRows = ref<LeaseItem[]>([]);

const occupancyRate = computed(() => {
  const total = overview.value?.roomTotalCount ?? 0;
  const occupied = overview.value?.occupiedRoomCount ?? 0;
  if (total <= 0) {
    return "0%";
  }
  return `${Math.round((occupied / total) * 100)}%`;
});

const collectionRate = computed(() => {
  const amountDue = Number(overview.value?.currentMonthAmountDue ?? 0);
  const amountPaid = Number(overview.value?.currentMonthAmountPaid ?? 0);
  if (!amountDue || Number.isNaN(amountDue) || Number.isNaN(amountPaid)) {
    return "0%";
  }
  return `${Math.round((amountPaid / amountDue) * 100)}%`;
});

onMounted(async () => {
  await loadDashboard();
});

async function loadDashboard() {
  loading.value = true;
  try {
    const [overviewResponse, overdueResponse, expiringResponse] = await Promise.all([
      getDashboardOverview(),
      getOverdueReceivables(),
      getExpiringLeases(expiringDays.value),
    ]);
    overview.value = overviewResponse.data;
    overdueRows.value = overdueResponse.data;
    expiringRows.value = expiringResponse.data;
  } catch (error: unknown) {
    ElMessage.error(extractMessage(error, "获取仪表盘数据失败"));
  } finally {
    loading.value = false;
  }
}

async function loadExpiringLeases() {
  loading.value = true;
  try {
    const response = await getExpiringLeases(expiringDays.value);
    expiringRows.value = response.data;
  } catch (error: unknown) {
    ElMessage.error(extractMessage(error, "获取到期租约失败"));
  } finally {
    loading.value = false;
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
.dashboard-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.summary-hero {
  display: flex;
  justify-content: space-between;
  gap: 24px;
  align-items: stretch;
  padding: 28px;
  border-radius: 30px;
  border: 1px solid rgba(148, 163, 184, 0.14);
  background:
    radial-gradient(circle at top left, rgba(214, 160, 75, 0.18), transparent 24%),
    linear-gradient(145deg, rgba(255, 255, 255, 0.86), rgba(255, 255, 255, 0.7));
  box-shadow: 0 18px 46px rgba(32, 43, 58, 0.08);
}

.summary-copy {
  max-width: 720px;
}

.summary-kicker {
  color: #8a683b;
  font-size: 13px;
  font-weight: 800;
  letter-spacing: 0.12em;
  text-transform: uppercase;
}

.summary-copy h2 {
  margin: 18px 0 14px;
  font-size: clamp(30px, 4vw, 48px);
  line-height: 1.12;
}

.summary-copy p {
  margin: 0;
  color: var(--ink-soft);
  line-height: 1.9;
}

.summary-actions {
  display: flex;
  align-items: stretch;
  gap: 14px;
  min-width: 360px;
}

.hero-stat {
  display: flex;
  flex-direction: column;
  justify-content: center;
  flex: 1;
  padding: 20px;
  border-radius: 22px;
  background: rgba(255, 255, 255, 0.72);
  border: 1px solid rgba(148, 163, 184, 0.16);
}

.hero-stat span {
  color: var(--ink-soft);
  font-size: 13px;
}

.hero-stat strong {
  margin-top: 10px;
  color: var(--ink-strong);
  font-size: 30px;
}

.metric-grid {
  display: grid;
  gap: 16px;
}

.primary-grid {
  grid-template-columns: repeat(4, minmax(0, 1fr));
}

.finance-grid {
  grid-template-columns: repeat(5, minmax(0, 1fr));
}

.metric-card {
  display: flex;
  flex-direction: column;
  gap: 10px;
  border-radius: 24px;
  padding: 22px;
  background: rgba(255, 255, 255, 0.74);
  border: 1px solid rgba(148, 163, 184, 0.16);
  box-shadow: 0 14px 34px rgba(32, 43, 58, 0.08);
}

.metric-card.warm {
  background: linear-gradient(145deg, rgba(255, 247, 237, 0.94), rgba(255, 237, 213, 0.84));
}

.metric-card.success {
  background: linear-gradient(145deg, rgba(236, 253, 245, 0.94), rgba(209, 250, 229, 0.84));
}

.metric-card.danger {
  background: linear-gradient(145deg, rgba(255, 241, 242, 0.94), rgba(254, 226, 226, 0.84));
}

.metric-card.danger-soft {
  background: linear-gradient(145deg, rgba(255, 247, 237, 0.94), rgba(254, 215, 170, 0.78));
}

.metric-label {
  color: var(--ink-soft);
  font-size: 14px;
}

.metric-card strong {
  color: var(--ink-strong);
  font-size: 30px;
}

.metric-card small {
  color: var(--ink-soft);
  line-height: 1.7;
}

.dashboard-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 20px;
}

.data-card {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16px;
}

.section-header h3 {
  margin: 0 0 8px;
}

.section-header p {
  margin: 0;
  color: var(--ink-soft);
}

.section-badge {
  border-radius: 999px;
  padding: 8px 12px;
  background: rgba(194, 65, 12, 0.12);
  color: #c2410c;
  font-size: 13px;
  font-weight: 800;
}

.days-select {
  width: 120px;
}

.table-summary {
  display: flex;
  flex-direction: column;
  gap: 4px;
  line-height: 1.6;
}

.table-primary {
  color: var(--ink-strong);
  font-weight: 800;
}

.table-secondary {
  color: var(--ink-soft);
}

@media (max-width: 1260px) {
  .finance-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (max-width: 980px) {
  .summary-hero,
  .summary-actions,
  .dashboard-grid,
  .primary-grid,
  .finance-grid {
    grid-template-columns: 1fr;
  }

  .summary-hero,
  .summary-actions {
    flex-direction: column;
  }

  .summary-actions {
    min-width: 0;
  }
}
</style>
