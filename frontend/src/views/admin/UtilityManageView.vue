<template>
  <section class="utility-page">
    <section class="hero-panel">
      <div>
        <div class="hero-kicker">水电管理</div>
        <h2>水电管理</h2>
        <p>维护水电单价、登记抄表并生成账单。</p>
      </div>
      <div class="hero-stats">
        <article class="stat-card">
          <span>水费单价</span>
          <strong>{{ waterPrice?.unitPrice || "-" }}</strong>
        </article>
        <article class="stat-card">
          <span>电费单价</span>
          <strong>{{ electricPrice?.unitPrice || "-" }}</strong>
        </article>
        <article class="stat-card warm">
          <span>抄表记录</span>
          <strong>{{ readingRows.length }}</strong>
        </article>
        <article class="stat-card danger">
          <span>待出账</span>
          <strong>{{ pendingReadingCount }}</strong>
        </article>
      </div>
    </section>

    <section class="page-card content-card">
      <div class="page-header">
        <div>
          <h2>我的水电</h2>
          <p>管理当前账号的水电单价和抄表记录。</p>
        </div>
        <el-button type="primary" @click="openReadingDialog()">新增抄表</el-button>
      </div>

      <el-tabs v-model="activeTab">
        <el-tab-pane label="单价配置" name="price">
          <div class="price-grid">
            <article class="price-card water-card">
              <div class="price-card-head">
                <div>
                  <h3>水费</h3>
                  <p>维护当前水费单价。</p>
                </div>
                <div class="price-meta">最近更新：{{ waterPrice?.updatedAt || "-" }}</div>
              </div>
              <el-form label-position="top">
                <el-form-item label="单价">
                  <el-input v-model="priceForm.waterUnitPrice" placeholder="请输入水费单价" />
                </el-form-item>
                <el-form-item label="备注">
                  <el-input v-model="priceForm.waterRemark" type="textarea" :rows="3" placeholder="可选备注" />
                </el-form-item>
              </el-form>
              <el-button type="primary" :loading="savingType === 'WATER'" @click="submitPrice('WATER')">保存水费</el-button>
            </article>

            <article class="price-card electric-card">
              <div class="price-card-head">
                <div>
                  <h3>电费</h3>
                  <p>维护当前电费单价。</p>
                </div>
                <div class="price-meta">最近更新：{{ electricPrice?.updatedAt || "-" }}</div>
              </div>
              <el-form label-position="top">
                <el-form-item label="单价">
                  <el-input v-model="priceForm.electricUnitPrice" placeholder="请输入电费单价" />
                </el-form-item>
                <el-form-item label="备注">
                  <el-input v-model="priceForm.electricRemark" type="textarea" :rows="3" placeholder="可选备注" />
                </el-form-item>
              </el-form>
              <el-button type="primary" :loading="savingType === 'ELECTRIC'" @click="submitPrice('ELECTRIC')">保存电费</el-button>
            </article>
          </div>
        </el-tab-pane>

        <el-tab-pane label="抄表出账" name="reading">
          <div class="toolbar">
            <el-select v-model="filters.type" clearable placeholder="费用类型" style="width: 140px">
              <el-option label="水费" value="WATER" />
              <el-option label="电费" value="ELECTRIC" />
            </el-select>
            <el-button @click="loadMeterReadings">查询</el-button>
            <el-button type="success" :disabled="selectedReadingIds.length === 0" @click="openGenerateDialog()">
              选中抄表出账
            </el-button>
          </div>

          <el-table
            v-loading="readingLoading"
            :data="readingRows"
            style="width: 100%"
            @selection-change="handleSelectionChange"
          >
            <el-table-column type="selection" width="48" :selectable="isSelectableReading" />
            <el-table-column label="抄表信息" min-width="280">
              <template #default="{ row }">
                <div class="table-summary">
                  <div class="table-primary">{{ row.propertyName }} / {{ row.roomNo }} / {{ row.typeLabel }}</div>
                  <div class="table-secondary">{{ row.tenantName }} / {{ row.readingDate }}</div>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="刻度" min-width="180">
              <template #default="{ row }">
                <div class="table-summary">
                  <div class="table-primary">{{ row.previousReading }} -> {{ row.currentReading }}</div>
                  <div class="table-secondary">用量：{{ row.usageAmount }}</div>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="金额" min-width="160">
              <template #default="{ row }">
                <div class="table-summary">
                  <div class="table-primary">单价：{{ row.unitPrice }}</div>
                  <div class="table-secondary">金额：{{ row.totalAmount }}</div>
                </div>
              </template>
            </el-table-column>
            <el-table-column prop="lastPaidAt" label="上次缴费时间" min-width="180" />
            <el-table-column label="账单状态" min-width="160">
              <template #default="{ row }">
                <el-tag v-if="row.receivableGenerated" :type="receivableStatusTagType(row.receivableStatus)">
                  已出账 / {{ receivableStatusLabel(row.receivableStatus) }}
                </el-tag>
                <span v-else class="pending-text">未出账</span>
              </template>
            </el-table-column>
            <el-table-column prop="remark" label="备注" min-width="180" />
            <el-table-column label="操作" fixed="right" min-width="220">
              <template #default="{ row }">
                <div class="action-links">
                  <el-button link type="primary" @click="openReadingDialog(row)" :disabled="row.receivableGenerated">
                    编辑
                  </el-button>
                  <el-button link type="success" @click="openGenerateDialog(row)" :disabled="row.receivableGenerated">
                    出账
                  </el-button>
                  <el-button link type="danger" @click="removeReading(row)" :disabled="row.receivableGenerated">
                    删除
                  </el-button>
                </div>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </section>

    <el-dialog v-model="readingDialogVisible" :title="editingReadingId ? '编辑抄表记录' : '新增抄表记录'" width="520px">
      <el-form label-position="top">
        <el-form-item label="选择租约">
          <el-select v-model="readingForm.leaseId" filterable placeholder="请选择当前租约" style="width: 100%">
            <el-option
              v-for="lease in leaseOptions"
              :key="lease.id"
              :label="`${lease.propertyName} / ${lease.roomNo} / ${lease.tenantName}`"
              :value="lease.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="房间信息">
          <div class="form-summary">
            <div>房屋：{{ selectedLease?.propertyName || "-" }}</div>
            <div>房号：{{ selectedLease?.roomNo || "-" }}</div>
            <div>租客：{{ selectedLease?.tenantName || "-" }}</div>
          </div>
        </el-form-item>
        <el-form-item label="费用类型">
          <el-select v-model="readingForm.type" style="width: 100%">
            <el-option label="水费" value="WATER" />
            <el-option label="电费" value="ELECTRIC" />
          </el-select>
        </el-form-item>
        <el-form-item label="抄表日期">
          <el-date-picker
            v-model="readingForm.readingDate"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="请选择抄表日期"
            style="width: 100%"
          />
        </el-form-item>
        <div class="reading-grid">
          <el-form-item label="上次刻度">
            <el-input v-model="readingForm.previousReading" placeholder="请输入上次刻度" />
          </el-form-item>
          <el-form-item label="当前刻度">
            <el-input v-model="readingForm.currentReading" placeholder="请输入当前刻度" />
          </el-form-item>
        </div>
        <el-form-item label="上次缴费时间">
          <el-date-picker
            v-model="readingForm.lastPaidAt"
            type="datetime"
            value-format="YYYY-MM-DD HH:mm:ss"
            placeholder="可选"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="水电表照片">
          <el-upload :show-file-list="false" :http-request="uploadReadingPhoto" accept="image/*">
            <el-button :loading="uploadingReadingPhoto">上传本地照片</el-button>
          </el-upload>
          <el-image
            v-if="readingForm.photoUrl"
            :src="readingForm.photoUrl"
            fit="cover"
            preview-teleported
            class="reading-photo-preview"
          />
          <div v-else class="field-tip">未上传照片</div>
          <div v-if="readingForm.photoUrl" class="photo-actions">
            <el-button link type="danger" @click="readingForm.photoUrl = ''">移除照片</el-button>
          </div>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="readingForm.remark" type="textarea" :rows="3" placeholder="可选备注" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="readingDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submittingReading" @click="submitReading">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="generateDialogVisible" :title="generateTargetTitle" width="420px">
      <el-form label-position="top">
        <el-form-item label="待出账记录">
          <div class="form-summary">
            <div>{{ generateSummaryText }}</div>
          </div>
        </el-form-item>
        <el-form-item label="应缴日期">
          <el-date-picker
            v-model="generateForm.dueDate"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="请选择应缴日期"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="generateDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submittingGenerate" @click="submitGenerateReceivables">确认出账</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup lang="ts">
