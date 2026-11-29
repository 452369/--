<!-- 我的：用户信息 + 资产概览 + 功能入口 + 修改密码 + 退出登录 -->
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

const entries = computed(() => [
  { label: '我的订单', icon: 'bill-o', name: 'orders', tip: '待支付 / 已完成' },
  { label: '我的拼局', icon: 'friends-o', name: 'groups', tip: '查看我参与的拼局' },
  { label: '会员中心', icon: 'diamond-o', name: 'member', tip: levelName.value },
  { label: '我的券包', icon: 'coupon-o', name: 'member-coupons', tip: '优惠券随时可用' },
])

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
    <!-- 用户信息 -->
    <header class="profile__hero hero">
      <div class="glow-orb profile__orb" />
      <div class="profile__user">
        <button class="profile__avatar" type="button" aria-label="更换头像" @click="showAvatar = true">
          <UserAvatar :name="userStore.nickname" :seed="profile?.id" :src="profile?.avatar" :size="64" />
          <span class="profile__avatar-badge"><van-icon name="photograph" size="11" /></span>
        </button>
        <div class="profile__info">
          <p class="profile__name serif">{{ userStore.nickname }}</p>
          <p class="profile__phone num">{{ maskPhone(profile?.phone) }}</p>
          <p v-if="profile?.signature" class="profile__signature ellipsis">{{ profile.signature }}</p>
          <span class="profile__level">{{ levelName }}</span>
        </div>
        <button class="profile__setting" type="button" aria-label="更多操作" @click="showActions = true">
          <van-icon name="setting-o" size="18" />
        </button>
      </div>

      <div class="profile__assets">
        <button class="profile__asset" type="button" @click="router.push({ name: 'member-balance' })">
          <span class="num">{{ formatMoney(memberStore.totalBalance) }}</span>
          <i>余额</i>
        </button>
        <button class="profile__asset" type="button" @click="router.push({ name: 'member-points' })">
          <span class="num">{{ memberStore.info?.points ?? 0 }}</span>
          <i>积分</i>
        </button>
        <button class="profile__asset" type="button" @click="router.push({ name: 'member-coupons' })">
          <span class="num">{{ memberStore.couponTotal || 0 }}</span>
          <i>券包</i>
        </button>
        <button class="profile__asset" type="button" @click="router.push({ name: 'member' })">
          <span class="num">{{ memberStore.info?.totalSessions ?? 0 }}</span>
          <i>场次</i>
        </button>
      </div>
    </header>

    <div class="profile__body">
      <!-- 功能入口 -->
      <section class="profile__entries">
        <button
          v-for="item in entries"
          :key="item.name"
          class="profile__entry card card--press"
          type="button"
          @click="router.push({ name: item.name })"
        >
          <span class="profile__entry-icon"><van-icon :name="item.icon" size="18" /></span>
          <span class="profile__entry-label">{{ item.label }}</span>
          <span class="profile__entry-tip ellipsis">{{ item.tip }}</span>
          <van-icon name="arrow" size="14" class="text-tertiary" />
        </button>
      </section>

      <van-button class="profile__logout" block round plain @click="onLogout">退出登录</van-button>
    </div>

    <!-- 更多操作 -->
    <van-action-sheet
      v-model:show="showActions"
      :actions="[
        { name: '编辑个人资料', callback: openEdit },
        { name: '更换头像', callback: () => (showAvatar = true) },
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
.profile__hero {
  position: relative;
  padding: calc(var(--safe-top) + var(--sp-6)) var(--page-x) var(--sp-5);
  border-bottom-left-radius: var(--r-xl);
  border-bottom-right-radius: var(--r-xl);
  display: flex;
  flex-direction: column;
  gap: var(--sp-4);
}

.profile__orb {
  top: -50px;
  right: -40px;
}

.profile__user {
  display: flex;
  align-items: center;
  gap: var(--sp-3);
}

.profile__info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.profile__name {
  font-size: var(--fs-xl);
  font-weight: var(--fw-semibold);
}

