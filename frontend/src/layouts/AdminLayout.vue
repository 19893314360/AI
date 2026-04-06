<template>
  <div class="layout-shell">
    <button
      v-if="isMobileViewport && isMobileNavOpen"
      class="mobile-nav-backdrop"
      type="button"
      aria-label="关闭导航"
      @click="closeMobileNav"
    />

    <aside class="side-nav" :class="{ 'side-nav-open': isMobileNavOpen }">
      <div v-if="isMobileViewport" class="mobile-side-head">
        <span>功能导航</span>
        <button type="button" class="mobile-side-close" @click="closeMobileNav">收起</button>
      </div>
      <div class="brand-panel">
        <div class="brand-mark">R</div>
        <div>
          <div class="brand-name">{{ appStore.systemName }}</div>
          <div class="brand-subtitle">房源与租务管理</div>
        </div>
      </div>

      <div class="user-panel">
        <div class="user-label">当前身份</div>
        <div class="user-name">{{ authStore.user?.username ?? "未登录" }}</div>
        <div class="user-role">{{ roleLabel }}</div>
      </div>

      <nav class="nav-list">
        <RouterLink
          v-for="item in navItems"
          :key="item.to"
          :to="item.to"
          class="nav-link"
          @click="handleNavLinkClick"
        >
          <span class="nav-index">{{ item.index }}</span>
          <span class="nav-copy">
            <strong>{{ item.label }}</strong>
            <small>{{ item.hint }}</small>
          </span>
        </RouterLink>
      </nav>

      <div class="side-footer">
        <RouterLink class="ghost-link" to="/visitor/rooms">浏览房源</RouterLink>
        <button class="logout-btn" type="button" @click="handleLogout">退出登录</button>
      </div>
    </aside>

    <div class="main-shell">
      <header class="topbar">
        <div class="topbar-title-group">
          <button
            v-if="isMobileViewport"
            class="mobile-menu-btn"
            type="button"
            :aria-expanded="isMobileNavOpen"
            aria-label="展开导航"
            @click="toggleMobileNav"
          >
            菜单
          </button>
          <div class="topbar-label">{{ roleLabel }}</div>
          <h1>{{ currentNavTitle }}</h1>
        </div>
        <div class="topbar-actions">
          <div class="topbar-pill">
            <span>当前账号</span>
            <strong>{{ authStore.user?.username ?? "-" }}</strong>
          </div>
        </div>
      </header>

      <main class="content">
        <RouterView />
      </main>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from "vue";
import { useAppStore } from "@/stores/app";
import { isManagementRole, useAuthStore } from "@/stores/auth";
import { useRoute, useRouter } from "vue-router";

const appStore = useAppStore();
const authStore = useAuthStore();
const route = useRoute();
const router = useRouter();
const isMobileViewport = ref(false);
const isMobileNavOpen = ref(false);

type NavItem = {
  to: string;
  label: string;
  hint: string;
  index: string;
};

