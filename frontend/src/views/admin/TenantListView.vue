<template>
  <section class="tenant-page">
    <section class="hero-panel">
      <div>
        <div class="hero-kicker">租客资料</div>
        <h2>租客资料管理</h2>
        <p>维护租客资料，并绑定登录账号。</p>
      </div>
      <div class="hero-stats">
        <article class="stat-card">
          <span>租客总数</span>
          <strong>{{ rows.length }}</strong>
        </article>
        <article class="stat-card warm">
          <span>已绑定账号</span>
          <strong>{{ accountBoundCount }}</strong>
        </article>
        <article class="stat-card">
          <span>未绑定账号</span>
          <strong>{{ unboundCount }}</strong>
        </article>
        <article class="stat-card">
          <span>已填紧急联系人</span>
          <strong>{{ emergencyContactCount }}</strong>
        </article>
      </div>
    </section>

    <section class="page-card table-card">
      <div class="page-header">
        <div>
          <h2>租客管理</h2>
          <p>维护租客资料，并为租客创建或更新登录账号。</p>
        </div>
        <el-button type="primary" @click="openTenantDialog()">新增租客</el-button>
      </div>

      <div class="toolbar">
        <el-input v-model="filters.keyword" placeholder="姓名或手机号" clearable style="width: 220px" />
        <el-input v-model="filters.phone" placeholder="手机号精确筛选" clearable style="width: 180px" />
        <el-button @click="loadTenants">查询</el-button>
      </div>

      <el-table v-loading="loading" :data="rows" style="width: 100%">
        <el-table-column label="租客信息" min-width="220">
          <template #default="{ row }">
            <div class="table-summary">
              <div class="table-primary">{{ row.name }}</div>
              <div class="table-secondary">{{ row.phone }}</div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="idCardNo" label="身份证号" min-width="180" />
        <el-table-column prop="emergencyContact" label="紧急联系人" min-width="160" />
        <el-table-column label="登录账号" min-width="180">
          <template #default="{ row }">
            <div v-if="row.hasAccount" class="account-cell">
              <span>{{ row.username }}</span>
              <el-tag size="small" :type="row.accountStatus === 'ENABLED' ? 'success' : 'info'">
                {{ accountStatusLabel(row.accountStatus) }}
              </el-tag>
            </div>
            <span v-else class="table-secondary">未绑定</span>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="180" />
        <el-table-column label="操作" fixed="right" min-width="260">
          <template #default="{ row }">
            <div class="action-links">
              <el-button link type="primary" @click="openTenantDialog(row)">编辑</el-button>
              <el-button link type="warning" @click="openAccountDialog(row)">
                {{ row.hasAccount ? "维护账号" : "绑定账号" }}
              </el-button>
              <el-button link type="danger" @click="removeTenant(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </section>

    <el-dialog v-model="tenantDialogVisible" :title="editingTenant ? '编辑租客' : '新增租客'" width="520px">
      <el-form label-position="top">
        <div class="form-grid">
          <el-form-item label="姓名">
            <el-input v-model="tenantForm.name" placeholder="请输入姓名" />
          </el-form-item>
          <el-form-item label="手机号">
            <el-input v-model="tenantForm.phone" placeholder="请输入手机号" />
          </el-form-item>
        </div>
        <el-form-item label="身份证号">
          <el-input v-model="tenantForm.idCardNo" placeholder="可选" />
        </el-form-item>
        <el-form-item label="紧急联系人">
          <el-input v-model="tenantForm.emergencyContact" placeholder="可选" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="tenantForm.remark" type="textarea" :rows="3" placeholder="可选备注" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="tenantDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submittingTenant" @click="submitTenant">
          {{ editingTenant ? "保存修改" : "创建租客" }}
        </el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="accountDialogVisible" :title="currentTenant?.hasAccount ? '维护租客账号' : '绑定租客账号'" width="460px">
      <el-form label-position="top">
        <el-form-item label="当前租客">
          <div class="form-summary">
            <div>{{ currentTenant?.name }} / {{ currentTenant?.phone || "未填写手机号" }}</div>
            <div v-if="currentTenant?.hasAccount">当前账号：{{ currentTenant?.username }}</div>
          </div>
        </el-form-item>
        <el-form-item label="登录用户名">
          <el-input v-model="accountForm.username" placeholder="为空则默认使用手机号" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input
            v-model="accountForm.password"
            placeholder="新账号必填；留空则不修改原密码"
            show-password
          />
        </el-form-item>
      </el-form>

      <el-alert
        v-if="bindResult"
        type="success"
        :closable="false"
        class="bind-alert"
        :title="buildBindResultTitle(bindResult)"
      />

      <template #footer>
        <el-button @click="accountDialogVisible = false">关闭</el-button>
        <el-button type="primary" :loading="submittingAccount" @click="submitAccount">
          保存账号
        </el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup lang="ts">
