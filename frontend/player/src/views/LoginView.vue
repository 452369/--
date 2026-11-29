<!-- 登录 / 注册：沉浸式氛围封面 + Tab 切换 -->
<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { authApi } from '@/api'
import { useUserStore } from '@/stores/user'
import { toastError, toastSuccess } from '@/utils/toast'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

type Mode = 'login' | 'register'
const mode = ref<Mode>('login')
const submitting = ref(false)

const form = reactive({
  username: '',
  password: '',
  confirm: '',
  nickname: '',
  phone: '',
  captchaCode: '',
})

const captchaKey = ref('')
const captchaImage = ref('')

/** 拉取图形验证码（注册用），失败静默——提交时后端会兜底提示 */
async function refreshCaptcha(): Promise<void> {
  try {
    const vo = await authApi.captcha()
    captchaKey.value = vo.captchaKey
    captchaImage.value = vo.image
  } catch {
    captchaImage.value = ''
  }
}

const errors = reactive<Record<string, string>>({})

const isRegister = computed(() => mode.value === 'register')

const title = computed(() => (isRegister.value ? '加入谜局' : '欢迎回来'))

function switchMode(next: Mode): void {
  if (mode.value === next) return
  mode.value = next
  Object.keys(errors).forEach((key) => delete errors[key])
  if (isRegister.value && !captchaImage.value) void refreshCaptcha()
}

function validate(): boolean {
  Object.keys(errors).forEach((key) => delete errors[key])
  if (!form.username.trim()) errors.username = '请输入账号或手机号'
  else if (form.username.trim().length < 3) errors.username = '账号至少 3 位'
  if (!form.password) errors.password = '请输入密码'
  else if (form.password.length < 6) errors.password = '密码至少 6 位'
  if (isRegister.value) {
    if (!form.phone.trim()) errors.phone = '请输入手机号'
    else if (!/^1[3-9]\d{9}$/.test(form.phone.trim())) errors.phone = '手机号格式不正确'
    if (form.password !== form.confirm) errors.confirm = '两次输入的密码不一致'
    if (!form.captchaCode.trim()) errors.captchaCode = '请输入图形验证码'
  }
  return Object.keys(errors).length === 0
}

async function onSubmit(): Promise<void> {
  if (submitting.value) return
  if (!validate()) return
  submitting.value = true
  try {
    if (isRegister.value) {
      await userStore.register({
        username: form.username.trim(),
        password: form.password,
        phone: form.phone.trim(),
        nickname: form.nickname.trim() || undefined,
        captchaKey: captchaKey.value,
        captchaCode: form.captchaCode.trim(),
      })
      toastSuccess('注册成功，已发放新客券')
    } else {
      await userStore.login({ username: form.username.trim(), password: form.password })
      toastSuccess('登录成功')
    }
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : ''
    await router.replace(redirect || { name: 'home' })
  } catch (error) {
    // 登录/注册接口为 silent，这里统一提示
    const message = error instanceof Error ? error.message : '操作失败，请稍后重试'
    toastError(message)
    // 验证码一次性：失败后自动换一张
    if (isRegister.value) {
      form.captchaCode = ''
      void refreshCaptcha()
    }
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  void refreshCaptcha()
})
</script>

