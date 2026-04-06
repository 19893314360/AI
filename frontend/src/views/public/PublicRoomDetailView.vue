<template>
  <div class="room-detail-shell">
    <section class="hero-card">
      <div class="hero-copy">
        <RouterLink class="back-link" to="/visitor/rooms">返回房型列表</RouterLink>
        <div class="hero-kicker">房间详情</div>
        <h1>{{ room ? `${room.propertyName} / ${room.roomNo}` : "房源详情" }}</h1>
        <p v-if="room">
          {{ room.propertyAddress }} · {{ room.roomType }} · {{ room.area || "-" }} m²
        </p>
        <div v-if="room" class="hero-tags">
          <el-tag :type="roomStatusTagType(room.status)">{{ roomStatusLabel(room.status) }}</el-tag>
          <span v-if="room.floorNo !== null">楼层 {{ room.floorNo }}</span>
          <span>{{ room.offerPrices.length > 0 ? "可查看参考价" : "价格面议" }}</span>
        </div>
      </div>

      <div class="hero-actions">
        <RouterLink class="ghost-link" to="/login">登录系统</RouterLink>
        <a class="ghost-link ghost-link-alt" href="#contact-card">查看联系方式</a>
      </div>
    </section>

    <el-alert v-if="errorMessage" :title="errorMessage" type="warning" show-icon :closable="false" />

    <template v-else-if="room">
      <section class="gallery-card">
        <div class="gallery-head">
          <div>
            <h2>房间实拍</h2>
            <p>点击图片可查看大图。</p>
          </div>
        </div>
        <el-empty v-if="galleryImages.length === 0" description="暂未上传房间图片" />
        <div v-else class="gallery-grid">
          <el-image
            v-for="imageUrl in galleryImages"
            :key="imageUrl"
            :src="imageUrl"
            :preview-src-list="galleryImages"
            preview-teleported
            fit="cover"
            class="gallery-image"
          />
        </div>
      </section>

      <div class="detail-grid">
        <section class="page-card detail-card">
          <div class="section-head">
            <div>
              <h2>房间信息</h2>
              <p>房间基本信息</p>
            </div>
          </div>
          <div class="info-grid">
            <div class="info-item">
              <span>房源名称</span>
              <strong>{{ room.propertyName }}</strong>
            </div>
            <div class="info-item">
              <span>详细地址</span>
              <strong>{{ room.propertyAddress || "-" }}</strong>
            </div>
            <div class="info-item">
              <span>房号</span>
              <strong>{{ room.roomNo }}</strong>
            </div>
            <div class="info-item">
              <span>房型</span>
              <strong>{{ room.roomType }}</strong>
            </div>
            <div class="info-item">
              <span>面积</span>
              <strong>{{ room.area || "-" }} m²</strong>
            </div>
            <div class="info-item">
              <span>状态</span>
              <strong>{{ roomStatusLabel(room.status) }}</strong>
            </div>
          </div>

          <div class="remark-card">
            <div class="remark-title">房间备注</div>
            <p>{{ room.remark || "暂无备注" }}</p>
          </div>
          <div id="contact-card" class="contact-card">
            <div class="remark-title">联系方式</div>
            <template v-if="room.contactPhone">
              <p class="contact-phone">{{ room.contactPhone }}</p>
              <a class="call-link" :href="`tel:${room.contactPhone}`">拨打电话</a>
            </template>
            <p v-else>房东暂未提供联系电话</p>
          </div>
        </section>

        <section class="page-card price-card">
          <div class="section-head">
            <div>
              <h2>参考价格</h2>
              <p>不同租期的参考价格如下。</p>
            </div>
          </div>
          <el-empty v-if="room.offerPrices.length === 0" description="暂无参考价格" />
          <div v-else class="price-list">
            <article v-for="offer in room.offerPrices" :key="`${offer.rentMode}-${offer.label}`" class="price-item">
              <span>{{ offer.rentModeLabel }}</span>
              <strong>{{ offer.label }}</strong>
              <small>{{ offer.minPrice }} - {{ offer.maxPrice }}</small>
            </article>
          </div>
        </section>
      </div>

    </template>
  </div>
</template>

<script setup lang="ts">
import "@/styles/ep-public.css";
import { computed, onMounted, ref, watch } from "vue";
import { useRoute } from "vue-router";
import { getPublicRoomDetail, type PublicRoomDetail } from "@/api/room";
import { roomStatusLabel, roomStatusTagType } from "@/utils/rentalLabels";

const route = useRoute();
const errorMessage = ref("");
const room = ref<PublicRoomDetail | null>(null);

const galleryImages = computed(() => {
  if (!room.value) {
    return [];
  }
  if (room.value.imageUrls.length > 0) {
    return room.value.imageUrls;
  }
  return room.value.coverImageUrl ? [room.value.coverImageUrl] : [];
});

