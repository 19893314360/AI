<template>
  <section class="page-card room-page">
    <div class="page-header">
      <div>
        <h2>{{ pageTitle }}</h2>
        <p>{{ pageDescription }}</p>
      </div>
      <el-button type="primary" @click="openRoomDialog()">新增房间</el-button>
    </div>

    <el-table v-loading="loading" :data="rows" style="width: 100%" native-scrollbar scrollbar-always-on>
      <el-table-column label="图片" width="120">
        <template #default="{ row }">
          <div class="image-cell">
            <el-image
              v-if="row.coverImageUrl"
              :src="row.coverThumbnailUrl || row.coverImageUrl"
              :preview-src-list="displayImageUrls(row)"
              fit="cover"
              preview-teleported
              class="room-thumb"
            />
            <div v-else class="room-thumb room-thumb-empty">无图</div>
            <div class="table-secondary">{{ displayImageUrls(row).length }} 张</div>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="propertyName" label="房屋信息" min-width="160" />
      <el-table-column prop="roomNo" label="房号" width="100" />
      <el-table-column prop="roomType" label="房型" width="130" />
      <el-table-column prop="area" label="面积" width="100" />
      <el-table-column prop="status" label="状态" width="110">
        <template #default="{ row }">
          <el-tag :type="roomStatusTagType(row.status)">{{ roomStatusLabel(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="contactPhone" label="联系电话" min-width="140" />
      <el-table-column prop="auditStatus" label="审核" width="120">
        <template #default="{ row }">
          <div class="table-summary">
            <el-tag :type="auditStatusTagType(row.auditStatus)">{{ auditStatusLabel(row.auditStatus) }}</el-tag>
            <div class="table-secondary">{{ row.auditRemark || "-" }}</div>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="yearOfferPrice" label="参考价" min-width="140" />
      <el-table-column prop="remark" label="备注" min-width="180" />
      <el-table-column label="操作" fixed="right" min-width="300">
        <template #default="{ row }">
          <div class="action-links">
            <template v-if="isAdmin">
              <el-button link type="success" @click="handleAudit(row, 'APPROVED')" :disabled="row.auditStatus === 'APPROVED'">
                通过
              </el-button>
              <el-button link type="warning" @click="handleAudit(row, 'REJECTED')">驳回</el-button>
            </template>
            <el-button link type="primary" @click="openRoomDialog(row)">编辑</el-button>
            <el-button link type="warning" @click="openOfferPriceDialog(row)">参考价维护</el-button>
            <el-button link type="danger" @click="removeRoom(row)">删除</el-button>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="roomDialogVisible" :title="editingRoomId ? '编辑房间' : '新增房间'" width="520px">
      <el-form label-position="top">
        <el-form-item label="所属房屋">
          <div v-if="readonlyProperty" class="form-summary">
            <div>{{ selectedProperty?.name || "-" }}</div>
            <div>{{ selectedProperty?.address || "未填写地址" }}</div>
          </div>
          <el-select v-else v-model="roomForm.propertyId" placeholder="请选择房屋信息" style="width: 100%">
            <el-option v-for="property in propertyOptions" :key="property.id" :label="property.name" :value="property.id" />
          </el-select>
        </el-form-item>
        <div class="form-grid">
          <el-form-item label="房号">
            <el-input v-model="roomForm.roomNo" placeholder="请输入房号" />
          </el-form-item>
          <el-form-item label="房型">
            <el-input v-model="roomForm.roomType" placeholder="例如：一室一厅" />
          </el-form-item>
        </div>
        <div class="form-grid">
          <el-form-item label="楼层">
            <el-input-number v-model="roomForm.floorNo" :min="1" style="width: 100%" />
          </el-form-item>
          <el-form-item label="面积">
            <el-input v-model="roomForm.area" placeholder="请输入面积" />
          </el-form-item>
        </div>
        <el-form-item label="状态">
          <el-select v-model="roomForm.status" style="width: 100%">
            <el-option label="空置" value="VACANT" />
            <el-option label="已预订" value="RESERVED" />
            <el-option label="在租" value="OCCUPIED" />
          </el-select>
        </el-form-item>
        <el-form-item label="联系电话">
          <el-input v-model="roomForm.contactPhone" placeholder="请输入联系电话" />
        </el-form-item>
        <el-form-item label="房间照片">
          <div class="image-editor">
            <div class="image-toolbar">
              <el-upload :show-file-list="false" :http-request="uploadRoomImage" accept="image/*">
                <el-button :loading="uploadingRoomImage">上传本地图片</el-button>
              </el-upload>
            </div>
            <div v-for="(imageUrl, index) in roomForm.imageUrls" :key="`room-image-${index}`" class="image-editor-card">
              <div class="image-editor-actions">
                <el-radio v-model="roomForm.coverImageIndex" :label="index">设为封面</el-radio>
                <el-button link type="danger" @click="removeImageRow(index)">删除</el-button>
              </div>
              <el-image
                v-if="imageUrl"
                :src="imageUrl"
                :preview-src-list="displayDraftImages()"
                fit="cover"
                preview-teleported
                class="room-preview-image"
              />
            </div>
            <div class="field-tip">可上传多张图片，并设置封面图。</div>
          </div>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="roomForm.remark" type="textarea" :rows="3" placeholder="可选备注" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="roomDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submittingRoom" @click="submitRoom">
          {{ editingRoomId ? "保存修改" : "创建房间" }}
        </el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="offerPriceDialogVisible" title="参考价维护" width="620px">
      <div class="form-summary">
        <div>{{ currentRoom?.propertyName }} / {{ currentRoom?.roomNo }} / {{ currentRoom?.roomType }}</div>
        <div>请选择默认参考价模式，留空的价格不会保存。</div>
      </div>

      <el-form label-position="top" class="offer-form">
        <el-form-item label="默认参考价模式">
          <el-select v-model="offerPriceForm.defaultRentMode" style="width: 100%">
            <el-option label="年租" value="YEAR" />
            <el-option label="月租" value="MONTH" />
            <el-option label="日租" value="DAY" />
          </el-select>
        </el-form-item>

        <div v-for="mode in rentModes" :key="mode.value" class="offer-card">
          <div class="offer-title">{{ mode.label }}</div>
          <div class="form-grid">
            <el-form-item label="最低价">
              <el-input v-model="offerPriceForm[mode.minKey]" placeholder="留空则不保存" />
            </el-form-item>
            <el-form-item label="最高价">
              <el-input v-model="offerPriceForm[mode.maxKey]" placeholder="留空则不保存" />
            </el-form-item>
          </div>
        </div>
      </el-form>

      <template #footer>
        <el-button @click="offerPriceDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submittingOfferPrice" @click="submitOfferPrices">保存参考价</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup lang="ts">
import "@/styles/ep-manage.css";
import { computed, onMounted, reactive, ref } from "vue";
import { ElMessage, ElMessageBox, type UploadRequestOptions } from "element-plus";
import { uploadImage } from "@/api/file";
import { getAdminProperties, type PropertyItem } from "@/api/property";
import { useAuthStore } from "@/stores/auth";
import {
  auditRoom,
  createRoom,
  deleteRoom,
  getAdminRooms,
  getRoomOfferPrices,
  saveRoomOfferPrice,
  updateRoom,
  type AdminRoomItem,
} from "@/api/room";
import { auditStatusLabel, auditStatusTagType, roomStatusLabel, roomStatusTagType } from "@/utils/rentalLabels";

const authStore = useAuthStore();
const loading = ref(false);
const submittingRoom = ref(false);
const submittingOfferPrice = ref(false);
const uploadingRoomImage = ref(false);
const roomDialogVisible = ref(false);
const offerPriceDialogVisible = ref(false);
const editingRoomId = ref<number | null>(null);

const rows = ref<AdminRoomItem[]>([]);
const propertyOptions = ref<PropertyItem[]>([]);
const currentRoom = ref<AdminRoomItem | null>(null);

const isLandlord = computed(() => authStore.user?.role === "LANDLORD");
const isAdmin = computed(() => authStore.user?.role === "ADMIN");
const pageTitle = computed(() => (isLandlord.value ? "我的房间" : "房间管理"));
  const pageDescription = computed(() => {
  if (isAdmin.value) {
    return "维护房间信息，审核公开状态并设置参考价格。";
  }
  return "维护房间信息、图片和参考价格。";
});
const selectedProperty = computed(() => propertyOptions.value.find((item) => item.id === roomForm.propertyId) ?? null);
const readonlyProperty = computed(() => isLandlord.value && propertyOptions.value.length === 1 && !!selectedProperty.value);

const roomForm = reactive({
  propertyId: undefined as number | undefined,
  roomNo: "",
  floorNo: undefined as number | undefined,
  area: "",
  roomType: "",
  status: "VACANT",
  contactPhone: "",
  remark: "",
  imageUrls: [] as string[],
  coverImageIndex: 0,
});

const offerPriceForm = reactive({
  defaultRentMode: "YEAR",
  yearMin: "",
  yearMax: "",
  monthMin: "",
  monthMax: "",
  dayMin: "",
  dayMax: "",
});

const rentModes = [
  { label: "年租参考价", value: "YEAR", minKey: "yearMin", maxKey: "yearMax" },
  { label: "月租参考价", value: "MONTH", minKey: "monthMin", maxKey: "monthMax" },
  { label: "日租参考价", value: "DAY", minKey: "dayMin", maxKey: "dayMax" },
] as const;

onMounted(async () => {
  await Promise.all([loadRooms(), loadProperties()]);
});

async function loadRooms() {
  loading.value = true;
  try {
    const response = await getAdminRooms({ pageSize: 500 });
    rows.value = response.data.list;
  } catch (error: unknown) {
    ElMessage.error(extractMessage(error, "获取房间列表失败"));
  } finally {
    loading.value = false;
  }
}

async function loadProperties() {
  try {
    const response = await getAdminProperties();
    propertyOptions.value = response.data;
    if (isLandlord.value && propertyOptions.value.length === 1 && !editingRoomId.value) {
      roomForm.propertyId = propertyOptions.value[0].id;
    }
  } catch (error: unknown) {
    ElMessage.error(extractMessage(error, "获取房屋信息失败"));
  }
}

function openRoomDialog(row?: AdminRoomItem) {
  editingRoomId.value = row?.id ?? null;
  roomForm.propertyId = row?.propertyId ?? defaultPropertyId();
  roomForm.roomNo = row?.roomNo ?? "";
  roomForm.floorNo = row?.floorNo ?? undefined;
  roomForm.area = row?.area ?? "";
  roomForm.roomType = row?.roomType ?? "";
  roomForm.status = row?.status ?? "VACANT";
  roomForm.contactPhone = row?.contactPhone ?? "";
  roomForm.remark = row?.remark ?? "";
  setImageRows(displayImageUrls(row), row?.coverImageUrl);
  roomDialogVisible.value = true;
}

function defaultPropertyId() {
  if (isLandlord.value && propertyOptions.value.length === 1) {
    return propertyOptions.value[0].id;
  }
  return undefined;
}

async function submitRoom() {
  if (!roomForm.propertyId || !roomForm.roomNo || !roomForm.roomType) {
    ElMessage.warning("请填写完整的房间信息");
    return;
  }
  const normalizedContactPhone = roomForm.contactPhone.trim();
  if (normalizedContactPhone && !/^\d{6,20}$/.test(normalizedContactPhone)) {
    ElMessage.warning("联系电话格式不正确");
    return;
  }

  const imagePayload = buildImagePayload();
  submittingRoom.value = true;
  try {
    const payload = {
      propertyId: roomForm.propertyId,
      roomNo: roomForm.roomNo,
      ...(roomForm.floorNo ? { floorNo: roomForm.floorNo } : {}),
      ...(roomForm.area ? { area: Number(roomForm.area) } : {}),
      roomType: roomForm.roomType,
      status: roomForm.status,
      ...(imagePayload.coverImageUrl ? { coverImageUrl: imagePayload.coverImageUrl } : {}),
      ...(imagePayload.imageUrls.length > 0 ? { imageUrls: imagePayload.imageUrls } : {}),
      ...(normalizedContactPhone ? { contactPhone: normalizedContactPhone } : {}),
      ...(roomForm.remark ? { remark: roomForm.remark } : {}),
    };

    if (editingRoomId.value) {
      await updateRoom(editingRoomId.value, payload);
      ElMessage.success("房间更新成功");
    } else {
      await createRoom(payload);
      ElMessage.success("房间创建成功");
    }

    roomDialogVisible.value = false;
    await loadRooms();
  } catch (error: unknown) {
    ElMessage.error(extractMessage(error, editingRoomId.value ? "更新房间失败" : "创建房间失败"));
  } finally {
    submittingRoom.value = false;
  }
}

async function handleAudit(row: AdminRoomItem, auditStatus: "APPROVED" | "REJECTED") {
  try {
    let auditRemark = "";
    if (auditStatus === "REJECTED") {
      const result = await ElMessageBox.prompt("请输入驳回原因，方便房东修改后重新提交。", "驳回房间", {
        inputPlaceholder: "例如：图片不清晰、房型信息不完整",
        confirmButtonText: "确认驳回",
        cancelButtonText: "取消",
      });
      auditRemark = result.value.trim();
      if (!auditRemark) {
        ElMessage.warning("请填写驳回原因");
        return;
      }
    }

    await auditRoom(row.id, {
      auditStatus,
      ...(auditRemark ? { auditRemark } : {}),
    });
    ElMessage.success(auditStatus === "APPROVED" ? "房间已审核通过" : "房间已驳回");
    await loadRooms();
  } catch (error: unknown) {
    if (error === "cancel" || error === "close") {
      return;
    }
    ElMessage.error(extractMessage(error, "房间审核失败"));
  }
}

async function openOfferPriceDialog(row: AdminRoomItem) {
  currentRoom.value = row;
  offerPriceForm.defaultRentMode = "YEAR";
  offerPriceForm.yearMin = "";
  offerPriceForm.yearMax = "";
  offerPriceForm.monthMin = "";
  offerPriceForm.monthMax = "";
  offerPriceForm.dayMin = "";
  offerPriceForm.dayMax = "";

  try {
    const response = await getRoomOfferPrices(row.id);
    response.data.forEach((item) => {
      if (item.rentMode === "YEAR") {
        offerPriceForm.yearMin = item.minPrice;
        offerPriceForm.yearMax = item.maxPrice;
      } else if (item.rentMode === "MONTH") {
        offerPriceForm.monthMin = item.minPrice;
        offerPriceForm.monthMax = item.maxPrice;
      } else if (item.rentMode === "DAY") {
        offerPriceForm.dayMin = item.minPrice;
        offerPriceForm.dayMax = item.maxPrice;
      }
      if (item.isDefaultDisplay === 1) {
        offerPriceForm.defaultRentMode = item.rentMode;
      }
    });
    offerPriceDialogVisible.value = true;
  } catch (error: unknown) {
    ElMessage.error(extractMessage(error, "获取参考价失败"));
  }
}

async function submitOfferPrices() {
  if (!currentRoom.value) {
    return;
  }

  const payloads = rentModes
    .map((mode) => {
      const minValue = offerPriceForm[mode.minKey];
      const maxValue = offerPriceForm[mode.maxKey];
      if (!minValue || !maxValue) {
        return null;
      }
      return {
        rentMode: mode.value,
        minPrice: Number(minValue),
        maxPrice: Number(maxValue),
        isDefaultDisplay: offerPriceForm.defaultRentMode === mode.value ? 1 : 0,
        status: "ENABLED",
      };
    })
    .filter((item): item is NonNullable<typeof item> => item !== null);

  if (payloads.length === 0) {
    ElMessage.warning("请至少填写一种参考价模式");
    return;
  }

  submittingOfferPrice.value = true;
  try {
    await Promise.all(payloads.map((payload) => saveRoomOfferPrice(currentRoom.value!.id, payload)));
    ElMessage.success("参考价保存成功");
    offerPriceDialogVisible.value = false;
    await loadRooms();
  } catch (error: unknown) {
    ElMessage.error(extractMessage(error, "保存参考价失败"));
  } finally {
    submittingOfferPrice.value = false;
  }
}

async function removeRoom(row: AdminRoomItem) {
  try {
    await ElMessageBox.confirm(`确认删除房间 ${row.propertyName} / ${row.roomNo} 吗？`, "删除确认", {
      type: "warning",
    });
    await deleteRoom(row.id);
    ElMessage.success("房间已删除");
    await loadRooms();
  } catch (error: unknown) {
    if (error === "cancel" || error === "close") {
      return;
    }
    ElMessage.error(extractMessage(error, "删除房间失败"));
  }
}

function displayImageUrls(row?: Pick<AdminRoomItem, "imageUrls" | "coverImageUrl"> | null) {
  if (!row) {
    return [];
  }
  if (row.imageUrls && row.imageUrls.length > 0) {
    return row.imageUrls;
  }
  return row.coverImageUrl ? [row.coverImageUrl] : [];
}

function setImageRows(imageUrls: string[], coverImageUrl?: string) {
  roomForm.imageUrls.splice(0, roomForm.imageUrls.length, ...imageUrls);
  const coverIndex = coverImageUrl ? imageUrls.findIndex((item) => item === coverImageUrl) : -1;
  roomForm.coverImageIndex = coverIndex >= 0 ? coverIndex : 0;
}

function removeImageRow(index: number) {
  roomForm.imageUrls.splice(index, 1);
  if (roomForm.coverImageIndex >= roomForm.imageUrls.length) {
    roomForm.coverImageIndex = Math.max(0, roomForm.imageUrls.length - 1);
  }
}

function buildImagePayload() {
  const entries = roomForm.imageUrls
    .map((imageUrl, index) => ({
      index,
      imageUrl: imageUrl.trim(),
    }))
    .filter((entry) => entry.imageUrl);
  const imageUrls = entries.map((entry) => entry.imageUrl);
  const selectedCover = entries.find((entry) => entry.index === roomForm.coverImageIndex)?.imageUrl ?? imageUrls[0];
  return {
    imageUrls,
    coverImageUrl: selectedCover,
  };
}

function displayDraftImages() {
  return roomForm.imageUrls.map((item) => item.trim()).filter(Boolean);
}

async function uploadRoomImage(options: UploadRequestOptions) {
  uploadingRoomImage.value = true;
  try {
    const response = await uploadImage(options.file as File, "room");
    roomForm.imageUrls.push(response.data.url);
    if (roomForm.imageUrls.length === 1) {
      roomForm.coverImageIndex = 0;
    }
    options.onSuccess(response.data);
    ElMessage.success("房间图片上传成功");
  } catch (error: unknown) {
    options.onError(error as any);
    ElMessage.error(extractMessage(error, "上传房间图片失败"));
  } finally {
    uploadingRoomImage.value = false;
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
.room-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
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

.page-header p {
  margin: 0;
  color: #64748b;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.form-summary {
  border-radius: 12px;
  padding: 12px 14px;
  background: #f8fafc;
  line-height: 1.8;
  color: #334155;
}

.image-cell {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.room-thumb {
  width: 72px;
  height: 72px;
  border-radius: 12px;
  background: #e2e8f0;
}

.room-thumb-empty {
  display: flex;
  align-items: center;
  justify-content: center;
  color: #64748b;
  font-size: 12px;
}

.offer-form {
  margin-top: 16px;
}

.offer-card {
  border-radius: 14px;
  padding: 16px;
  background: #f8fafc;
}

.offer-title {
  margin-bottom: 12px;
  font-weight: 600;
  color: #0f172a;
}

.action-links {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 8px;
}

.room-page :deep(.el-table__body-wrapper) {
  overflow-x: auto !important;
}

.image-editor {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.image-toolbar {
  display: flex;
  justify-content: flex-start;
}

.image-editor-card {
  border-radius: 14px;
  padding: 14px;
  background: #f8fafc;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.image-editor-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
}

.room-preview-image {
  width: 100%;
  height: 180px;
  border-radius: 12px;
  background: #e2e8f0;
}

.table-secondary,
.field-tip {
  color: #64748b;
  font-size: 13px;
  line-height: 1.6;
}

@media (max-width: 768px) {
  .page-header,
  .form-grid {
    grid-template-columns: 1fr;
  }

  .page-header {
    flex-direction: column;
  }
}

.room-page :deep(.el-table-fixed-column--right) {
  position: static !important;
  right: auto !important;
  z-index: auto !important;
  background: transparent !important;
}

.room-page :deep(th.el-table-fixed-column--right),
.room-page :deep(td.el-table-fixed-column--right) {
  box-shadow: none !important;
}
</style>
