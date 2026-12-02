<!-- 我的：仿美团个人中心（头像/会员卡/订单四宫格/快捷入口/钱包） -->
<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { authApi } from '@/api'
import UserAvatar from '@/components/UserAvatar.vue'
import AvatarPicker from '@/components/AvatarPicker.vue'
import { useMemberStore } from '@/stores/member'
import { useUserStore } from '@/stores/user'
import { formatMoney, maskPhone } from '@/utils/format'
import { confirm, toastError, toastSuccess } from '@/utils/toast'

const router = useRouter()
const userStore = useUserStore()
const memberStore = useMemberStore()

const showPassword = ref(false)
const pwdSubmitting = ref(false)
const pwd = ref({ oldPassword: '', newPassword: '', confirm: '' })

/* ---------------- 头像与资料 ---------------- */
const showAvatar = ref(false)
const showActions = ref(false)
const showEdit = ref(false)
const savingProfile = ref(false)
const editForm = ref({ nickname: '', gender: 0, signature: '', phone: '' })

const GENDERS = [
  { label: '保密', value: 0 },
  { label: '男', value: 1 },
  { label: '女', value: 2 }
]

function openEdit(): void {
  editForm.value = {
    nickname: profile.value?.nickname ?? '',
    gender: Number(profile.value?.gender ?? 0),
    signature: profile.value?.signature ?? '',
    phone: profile.value?.phone ?? ''
  }
  showEdit.value = true
}

/** 选预设头像 */
async function onPickAvatar(value: string): Promise<void> {
  try {
    await userStore.updateProfile({ avatar: value })
    toastSuccess('头像已更新')
  } catch {
    /* 拦截器已提示 */
  }
}

function onAvatarUploaded(): void {
  toastSuccess('头像已更新')
}

/** 保存资料：只提交有变化的字段 */
async function onSaveProfile(): Promise<void> {
  const nickname = editForm.value.nickname.trim()
  if (!nickname) {
    toastError('昵称不能为空')
    return
  }
  if (nickname.length > 20) {
    toastError('昵称最多 20 个字')
    return
  }
  if (editForm.value.phone && !/^1[3-9]\d{9}$/.test(editForm.value.phone)) {
    toastError('手机号格式不正确')
    return
  }

  const payload: Record<string, unknown> = {}
  if (nickname !== (profile.value?.nickname ?? '')) payload.nickname = nickname
  if (Number(editForm.value.gender) !== Number(profile.value?.gender ?? 0)) payload.gender = Number(editForm.value.gender)
  if (editForm.value.signature !== (profile.value?.signature ?? '')) payload.signature = editForm.value.signature
  if (editForm.value.phone !== (profile.value?.phone ?? '')) payload.phone = editForm.value.phone

  if (Object.keys(payload).length === 0) {
    showEdit.value = false
    return
  }

  savingProfile.value = true
  try {
    await userStore.updateProfile(payload)
    toastSuccess('资料已保存')
    showEdit.value = false
  } catch {
    /* 拦截器已提示 */
  } finally {
    savingProfile.value = false
  }
}

const profile = computed(() => userStore.profile)
const levelName = computed(() => memberStore.currentLevel?.name || memberStore.info?.levelName || '普通会员')
const balanceText = computed(() => formatMoney(memberStore.totalBalance))

/** 订单四宫格：全部 / 待支付 / 待使用 / 退款售后 */
const orderEntries = [
  { label: '全部订单', icon: 'bill-o', status: 'ALL' },
  { label: '待支付', icon: 'clock-o', status: 'PENDING_PAY' },
  { label: '待使用', icon: 'coupon-o', status: 'PAID' },
  { label: '退款/售后', icon: 'after-sale', status: 'AFTER_SALE' }
] as const

/** 快捷入口 */
const entries = computed(() => [
  { label: '我的拼局', icon: 'friends-o', name: 'groups', tip: '我参与的拼局' },
  { label: '我的评价', icon: 'chat-o', name: 'my-reviews', tip: '写过的剧评' },
  { label: '我的券包', icon: 'coupon-o', name: 'member-coupons', tip: `${memberStore.couponTotal || 0} 张可用` },
  { label: '会员中心', icon: 'diamond-o', name: 'member', tip: levelName.value }
])

function goOrders(status: string): void {
  void router.push({ name: 'orders', query: status === 'ALL' ? {} : { status } })
}

/** 点头像 → 我的评价 */
function goReviews(): void {
  void router.push({ name: 'my-reviews' })
}

async function load(): Promise<void> {
  await userStore.fetchMe().catch(() => undefined)
  await memberStore.fetchInfo().catch(() => undefined)
  await memberStore.fetchLevels().catch(() => [])
  // 券包数量用于资产概览展示，只取 1 条记录拿 total 即可
  await memberStore.fetchCoupons('UNUSED', 1, 1).catch(() => [])
}