const navItems = computed<NavItem[]>(() => {
  if (authStore.user?.role === "TENANT") {
    return [
      { to: "/tenant/profile", label: "\u6211\u7684\u4fe1\u606f", hint: "\u7ef4\u62a4\u4e2a\u4eba\u8d44\u6599", index: "01" },
      { to: "/tenant/lease", label: "\u6211\u7684\u79df\u7ea6", hint: "\u67e5\u770b\u5f53\u524d\u79df\u7ea6\u4fe1\u606f", index: "02" },
      { to: "/tenant/receivables", label: "\u6211\u7684\u8d26\u5355", hint: "\u67e5\u770b\u79df\u91d1\u548c\u6c34\u7535\u8d26\u5355", index: "03" },
      { to: "/tenant/meter-readings", label: "\u6284\u8868\u8bb0\u5f55", hint: "\u67e5\u770b\u7528\u91cf\u548c\u7167\u7247", index: "04" },
    ];
  }

  if (authStore.user?.role === "LANDLORD") {
    return [
      { to: "/admin/dashboard", label: "\u7ecf\u8425\u6982\u89c8", hint: "\u67e5\u770b\u7ecf\u8425\u6570\u636e\u548c\u98ce\u9669", index: "01" },
      { to: "/admin/properties", label: "\u6211\u7684\u623f\u5c4b", hint: "\u7ef4\u62a4\u623f\u5c4b\u8d44\u6599", index: "02" },
      { to: "/admin/rooms", label: "\u6211\u7684\u623f\u95f4", hint: "\u7ef4\u62a4\u56fe\u7247\u548c\u53c2\u8003\u4ef7", index: "03" },
      { to: "/admin/leases", label: "\u6211\u7684\u79df\u7ea6", hint: "\u7ef4\u62a4\u5f53\u524d\u548c\u5386\u53f2\u79df\u7ea6", index: "04" },
      { to: "/admin/utilities", label: "\u6211\u7684\u6c34\u7535", hint: "\u7ef4\u62a4\u5355\u4ef7\u548c\u6284\u8868", index: "05" },
      { to: "/admin/receivables", label: "\u6211\u7684\u5e94\u6536", hint: "\u67e5\u770b\u8d26\u5355\u548c\u6536\u6b3e", index: "06" },
      { to: "/admin/operation-logs", label: "\u64cd\u4f5c\u65e5\u5fd7", hint: "\u67e5\u770b\u5173\u952e\u64cd\u4f5c\u8bb0\u5f55", index: "07" },
    ];
  }

  if (authStore.user?.role === "ADMIN") {
    return [
      { to: "/admin/dashboard", label: "\u4eea\u8868\u76d8", hint: "\u67e5\u770b\u5168\u5c40\u7ecf\u8425\u6570\u636e", index: "01" },
      { to: "/admin/invite-codes", label: "\u9080\u8bf7\u7801\u7ba1\u7406", hint: "\u751f\u6210\u548c\u67e5\u770b\u9080\u8bf7\u7801", index: "02" },
      { to: "/admin/properties", label: "\u623f\u5c4b\u4fe1\u606f", hint: "\u67e5\u770b\u623f\u4e1c\u623f\u5c4b\u8d44\u6599", index: "03" },
      { to: "/admin/rooms", label: "\u623f\u95f4\u7ba1\u7406", hint: "\u5ba1\u6838\u623f\u95f4\u548c\u516c\u5f00\u72b6\u6001", index: "04" },
      { to: "/admin/tenants", label: "\u79df\u5ba2\u7ba1\u7406", hint: "\u7ef4\u62a4\u79df\u5ba2\u8d44\u6599\u548c\u8d26\u53f7", index: "05" },
      { to: "/admin/leases", label: "\u79df\u7ea6\u7ba1\u7406", hint: "\u7ef4\u62a4\u5f53\u524d\u548c\u5386\u53f2\u79df\u7ea6", index: "06" },
      { to: "/admin/receivables", label: "\u5e94\u6536\u7ba1\u7406", hint: "\u67e5\u770b\u8d26\u5355\u548c\u6536\u6b3e", index: "07" },
      { to: "/admin/operation-logs", label: "\u64cd\u4f5c\u65e5\u5fd7", hint: "\u67e5\u770b\u5173\u952e\u64cd\u4f5c\u8bb0\u5f55", index: "08" },
    ];
  }

  if (isManagementRole(authStore.user?.role)) {
    return [
      { to: "/admin/dashboard", label: "\u4eea\u8868\u76d8", hint: "\u67e5\u770b\u7ecf\u8425\u6570\u636e", index: "01" },
      { to: "/admin/properties", label: "\u623f\u5c4b\u4fe1\u606f", hint: "\u7ef4\u62a4\u623f\u5c4b\u8d44\u6599", index: "02" },
      { to: "/admin/rooms", label: "\u623f\u95f4\u7ba1\u7406", hint: "\u7ef4\u62a4\u623f\u95f4\u548c\u72b6\u6001", index: "03" },
      { to: "/admin/leases", label: "\u79df\u7ea6\u7ba1\u7406", hint: "\u67e5\u770b\u548c\u7ef4\u62a4\u79df\u7ea6", index: "04" },
      { to: "/admin/receivables", label: "\u5e94\u6536\u7ba1\u7406", hint: "\u67e5\u770b\u8d26\u5355\u548c\u56de\u6b3e", index: "05" },
    ];
  }

  return [];
});