onMounted(() => {
  void loadRoomDetail();
});

watch(
  () => route.params.roomId,
  () => {
    void loadRoomDetail();
  },
);

async function loadRoomDetail() {
  const roomId = Number(route.params.roomId);
  if (!roomId) {
    errorMessage.value = "房间参数不正确";
    return;
  }

  errorMessage.value = "";
  try {
    const response = await getPublicRoomDetail(roomId);
    room.value = response.data;
  } catch (error: unknown) {
    room.value = null;
    errorMessage.value = extractMessage(error, "获取房间详情失败");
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
.room-detail-shell {
  min-height: 100vh;
  padding: 24px;
}

.hero-card,
.gallery-card,
.detail-card,
.price-card {
  width: min(1240px, 100%);
  margin: 0 auto;
}

.hero-card {
  display: flex;
  justify-content: space-between;
  gap: 24px;
  padding: 28px;
  border-radius: 30px;
  border: 1px solid rgba(148, 163, 184, 0.16);
  background:
    radial-gradient(circle at top left, rgba(214, 160, 75, 0.18), transparent 24%),
    linear-gradient(145deg, rgba(255, 255, 255, 0.88), rgba(255, 255, 255, 0.74));
  box-shadow: 0 18px 48px rgba(32, 43, 58, 0.08);
}

.back-link {
  display: inline-flex;
  margin-bottom: 14px;
  color: #8a683b;
  font-weight: 800;
}

.hero-kicker {
  color: #8a683b;
  font-size: 13px;
  font-weight: 800;
  letter-spacing: 0.1em;
  text-transform: uppercase;
}

.hero-card h1 {
  margin: 14px 0 12px;
  font-size: clamp(30px, 5vw, 52px);
  line-height: 1.08;
}

.hero-card p {
  margin: 0;
  color: var(--ink-soft);
  line-height: 1.9;
}

.hero-tags {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  margin-top: 20px;
}

.hero-tags span {
  border-radius: 999px;
  padding: 8px 12px;
  background: #f6efe4;
  color: #7d5e38;
  font-size: 13px;
  font-weight: 700;
}

.hero-actions {
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-width: 220px;
}

.ghost-link {
  display: inline-flex;
  justify-content: center;
  align-items: center;
  border-radius: 16px;
  padding: 14px 16px;
  background: linear-gradient(145deg, #17353b 0%, #0f766e 100%);
  color: #f8fafc;
  font-weight: 800;
}

.ghost-link-alt {
  background: rgba(214, 160, 75, 0.16);
  color: #8a683b;
}

.gallery-card {
  margin-top: 24px;
}

.gallery-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(240px, 1fr));
  gap: 16px;
  margin-top: 20px;
}

.gallery-image {
  width: 100%;
  height: 220px;
  border-radius: 18px;
  background: #dbe4ea;
}

.detail-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.2fr) minmax(320px, 0.8fr);
  gap: 20px;
  width: min(1240px, 100%);
  margin: 24px auto 0;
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
  margin-top: 18px;
}

.info-item {
  display: flex;
  flex-direction: column;
  gap: 8px;
  border-radius: 18px;
  padding: 16px;
  background: rgba(248, 250, 252, 0.92);
}

.info-item span,
.price-item span {
  color: var(--ink-soft);
  font-size: 13px;
}

.info-item strong,
.price-item strong {
  color: var(--ink-strong);
}

.remark-card {
  margin-top: 18px;
  border-radius: 18px;
  padding: 18px;
  background: linear-gradient(145deg, rgba(255, 247, 237, 0.92), rgba(255, 255, 255, 0.74));
}

.contact-card {
  margin-top: 18px;
  border-radius: 18px;
  padding: 18px;
  background: linear-gradient(145deg, rgba(240, 249, 255, 0.88), rgba(255, 255, 255, 0.72));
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

.contact-phone {
  margin: 0;
  color: var(--ink-strong);
  font-weight: 700;
  letter-spacing: 0.02em;
}

.call-link {
  display: inline-flex;
  justify-content: center;
  align-items: center;
  margin-top: 12px;
  border-radius: 12px;
  padding: 10px 14px;
  background: linear-gradient(145deg, #17353b 0%, #0f766e 100%);
  color: #f8fafc;
  font-weight: 700;
}

.price-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
  margin-top: 18px;
}

.price-item {
  display: flex;
  flex-direction: column;
  gap: 8px;
  border-radius: 18px;
  padding: 18px;
  background: rgba(248, 250, 252, 0.92);
}

.price-item small {
  color: var(--ink-soft);
}

@media (max-width: 980px) {
  .room-detail-shell {
    padding: 18px;
  }

  .hero-card,
  .detail-grid {
    grid-template-columns: 1fr;
    flex-direction: column;
  }

  .hero-actions {
    min-width: 0;
  }

  .info-grid {
    grid-template-columns: 1fr;
  }
}
</style>
