<template>
  <div class="visitor-shell">
    <section class="hero-section">
      <div class="hero-copy">
        <div class="hero-badge">在线找房</div>
        <h1>查看可租房间</h1>
        <p>可按房屋名称、地址、房号或房型筛选，找到合适房间后可查看详情和联系方式。</p>
        <div class="hero-actions">
          <RouterLink class="primary-link" :to="entryPath">{{ entryLabel }}</RouterLink>
        </div>
      </div>

      <div class="hero-panel">
        <div class="panel-title">可看房间</div>
        <div class="panel-value">{{ pager.total }}</div>
        <div class="panel-subtitle">套房间</div>
        <div class="panel-tags">
          <span>房间图片</span>
          <span>参考价格</span>
          <span>联系电话</span>
        </div>
      </div>
    </section>

    <section class="filter-section">
      <div class="filter-head">
        <div>
          <h2>筛选房间</h2>
          <p>可按关键词和房间状态筛选。</p>
        </div>
      </div>
      <div class="filter-row">
        <el-input
          v-model="filters.keyword"
          placeholder="搜索房屋名称、地址、房号或房型"
          clearable
          @keyup.enter="handleSearch"
        />
        <el-select v-model="filters.status" clearable placeholder="房间状态">
          <el-option label="空置" value="VACANT" />
          <el-option label="已预订" value="RESERVED" />
          <el-option label="在租" value="OCCUPIED" />
        </el-select>
        <el-button type="primary" @click="handleSearch">查询房型</el-button>
      </div>
    </section>

    <section class="result-section">
      <div class="section-header">
        <div>
          <h2>房间列表</h2>
          <p>以下房间支持在线查看详情。</p>
        </div>
      </div>

      <el-empty v-if="!loading && rows.length === 0" description="没有找到符合条件的房间" />

      <div v-else class="room-grid">
        <article v-for="room in rows" :key="room.id" class="room-card">
          <div class="room-media">
            <el-image
              v-if="roomImages(room).length > 0"
              :src="room.coverThumbnailUrl || room.coverImageUrl || roomImages(room)[0]"
              :preview-src-list="roomImages(room)"
              fit="cover"
              preview-teleported
              class="room-cover"
            />
            <div v-else class="room-cover room-cover-empty">暂无房间照片</div>
            <div class="room-media-badge">
              {{ roomImages(room).length > 0 ? `${roomImages(room).length} 张实拍` : "待补充图片" }}
            </div>
          </div>

          <div class="room-card-head">
            <div>
              <div class="room-property">{{ room.propertyName }}</div>
              <h3>{{ room.roomNo }} / {{ room.roomType }}</h3>
            </div>
            <el-tag :type="statusTagType(room.status)">{{ statusText(room.status) }}</el-tag>
          </div>

          <div class="room-highlights">
            <span>{{ room.area || "-" }} m²</span>
            <span>{{ room.yearOfferPrice ? "有参考价" : "价格面议" }}</span>
            <span>{{ roomImages(room).length > 0 ? "可查看图片" : "暂无图片" }}</span>
          </div>

          <div class="room-price-row">
            <div>
              <span class="price-label">参考价格</span>
              <strong>{{ priceLabel(room) }}</strong>
            </div>
            <div class="card-actions">
              <RouterLink class="login-inline detail-inline" :to="`/visitor/rooms/${room.id}`">查看详情</RouterLink>
            </div>
          </div>
        </article>
      </div>

      <div class="pagination-wrap">
        <el-pagination
          background
          layout="prev, pager, next"
          :current-page="pager.pageNum"
          :page-size="pager.pageSize"
          :total="pager.total"
          @current-change="handlePageChange"
        />
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import "@/styles/ep-public.css";
import { computed, onMounted, reactive, ref } from "vue";
import { ElMessage } from "element-plus";
import { getDefaultRouteByRole, isManagementRole, useAuthStore } from "@/stores/auth";
import { getPublicRooms, type PublicRoomItem } from "@/api/room";