import "@/styles/ep-manage.css";
import { computed, onMounted, reactive, ref } from "vue";
import { ElMessage, ElMessageBox, type UploadRequestOptions } from "element-plus";
import { uploadImage } from "@/api/file";
import { getAdminLeases, type LeaseItem } from "@/api/lease";
import {
  createMeterReading,
  createUtilityPrice,
  deleteMeterReading,
  generateUtilityReceivables,
  getAdminMeterReadings,
  getUtilityPrices,
  updateMeterReading,
  type MeterReadingItem,
  type MeterReadingPayload,
  type UtilityPriceItem,
} from "@/api/utility";
import { receivableStatusLabel, receivableStatusTagType } from "@/utils/rentalLabels";

const activeTab = ref("price");
const readingLoading = ref(false);
const submittingReading = ref(false);
const submittingGenerate = ref(false);
const uploadingReadingPhoto = ref(false);
const readingDialogVisible = ref(false);
const generateDialogVisible = ref(false);
const editingReadingId = ref<number | null>(null);
const pendingGenerateReadings = ref<MeterReadingItem[]>([]);
const savingType = ref<"WATER" | "ELECTRIC" | "">("");

const priceRows = ref<UtilityPriceItem[]>([]);
const readingRows = ref<MeterReadingItem[]>([]);
const leaseOptions = ref<LeaseItem[]>([]);
const selectedReadings = ref<MeterReadingItem[]>([]);

