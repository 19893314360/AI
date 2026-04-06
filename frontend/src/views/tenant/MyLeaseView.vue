<template>
  <section class="lease-page">
    <section class="hero-panel">
      <div>
        <div class="hero-kicker">我的租约</div>
        <h2>当前租约</h2>
        <p>这里展示您当前生效中的租约信息。</p>
      </div>
      <div class="hero-stats">
        <article class="stat-card">
          <span>租约状态</span>
          <strong>{{ lease ? leaseStatusLabel(lease.status) : "-" }}</strong>
        </article>
        <article class="stat-card warm">
          <span>成交价</span>
          <strong>{{ lease?.agreedRentAmount || "-" }}</strong>
        </article>
        <article class="stat-card">
          <span>押金</span>
          <strong>{{ lease?.depositAmount || "-" }}</strong>
        </article>
      </div>
    </section>

    <el-alert v-if="errorMessage" :title="errorMessage" type="warning" show-icon :closable="false" />

    <el-empty v-else-if="!loading && !lease" description="暂无生效中的租约" />

    <template v-else-if="lease">
      <section class="page-card lease-summary">
        <div class="cover-panel">
          <el-image v-if="lease.coverImageUrl" :src="lease.coverImageUrl" fit="cover" class="cover-image" preview-teleported />
          <div v-else class="cover-image cover-empty">暂无房间封面</div>
        </div>

        <div class="summary-panel">
          <div class="section-head">
            <div>
              <h2>{{ lease.propertyName }} / {{ lease.roomNo }}</h2>
              <p>{{ lease.propertyAddress || "地址待补充" }}</p>
            </div>
            <el-tag :type="leaseStatusTagType(lease.status)">{{ leaseStatusLabel(lease.status) }}</el-tag>
          </div>

          <div class="info-grid">
            <div class="info-item">
              <span>房型</span>
              <strong>{{ lease.roomType || "-" }}</strong>
            </div>
            <div class="info-item">
              <span>面积</span>
              <strong>{{ lease.area || "-" }} m²</strong>
            </div>
            <div class="info-item">
              <span>租期</span>
              <strong>{{ lease.leaseStartDate }} ~ {{ lease.leaseEndDate }}</strong>
            </div>
            <div class="info-item">
              <span>计费方式</span>
              <strong>{{ rentModeLabel(lease.agreedRentMode) }}</strong>
            </div>
            <div class="info-item">
              <span>成交价</span>
              <strong>{{ lease.agreedRentAmount }}</strong>
            </div>
            <div class="info-item">
              <span>常规缴费日</span>
              <strong>{{ lease.rentDueDay || "-" }}</strong>
            </div>
          </div>

          <div class="remark-card">
            <div class="remark-title">租约备注</div>
            <p>{{ lease.remark || "暂无备注" }}</p>
          </div>
        </div>
      </section>
    </template>
  </section>
</template>

<script setup lang="ts">
import "@/styles/ep-tenant.css";
import { onMounted, ref } from "vue";
import { getTenantCurrentLease, type TenantCurrentLease } from "@/api/lease";
import { leaseStatusLabel, leaseStatusTagType, rentModeLabel } from "@/utils/rentalLabels";

const loading = ref(false);
const lease = ref<TenantCurrentLease | null>(null);
const errorMessage = ref("");

onMounted(async () => {
  loading.value = true;
  try {
    const response = await getTenantCurrentLease();
    lease.value = response.data;
  } catch (error: unknown) {
    errorMessage.value = extractMessage(error);
  } finally {
    loading.value = false;
  }
});

function extractMessage(error: unknown) {
  if (typeof error === "object" && error && "response" in error) {
    const response = (error as { response?: { data?: { message?: string } } }).response;
    return response?.data?.message ?? "获取当前租约失败";
  }
  return "获取当前租约失败";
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
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
  min-width: 420px;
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

.stat-card span {
  color: var(--ink-soft);
  font-size: 13px;
}

.stat-card strong {
  margin-top: 10px;
  font-size: 28px;
  color: var(--ink-strong);
}

.lease-summary {
  display: grid;
  grid-template-columns: minmax(300px, 0.55fr) minmax(0, 1fr);
  gap: 22px;
}

.cover-image {
  width: 100%;
  min-height: 320px;
  border-radius: 24px;
  background: #dbe4ea;
}

.cover-empty {
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--ink-soft);
}

.section-head {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: flex-start;
}

.section-head h2 {
  margin: 0 0 8px;
}

.section-head p {
  margin: 0;
  color: var(--ink-soft);
}

.info-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
  margin-top: 20px;
}

.info-item {
  display: flex;
  flex-direction: column;
  gap: 8px;
  border-radius: 18px;
  padding: 16px;
  background: rgba(248, 250, 252, 0.92);
}

.info-item span {
  color: var(--ink-soft);
  font-size: 13px;
}

.info-item strong {
  color: var(--ink-strong);
}

.remark-card {
  margin-top: 18px;
  border-radius: 18px;
  padding: 18px;
  background: linear-gradient(145deg, rgba(255, 247, 237, 0.92), rgba(255, 255, 255, 0.74));
}

.remark-title {
  margin-bottom: 10px;
  font-weight: 800;
  color: var(--ink-strong);
}

.remark-card p {
  margin: 0;
  color: var(--ink-soft);
  line-height: 1.8;
}

@media (max-width: 1080px) {
  .hero-panel,
  .lease-summary {
    grid-template-columns: 1fr;
    flex-direction: column;
  }

  .hero-stats {
    min-width: 0;
  }
}

@media (max-width: 768px) {
  .info-grid,
  .hero-stats {
    grid-template-columns: 1fr;
  }
}
</style>
