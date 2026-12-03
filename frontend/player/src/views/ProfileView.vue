<!-- 我的：仿美团个人中心（身份区 / 会员卡 / 订单宫格 / 功能宫格 / 钱包） -->
<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { authApi, orderApi } from '@/api'
import UserAvatar from '@/components/UserAvatar.vue'
import AvatarPicker from '@/components/AvatarPicker.vue'
import { useMemberStore } from '@/stores/member'
import { useUserStore } from '@/stores/user'
import ContactPanel from '@/components/ContactPanel.vue'
import { formatMoney, maskPhone, toNum } from '@/utils/format'
import { confirm, toastError, toastSuccess } from '@/utils/toast'

const router = useRouter()
const userStore = useUserStore()
const memberStore = useMemberStore()

const showPassword = ref(false)
const pwdSubmitting = ref(false)
const pwd = ref({ oldPassword: '', newPassword: '', confirm: '' })
/** 待支付订单数：订单宫格角标 */
const pendingCount = ref(0)
/** 退款中的订单数：用于「退款/售后」图标的红色角标 */
const refundingCount = ref(0)

/* ---------------- 头像与资料 ---------------- */
const showAvatar = ref(false)
const showEdit = ref(false)
const serviceOpen = ref(false)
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
const consumeText = computed(() => formatMoney(toNum(memberStore.info?.totalConsume)))

/** 当前等级权益：折扣 + 积分倍率 */
const privileges = computed(() => {
  const level = memberStore.currentLevel
  const list: string[] = []
  if (level?.discountRate) {
    const rate = Number(level.discountRate)
    const discount = rate > 1 ? rate / 10 : rate * 10
    list.push(`${Number(discount.toFixed(1))} 折`)
  }
  if (level?.pointsRate) list.push(`积分 ${Number(level.pointsRate)}×`)
  return list
})

/** 下一等级与升级进度（按累计消费） */
const nextLevel = computed(() => {
  const current = memberStore.currentLevel
  if (!current) return null
  const higher = memberStore.levels
    .filter((item) => Number(item.levelOrder ?? 0) > Number(current.levelOrder ?? 0))
    .sort((a, b) => Number(a.levelOrder ?? 0) - Number(b.levelOrder ?? 0))
  return higher[0] ?? null
})

const upgradeGap = computed(() => {
  const target = toNum(nextLevel.value?.upgradeAmount)
  if (!target) return 0
  return Math.max(0, target - toNum(memberStore.info?.totalConsume))
})

const upgradePercent = computed(() => {
  const target = toNum(nextLevel.value?.upgradeAmount)
  if (!target) return 100
  return Math.min(100, Math.round((toNum(memberStore.info?.totalConsume) / target) * 100))
})

/** 订单四宫格：全部 / 待支付 / 待使用 / 退款售后 */
const orderEntries = [
  { label: '全部订单', icon: 'bill-o', status: 'ALL' },
  { label: '待支付', icon: 'clock-o', status: 'PENDING_PAY' },
  { label: '待使用', icon: 'coupon-o', status: 'PAID' },
  { label: '退款/售后', icon: 'after-sale', status: 'AFTER_SALE' }
] as const