const filters = reactive({
  type: "",
});

const priceForm = reactive({
  waterUnitPrice: "",
  waterRemark: "",
  electricUnitPrice: "",
  electricRemark: "",
});

const readingForm = reactive({
  leaseId: undefined as number | undefined,
  type: "WATER",
  readingDate: "",
  previousReading: "",
  currentReading: "",
  lastPaidAt: "",
  photoUrl: "",
  remark: "",
});

const generateForm = reactive({
  dueDate: "",
});

const waterPrice = computed(() => priceRows.value.find((item) => item.type === "WATER") ?? null);
const electricPrice = computed(() => priceRows.value.find((item) => item.type === "ELECTRIC") ?? null);
const pendingReadingCount = computed(() => readingRows.value.filter((item) => !item.receivableGenerated).length);
const selectedLease = computed(() => leaseOptions.value.find((item) => item.id === readingForm.leaseId) ?? null);
const selectedReadingIds = computed(() => selectedReadings.value.map((item) => item.id));
const generateTargetTitle = computed(() => (pendingGenerateReadings.value.length > 1 ? "批量抄表出账" : "抄表出账"));
const generateSummaryText = computed(() => {
  if (pendingGenerateReadings.value.length === 0) {
    return "-";
  }
  if (pendingGenerateReadings.value.length === 1) {
    const row = pendingGenerateReadings.value[0];
    return `${row.propertyName} / ${row.roomNo} / ${row.typeLabel} / ${row.readingDate}`;
  }
  return `已选择 ${pendingGenerateReadings.value.length} 条抄表记录`;
});

onMounted(async () => {
  await Promise.all([loadPrices(), loadLeases(), loadMeterReadings()]);
});

async function loadPrices() {
  try {
    const response = await getUtilityPrices();
    priceRows.value = response.data;
    priceForm.waterUnitPrice = waterPrice.value?.unitPrice ?? "";
    priceForm.waterRemark = waterPrice.value?.remark ?? "";
    priceForm.electricUnitPrice = electricPrice.value?.unitPrice ?? "";
    priceForm.electricRemark = electricPrice.value?.remark ?? "";
  } catch (error: unknown) {
    ElMessage.error(extractMessage(error, "获取水电单价失败"));
  }
}

