<template>
  <div class="login-shell">
    <section class="showcase-panel">
      <div class="showcase-copy">
        <div class="showcase-kicker">租房管理系统</div>
        <h1>覆盖找房、租约、账单和日常管理。</h1>
        <p>房东和租客使用。房东可管理房源与账务，租客可查看租约、账单和抄表记录。</p>
      </div>

      <div class="showcase-metrics">
        <article class="metric-card">
          <span>游客看房</span>
          <strong>浏览房间</strong>
          <small>查看房间图片、状态和参考价格</small>
        </article>
        <article class="metric-card">
          <span>房东经营</span>
          <strong>租务管理</strong>
          <small>处理租约、账单、收款和抄表</small>
        </article>
        <article class="metric-card">
          <span>租客查看</span>
          <strong>个人信息</strong>
          <small>查看当前租约、账单和抄表记录</small>
        </article>
      </div>

      <div class="showcase-strip">
        <div>
          <span class="strip-label">适合角色</span>
          <strong>房东 / 租客</strong>
        </div>
        <RouterLink class="strip-link" to="/visitor/rooms">浏览房源</RouterLink>
      </div>
    </section>

    <section class="auth-panel">
      <div class="auth-card">
        <div class="auth-header">
          <div class="auth-label">系统入口</div>
          <h2>登录或注册</h2>
        </div>

        <el-tabs v-model="activeTab" stretch>
          <el-tab-pane label="账号登录" name="login">
            <el-form label-position="top" @submit.prevent="handleLogin">
              <el-form-item label="账号">
                <el-input v-model="loginForm.username" placeholder="请输入账号" />
              </el-form-item>
              <el-form-item label="密码">
                <el-input
                  v-model="loginForm.password"
                  type="password"
                  placeholder="请输入密码"
                  show-password
                  @keyup.enter="handleLogin"
                />
              </el-form-item>
              
              <el-button type="primary" :loading="submitting" class="submit-btn" @click="handleLogin">
                登录系统
              </el-button>
            </el-form>
          </el-tab-pane>

          <el-tab-pane label="邀请码注册" name="register">
            <el-form label-position="top" @submit.prevent="handleRegister">
              <el-form-item label="自定义账号">
                <el-input v-model="registerForm.username" placeholder="请输入 4-32 位账号" />
              </el-form-item>
              <el-form-item label="密码">
                <el-input v-model="registerForm.password" type="password" placeholder="请输入 6-32 位密码" show-password />
              </el-form-item>
              <el-form-item label="确认密码">
                <el-input
                  v-model="registerForm.confirmPassword"
                  type="password"
                  placeholder="请再次输入密码"
                  show-password
                />
              </el-form-item>
              <el-form-item label="邀请码">
                <el-input v-model="registerForm.inviteCode" placeholder="请输入管理员发放的邀请码" />
              </el-form-item>
              <el-alert
                type="info"
                :closable="false"
                class="helper-alert"
                title="系统会根据邀请码自动识别房东或租客身份。"
              />
              <el-button type="primary" :loading="submitting" class="submit-btn" @click="handleRegister">
                注册并登录
              </el-button>
            </el-form>
          </el-tab-pane>
        </el-tabs>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import "@/styles/ep-auth.css";
import { reactive, ref } from "vue";
import { ElMessage } from "element-plus";
import { useRouter } from "vue-router";
import { getDefaultRouteByRole, useAuthStore } from "@/stores/auth";

const router = useRouter();
const authStore = useAuthStore();
const submitting = ref(false);
const activeTab = ref("login");

const loginForm = reactive({
  username: "",
  password: "",
});

const registerForm = reactive({
  username: "",
  password: "",
  confirmPassword: "",
  inviteCode: "",
});

async function handleLogin() {
  if (!loginForm.username || !loginForm.password) {
    ElMessage.warning("请输入账号和密码");
    return;
  }

  submitting.value = true;
  try {
    await authStore.loginAction(loginForm);
    ElMessage.success("登录成功");
    router.push(getDefaultRouteByRole(authStore.user?.role));
  } catch (error: unknown) {
    ElMessage.error(extractMessage(error, "登录失败"));
  } finally {
    submitting.value = false;
  }
}