async function onLogout(): Promise<void> {
  const ok = await confirm({ title: '退出登录', message: '确定要退出当前账号吗？', danger: true })
  if (!ok) return
  await userStore.logout()
  toastSuccess('已退出登录')
  await router.replace({ name: 'login' })
}

async function onSubmitPassword(): Promise<void> {
  if (!pwd.value.oldPassword || pwd.value.newPassword.length < 6) {
    toastError('请填写原密码，新密码至少 6 位')
    return
  }
  if (pwd.value.newPassword !== pwd.value.confirm) {
    toastError('两次输入的新密码不一致')
    return
  }
  pwdSubmitting.value = true
  try {
    await authApi.updatePassword({
      oldPassword: pwd.value.oldPassword,
      newPassword: pwd.value.newPassword,
    })
    toastSuccess('密码修改成功')
    showPassword.value = false
    pwd.value = { oldPassword: '', newPassword: '', confirm: '' }
  } finally {
    pwdSubmitting.value = false
  }
}

onMounted(() => {
  void load()
})
</script>

<template>
  <div class="profile page page--tabbar">
    <!-- 头部：头像（点击进我的评价）+ 昵称 + 设置 -->
    <header class="pf-head">
      <div class="glow-orb pf-head__orb" />
      <button class="pf-avatar" type="button" aria-label="查看我的评价" @click="goReviews">
        <UserAvatar :name="userStore.nickname" :seed="profile?.id" :src="profile?.avatar" :size="58" />
        <span class="pf-avatar__ring" />
      </button>

      <div class="pf-id">
        <div class="pf-id__row">
          <p class="pf-id__name serif ellipsis">{{ userStore.nickname }}</p>
          <span class="pf-id__level">{{ levelName }}</span>
        </div>
        <p class="pf-id__phone num">{{ maskPhone(profile?.phone) }}</p>
        <p class="pf-id__sign ellipsis">{{ profile?.signature || '这个人很神秘，还没有留下签名' }}</p>
      </div>

      <button class="pf-setting" type="button" aria-label="更多操作" @click="showActions = true">
        <van-icon name="setting-o" size="18" />
      </button>
    </header>

    <div class="pf-body">
      <!-- 会员卡 -->
      <button class="pf-vip" type="button" @click="router.push({ name: 'member' })">
        <div class="pf-vip__main">
          <p class="pf-vip__title">
            <van-icon name="diamond-o" size="14" />
            {{ levelName }}
          </p>
          <p class="pf-vip__desc num">余额 {{ balanceText }} · 积分 {{ memberStore.info?.points ?? 0 }}</p>
        </div>
        <span class="pf-vip__go">
          会员中心
          <van-icon name="arrow" size="12" />
        </span>
      </button>

      <!-- 订单四宫格 -->
      <section class="card pf-orders">
        <header class="pf-orders__head">
          <span class="pf-title">我的订单</span>
          <button class="pf-more" type="button" @click="goOrders('ALL')">
            全部订单
            <van-icon name="arrow" size="12" />
          </button>
        </header>
        <div class="pf-grid">
          <button
            v-for="item in orderEntries"
            :key="item.status"
            class="pf-grid__item"
            type="button"
            @click="goOrders(item.status)"
          >
            <span class="pf-grid__icon"><van-icon :name="item.icon" size="22" /></span>
            <span class="pf-grid__label">{{ item.label }}</span>
          </button>
        </div>
      </section>

      <!-- 快捷入口 -->
      <section class="card pf-quick">
        <button
          v-for="item in entries"
          :key="item.name"
          class="pf-grid__item"
          type="button"
          @click="router.push({ name: item.name })"
        >
          <span class="pf-grid__icon"><van-icon :name="item.icon" size="22" /></span>
          <span class="pf-grid__label">{{ item.label }}</span>
          <span class="pf-grid__tip ellipsis">{{ item.tip }}</span>
        </button>
      </section>

      <!-- 钱包 -->
      <section class="card pf-wallet">
        <header class="pf-orders__head">
          <span class="pf-title">钱包</span>
          <button class="pf-more" type="button" @click="router.push({ name: 'member-balance' })">
            明细
            <van-icon name="arrow" size="12" />
          </button>
        </header>
        <div class="pf-grid">
          <button class="pf-grid__item" type="button" @click="router.push({ name: 'member-balance' })">
            <span class="pf-grid__num num">{{ balanceText }}</span>
            <span class="pf-grid__label">余额</span>
          </button>
          <button class="pf-grid__item" type="button" @click="router.push({ name: 'member-points' })">
            <span class="pf-grid__num num">{{ memberStore.info?.points ?? 0 }}</span>
            <span class="pf-grid__label">积分</span>
          </button>
          <button class="pf-grid__item" type="button" @click="router.push({ name: 'member-coupons' })">
            <span class="pf-grid__num num">{{ memberStore.couponTotal || 0 }}</span>
            <span class="pf-grid__label">券包</span>
          </button>
          <button class="pf-grid__item" type="button" @click="router.push({ name: 'member' })">
            <span class="pf-grid__num num">{{ memberStore.info?.totalSessions ?? 0 }}</span>
            <span class="pf-grid__label">场次</span>
          </button>
        </div>
      </section>

      <van-button class="pf-logout" block round plain @click="onLogout">退出登录</van-button>
    </div>

    <!-- 更多操作 -->
    <van-action-sheet
      v-model:show="showActions"
      :actions="[
        { name: '编辑个人资料', callback: openEdit },
        { name: '更换头像', callback: () => (showAvatar = true) },
        { name: '我的评价', callback: goReviews },
        { name: '修改密码', callback: () => (showPassword = true) }
      ]"
      cancel-text="取消"
      close-on-click-action
    />

    <!-- 头像选择器 -->
    <AvatarPicker
      v-model:open="showAvatar"
      :current="profile?.avatar"
      :seed="profile?.id"
      :name="userStore.nickname"
      @pick="onPickAvatar"
      @uploaded="onAvatarUploaded"
    />

    <!-- 编辑资料 -->
    <van-popup v-model:show="showEdit" position="bottom" round>
      <div class="edit">
        <h3 class="edit__title serif">编辑个人资料</h3>

        <label class="edit__field">
          <span class="edit__label">昵称</span>
          <van-field v-model="editForm.nickname" placeholder="1-20 个字" maxlength="20" show-word-limit />
        </label>

        <div class="edit__field">
          <span class="edit__label">性别</span>
          <div class="edit__genders">
            <button
              v-for="g in GENDERS"
              :key="g.value"
              class="edit__gender"
              :class="{ 'is-active': Number(editForm.gender) === g.value }"
              type="button"
              @click="editForm.gender = g.value"
            >
              {{ g.label }}
            </button>
          </div>
        </div>

        <label class="edit__field">
          <span class="edit__label">个性签名</span>
          <van-field v-model="editForm.signature" placeholder="一句话介绍自己" maxlength="60" show-word-limit />
        </label>

        <label class="edit__field">
          <span class="edit__label">手机号</span>
          <van-field v-model="editForm.phone" type="tel" placeholder="11 位手机号" maxlength="11" />
        </label>

        <van-button class="edit__submit" block round type="primary" :loading="savingProfile" @click="onSaveProfile">
          保存
        </van-button>
      </div>
    </van-popup>

    <!-- 修改密码 -->
    <van-popup v-model:show="showPassword" position="bottom" round>
      <div class="pwd">
        <h3 class="pwd__title serif">修改密码</h3>
        <van-field v-model="pwd.oldPassword" type="password" label="原密码" placeholder="请输入原密码" />
        <van-field v-model="pwd.newPassword" type="password" label="新密码" placeholder="至少 6 位" />
        <van-field v-model="pwd.confirm" type="password" label="确认新密码" placeholder="再次输入新密码" />
        <van-button class="pwd__submit" block round type="primary" :loading="pwdSubmitting" @click="onSubmitPassword">
          确认修改
        </van-button>
      </div>
    </van-popup>
  </div>