<template>
  <div class="login page">
    <div class="login__hero hero">
      <div class="glow-orb login__orb" />
      <div class="login__brand">
        <p class="login__logo serif">谜局</p>
        <p class="login__slogan">一场剧本，一段人生</p>
      </div>
      <p class="login__desc">预约门店剧本杀 · 拼局 · 会员福利 · 剧评社区</p>
    </div>

    <div class="login__panel">
      <div class="login__tabs" role="tablist">
        <button
          class="login__tab"
          :class="{ 'is-active': !isRegister }"
          type="button"
          role="tab"
          :aria-selected="!isRegister"
          @click="switchMode('login')"
        >
          登录
        </button>
        <button
          class="login__tab"
          :class="{ 'is-active': isRegister }"
          type="button"
          role="tab"
          :aria-selected="isRegister"
          @click="switchMode('register')"
        >
          注册
        </button>
      </div>

      <h1 class="login__title serif">{{ title }}</h1>

      <van-cell-group inset class="login__form">
        <van-field
          v-model="form.username"
          name="username"
          label="账号"
          placeholder="手机号 / 用户名"
          clearable
          autocomplete="username"
          :error="Boolean(errors.username)"
          :error-message="errors.username"
          aria-label="账号"
        />
        <van-field
          v-model="form.password"
          type="password"
          name="password"
          label="密码"
          placeholder="请输入密码"
          clearable
          autocomplete="current-password"
          :error="Boolean(errors.password)"
          :error-message="errors.password"
          aria-label="密码"
        />
        <template v-if="isRegister">
          <van-field
            v-model="form.confirm"
            type="password"
            name="confirm"
            label="确认密码"
            placeholder="请再次输入密码"
            :error="Boolean(errors.confirm)"
            :error-message="errors.confirm"
            aria-label="确认密码"
          />
          <van-field
            v-model="form.nickname"
            name="nickname"
            label="昵称"
            placeholder="选填，默认使用账号"
            clearable
            aria-label="昵称"
          />
          <van-field
            v-model="form.phone"
            type="tel"
            name="phone"
            label="手机号"
            placeholder="用于接收开场提醒"
            clearable
            :error="Boolean(errors.phone)"
            :error-message="errors.phone"
            aria-label="手机号"
          />
          <van-field
            v-model="form.captchaCode"
            name="captchaCode"
            label="验证码"
            placeholder="输入右侧字符"
            maxlength="4"
            clearable
            :error="Boolean(errors.captchaCode)"
            :error-message="errors.captchaCode"
            aria-label="图形验证码"
          >
            <template #right-icon>
              <img
                v-if="captchaImage"
                class="login__captcha"
                :src="captchaImage"
                alt="图形验证码，看不清可点击刷新"
                title="点击刷新"
                @click="refreshCaptcha"
              />
              <span v-else class="login__captcha login__captcha--loading" @click="refreshCaptcha">刷新</span>
            </template>
          </van-field>
        </template>
      </van-cell-group>

      <van-button
        class="login__submit"
        type="primary"
        size="large"
        block
        round
        :loading="submitting"
        loading-text="请稍候..."
        @click="onSubmit"
      >
        {{ isRegister ? '注册并领取新客券' : '进入谜局' }}
      </van-button>

      <p class="login__tips">
        {{ isRegister ? '注册即送新客券，可用于任意剧本抵扣' : '使用门店会员账号登录，可享等级折扣与积分抵扣' }}
      </p>
    </div>
  </div>
</template>

<style scoped>
.login {
  min-height: 100vh;
  background: var(--c-bg-base);
  padding-bottom: var(--sp-8);
}

.login__hero {
  position: relative;
  height: 260px;
  padding: var(--sp-10) var(--page-x) var(--sp-6);
  display: flex;
  flex-direction: column;
  justify-content: flex-end;
  gap: var(--sp-2);
  border-bottom-left-radius: var(--r-xl);
  border-bottom-right-radius: var(--r-xl);
}

.login__orb {
  top: -40px;
  right: -30px;
}

.login__brand {
  display: flex;
  align-items: baseline;
  gap: var(--sp-3);
}

.login__logo {
  font-size: 44px;
  font-weight: var(--fw-bold);
  letter-spacing: 6px;
  color: var(--c-text-primary);
  text-shadow: 0 4px 30px var(--c-brand-a55);
}

.login__slogan {
  font-size: var(--fs-sm);
  color: var(--c-gold);
  letter-spacing: 1px;
}

.login__desc {
  font-size: var(--fs-sm);
  color: var(--c-text-secondary);
}

.login__panel {
  margin-top: calc(-1 * var(--sp-6));
  padding: 0 var(--page-x);
  position: relative;
  z-index: 1;
}

.login__tabs {
  display: inline-flex;
  padding: 3px;
  border-radius: var(--r-full);
  background: var(--c-w-a06);
  border: 1px solid var(--c-border);
}

.login__tab {
  padding: 6px 20px;
  border: none;
  border-radius: var(--r-full);
  background: transparent;
  color: var(--c-text-secondary);
  font-size: var(--fs-sm);
  cursor: pointer;
  transition: all var(--d-base) var(--ease-out);
}

.login__tab.is-active {
  background: var(--g-brand);
  color: var(--c-text-on-brand);
  box-shadow: 0 2px 12px var(--c-brand-a45);
}

.login__title {
  margin: var(--sp-5) 0 var(--sp-4);
  font-size: var(--fs-2xl);
  font-weight: var(--fw-semibold);
  color: var(--c-text-primary);
}

.login__form {
  margin: 0 !important;
  padding: var(--sp-2) 0;
  border-radius: var(--r-lg);
  background: var(--c-bg-elevated);
  border: 1px solid var(--c-border);
}

.login__submit {
  margin-top: var(--sp-6);
}

.login__captcha {
  width: 96px;
  height: 34px;
  border-radius: var(--r-sm);
  cursor: pointer;
  object-fit: cover;
  display: block;
  user-select: none;
}

.login__captcha--loading {
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
  background: var(--c-w-a06);
}

.login__tips {
  margin-top: var(--sp-4);
  text-align: center;
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
  line-height: 1.6;
}
</style>
