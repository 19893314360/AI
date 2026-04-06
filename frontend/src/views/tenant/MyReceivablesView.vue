<template>
  <section class="receivable-page">
    <section class="hero-panel">
      <div>
        <div class="hero-kicker">我的账单</div>
        <h2>账单总览</h2>
        <p>查看应缴金额、已缴金额和逾期情况。</p>
      </div>
      <div class="hero-stats">
        <article class="stat-card">
          <span>账单总数</span>
          <strong>{{ rows.length }}</strong>
        </article>
        <article class="stat-card warm">
          <span>未结清</span>
          <strong>{{ unpaidCount }}</strong>
        </article>
        <article class="stat-card danger">
          <span>已逾期</span>
          <strong>{{ overdueCount }}</strong>
        </article>
        <article class="stat-card">
          <span>剩余待缴</span>
          <strong>{{ remainingAmountTotal }}</strong>
        </article>
      </div>
    </section>

    <section class="page-card table-card">
      <div class="page-header">
        <div>
          <h2>我的账单</h2>
          <p>这里展示您名下的账单记录。</p>
        </div>
      </div>

      <el-alert v-if="errorMessage" :title="errorMessage" type="warning" show-icon :closable="false" />
      <el-table v-else v-loading="loading" :data="rows" style="width: 100%">
        <el-table-column label="账单类型" min-width="180">
          <template #default="{ row }">
            <div class="table-summary">
              <div class="table-primary">{{ receivableTypeLabel(row.itemType) }}</div>
              <div class="table-secondary">{{ row.isOverdue ? "已逾期" : "正常" }}</div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="费用周期" min-width="220">
          <template #default="{ row }">
            <div class="table-summary">
              <div class="table-primary">{{ row.periodStartDate }} ~ {{ row.periodEndDate }}</div>
              <div class="table-secondary">应缴日期：{{ row.dueDate }}</div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="金额" min-width="180">
          <template #default="{ row }">
            <div class="table-summary">
              <div class="table-primary">应缴：{{ row.amountDue }}</div>
              <div class="table-secondary">已缴：{{ row.amountPaid }} / 剩余：{{ row.remainingAmount }}</div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="160">
          <template #default="{ row }">
            <div class="status-cell">
              <el-tag :type="receivableStatusTagType(row.status)">{{ receivableStatusLabel(row.status) }}</el-tag>
              <el-tag v-if="row.isOverdue" type="danger">已逾期</el-tag>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="180" show-overflow-tooltip />
      </el-table>
    </section>
  </section>
</template>

<script setup lang="ts">
import "@/styles/ep-tenant.css";
import { computed, onMounted, ref } from "vue";
import { getTenantReceivables, type ReceivableItem } from "@/api/receivable";
import { receivableStatusLabel, receivableStatusTagType, receivableTypeLabel } from "@/utils/rentalLabels";

const loading = ref(false);
const rows = ref<ReceivableItem[]>([]);
const errorMessage = ref("");

const unpaidCount = computed(() => rows.value.filter((item) => item.status !== "PAID").length);
const overdueCount = computed(() => rows.value.filter((item) => item.isOverdue).length);
const remainingAmountTotal = computed(() =>
  rows.value
    .reduce((sum, item) => sum + (Number(item.remainingAmount) || 0), 0)
    .toFixed(0),
);

onMounted(async () => {
  loading.value = true;
  try {
    const response = await getTenantReceivables();
    rows.value = response.data.list;
  } catch (error: unknown) {
    errorMessage.value = extractMessage(error);
  } finally {
    loading.value = false;
  }
});

function extractMessage(error: unknown) {
  if (typeof error === "object" && error && "response" in error) {
    const response = (error as { response?: { data?: { message?: string } } }).response;
    return response?.data?.message ?? "获取租客账单失败";
  }
  return "获取租客账单失败";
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
  max-width: 700px;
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

.page-header h2 {
  margin: 0 0 8px;
}

.page-header p,
.table-secondary {
  color: var(--ink-soft);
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

.status-cell {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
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
</style>