</template>

<style scoped>
/* ---------- 头部 ---------- */
.pf-head {
  position: relative;
  display: flex;
  align-items: center;
  gap: var(--sp-3);
  padding: calc(var(--safe-top) + var(--sp-5)) var(--page-x) var(--sp-4);
  background: var(--g-hero);
  border-bottom-left-radius: var(--r-xl);
  border-bottom-right-radius: var(--r-xl);
  overflow: hidden;
  isolation: isolate;
}

.pf-head__orb {
  top: -70px;
  right: -50px;
}

.pf-avatar {
  position: relative;
  flex: none;
  padding: 0;
  border: 0;
  background: none;
  border-radius: 50%;
  line-height: 0;
}

.pf-avatar__ring {
  position: absolute;
  inset: -3px;
  border-radius: 50%;
  border: 1.5px solid var(--c-brand-soft-2);
  pointer-events: none;
}

.pf-id {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.pf-id__row {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  min-width: 0;
}

.pf-id__name {
  font-size: 20px;
  font-weight: var(--fw-bold);
  max-width: 58%;
}

.pf-id__level {
  flex: none;
  padding: 1px 8px;
  border-radius: 9px;
  font-size: 10px;
  color: var(--c-gold);
  background: var(--c-gold-soft);
  border: 1px solid rgba(232, 185, 87, 0.3);
}

.pf-id__phone {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.pf-id__sign {
  font-size: 11px;
  color: var(--c-text-secondary);
}

.pf-setting {
  flex: none;
  width: 34px;
  height: 34px;
  border-radius: 50%;
  border: 1px solid var(--c-border);
  background: rgba(255, 255, 255, 0.04);
  color: var(--c-text-secondary);
  display: grid;
  place-items: center;
}

/* ---------- 主体 ---------- */
.pf-body {
  padding: var(--sp-3) var(--page-x) 0;
  display: flex;
  flex-direction: column;
  gap: var(--sp-3);
}

/* 会员卡 */
.pf-vip {
  display: flex;
  align-items: center;
  gap: var(--sp-3);
  padding: var(--sp-3) var(--sp-4);
  border: 1px solid rgba(232, 185, 87, 0.28);
  border-radius: var(--r-lg);
  background: linear-gradient(120deg, rgba(232, 185, 87, 0.16), rgba(168, 85, 247, 0.12));
  color: inherit;
  font-family: inherit;
  text-align: left;
}

.pf-vip__main {
  flex: 1;
  min-width: 0;
}

.pf-vip__title {
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: var(--fs-sm);
  font-weight: var(--fw-semibold);
  color: var(--c-gold);
}

.pf-vip__desc {
  margin-top: 4px;
  font-size: var(--fs-xs);
  color: var(--c-text-secondary);
}

.pf-vip__go {
  flex: none;
  display: inline-flex;
  align-items: center;
  gap: 2px;
  font-size: 11px;
  color: var(--c-gold);
}

/* 卡片标题 */
.pf-orders {
  padding: var(--sp-3) var(--sp-4) var(--sp-2);
}

.pf-orders__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--sp-3);
}

