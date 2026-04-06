<template>
  <section class="property-page">
    <section class="hero-panel">
      <div>
        <div class="hero-kicker">房屋资料</div>
        <h2>房屋资料管理</h2>
        <p>维护房屋名称、地址和备注。</p>
      </div>
      <div class="hero-stats">
        <article class="stat-card">
          <span>房源总数</span>
          <strong>{{ rows.length }}</strong>
        </article>
        <article class="stat-card warm">
          <span>已填备注</span>
          <strong>{{ remarkedPropertyCount }}</strong>
        </article>
        <el-button type="primary" @click="openPropertyDialog()">新增房源</el-button>
      </div>
    </section>

    <section class="page-card property-table-card">
      <div class="section-header">
        <div>
          <h3>房源列表</h3>
          <p>可在房屋下继续创建房间。</p>
        </div>
      </div>

      <el-table v-loading="loading" :data="rows" style="width: 100%">
        <el-table-column label="房源信息" min-width="300">
          <template #default="{ row }">
            <div class="table-summary">
              <div class="table-primary">{{ row.name }}</div>
              <div class="table-secondary">{{ row.address }}</div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="资料完整度" width="140">
          <template #default="{ row }">
            <el-tag :type="row.remark ? 'success' : 'info'">
              {{ row.remark ? "已补充备注" : "基础资料" }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="220" show-overflow-tooltip />
        <el-table-column label="操作" width="180">
          <template #default="{ row }">
            <div class="action-links">
              <el-button link type="primary" @click="openPropertyDialog(row)">编辑</el-button>
              <el-button link type="danger" @click="removeProperty(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </section>

    <el-dialog v-model="dialogVisible" :title="editingPropertyId ? '编辑房源' : '新增房源'" width="520px">
      <el-form label-position="top">
        <el-form-item label="房源名称">
          <el-input v-model="form.name" placeholder="例如：幸福公寓" />
        </el-form-item>
        <el-form-item label="地址">
          <el-input v-model="form.address" placeholder="请输入房源地址" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="3" placeholder="可选备注" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitProperty">
          {{ editingPropertyId ? "保存修改" : "创建房源" }}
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
  createProperty,
  deleteProperty,
  getAdminProperties,
  updateProperty,
  type PropertyItem,
} from "@/api/property";

const loading = ref(false);
const submitting = ref(false);
const dialogVisible = ref(false);
const editingPropertyId = ref<number | null>(null);
const rows = ref<PropertyItem[]>([]);

const remarkedPropertyCount = computed(() => rows.value.filter((item) => item.remark).length);

const form = reactive({
  name: "",
  address: "",
  remark: "",
});

onMounted(loadProperties);

async function loadProperties() {
  loading.value = true;
  try {
    const response = await getAdminProperties();
    rows.value = response.data;
  } catch (error: unknown) {
    ElMessage.error(extractMessage(error, "获取房源列表失败"));
  } finally {
    loading.value = false;
  }
}

function openPropertyDialog(row?: PropertyItem) {
  editingPropertyId.value = row?.id ?? null;
  form.name = row?.name ?? "";
  form.address = row?.address ?? "";
  form.remark = row?.remark ?? "";
  dialogVisible.value = true;
}

async function submitProperty() {
  if (!form.name || !form.address) {
    ElMessage.warning("请填写完整的房源信息");
    return;
  }

  submitting.value = true;
  try {
    const payload = {
      name: form.name,
      address: form.address,
      ...(form.remark ? { remark: form.remark } : {}),
    };

    if (editingPropertyId.value) {
      await updateProperty(editingPropertyId.value, payload);
      ElMessage.success("房源更新成功");
    } else {
      await createProperty(payload);
      ElMessage.success("房源创建成功");
    }

    dialogVisible.value = false;
    await loadProperties();
  } catch (error: unknown) {
    ElMessage.error(extractMessage(error, editingPropertyId.value ? "更新房源失败" : "创建房源失败"));
  } finally {
    submitting.value = false;
  }
}

async function removeProperty(row: PropertyItem) {
  try {
    await ElMessageBox.confirm(`确认删除房源“${row.name}”吗？`, "删除确认", {
      type: "warning",
    });
    await deleteProperty(row.id);
    ElMessage.success("房源已删除");
    await loadProperties();
  } catch (error: unknown) {
    if (error === "cancel" || error === "close") {
      return;
    }
    ElMessage.error(extractMessage(error, "删除房源失败"));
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
.property-page {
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
  line-height: 1.12;
}

.hero-panel p,
.section-header p,
.table-secondary {
  color: var(--ink-soft);
}

.hero-panel p {
  max-width: 720px;
  margin: 0;
  line-height: 1.9;
}

.hero-stats {
  display: flex;
  align-items: stretch;
  gap: 14px;
  min-width: 320px;
}

.stat-card {
  display: flex;
  flex-direction: column;
  justify-content: center;
  min-width: 130px;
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

.property-table-card {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.section-header h3 {
  margin: 0 0 8px;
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
  gap: 4px 8px;
  flex-wrap: wrap;
}

@media (max-width: 900px) {
  .hero-panel,
  .hero-stats {
    flex-direction: column;
  }

  .hero-stats {
    min-width: 0;
  }
}
</style>
