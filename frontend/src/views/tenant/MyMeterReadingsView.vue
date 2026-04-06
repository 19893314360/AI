<template>
  <section class="page-card meter-page">
    <div class="page-header">
      <div>
        <h2>我的抄表记录</h2>
          <p>查看抄表时间、用量、金额和照片。</p>
      </div>
    </div>

    <el-table v-loading="loading" :data="rows" style="width: 100%">
      <el-table-column prop="propertyName" label="房屋" min-width="160" />
      <el-table-column prop="roomNo" label="房号" width="100" />
      <el-table-column prop="typeLabel" label="类型" width="100" />
      <el-table-column prop="readingDate" label="抄表日期" width="120" />
      <el-table-column prop="totalAmount" label="金额" width="100" />
      <el-table-column label="账单状态" width="140">
        <template #default="{ row }">
          <el-tag :type="row.receivableGenerated ? 'success' : 'info'">
            {{ row.receivableGenerated ? "已出账" : "未出账" }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="120">
        <template #default="{ row }">
          <el-button link type="primary" @click="openDetail(row.id)">查看详情</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="detailVisible" title="抄表详情" width="560px">
      <div v-loading="detailLoading" class="detail-shell">
        <template v-if="detailRow">
          <div class="detail-summary">
            <div>{{ detailRow.propertyName }} / {{ detailRow.roomNo }}</div>
            <div>{{ detailRow.typeLabel }} / {{ detailRow.readingDate }}</div>
          </div>

          <div class="detail-grid">
            <div class="detail-card">
              <span>上次刻度</span>
              <strong>{{ detailRow.previousReading || "-" }}</strong>
            </div>
            <div class="detail-card">
              <span>当前刻度</span>
              <strong>{{ detailRow.currentReading || "-" }}</strong>
            </div>
            <div class="detail-card">
              <span>用量</span>
              <strong>{{ detailRow.usageAmount || "-" }}</strong>
            </div>
            <div class="detail-card">
              <span>单价</span>
              <strong>{{ detailRow.unitPrice || "-" }}</strong>
            </div>
            <div class="detail-card">
              <span>金额</span>
              <strong>{{ detailRow.totalAmount || "-" }}</strong>
            </div>
            <div class="detail-card">
              <span>上次缴费时间</span>
              <strong>{{ detailRow.lastPaidAt || "-" }}</strong>
            </div>
          </div>

          <div class="detail-remark">
            <div class="detail-label">备注</div>
            <div>{{ detailRow.remark || "-" }}</div>
          </div>

          <div class="detail-photo">
            <div class="detail-label">水电表照片</div>
            <el-image
              v-if="detailRow.photoUrl"
              :src="detailRow.photoUrl"
              :preview-src-list="[detailRow.photoUrl]"
              fit="cover"
              preview-teleported
              class="detail-photo-image"
            />
            <div v-else class="detail-photo-empty">未上传照片</div>
          </div>
        </template>
      </div>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup lang="ts">
import "@/styles/ep-tenant.css";
import { onMounted, ref } from "vue";
import { ElMessage } from "element-plus";
import { getTenantMeterReadingDetail, getTenantMeterReadings, type MeterReadingItem } from "@/api/utility";

const loading = ref(false);
const detailLoading = ref(false);
const detailVisible = ref(false);
const rows = ref<MeterReadingItem[]>([]);
const detailRow = ref<MeterReadingItem | null>(null);

onMounted(async () => {
  loading.value = true;
  try {
    const response = await getTenantMeterReadings({ pageSize: 200 });
    rows.value = response.data.list;
  } catch (error: unknown) {
    ElMessage.error(extractMessage(error));
  } finally {
    loading.value = false;
  }
});

async function openDetail(readingId: number) {
  detailVisible.value = true;
  detailLoading.value = true;
  detailRow.value = null;
  try {
    const response = await getTenantMeterReadingDetail(readingId);
    detailRow.value = response.data;
  } catch (error: unknown) {
    detailVisible.value = false;
    ElMessage.error(extractMessage(error));
  } finally {
    detailLoading.value = false;
  }
}

function extractMessage(error: unknown) {
  if (typeof error === "object" && error && "response" in error) {
    const response = (error as { response?: { data?: { message?: string } } }).response;
    return response?.data?.message ?? "获取抄表记录失败";
  }
  return "获取抄表记录失败";
}
</script>

<style scoped>
.meter-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.page-header h2 {
  margin: 0 0 8px;
}

.page-header p {
  margin: 0;
  color: #64748b;
}

.detail-shell {
  min-height: 180px;
}

.detail-summary,
.detail-remark,
.detail-photo {
  border-radius: 14px;
  padding: 14px 16px;
  background: #f8fafc;
  color: #334155;
}

.detail-summary {
  line-height: 1.8;
}

.detail-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
  margin-top: 16px;
}

.detail-card {
  border-radius: 14px;
  padding: 14px 16px;
  background: #f8fafc;
}

.detail-card span,
.detail-label {
  display: block;
  margin-bottom: 8px;
  color: #64748b;
  font-size: 13px;
}

.detail-card strong {
  color: #0f172a;
  font-size: 16px;
}

.detail-remark,
.detail-photo {
  margin-top: 16px;
}

.detail-photo-image {
  width: 100%;
  max-width: 320px;
  height: 220px;
  border-radius: 12px;
  background: #e2e8f0;
}

.detail-photo-empty {
  color: #64748b;
}

@media (max-width: 768px) {
  .detail-grid {
    grid-template-columns: 1fr;
  }
}
</style>