/** 功能宫格：带上 tab 参数，避免「我的拼局」落到广场全部 */
const entries = computed(() => [
  { label: '我的拼局', icon: 'friends-o', to: { name: 'groups', query: { tab: 'MINE' } }, badge: 0 },
  { label: '我的评价', icon: 'chat-o', to: { name: 'my-reviews' }, badge: 0 },
  { label: '我的券包', icon: 'coupon-o', to: { name: 'member-coupons' }, badge: memberStore.couponTotal || 0 },
  { label: '会员中心', icon: 'diamond-o', to: { name: 'member' }, badge: 0 }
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
  const pending = await orderApi.page({ page: 1, size: 1, mine: true, status: 'PENDING_PAY' }).catch(() => null)
  pendingCount.value = Number(pending?.total ?? 0)
  const refunding = await orderApi.page({ page: 1, size: 1, mine: true, status: 'REFUNDING' }).catch(() => null)
  refundingCount.value = Number(refunding?.total ?? 0)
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
    <!-- 身份区 -->
    <header class="pf-head">
      <div class="glow-orb pf-head__orb" />
      <button class="pf-avatar" type="button" aria-label="查看我的评价" @click="goReviews">
        <UserAvatar :name="userStore.nickname" :seed="profile?.id" :src="profile?.avatar" :size="56" />
      </button>

      <div class="pf-id">
        <p class="pf-id__name serif ellipsis">{{ userStore.nickname }}</p>
        <p class="pf-id__meta ellipsis">
          <span class="num">{{ maskPhone(profile?.phone) }}</span>
          <span class="pf-id__dot">·</span>
          <span>{{ profile?.signature || '还没有留下签名' }}</span>
        </p>
      </div>

    </header>

    <div class="pf-body">
      <!-- 会员卡 -->
      <button class="pf-vip" type="button" @click="router.push({ name: 'member' })">
        <div class="pf-vip__top">
          <p class="pf-vip__level">
            <van-icon name="diamond-o" size="14" />
            {{ levelName }}
          </p>
          <span class="pf-vip__go">
            查看权益
            <van-icon name="arrow" size="11" />
          </span>
        </div>

        <p class="pf-vip__line">
          <span class="num">累计消费 {{ consumeText }}</span>
          <template v-for="item in privileges" :key="item">
            <span class="pf-vip__sep">·</span>
            <span>{{ item }}</span>
          </template>
        </p>

        <div class="pf-vip__progress">
          <span class="pf-vip__bar"><i :style="{ width: upgradePercent + '%' }" /></span>
          <span class="pf-vip__hint num">
            <template v-if="nextLevel">再消费 {{ formatMoney(upgradeGap) }} 升级 {{ nextLevel.name }}</template>
            <template v-else>已是最高等级</template>
          </span>
        </div>
      </button>

      <!-- 我的订单 -->
      <section class="card pf-orders">
        <header class="pf-head-row">
          <span class="pf-title">我的订单</span>
          <button class="pf-more" type="button" @click="goOrders('ALL')">
            全部订单
            <van-icon name="arrow" size="11" />
          </button>
        </header>
        <div class="pf-grid">
          <button
            v-for="item in orderEntries"
            :key="item.status"
            class="pf-cell"
            type="button"
            @click="goOrders(item.status)"
          >
            <span class="pf-cell__icon">
              <van-icon :name="item.icon" size="21" />
              <i v-if="item.status === 'PENDING_PAY' && pendingCount > 0" class="pf-cell__badge">
                {{ pendingCount }}
              </i>
              <i v-else-if="item.status === 'AFTER_SALE' && refundingCount > 0" class="pf-cell__badge pf-cell__badge--danger">
                {{ refundingCount }}
              </i>
            </span>
            <span class="pf-cell__label">{{ item.label }}</span>
          </button>
        </div>
      </section>

      <!-- 功能宫格 -->
      <section class="card pf-tools">
        <div class="pf-grid">
          <button
            v-for="item in entries"
            :key="item.label"
            class="pf-cell"
            type="button"
            @click="router.push(item.to)"
          >
            <span class="pf-cell__icon">
              <van-icon :name="item.icon" size="21" />
              <i v-if="item.badge > 0" class="pf-cell__badge">{{ item.badge }}</i>
            </span>
            <span class="pf-cell__label">{{ item.label }}</span>
          </button>
        </div>
      </section>

      <!-- 钱包 -->
      <section class="card pf-wallet">
        <header class="pf-head-row">
          <span class="pf-title">钱包</span>
          <button class="pf-more" type="button" @click="router.push({ name: 'member-balance' })">
            明细
            <van-icon name="arrow" size="11" />
          </button>
        </header>
        <div class="pf-grid">
          <button class="pf-stat" type="button" @click="router.push({ name: 'member-balance' })">
            <span class="pf-stat__num num">{{ balanceText }}</span>
            <span class="pf-stat__label">余额</span>
          </button>
          <button class="pf-stat" type="button" @click="router.push({ name: 'member-points' })">
            <span class="pf-stat__num num">{{ memberStore.info?.points ?? 0 }}</span>
            <span class="pf-stat__label">积分</span>
          </button>
          <button class="pf-stat" type="button" @click="router.push({ name: 'member-coupons' })">
            <span class="pf-stat__num num">{{ memberStore.couponTotal || 0 }}</span>
            <span class="pf-stat__label">券包</span>
          </button>
          <button class="pf-stat" type="button" @click="router.push({ name: 'member' })">
            <span class="pf-stat__num num">{{ memberStore.info?.totalSessions ?? 0 }}</span>
            <span class="pf-stat__label">场次</span>
          </button>
        </div>
      </section>

      <!-- 账号与服务 -->
      <section class="card pf-service">
        <p class="pf-service__title">账号与服务</p>
        <button class="pf-service__row" type="button" @click="openEdit">
          <span class="pf-service__left"><van-icon name="edit" size="17" />编辑个人资料</span>
          <van-icon class="pf-service__arrow" name="arrow" size="13" />
        </button>
        <button class="pf-service__row" type="button" @click="showAvatar = true">
          <span class="pf-service__left"><van-icon name="photo-o" size="17" />更换头像</span>
          <van-icon class="pf-service__arrow" name="arrow" size="13" />
        </button>
        <button class="pf-service__row" type="button" @click="showPassword = true">
          <span class="pf-service__left"><van-icon name="lock" size="17" />修改密码</span>
          <van-icon class="pf-service__arrow" name="arrow" size="13" />
        </button>
        <button class="pf-service__row" type="button" @click="serviceOpen = true">
          <span class="pf-service__left"><van-icon name="service-o" size="17" />联系客服</span>
          <van-icon class="pf-service__arrow" name="arrow" size="13" />
        </button>
      </section>

      <button class="pf-logout" type="button" @click="onLogout">
        <svg class="pf-logout__icon" viewBox="0 0 16 16" aria-hidden="true">
          <path d="M6 3H3v10h3" />
          <path d="M9 5.5 11.5 8 9 10.5" />
          <path d="M11.5 8H6" />
        </svg>
        退出登录
      </button>
    </div>

    <ContactPanel v-model:open="serviceOpen" mode="service" />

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
/* 个人中心一屏展示：取消 tabbar 的额外占位，禁止滚动 */
.profile {
  padding-bottom: 0;
  overflow: hidden;
}

/* ---------- 身份区 ---------- */
.pf-head {
  position: relative;
  display: flex;
  align-items: center;
  gap: var(--sp-3);
  padding: calc(var(--safe-top) + var(--sp-4)) var(--page-x) var(--sp-4);
  background: var(--g-hero);
  border-bottom-left-radius: var(--r-xl);
  border-bottom-right-radius: var(--r-xl);
  overflow: hidden;
  isolation: isolate;
}

.pf-head__orb {
  top: -80px;
  right: -60px;
  width: 180px;
  height: 180px;
}

.pf-avatar {
  flex: none;
  padding: 0;
  border: 0;
  background: none;
  border-radius: 50%;
  line-height: 0;
  box-shadow: 0 0 0 1px var(--c-brand-soft-2);
}

.pf-id {
  flex: 1;
  min-width: 0;
}

.pf-id__name {
  font-size: 19px;
  font-weight: var(--fw-bold);
  letter-spacing: 0.3px;
  line-height: 1.3;
}

.pf-id__meta {
  margin-top: 4px;
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: 11px;
  color: var(--c-text-tertiary);
}

.pf-id__dot {
  opacity: 0.6;
}

/* ---------- 主体 ---------- */
.pf-body {
  padding: var(--sp-2) var(--page-x) 0;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

/* 会员卡 */
.pf-vip {
  position: relative;
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 14px var(--sp-4) 13px;
  border: 1px solid rgba(232, 185, 87, 0.26);
  border-radius: var(--r-lg);
  background:
    radial-gradient(120% 140% at 100% 0%, rgba(217, 70, 239, 0.18), transparent 58%),
    linear-gradient(120deg, rgba(232, 185, 87, 0.2), rgba(120, 80, 200, 0.12));
  color: inherit;
  font-family: inherit;
  text-align: left;
  overflow: hidden;
}

.pf-vip__top {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.pf-vip__level {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: var(--fs-sm);
  font-weight: var(--fw-semibold);
  color: var(--c-gold);
}

.pf-vip__go {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  font-size: 11px;
  color: var(--c-gold);
  opacity: 0.85;
}

.pf-vip__line {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 4px;
  font-size: 11px;
  color: rgba(255, 255, 255, 0.62);
}

.pf-vip__sep {
  opacity: 0.4;
}

.pf-vip__progress {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
}

.pf-vip__bar {
  flex: 1;
  height: 4px;
  border-radius: 2px;
  background: rgba(255, 255, 255, 0.14);
  overflow: hidden;
}

.pf-vip__bar i {
  display: block;
  height: 100%;
  border-radius: 2px;
  background: linear-gradient(90deg, var(--c-gold), #f7d98a);
}

.pf-vip__hint {
  flex: none;
  font-size: 11px;
  color: rgba(255, 255, 255, 0.62);
}

/* ---------- 卡片通用 ---------- */
.pf-head-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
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

.pf-orders,
.pf-tools,
.pf-wallet {
  padding: 13px var(--sp-4) 10px;
}

.pf-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: var(--sp-1);
}

/* 宫格单元 */
.pf-cell {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 5px;
  padding: 4px 0 2px;
  border: 0;
  background: none;
  color: inherit;
  font-family: inherit;
}

.pf-cell__icon {
  position: relative;
  width: 32px;
  height: 32px;
  display: grid;
  place-items: center;
  color: var(--c-brand);
}

.pf-cell__badge {
  position: absolute;
  top: -3px;
  right: -7px;
  min-width: 15px;
  height: 15px;
  padding: 0 4px;
  border-radius: 8px;
  background: var(--c-accent);
  color: #fff;
  font-size: 9px;
  font-style: normal;
  line-height: 15px;
  text-align: center;
  box-shadow: 0 0 0 2px var(--c-bg-elevated);
}

/* 退款中：红色醒目提示，区别于待支付的品牌色 */
.pf-cell__badge--danger {
  background: var(--c-danger, #ff4d4f);
}

.pf-cell__label {
  font-size: 11px;
  color: var(--c-text-secondary);
  line-height: 1.2;
}

/* 钱包数字 */
.pf-stat {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
  padding: 0;
  border: 0;
  background: none;
  color: inherit;
  font-family: inherit;
}

.pf-stat__num {
  font-size: 17px;
  font-weight: var(--fw-semibold);
  color: var(--c-text-primary);
  line-height: 1.4;
}

.pf-stat__label {
  font-size: 11px;
  color: var(--c-text-tertiary);
}

/* 账号与服务 */
.pf-service {
  padding: 10px var(--sp-4) 4px;
}

.pf-service__title {
  margin: 0 0 2px;
  font-size: var(--fs-sm);
  font-weight: var(--fw-semibold);
}

.pf-service__row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
  padding: 8px 0;
  border: 0;
  border-bottom: 1px solid var(--c-border);
  background: none;
  color: var(--c-text-primary);
  font-family: inherit;
  font-size: var(--fs-sm);
  text-align: left;
}

.pf-service__row:last-child {
  border-bottom: 0;
}

.pf-service__left {
  display: inline-flex;
  align-items: center;
  gap: 10px;
}

.pf-service__left .van-icon {
  color: var(--c-text-secondary);
}

.pf-service__arrow {
  color: var(--c-text-tertiary);
}

/* 退出登录：整行描边按钮 */
.pf-logout {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 7px;
  width: 100%;
  margin: var(--sp-1) 0 calc(var(--sp-3) + var(--safe-bottom));
  padding: 10px 0;
  border: 1px solid var(--c-danger-a32);
  border-radius: var(--r-lg);
  background: var(--c-danger-a06);
  color: var(--c-danger);
  font-family: inherit;
  font-size: var(--fs-sm);
}

.pf-logout__icon {
  width: 15px;
  height: 15px;
  fill: none;
  stroke: currentColor;
  stroke-width: 1.4;
  stroke-linecap: round;
  stroke-linejoin: round;
}

/* ---------- 弹层 ---------- */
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
