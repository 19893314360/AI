import { createRouter, createWebHistory } from "vue-router";
import { getDefaultRouteByRole, readStoredUser, type UserRole } from "@/stores/auth";

const MANAGEMENT_ROLES: UserRole[] = ["ADMIN", "LANDLORD"];
const ADMIN_ONLY_ROLES: UserRole[] = ["ADMIN"];
const LANDLORD_ONLY_ROLES: UserRole[] = ["LANDLORD"];

const AdminLayout = () => import("@/layouts/AdminLayout.vue");
const LoginView = () => import("@/views/LoginView.vue");
const DashboardView = () => import("@/views/admin/DashboardView.vue");
const InviteCodeListView = () => import("@/views/admin/InviteCodeListView.vue");
const LeaseListView = () => import("@/views/admin/LeaseListView.vue");
const OperationLogListView = () => import("@/views/admin/OperationLogListView.vue");
const PropertyListView = () => import("@/views/admin/PropertyListView.vue");
const ReceivableListView = () => import("@/views/admin/ReceivableListView.vue");
const RoomListView = () => import("@/views/admin/RoomListView.vue");
const TenantListView = () => import("@/views/admin/TenantListView.vue");
const UtilityManageView = () => import("@/views/admin/UtilityManageView.vue");
const MyProfileView = () => import("@/views/tenant/MyProfileView.vue");
const MyLeaseView = () => import("@/views/tenant/MyLeaseView.vue");
const MyMeterReadingsView = () => import("@/views/tenant/MyMeterReadingsView.vue");
const MyReceivablesView = () => import("@/views/tenant/MyReceivablesView.vue");
const PublicRoomDetailView = () => import("@/views/public/PublicRoomDetailView.vue");
const PublicRoomListView = () => import("@/views/public/PublicRoomListView.vue");

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: "/login",
      name: "login",
      component: LoginView,
      meta: {
        public: true,
      },
    },
    {
      path: "/visitor/rooms",
      name: "visitor-rooms",
      component: PublicRoomListView,
      meta: {
        public: true,
      },
    },
    {
      path: "/visitor/rooms/:roomId",
      name: "visitor-room-detail",
      component: PublicRoomDetailView,
      meta: {
        public: true,
      },
    },
    {
      path: "/",
      component: AdminLayout,
      redirect: () => {
        const storedUser = readStoredUser();
        return getDefaultRouteByRole(storedUser?.role);
      },
      children: [
        {
          path: "/admin/dashboard",
          name: "admin-dashboard",
          component: DashboardView,
          meta: {
            roles: MANAGEMENT_ROLES,
          },
        },
        {
          path: "/admin/invite-codes",
          name: "admin-invite-codes",
          component: InviteCodeListView,
          meta: {
            roles: ADMIN_ONLY_ROLES,
          },
        },
        {
          path: "/admin/operation-logs",
          name: "admin-operation-logs",
          component: OperationLogListView,
          meta: {
            roles: MANAGEMENT_ROLES,
          },
        },
        {
          path: "/admin/properties",
          name: "admin-properties",
          component: PropertyListView,
          meta: {
            roles: MANAGEMENT_ROLES,
          },
        },
        {
          path: "/admin/rooms",
          name: "admin-rooms",
          component: RoomListView,
          meta: {
            roles: MANAGEMENT_ROLES,
          },
        },
        {
          path: "/admin/leases",
          name: "admin-leases",
          component: LeaseListView,
          meta: {
            roles: MANAGEMENT_ROLES,
          },
        },
        {
          path: "/admin/tenants",
          name: "admin-tenants",
          component: TenantListView,
          meta: {
            roles: ADMIN_ONLY_ROLES,
          },
        },
        {
          path: "/admin/receivables",
          name: "admin-receivables",
          component: ReceivableListView,
          meta: {
            roles: MANAGEMENT_ROLES,
          },
        },
        {
          path: "/admin/utilities",
          name: "admin-utilities",
          component: UtilityManageView,
          meta: {
            roles: LANDLORD_ONLY_ROLES,
          },
        },
        {
          path: "/tenant/profile",
          name: "tenant-profile",
          component: MyProfileView,
          meta: {
            roles: ["TENANT"],
          },
        },
        {
          path: "/tenant/lease",
          name: "tenant-lease",
          component: MyLeaseView,
          meta: {
            roles: ["TENANT"],
          },
        },
        {
          path: "/tenant/receivables",
          name: "tenant-receivables",
          component: MyReceivablesView,
          meta: {
            roles: ["TENANT"],
          },
        },
        {
          path: "/tenant/meter-readings",
          name: "tenant-meter-readings",
          component: MyMeterReadingsView,
          meta: {
            roles: ["TENANT"],
          },
        },
      ],
    },
  ],
});

export default router;

router.beforeEach((to) => {
  const token = localStorage.getItem("rental-system-token");
  const storedUser = readStoredUser();

  if (to.path === "/") {
    if (token && storedUser) {
      return { path: getDefaultRouteByRole(storedUser.role) };
    }
    if (token && !storedUser) {
      localStorage.removeItem("rental-system-token");
      localStorage.removeItem("rental-system-user");
      return { path: "/login" };
    }
    return { path: "/visitor/rooms" };
  }

  if (to.meta.public) {
    if (to.path === "/login" && token) {
      if (!storedUser) {
        localStorage.removeItem("rental-system-token");
        localStorage.removeItem("rental-system-user");
        return true;
      }
      return { path: getDefaultRouteByRole(storedUser.role) };
    }
    return true;
  }

  if (!token) {
    return { path: "/login" };
  }

  const requiredRoles = Array.from(
    new Set(
      to.matched.flatMap((record) => ((record.meta.roles as UserRole[] | undefined) ?? [])),
    ),
  );

  if (requiredRoles.length === 0) {
    return true;
  }

  if (!storedUser) {
    localStorage.removeItem("rental-system-token");
    localStorage.removeItem("rental-system-user");
    return { path: "/login" };
  }

  if (!requiredRoles.includes(storedUser.role)) {
    return { path: getDefaultRouteByRole(storedUser.role) };
  }

  return true;
});