const roleLabel = computed(() => {
  if (authStore.user?.role === "TENANT") {
    return "\u79df\u5ba2\u4e2d\u5fc3";
  }
  if (authStore.user?.role === "LANDLORD") {
    return "\u623f\u4e1c\u5de5\u4f5c\u53f0";
  }
  if (authStore.user?.role === "ADMIN") {
    return "\u7ba1\u7406\u5458\u540e\u53f0";
  }
  return "-";
});

const currentNavTitle = computed(() => {
  const matched = navItems.value.find((item) => route.path.startsWith(item.to));
  return matched?.label ?? appStore.systemName;
});

watch(
  () => route.path,
  () => {
    closeMobileNav();
  },
);

watch(isMobileNavOpen, (open) => {
  if (!isMobileViewport.value) {
    document.body.style.overflow = "";
    return;
  }
  document.body.style.overflow = open ? "hidden" : "";
});

onMounted(() => {
  syncViewportMode();
  window.addEventListener("resize", syncViewportMode);
});

onBeforeUnmount(() => {
  document.body.style.overflow = "";
  window.removeEventListener("resize", syncViewportMode);
});

function syncViewportMode() {
  isMobileViewport.value = window.matchMedia("(max-width: 1180px)").matches;
  if (!isMobileViewport.value) {
    isMobileNavOpen.value = false;
    document.body.style.overflow = "";
  }
}

function toggleMobileNav() {
  if (!isMobileViewport.value) {
    return;
  }
  isMobileNavOpen.value = !isMobileNavOpen.value;
}

function closeMobileNav() {
  isMobileNavOpen.value = false;
}

function handleNavLinkClick() {
  closeMobileNav();
}

function handleLogout() {
  closeMobileNav();
  authStore.logout();
  router.push("/login");
}
</script>

<style scoped>
.layout-shell {
  display: grid;
  grid-template-columns: 300px minmax(0, 1fr);
  min-height: 100vh;
}