const authStore = useAuthStore();
const loading = ref(false);
const rows = ref<PublicRoomItem[]>([]);

const filters = reactive({
  keyword: "",
  status: "",
});

const pager = reactive({
  pageNum: 1,
  pageSize: 12,
  total: 0,
});

const entryPath = computed(() => (authStore.user?.role ? getDefaultRouteByRole(authStore.user.role) : "/login"));
const entryLabel = computed(() => {
  if (authStore.user?.role === "TENANT") {
    return "进入租客中心";
  }
  if (authStore.user?.role === "LANDLORD") {
    return "进入房东中心";
  }
  if (authStore.user?.role === "ADMIN") {
    return "进入管理后台";
  }
  if (isManagementRole(authStore.user?.role)) {
    return "进入管理中心";
  }
  return "账号登录";
});

onMounted(() => {
  void loadRooms();
});

async function loadRooms(pageNum = pager.pageNum) {
  loading.value = true;
  try {
    const response = await getPublicRooms({
      pageNum,
      pageSize: pager.pageSize,
      ...(filters.keyword ? { keyword: filters.keyword } : {}),
      ...(filters.status ? { status: filters.status } : {}),
    });
    rows.value = response.data.list;
    pager.pageNum = response.data.pageNum;
    pager.pageSize = response.data.pageSize;
    pager.total = response.data.total;
  } catch (error: unknown) {
    ElMessage.error(extractMessage(error, "获取房型列表失败"));
  } finally {
    loading.value = false;
  }
}

function handleSearch() {
  pager.pageNum = 1;
  void loadRooms(1);
}

function handlePageChange(pageNum: number) {
  void loadRooms(pageNum);
}

function priceLabel(room: PublicRoomItem) {
  return room.yearOfferPrice?.label || "价格面议";
}

function roomImages(room: PublicRoomItem) {
  if (room.imageUrls?.length) {
    return room.imageUrls;
  }
  return room.coverImageUrl ? [room.coverImageUrl] : [];
}

function statusText(status: string) {
  if (status === "VACANT") {
    return "空置";
  }
  if (status === "RESERVED") {
    return "已预订";
  }
  if (status === "OCCUPIED") {
    return "在租";
  }
  return status;
}