import "@/styles/ep-manage.css";
import { computed, onMounted, reactive, ref } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import {
  bindTenantAccount,
  createTenant,
  deleteTenant,
  getAdminTenantPage,
  type TenantAccountBindResponse,
  type TenantItem,
  updateTenant,
} from "@/api/tenant";
import { accountStatusLabel } from "@/utils/rentalLabels";

const loading = ref(false);
const submittingTenant = ref(false);
const submittingAccount = ref(false);
const tenantDialogVisible = ref(false);
const accountDialogVisible = ref(false);

const rows = ref<TenantItem[]>([]);
const editingTenant = ref<TenantItem | null>(null);
const currentTenant = ref<TenantItem | null>(null);
const bindResult = ref<TenantAccountBindResponse | null>(null);

const filters = reactive({
  keyword: "",
  phone: "",
});

const accountBoundCount = computed(() => rows.value.filter((item) => item.hasAccount).length);
const unboundCount = computed(() => rows.value.filter((item) => !item.hasAccount).length);
const emergencyContactCount = computed(() => rows.value.filter((item) => item.emergencyContact).length);

const tenantForm = reactive({
  name: "",
  phone: "",
  idCardNo: "",
  emergencyContact: "",
  remark: "",
});

const accountForm = reactive({
  username: "",
  password: "",
});

onMounted(async () => {
  await loadTenants();
});

async function loadTenants() {
  loading.value = true;
  try {
    const response = await getAdminTenantPage({
      pageSize: 500,
      ...(filters.keyword ? { keyword: filters.keyword } : {}),
      ...(filters.phone ? { phone: filters.phone } : {}),
    });
    rows.value = response.data.list;
  } catch (error: unknown) {
    ElMessage.error(extractMessage(error, "获取租客列表失败"));
  } finally {
    loading.value = false;
  }
}

function openTenantDialog(row?: TenantItem) {
  editingTenant.value = row ?? null;
  tenantForm.name = row?.name ?? "";
  tenantForm.phone = row?.phone ?? "";
  tenantForm.idCardNo = row?.idCardNo ?? "";
  tenantForm.emergencyContact = row?.emergencyContact ?? "";
  tenantForm.remark = row?.remark ?? "";
  tenantDialogVisible.value = true;
}

async function submitTenant() {
  if (!tenantForm.name || !tenantForm.phone) {
    ElMessage.warning("请填写姓名和手机号");
    return;
  }

  submittingTenant.value = true;
  try {
    const payload = {
      name: tenantForm.name,
      phone: tenantForm.phone,
      ...(tenantForm.idCardNo ? { idCardNo: tenantForm.idCardNo } : {}),
      ...(tenantForm.emergencyContact ? { emergencyContact: tenantForm.emergencyContact } : {}),
      ...(tenantForm.remark ? { remark: tenantForm.remark } : {}),
    };

    if (editingTenant.value) {
      await updateTenant(editingTenant.value.id, payload);
      ElMessage.success("租客信息已更新");
    } else {
      await createTenant(payload);
      ElMessage.success("租客已创建");
    }

    tenantDialogVisible.value = false;
    await loadTenants();
  } catch (error: unknown) {
    ElMessage.error(extractMessage(error, editingTenant.value ? "更新租客失败" : "创建租客失败"));
  } finally {
    submittingTenant.value = false;
  }
}

function openAccountDialog(row: TenantItem) {
  currentTenant.value = row;
  bindResult.value = null;
  accountForm.username = row.username || row.phone || "";
  accountForm.password = "";
  accountDialogVisible.value = true;
}

async function submitAccount() {
  if (!currentTenant.value) {
    return;
  }

  submittingAccount.value = true;
  try {
    const response = await bindTenantAccount(currentTenant.value.id, {
      ...(accountForm.username ? { username: accountForm.username } : {}),
      ...(accountForm.password ? { password: accountForm.password } : {}),
    });
    bindResult.value = response.data;
    ElMessage.success("租客账号已保存");
    await loadTenants();
  } catch (error: unknown) {
    ElMessage.error(extractMessage(error, "保存租客账号失败"));
  } finally {
    submittingAccount.value = false;
  }
}

async function removeTenant(row: TenantItem) {
  try {
    await ElMessageBox.confirm(`确认删除租客“${row.name}”吗？`, "删除确认", {
      type: "warning",
    });
    await deleteTenant(row.id);
    ElMessage.success("租客已删除");
    await loadTenants();
  } catch (error: unknown) {
    if (error === "cancel" || error === "close") {
      return;
    }
    ElMessage.error(extractMessage(error, "删除租客失败"));
  }
}

function buildBindResultTitle(result: TenantAccountBindResponse) {
  const accountAction = result.accountCreated ? "已创建" : "已更新";
  const passwordAction = result.passwordUpdated ? "密码已更新" : "密码未修改";
  return `账号 ${result.username} ${accountAction}，${passwordAction}`;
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
.tenant-page {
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

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.form-summary {
  border-radius: 16px;
  padding: 14px 16px;
  background: rgba(248, 250, 252, 0.9);
  line-height: 1.8;
  color: #334155;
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

.account-cell {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.bind-alert {
  margin-top: 8px;
}

.action-links {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 8px;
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