.pf-title {
  font-size: var(--fs-sm);
  font-weight: var(--fw-semibold);
}

.pf-more {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  padding: 0;
  border: 0;
  background: none;
  color: var(--c-text-tertiary);
  font-family: inherit;
  font-size: 11px;
}

/* 四宫格 */
.pf-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: var(--sp-2);
}

.pf-grid__item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  padding: var(--sp-2) 0;
  border: 0;
  background: none;
  color: inherit;
  font-family: inherit;
}

.pf-grid__icon {
  width: 40px;
  height: 40px;
  border-radius: 13px;
  display: grid;
  place-items: center;
  color: var(--c-brand);
  background: var(--c-brand-soft);
}

.pf-grid__label {
  font-size: 11px;
  color: var(--c-text-secondary);
}

.pf-grid__num {
  font-size: 17px;
  font-weight: var(--fw-bold);
  color: var(--c-text-primary);
  line-height: 40px;
}

.pf-grid__tip {
  display: none;
}

/* 快捷入口：一行一项带说明 */
.pf-quick {
  padding: var(--sp-1) var(--sp-4);
  display: flex;
  flex-direction: column;
}

.pf-quick .pf-grid__item {
  flex-direction: row;
  justify-content: flex-start;
  gap: var(--sp-3);
  padding: var(--sp-3) 0;
  border-bottom: 1px solid var(--c-border-subtle);
}

.pf-quick .pf-grid__item:last-child {
  border-bottom: 0;
}

.pf-quick .pf-grid__icon {
  width: 34px;
  height: 34px;
  border-radius: 11px;
  flex: none;
}

.pf-quick .pf-grid__label {
  font-size: var(--fs-sm);
  color: var(--c-text-primary);
}

.pf-quick .pf-grid__tip {
  display: block;
  margin-left: auto;
  max-width: 45%;
  font-size: 11px;
  color: var(--c-text-tertiary);
}

/* 钱包 */
.pf-wallet {
  padding: var(--sp-3) var(--sp-4) var(--sp-2);
}

.pf-wallet .pf-grid__item {
  gap: 2px;
}

.pf-logout {
  margin: var(--sp-2) 0 var(--sp-4);
}

/* ---------- 弹层（沿用原有） ---------- */
.edit,
.pwd {
  padding: var(--sp-5) var(--page-x) calc(var(--sp-5) + var(--safe-bottom));
  display: flex;
  flex-direction: column;
  gap: var(--sp-3);
}

.edit__title,
.pwd__title {
  font-size: var(--fs-lg);
  margin-bottom: var(--sp-2);
}

.edit__field {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.edit__label {
  font-size: var(--fs-xs);
  color: var(--c-text-secondary);
}

.edit__genders {
  display: flex;
  gap: var(--sp-2);
}

.edit__gender {
  flex: 1;
  height: 36px;
  border-radius: var(--r-md);
  border: 1px solid var(--c-border);
  background: transparent;
  color: var(--c-text-secondary);
  font-family: inherit;
  font-size: var(--fs-sm);
}

.edit__gender.is-active {
  border-color: var(--c-brand);
  color: var(--c-brand);
  background: var(--c-brand-soft);
}

.edit__submit,
.pwd__submit {
  margin-top: var(--sp-3);
}
</style>
