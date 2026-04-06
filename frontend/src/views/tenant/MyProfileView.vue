<template>
  <section class="profile-page">
    <section class="hero-panel">
      <div>
        <div class="hero-kicker">我的信息</div>
        <h2>租客资料维护</h2>
        <p>您可以维护姓名、手机号和紧急联系人信息。</p>
      </div>
      <div class="hero-stats">
        <article class="stat-card">
          <span>账号</span>
          <strong>{{ profile?.username || "-" }}</strong>
        </article>
        <article class="stat-card warm">
          <span>手机号</span>
          <strong>{{ profile?.phone || "-" }}</strong>
        </article>
      </div>
    </section>

    <section class="page-card form-card">
      <div class="page-header">
        <div>
          <h2>个人资料</h2>
          <p>保存后立即生效。</p>
        </div>
      </div>

      <el-alert v-if="errorMessage" :title="errorMessage" type="warning" show-icon :closable="false" />

      <el-form v-else v-loading="loading" :model="form" label-width="110px" class="profile-form">
        <el-form-item label="姓名">
          <el-input v-model="form.name" maxlength="50" placeholder="请输入姓名" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="form.phone" maxlength="20" placeholder="请输入手机号" />
        </el-form-item>
        <el-form-item label="身份证号">
          <el-input v-model="form.idCardNo" maxlength="32" placeholder="选填" />
        </el-form-item>
        <el-form-item label="紧急联系人">
          <el-input v-model="form.emergencyContact" maxlength="64" placeholder="选填" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="4" maxlength="500" show-word-limit placeholder="选填" />
        </el-form-item>

        <div class="form-actions">
          <el-button :disabled="!profile || saving" @click="resetForm">重置</el-button>
          <el-button type="primary" :loading="saving" @click="submitForm">保存</el-button>
        </div>
      </el-form>
    </section>
  </section>
</template>

<script setup lang="ts">
import "@/styles/ep-tenant.css";
import { ElMessage } from "element-plus";
import { onMounted, reactive, ref } from "vue";
import { getTenantMyProfile, type TenantProfile, updateTenantMyProfile } from "@/api/tenant";

const loading = ref(false);
const saving = ref(false);
const errorMessage = ref("");
const profile = ref<TenantProfile | null>(null);

const form = reactive({
  name: "",
  phone: "",
  idCardNo: "",
  emergencyContact: "",
  remark: "",
});

onMounted(() => {
  void loadProfile();
});

async function loadProfile() {
  loading.value = true;
  errorMessage.value = "";
  try {
    const response = await getTenantMyProfile();
    applyProfile(response.data);
  } catch (error: unknown) {
    errorMessage.value = extractMessage(error, "获取个人资料失败");
  } finally {
    loading.value = false;
  }
}

function applyProfile(data: TenantProfile) {
  profile.value = data;
  form.name = data.name || "";
  form.phone = data.phone || "";
  form.idCardNo = data.idCardNo || "";
  form.emergencyContact = data.emergencyContact || "";
  form.remark = data.remark || "";
}

function resetForm() {
  if (!profile.value) {
    return;
  }
  applyProfile(profile.value);
}

async function submitForm() {
  const normalizedName = form.name.trim();
  const normalizedPhone = form.phone.trim();
  if (!normalizedName) {
    ElMessage.warning("请填写姓名");
    return;
  }
  if (!normalizedPhone) {
    ElMessage.warning("请填写手机号");
    return;
  }
  if (!/^\d{6,20}$/.test(normalizedPhone)) {
    ElMessage.warning("手机号格式不正确");
    return;
  }

  saving.value = true;
  try {
    const response = await updateTenantMyProfile({
      name: normalizedName,
      phone: normalizedPhone,
      idCardNo: form.idCardNo.trim(),
      emergencyContact: form.emergencyContact.trim(),
      remark: form.remark.trim(),
    });
    applyProfile(response.data);
    ElMessage.success("个人资料已保存");
  } catch (error: unknown) {
    ElMessage.error(extractMessage(error, "保存个人资料失败"));
  } finally {
    saving.value = false;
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
.profile-page {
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
  color: var(--ink-soft);
  line-height: 1.9;
}

.hero-stats {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
  min-width: 360px;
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
  color: var(--ink-strong);
  font-size: 20px;
}

.form-card {
  padding: 24px;
}

.page-header h2 {
  margin: 0;
}

.page-header p {
  margin: 6px 0 0;
  color: var(--ink-soft);
}

.profile-form {
  margin-top: 16px;
  max-width: 720px;
}

.form-actions {
  display: flex;
  gap: 10px;
  justify-content: flex-end;
  margin-top: 10px;
}

@media (max-width: 960px) {
  .hero-panel {
    flex-direction: column;
  }

  .hero-stats {
    min-width: 0;
  }
}

@media (max-width: 768px) {
  .form-card {
    padding: 18px;
  }
}
</style>