.side-nav {
  position: sticky;
  z-index: 30;
  top: 0;
  display: flex;
  flex-direction: column;
  gap: 18px;
  min-height: 100vh;
  padding: 28px 22px;
  background:
    radial-gradient(circle at top, rgba(255, 255, 255, 0.14), transparent 30%),
    linear-gradient(180deg, #17353b 0%, #13212d 100%);
  color: #f5f7f4;
  border-right: 1px solid rgba(255, 255, 255, 0.08);
}

.mobile-side-head,
.mobile-menu-btn,
.mobile-nav-backdrop {
  display: none;
}

.mobile-side-head {
  align-items: center;
  justify-content: space-between;
  border-radius: 18px;
  padding: 12px 14px;
  border: 1px solid rgba(255, 255, 255, 0.14);
  background: rgba(255, 255, 255, 0.08);
  color: #f5f7f4;
  font-weight: 700;
}

.mobile-side-close {
  border: 1px solid rgba(255, 255, 255, 0.2);
  border-radius: 12px;
  padding: 8px 12px;
  background: rgba(255, 255, 255, 0.05);
  color: #f5f7f4;
  font-weight: 700;
}

.brand-panel,
.user-panel,
.nav-link,
.topbar-pill {
  border: 1px solid rgba(255, 255, 255, 0.08);
  background: rgba(255, 255, 255, 0.06);
  backdrop-filter: blur(16px);
}

.brand-panel {
  display: flex;
  gap: 14px;
  align-items: center;
  padding: 18px;
  border-radius: 24px;
}

.brand-mark {
  display: grid;
  place-items: center;
  width: 52px;
  height: 52px;
  border-radius: 18px;
  background: linear-gradient(145deg, #d6a04b 0%, #f0d4a8 100%);
  color: #1b2430;
  font-family: "STZhongsong", "Songti SC", serif;
  font-size: 28px;
}

.brand-name {
  font-size: 22px;
  font-weight: 800;
  letter-spacing: 0.03em;
}

.brand-subtitle,
.user-label,
.nav-copy small {
  color: rgba(236, 245, 244, 0.7);
}

.user-panel {
  padding: 18px;
  border-radius: 22px;
}

.user-name {
  margin-top: 8px;
  font-size: 20px;
  font-weight: 800;
}

.user-role {
  margin-top: 6px;
  color: #f0d4a8;
  font-weight: 700;
}

.nav-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.nav-link {
  display: flex;
  gap: 14px;
  align-items: flex-start;
  padding: 16px;
  border-radius: 20px;
  transition:
    transform 180ms ease,
    background 180ms ease,
    border-color 180ms ease;
}

.nav-link:hover {
  transform: translateX(4px);
  border-color: rgba(255, 255, 255, 0.14);
  background: rgba(255, 255, 255, 0.1);
}

.nav-link.router-link-active {
  background: linear-gradient(145deg, rgba(214, 160, 75, 0.26), rgba(214, 160, 75, 0.14));
  border-color: rgba(240, 212, 168, 0.4);
}

.nav-index {
  min-width: 28px;
  color: rgba(240, 212, 168, 0.86);
  font-weight: 700;
  font-size: 13px;
}

.nav-copy {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.nav-copy strong {
  color: #f7faf9;
  font-size: 15px;
}

.side-footer {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-top: auto;
}

.ghost-link,
.logout-btn {
  border-radius: 18px;
  padding: 14px 16px;
  text-align: center;
  font-weight: 700;
}

.ghost-link {
  border: 1px solid rgba(255, 255, 255, 0.12);
  background: rgba(255, 255, 255, 0.04);
}

.logout-btn {
  border: 0;
  cursor: pointer;
  background: linear-gradient(145deg, #f0d4a8 0%, #d6a04b 100%);
  color: #1b2430;
}

.main-shell {
  min-width: 0;
  padding: 22px 24px 30px;
}

.topbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 18px;
  margin-bottom: 20px;
  padding: 18px 22px;
  border-radius: 26px;
  border: 1px solid rgba(148, 163, 184, 0.16);
  background: rgba(255, 255, 255, 0.6);
  box-shadow: 0 16px 36px rgba(32, 43, 58, 0.08);
  backdrop-filter: blur(16px);
}

.topbar-label {
  color: #8a683b;
  font-size: 13px;
  font-weight: 700;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}

.topbar h1 {
  margin: 8px 0 0;
  font-size: clamp(24px, 3vw, 34px);
}

.topbar-title-group {
  min-width: 0;
}

.mobile-menu-btn {
  align-items: center;
  justify-content: center;
  border: 0;
  border-radius: 12px;
  padding: 8px 14px;
  background: linear-gradient(145deg, #17353b 0%, #0f766e 100%);
  color: #f8fafc;
  font-weight: 700;
  box-shadow: 0 8px 18px rgba(23, 53, 59, 0.18);
}

.topbar-actions {
  display: flex;
  gap: 12px;
  align-items: center;
}

.topbar-pill {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 180px;
  padding: 14px 16px;
  border-radius: 18px;
}

.topbar-pill span {
  color: var(--ink-soft);
  font-size: 13px;
}

.topbar-pill strong {
  color: var(--ink-strong);
  font-size: 16px;
}

.content {
  min-width: 0;
}

@media (max-width: 1180px) {
  .layout-shell {
    grid-template-columns: 1fr;
  }

  .mobile-nav-backdrop {
    display: block;
    position: fixed;
    inset: 0;
    z-index: 25;
    border: 0;
    padding: 0;
    margin: 0;
    background: rgba(8, 15, 20, 0.46);
    backdrop-filter: blur(2px);
  }

  .side-nav {
    position: fixed;
    inset: 0 auto 0 0;
    width: min(84vw, 320px);
    min-height: 100vh;
    padding: 18px;
    transform: translateX(-100%);
    transition: transform 220ms ease;
    box-shadow: 18px 0 42px rgba(8, 15, 20, 0.35);
  }

  .side-nav.side-nav-open {
    transform: translateX(0);
  }

  .mobile-side-head {
    display: flex;
  }

  .mobile-menu-btn {
    display: inline-flex;
    margin-bottom: 12px;
  }

  .nav-list {
    display: flex;
    flex-direction: column;
  }
}

@media (max-width: 768px) {
  .main-shell {
    padding: 16px 16px 24px;
  }

  .topbar {
    flex-direction: column;
    align-items: flex-start;
    padding: 16px;
  }

  .topbar-actions,
  .topbar-pill {
    width: 100%;
  }

}
</style>