async function loadLeases() {
  try {
    const response = await getAdminLeases({ pageSize: 500, history: false });
    leaseOptions.value = response.data.list;
  } catch (error: unknown) {
    ElMessage.error(extractMessage(error, "获取租约列表失败"));
  }
}

async function loadMeterReadings() {
  readingLoading.value = true;
  try {
    const response = await getAdminMeterReadings({
      pageSize: 200,
      ...(filters.type ? { type: filters.type } : {}),
    });
    readingRows.value = response.data.list;
    selectedReadings.value = [];
  } catch (error: unknown) {
    ElMessage.error(extractMessage(error, "获取抄表记录失败"));
  } finally {
    readingLoading.value = false;
  }
}

async function submitPrice(type: "WATER" | "ELECTRIC") {
  const unitPrice = type === "WATER" ? priceForm.waterUnitPrice : priceForm.electricUnitPrice;
  const remark = type === "WATER" ? priceForm.waterRemark : priceForm.electricRemark;

  if (!unitPrice) {
    ElMessage.warning(`请输入${type === "WATER" ? "水费" : "电费"}单价`);
    return;
  }

  savingType.value = type;
  try {
    await createUtilityPrice({
      type,
      unitPrice: Number(unitPrice),
      ...(remark ? { remark } : {}),
    });
    ElMessage.success(`${type === "WATER" ? "水费" : "电费"}已保存`);
    await loadPrices();
  } catch (error: unknown) {
    ElMessage.error(extractMessage(error, "保存水电单价失败"));
  } finally {
    savingType.value = "";
  }
}

function openReadingDialog(row?: MeterReadingItem) {
  editingReadingId.value = row?.id ?? null;
  readingForm.leaseId = row?.leaseId;
  readingForm.type = row?.type ?? "WATER";
  readingForm.readingDate = row?.readingDate ?? "";
  readingForm.previousReading = row?.previousReading ?? "";
  readingForm.currentReading = row?.currentReading ?? "";
  readingForm.lastPaidAt = row?.lastPaidAt ?? "";
  readingForm.photoUrl = row?.photoUrl ?? "";
  readingForm.remark = row?.remark ?? "";
  readingDialogVisible.value = true;
}

async function submitReading() {
  if (!selectedLease.value) {
    ElMessage.warning("请选择当前租约");
    return;
  }
  if (!readingForm.readingDate || !readingForm.previousReading || !readingForm.currentReading) {
    ElMessage.warning("请填写完整的抄表信息");
    return;
  }

  const payload: MeterReadingPayload = {
    roomId: selectedLease.value.roomId,
    leaseId: selectedLease.value.id,
    type: readingForm.type,
    readingDate: readingForm.readingDate,
    previousReading: Number(readingForm.previousReading),
    currentReading: Number(readingForm.currentReading),
    ...(readingForm.lastPaidAt ? { lastPaidAt: readingForm.lastPaidAt } : {}),
    ...(readingForm.photoUrl ? { photoUrl: readingForm.photoUrl } : {}),
    ...(readingForm.remark ? { remark: readingForm.remark } : {}),
  };

  submittingReading.value = true;
  try {
    if (editingReadingId.value) {
      await updateMeterReading(editingReadingId.value, payload);
      ElMessage.success("抄表记录更新成功");
    } else {
      await createMeterReading(payload);
      ElMessage.success("抄表记录创建成功");
    }
    readingDialogVisible.value = false;
    await loadMeterReadings();
  } catch (error: unknown) {
    ElMessage.error(extractMessage(error, editingReadingId.value ? "更新抄表记录失败" : "创建抄表记录失败"));
  } finally {
    submittingReading.value = false;
  }
}

function openGenerateDialog(row?: MeterReadingItem) {
  pendingGenerateReadings.value = row ? [row] : selectedReadings.value.filter((item) => !item.receivableGenerated);
  generateForm.dueDate = "";
  generateDialogVisible.value = true;
}

