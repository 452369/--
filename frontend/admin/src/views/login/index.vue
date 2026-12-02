<template>
  <div class="login">
    <!-- 左侧品牌区 -->
    <section class="login__brand">
      <div class="login__brand-inner">
        <div class="login__logo" aria-hidden="true">迷</div>
        <h1 class="login__title">迷雾剧场 · 门店管理端</h1>
        <p class="login__slogan">剧本杀门店预约管理系统</p>
        <ul class="login__features">
          <li>剧本库 · 拼局 · 场次 · 订单全流程管理</li>
          <li>DM 排班冲突检测与绩效排行</li>
          <li>会员储值、优惠券与经营统计报表</li>
        </ul>
      </div>
    </section>

    <!-- 右侧登录表单 -->
    <section class="login__panel">
      <div class="login__card">
        <h2 class="login__card-title">账号登录</h2>
        <p class="login__card-sub">请使用门店管理员 / 店员账号登录</p>

        <a-form
          ref="formRef"
          :model="form"
          :rules="rules"
          layout="vertical"
          :disabled="loading"
          @finish="onSubmit"
        >
          <a-form-item label="登录账号" name="username">
            <a-input
              v-model:value="form.username"
              size="large"
              placeholder="请输入登录账号"
              autocomplete="username"
              allow-clear
            >
              <template #prefix><UserOutlined /></template>
            </a-input>
          </a-form-item>

          <a-form-item label="登录密码" name="password">
            <a-input-password
              v-model:value="form.password"
              size="large"
              placeholder="请输入登录密码"
              autocomplete="current-password"
            >
              <template #prefix><LockOutlined /></template>
            </a-input-password>
          </a-form-item>

          <a-button type="primary" size="large" block html-type="submit" :loading="loading" class="login__submit">
            登 录
          </a-button>
        </a-form>

        <a-alert v-if="isDemo" class="login__tip" type="info" show-icon>
          <template #message>
            本地演示账号：admin / manager / staff01，初始密码 <b>123456</b>
          </template>
        </a-alert>
      </div>
      <p class="login__copyright">© {{ year }} 迷雾剧场 · 剧本杀门店预约系统</p>
    </section>
  </div>
</template>

<script setup lang="ts">
/** 登录页：品牌区 + 表单，登录后按 redirect 回跳 */
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { LockOutlined, UserOutlined } from '@ant-design/icons-vue'
import { useUserStore } from '@/stores/user'
import { toast } from '@/utils/feedback'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const formRef = ref<any>(null)
const loading = ref(false)
const year = new Date().getFullYear()
const isDemo = import.meta.env.DEV

const form = reactive({
  username: isDemo ? 'admin' : '',
  password: isDemo ? '123456' : ''
})

const rules = {
  username: [{ required: true, message: '请输入登录账号', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入登录密码', trigger: 'blur' },
    { min: 6, message: '密码长度不少于 6 位', trigger: 'blur' }
  ]
}

async function onSubmit(): Promise<void> {
  loading.value = true
  try {
    await userStore.login({ username: form.username, password: form.password })
    toast.success('登录成功，欢迎回来')
    const redirect = typeof route.query.redirect === 'string' && route.query.redirect
      ? route.query.redirect
      : '/dashboard'
    await router.replace(redirect)
  } catch {
    // 业务错误已由 axios 响应拦截器统一 Toast 提示
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login {
  display: grid;
  grid-template-columns: minmax(420px, 1.05fr) minmax(420px, 1fr);
  min-height: 100vh;
  background: var(--c-bg-base);
}

/* 左侧品牌区：深空紫 + 氛围光斑，与主控台侧边栏同族 */
.login__brand {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: var(--sp-10);
  background: var(--c-sider-grad);
  color: var(--c-sider-text-strong);
  overflow: hidden;
}

.login__brand::before,
.login__brand::after {
  content: '';
  position: absolute;
  border-radius: var(--r-full);
  pointer-events: none;
}

.login__brand::before {
  width: 560px;
  height: 560px;
  right: -180px;
  bottom: -220px;
  background: radial-gradient(circle, rgba(109, 90, 230, 0.4) 0%, transparent 68%);
}

.login__brand::after {
  width: 360px;
  height: 360px;
  left: -140px;
  top: -140px;
  background: radial-gradient(circle, rgba(217, 70, 239, 0.16) 0%, transparent 70%);
}

.login__brand-inner { position: relative; z-index: 1; max-width: 460px; }

.login__logo {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 54px;
  height: 54px;
  border-radius: 14px;
  background: var(--c-sider-active);
  box-shadow: var(--c-sider-active-shadow);
  color: #fff;
  font-size: var(--fs-2xl);
  font-weight: var(--fw-bold);
}

.login__title {
  margin: var(--sp-5) 0 var(--sp-2);
  font-size: var(--fs-2xl);
  font-weight: var(--fw-semibold);
  letter-spacing: 0.5px;
}

.login__slogan {
  margin: 0 0 var(--sp-6);
  font-size: var(--fs-base);
  color: var(--c-sider-text);
}

.login__features {
  margin: 0;
  padding: var(--sp-4) 0 0;
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: var(--sp-3);
  font-size: var(--fs-sm);
  color: var(--c-sider-text);
  border-top: 1px solid var(--c-sider-border);
}

.login__features li {
  padding-left: var(--sp-4);
  position: relative;
}

.login__features li::before {
  content: '';
  position: absolute;
  left: 0;
  top: 8px;
  width: 6px;
  height: 6px;
  border-radius: var(--r-full);
  background: var(--c-sider-active);
}

.login__panel {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: var(--sp-8);
  gap: var(--sp-5);
}

.login__card {
  width: 100%;
  max-width: 380px;
  background: var(--c-bg-elevated);
  border: 1px solid var(--c-border);
  border-radius: var(--r-lg);
  box-shadow: var(--sh-2);
  padding: var(--sp-8) var(--sp-6) var(--sp-6);
}

.login__card-title {
  margin: 0;
  font-size: var(--fs-xl);
  font-weight: var(--fw-semibold);
}

.login__card-sub {
  margin: var(--sp-1) 0 var(--sp-6);
  font-size: var(--fs-sm);
  color: var(--c-text-tertiary);
}

.login__submit { margin-top: var(--sp-1); }

.login__tip { margin-top: var(--sp-5); font-size: var(--fs-xs); }

.login__copyright {
  margin: 0;
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

@media (max-width: 1024px) {
  .login { grid-template-columns: 1fr; }
  .login__brand { display: none; }
}
</style>