.profile__phone {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.profile__level {
  align-self: flex-start;
  padding: 2px 10px;
  border-radius: var(--r-full);
  background: var(--g-gold);
  color: var(--c-text-on-gold);
  font-size: var(--fs-xs);
  font-weight: var(--fw-semibold);
}

.profile__setting {
  width: 34px;
  height: 34px;
  border-radius: 50%;
  border: 1px solid var(--c-border);
  background: var(--c-w-a06);
  color: var(--c-text-primary);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
}

.profile__assets {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: var(--sp-2);
  padding: var(--sp-3);
  border-radius: var(--r-lg);
  background: var(--c-w-a05);
  border: 1px solid var(--c-border);
}

.profile__asset {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
  border: none;
  background: transparent;
  cursor: pointer;
}

.profile__asset span {
  font-size: var(--fs-md);
  font-weight: var(--fw-bold);
  color: var(--c-gold);
}

.profile__asset i {
  font-size: 10px;
  font-style: normal;
  color: var(--c-text-tertiary);
}

.profile__body {
  padding: var(--sp-4) var(--page-x) 0;
  display: flex;
  flex-direction: column;
  gap: var(--sp-3);
}

.profile__entries {
  display: flex;
  flex-direction: column;
  gap: var(--sp-2);
}

.profile__entry {
  display: flex;
  align-items: center;
  gap: var(--sp-3);
  padding: var(--sp-3) var(--sp-4);
  cursor: pointer;
  text-align: left;
}

.profile__entry-icon {
  width: 32px;
  height: 32px;
  border-radius: var(--r-sm);
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--c-brand-soft);
  color: var(--c-brand-hover);
}

.profile__entry-label {
  font-size: var(--fs-base);
  color: var(--c-text-primary);
  flex-shrink: 0;
}

.profile__entry-tip {
  flex: 1;
  text-align: right;
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.profile__logout {
  margin-top: var(--sp-2);
  margin-bottom: var(--sp-4);
}

.pwd {
  padding: var(--sp-5) var(--page-x) calc(var(--sp-5) + var(--safe-bottom));
  display: flex;
  flex-direction: column;
  gap: var(--sp-3);
}

.pwd__title {
  font-size: var(--fs-lg);
  font-weight: var(--fw-semibold);
}

.pwd__submit {
  margin-top: var(--sp-2);
}

/* ---------- 头像（可点击） ---------- */
.profile__avatar {
  position: relative;
  flex-shrink: 0;
  padding: 0;
  border: none;
  background: none;
  border-radius: 50%;
  cursor: pointer;
  -webkit-tap-highlight-color: transparent;
  transition: transform var(--d-fast) var(--ease-out);
}

.profile__avatar:active {
  transform: scale(0.95);
}

.profile__avatar-badge {
  position: absolute;
  right: -2px;
  bottom: -2px;
  width: 22px;
  height: 22px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  background: var(--g-brand);
  color: #fff;
  border: 2px solid var(--c-bg-base);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.4);
}

.profile__signature {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
  max-width: 100%;
}

/* ---------- 编辑资料弹层 ---------- */
.edit {
  padding: var(--sp-4) var(--page-x) calc(var(--safe-bottom) + var(--sp-5));
  display: flex;
  flex-direction: column;
  gap: var(--sp-3);
}

.edit__title {
  margin: 0 0 var(--sp-1);
  font-size: var(--fs-md);
  font-weight: var(--fw-semibold);
  color: var(--c-text-primary);
}

.edit__field {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.edit__label {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.edit__field :deep(.van-field) {
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid var(--c-border);
  border-radius: var(--r-btn);
  padding: 10px var(--sp-3);
}

.edit__field :deep(.van-field__control) {
  color: var(--c-text-primary);
}

.edit__genders {
  display: flex;
  gap: var(--sp-2);
}

.edit__gender {
  flex: 1;
  padding: 9px 0;
  border-radius: var(--r-btn);
  border: 1px solid var(--c-border);
  background: rgba(255, 255, 255, 0.04);
  color: var(--c-text-secondary);
  font-size: var(--fs-sm);
  cursor: pointer;
}

.edit__gender.is-active {
  border-color: var(--c-border-brand);
  background: var(--c-brand-soft);
  color: #ddd6fe;
  font-weight: var(--fw-medium);
}

.edit__submit {
  margin-top: var(--sp-2);
}
</style>