async function handleRegister() {
  if (!registerForm.username || !registerForm.password || !registerForm.confirmPassword || !registerForm.inviteCode) {
    ElMessage.warning("请填写完整的注册信息");
    return;
  }
  if (registerForm.username.length < 4 || registerForm.username.length > 32) {
    ElMessage.warning("账号长度需为 4-32 位");
    return;
  }
  if (registerForm.password.length < 6 || registerForm.password.length > 32) {
    ElMessage.warning("密码长度需为 6-32 位");
    return;
  }
  if (registerForm.password !== registerForm.confirmPassword) {
    ElMessage.warning("两次输入的密码不一致");
    return;
  }

  submitting.value = true;
  try {
    await authStore.registerByInviteAction({
      username: registerForm.username,
      password: registerForm.password,
      inviteCode: registerForm.inviteCode,
    });
    ElMessage.success("注册成功");
    router.push(getDefaultRouteByRole(authStore.user?.role));
  } catch (error: unknown) {
    ElMessage.error(extractMessage(error, "注册失败"));
  } finally {
    submitting.value = false;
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
.login-shell {
  display: grid;
  grid-template-columns: minmax(0, 1.15fr) minmax(420px, 0.85fr);
  min-height: 100vh;
}

.showcase-panel,
.auth-panel {
  padding: 32px;
}

.showcase-panel {
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: 28px;
  background:
    radial-gradient(circle at top left, rgba(214, 160, 75, 0.18), transparent 22%),
    radial-gradient(circle at right center, rgba(15, 118, 110, 0.18), transparent 18%),
    linear-gradient(160deg, #17353b 0%, #12202b 100%);
  color: #eff6f5;
}

.showcase-copy {
  max-width: 720px;
}

.showcase-kicker,
.auth-label,
.strip-label {
  font-size: 13px;
  font-weight: 700;
  letter-spacing: 0.12em;
  text-transform: uppercase;
}

.showcase-kicker {
  color: rgba(240, 212, 168, 0.9);
}

.showcase-copy h1 {
  margin: 20px 0 18px;
  color: #f7faf9;
  font-size: clamp(42px, 6vw, 68px);
  line-height: 1.08;
}

.showcase-copy p {
  margin: 0;
  max-width: 680px;
  color: rgba(235, 244, 243, 0.82);
  font-size: 17px;
  line-height: 1.9;
}

.showcase-metrics {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}

.metric-card,
.showcase-strip,
.auth-card {
  border: 1px solid rgba(255, 255, 255, 0.12);
  background: rgba(255, 255, 255, 0.06);
  backdrop-filter: blur(18px);
}

.metric-card {
  display: flex;
  flex-direction: column;
  gap: 10px;
  border-radius: 24px;
  padding: 20px;
}

.metric-card span {
  color: rgba(240, 212, 168, 0.9);
  font-size: 13px;
  font-weight: 700;
}

.metric-card strong {
  color: #f7faf9;
  font-size: 22px;
  font-family: "STZhongsong", "Songti SC", serif;
}

.metric-card small {
  color: rgba(235, 244, 243, 0.72);
  line-height: 1.7;
}

.showcase-strip {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 18px;
  border-radius: 28px;
  padding: 20px 22px;
}

.showcase-strip strong {
  display: block;
  margin-top: 10px;
  color: #f7faf9;
  font-size: 20px;
}

.strip-link {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 16px;
  padding: 14px 18px;
  background: linear-gradient(145deg, #f0d4a8 0%, #d6a04b 100%);
  color: #1b2430;
  font-weight: 800;
  white-space: nowrap;
}

.auth-panel {
  display: grid;
  place-items: center;
}

.auth-card {
  width: min(520px, 100%);
  border-radius: 32px;
  padding: 28px;
  background: rgba(255, 255, 255, 0.82);
  box-shadow: 0 24px 60px rgba(32, 43, 58, 0.12);
}

.auth-header h2 {
  margin: 12px 0 10px;
  font-size: 34px;
}

.auth-header p {
  margin: 0 0 22px;
  color: var(--ink-soft);
  line-height: 1.8;
}



.helper-alert {
  margin-bottom: 16px;
}

@media (max-width: 1080px) {
  .login-shell {
    grid-template-columns: 1fr;
  }

  .showcase-panel {
    min-height: auto;
  }
}

@media (max-width: 768px) {
  .showcase-panel,
  .auth-panel {
    padding: 18px;
  }

  .showcase-metrics {
    grid-template-columns: 1fr;
  }

  .showcase-strip {
    flex-direction: column;
    align-items: flex-start;
  }

  .auth-card {
    padding: 22px;
    border-radius: 24px;
  }
}
</style>