async function submitGenerateReceivables() {
  if (pendingGenerateReadings.value.length === 0) {
    return;
  }
  if (!generateForm.dueDate) {
    ElMessage.warning("请选择应缴日期");
    return;
  }

  submittingGenerate.value = true;
  try {
    await generateUtilityReceivables(
      pendingGenerateReadings.value.map((item) => item.id),
      generateForm.dueDate,
    );
    ElMessage.success(`成功生成 ${pendingGenerateReadings.value.length} 条账单`);
    generateDialogVisible.value = false;
    await loadMeterReadings();
  } catch (error: unknown) {
    ElMessage.error(extractMessage(error, "出账失败"));
  } finally {
    submittingGenerate.value = false;
  }
}

async function removeReading(row: MeterReadingItem) {
  try {
    await ElMessageBox.confirm(`确认删除 ${row.propertyName} / ${row.roomNo} 的${row.typeLabel}抄表记录吗？`, "删除确认", {
      type: "warning",
    });
    await deleteMeterReading(row.id);
    ElMessage.success("抄表记录已删除");
    await loadMeterReadings();
  } catch (error: unknown) {
    if (error === "cancel" || error === "close") {
      return;
    }
    ElMessage.error(extractMessage(error, "删除抄表记录失败"));
  }
}

function handleSelectionChange(rows: MeterReadingItem[]) {
  selectedReadings.value = rows.filter((row) => !row.receivableGenerated);
}

function isSelectableReading(row: MeterReadingItem) {
  return !row.receivableGenerated;
}

function extractMessage(error: unknown, fallback: string) {
  if (typeof error === "object" && error && "response" in error) {
    const response = (error as { response?: { data?: { message?: string } } }).response;
    return response?.data?.message ?? fallback;
  }
  return fallback;
}

async function uploadReadingPhoto(options: UploadRequestOptions) {
  uploadingReadingPhoto.value = true;
  try {
    const response = await uploadImage(options.file as File, "meter");
    readingForm.photoUrl = response.data.url;
    options.onSuccess(response.data);
    ElMessage.success("抄表照片上传成功");
  } catch (error: unknown) {
    options.onError(error as any);
    ElMessage.error(extractMessage(error, "上传抄表照片失败"));
  } finally {
    uploadingReadingPhoto.value = false;
  }
}
</script>

<style scoped>
.utility-page {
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

.content-card {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16px;
}

.page-header h2 {
  margin: 0 0 8px;
}

.page-header p,
.price-card p,
.price-meta,
.table-secondary,
.field-tip,
.pending-text {
  color: var(--ink-soft);
}

.price-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 20px;
}

.price-card {
  border-radius: 24px;
  padding: 22px;
  border: 1px solid rgba(148, 163, 184, 0.16);
  box-shadow: 0 14px 34px rgba(32, 43, 58, 0.06);
}

.water-card {
  background: linear-gradient(145deg, rgba(239, 246, 255, 0.94), rgba(219, 234, 254, 0.82));
}

.electric-card {
  background: linear-gradient(145deg, rgba(255, 247, 237, 0.94), rgba(254, 215, 170, 0.72));
}

.price-card-head {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: flex-start;
  margin-bottom: 12px;
}

.price-card h3 {
  margin: 0 0 8px;
}

.toolbar {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 16px;
}

.form-summary {
  border-radius: 16px;
  padding: 14px 16px;
  background: rgba(248, 250, 252, 0.9);
  line-height: 1.8;
  color: #334155;
}

.reading-grid {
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

.action-links {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 8px;
}

.reading-photo-preview {
  width: 100%;
  max-width: 220px;
  height: 160px;
  margin-top: 12px;
  border-radius: 14px;
  background: #e2e8f0;
}

.photo-actions,
.field-tip {
  margin-top: 8px;
  font-size: 13px;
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

@media (max-width: 900px) {
  .price-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 768px) {
  .page-header,
  .reading-grid {
    grid-template-columns: 1fr;
    flex-direction: column;
  }

  .price-card-head {
    flex-direction: column;
  }
}
</style>