function statusTagType(status: string) {
  if (status === "VACANT") {
    return "success";
  }
  if (status === "RESERVED") {
    return "warning";
  }
  return "info";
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
.visitor-shell {
  min-height: 100vh;
  padding: 32px;
}

.hero-section,
.filter-section,
.result-section {
  width: min(1240px, 100%);
  margin: 0 auto;
}

.hero-section {
  display: grid;
  grid-template-columns: minmax(0, 1.45fr) minmax(320px, 0.75fr);
  gap: 24px;
  align-items: stretch;
}

.hero-copy,
.hero-panel,
.filter-section,
.result-section {
  border-radius: 30px;
  border: 1px solid rgba(148, 163, 184, 0.16);
  box-shadow: 0 18px 50px rgba(32, 43, 58, 0.08);
  backdrop-filter: blur(18px);
}

.hero-copy {
  padding: 34px;
  background:
    radial-gradient(circle at top left, rgba(214, 160, 75, 0.18), transparent 22%),
    linear-gradient(145deg, rgba(255, 255, 255, 0.88), rgba(255, 255, 255, 0.76));
}

.hero-badge {
  display: inline-flex;
  border-radius: 999px;
  padding: 8px 14px;
  background: rgba(214, 160, 75, 0.16);
  color: #8a683b;
  font-weight: 800;
}

.hero-copy h1 {
  margin: 18px 0 14px;
  font-size: clamp(34px, 5vw, 58px);
  line-height: 1.08;
}

.hero-copy p {
  margin: 0;
  max-width: 720px;
  color: var(--ink-soft);
  font-size: 16px;
  line-height: 1.9;
}

.hero-actions {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
  margin-top: 28px;
}

.primary-link,
.secondary-link,
.login-inline {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 16px;
  padding: 12px 18px;
  font-weight: 800;
}

.primary-link {
  background: linear-gradient(145deg, #17353b 0%, #0f766e 100%);
  color: #f8fafc;
}

.secondary-link,
.login-inline {
  background: rgba(214, 160, 75, 0.14);
  color: #8a683b;
}

.hero-panel {
  display: flex;
  flex-direction: column;
  justify-content: center;
  padding: 30px;
  background:
    radial-gradient(circle at top right, rgba(214, 160, 75, 0.2), transparent 24%),
    linear-gradient(160deg, #17353b 0%, #12202b 100%);
  color: #eef5f4;
}

.panel-title {
  opacity: 0.78;
  letter-spacing: 0.06em;
}

.panel-value {
  margin: 12px 0 8px;
  font-size: clamp(48px, 8vw, 84px);
  font-weight: 800;
  line-height: 1;
}

.panel-subtitle {
  color: rgba(239, 245, 244, 0.76);
}

.panel-tags {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  margin-top: 24px;
}

.panel-tags span {
  border-radius: 999px;
  padding: 8px 12px;
  background: rgba(255, 255, 255, 0.08);
  color: #f0d4a8;
  font-size: 13px;
  font-weight: 700;
}

.filter-section,
.result-section {
  margin-top: 24px;
  padding: 24px;
  background: rgba(255, 255, 255, 0.72);
}

.filter-head h2,
.section-header h2 {
  margin: 0 0 8px;
}

.filter-head p,
.section-header p {
  margin: 0;
  color: var(--ink-soft);
}

.filter-row {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 180px 140px;
  gap: 12px;
  margin-top: 18px;
}

.room-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(290px, 1fr));
  gap: 20px;
  margin-top: 24px;
}

.room-card {
  display: flex;
  flex-direction: column;
  gap: 18px;
  border-radius: 24px;
  padding: 18px;
  background: rgba(255, 255, 255, 0.82);
  border: 1px solid rgba(148, 163, 184, 0.16);
  box-shadow: 0 16px 36px rgba(32, 43, 58, 0.08);
}

.room-media {
  position: relative;
}

.room-cover {
  width: 100%;
  height: 240px;
  border-radius: 18px;
  background: #dbe4ea;
}

.room-cover-empty {
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--ink-soft);
}

.room-media-badge {
  position: absolute;
  left: 12px;
  bottom: 12px;
  border-radius: 999px;
  padding: 7px 11px;
  background: rgba(18, 32, 43, 0.76);
  color: #f8fafc;
  font-size: 12px;
  font-weight: 700;
}

.room-card-head {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: flex-start;
}

.room-property {
  color: var(--ink-soft);
  font-size: 13px;
}

.room-card h3 {
  margin: 8px 0 0;
  font-size: 24px;
}

.room-highlights {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.room-highlights span {
  border-radius: 999px;
  padding: 8px 12px;
  background: #f6efe4;
  color: #7d5e38;
  font-size: 13px;
  font-weight: 700;
}

.room-price-row {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: center;
  margin-top: auto;
}

.card-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.price-label {
  display: block;
  margin-bottom: 6px;
  color: var(--ink-soft);
  font-size: 13px;
}

.room-price-row strong {
  color: var(--ink-strong);
  font-size: 22px;
}

.detail-inline {
  background: linear-gradient(145deg, #17353b 0%, #0f766e 100%);
  color: #f8fafc;
}

.pagination-wrap {
  display: flex;
  justify-content: center;
  margin-top: 30px;
}

@media (max-width: 960px) {
  .visitor-shell {
    padding: 18px;
  }

  .hero-section {
    grid-template-columns: 1fr;
  }

  .filter-row {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 640px) {
  .hero-copy,
  .hero-panel,
  .filter-section,
  .result-section {
    border-radius: 22px;
  }

  .hero-copy,
  .hero-panel,
  .filter-section,
  .result-section {
    padding: 20px;
  }

  .room-price-row {
    flex-direction: column;
    align-items: flex-start;
  }

  .card-actions {
    width: 100%;
  }
}
</style>

