<template>
  <section class="invite-page">
    <section class="hero-panel">
      <div>
        <div class="hero-kicker">邀请码</div>
        <h2>邀请码管理</h2>
        <p>生成房东或租客的邀请码，并查看使用和过期情况。</p>
      </div>
      <div class="hero-stats">
        <article class="stat-card">
          <span>邀请码总数</span>
          <strong>{{ rows.length }}</strong>
        </article>
        <article class="stat-card success">
          <span>未使用</span>
          <strong>{{ unusedCount }}</strong>
        </article>
        <article class="stat-card warm">
          <span>房东邀请码</span>
          <strong>{{ landlordCount }}</strong>
        </article>
        <article class="stat-card danger">
          <span>已过期</span>
          <strong>{{ expiredCount }}</strong>
        </article>
      </div>
    </section>

    <section class="page-card table-card">
      <div class="page-header">
        <div>
          <h2>邀请码管理</h2>
          <p>管理员生成房东或租客邀请码，注册成功后邀请码自动作废。</p>
        </div>
        <el-button type="primary" @click="openCreateDialog">生成邀请码</el-button>
      </div>

      <el-table v-loading="loading" :data="rows" style="width: 100%">
        <el-table-column label="邀请码" min-width="200">
          <template #default="{ row }">
            <div class="code-cell">
              <span class="code-text">{{ row.code }}</span>
              <el-button link type="primary" @click="copyCode(row.code)">复制</el-button>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="身份" width="120">
          <template #default="{ row }">
            <el-tag :type="row.role === 'LANDLORD' ? 'warning' : 'success'">
              {{ row.role === "LANDLORD" ? "房东" : "租客" }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="120">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)">
              {{ getStatusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="备注" min-width="180" show-overflow-tooltip>
          <template #default="{ row }">
            <span>{{ row.remark || "-" }}</span>
          </template>
        </el-table-column>
        <el-table-column label="过期时间" min-width="170">
          <template #default="{ row }">
            <span>{{ formatDateTime(row.expiresAt) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="使用信息" min-width="180">
          <template #default="{ row }">
            <div class="table-summary">
              <span>{{ row.usedBy ? `用户ID：${row.usedBy}` : "-" }}</span>
              <span>{{ formatDateTime(row.usedAt) }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" min-width="170">
          <template #default="{ row }">
            <span>{{ formatDateTime(row.createdAt) }}</span>
          </template>
        </el-table-column>
      </el-table>
    </section>

    <el-dialog v-model="dialogVisible" title="生成邀请码" width="480px">
      <el-form label-position="top">
        <el-form-item label="邀请码身份">
          <el-radio-group v-model="form.role">
            <el-radio-button label="LANDLORD">房东</el-radio-button>
            <el-radio-button label="TENANT">租客</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="有效天数">
          <el-input-number v-model="form.expireDays" :min="1" :max="365" style="width: 100%" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="3" placeholder="例如：4 月房东开户" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitInviteCode">生成</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup lang="ts">
import "@/styles/ep-manage.css";
import { computed, onMounted, reactive, ref } from "vue";
import { ElMessage } from "element-plus";
import { createInviteCode, getInviteCodeList, type InviteCodeItem, type InviteStatus } from "@/api/inviteCode";

const loading = ref(false);
const submitting = ref(false);
const dialogVisible = ref(false);
const rows = ref<InviteCodeItem[]>([]);

const form = reactive({
  role: "TENANT" as "LANDLORD" | "TENANT",
  expireDays: 30,
  remark: "",
});

const unusedCount = computed(() => rows.value.filter((item) => item.status === "UNUSED").length);
const landlordCount = computed(() => rows.value.filter((item) => item.role === "LANDLORD").length);
const expiredCount = computed(() => rows.value.filter((item) => item.status === "EXPIRED").length);

const statusLabelMap: Record<InviteStatus, string> = {
  UNUSED: "未使用",
  USED: "已使用",
  EXPIRED: "已过期",
};

const statusTypeMap: Record<InviteStatus, "info" | "success" | "warning" | "danger"> = {
  UNUSED: "info",
  USED: "success",
  EXPIRED: "danger",
};

onMounted(loadInviteCodes);

async function loadInviteCodes() {
  loading.value = true;
  try {
    const response = await getInviteCodeList();
    rows.value = response.data;
  } catch (error: unknown) {
    ElMessage.error(extractMessage(error, "获取邀请码列表失败"));
  } finally {
    loading.value = false;
  }
}

function openCreateDialog() {
  form.role = "TENANT";
  form.expireDays = 30;
  form.remark = "";
  dialogVisible.value = true;
}

async function submitInviteCode() {
  submitting.value = true;
  try {
    const response = await createInviteCode({
      role: form.role,
      expireDays: form.expireDays,
      ...(form.remark ? { remark: form.remark } : {}),
    });
    dialogVisible.value = false;
    await loadInviteCodes();
    ElMessage.success(`邀请码 ${response.data.code} 已生成`);
  } catch (error: unknown) {
    ElMessage.error(extractMessage(error, "生成邀请码失败"));
  } finally {
    submitting.value = false;
  }
}

async function copyCode(code: string) {
  try {
    await navigator.clipboard.writeText(code);
    ElMessage.success("邀请码已复制");
  } catch {
    ElMessage.error("复制失败，请手动复制");
  }
}

function formatDateTime(value: string) {
  if (!value) {
    return "-";
  }
  return value.replace("T", " ");
}

function getStatusLabel(status: InviteStatus) {
  return statusLabelMap[status];
}

function getStatusType(status: InviteStatus) {
  return statusTypeMap[status];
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
.invite-page {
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

.hero-panel p,
.page-header p,
.table-summary,
.table-secondary {
  color: var(--ink-soft);
}

.hero-panel p {
  margin: 0;
  max-width: 720px;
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

.stat-card.success {
  background: linear-gradient(145deg, rgba(236, 253, 245, 0.94), rgba(209, 250, 229, 0.84));
}

.stat-card.warm {
  background: linear-gradient(145deg, rgba(255, 247, 237, 0.92), rgba(255, 237, 213, 0.82));
}

.stat-card.danger {
  background: linear-gradient(145deg, rgba(255, 241, 242, 0.92), rgba(254, 226, 226, 0.82));
}

.stat-card span {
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

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16px;
}

.page-header h2 {
  margin: 0 0 8px;
}

.code-cell,
.table-summary {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.code-text {
  font-family: Consolas, Monaco, monospace;
  font-size: 15px;
  font-weight: 700;
  letter-spacing: 0.08em;
  color: var(--ink-strong);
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
  .page-header {
    flex-direction: column;
  }
}
</style>
