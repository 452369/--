<template>
  <div class="page">
    <PageHeader title="个人中心" sub-title="账号资料、密码修改与权限一览" />

    <div class="grid grid-3">
      <!-- 账号概览 -->
      <section class="app-card profile-overview">
        <button class="profile-overview__avatar-btn" type="button" :disabled="avatarUploading" @click="chooseAvatar" title="点击更换头像">
          <UserAvatar :name="info?.nickname || info?.username" :seed="info?.id" :src="info?.avatar" :size="64" />
          <span class="profile-overview__avatar-edit">
            <a-spin v-if="avatarUploading" size="small" />
            <CameraOutlined v-else />
          </span>
        </button>
        <input ref="avatarInputRef" type="file" accept="image/jpeg,image/png,image/gif,image/webp" class="profile-overview__file" @change="onAvatarChange" />
        <h3 class="profile-overview__name">{{ info?.nickname || info?.username || '未登录' }}</h3>
        <p class="muted-2 num">@{{ info?.username }}</p>
        <div class="profile-overview__roles">
          <a-tag v-for="role in roles" :key="role" color="purple">{{ roleLabel(role) }}</a-tag>
        </div>
        <a-divider />
        <dl class="profile-overview__stats">
          <div>
            <dt>权限点</dt>
            <dd class="num">{{ permissions.length }}</dd>
          </div>
          <div>
            <dt>最近登录</dt>
            <dd class="num">{{ formatDateTime(info?.lastLoginAt) }}</dd>
          </div>
        </dl>
        <a-button danger block class="profile-overview__logout" @click="onLogout">
          <template #icon><LogoutOutlined /></template>
          退出登录
        </a-button>
      </section>

      <!-- 资料与密码 -->
      <section class="app-card profile-forms">
        <a-tabs v-model:activeKey="activeTab">
          <a-tab-pane key="info" tab="账号资料">
            <a-form ref="infoFormRef" :model="infoForm" layout="vertical" :disabled="infoLoading">
              <a-row :gutter="16">
                <a-col :span="12">
                  <a-form-item label="登录账号">
                    <a-input :value="info?.username" disabled />
                  </a-form-item>
                </a-col>
                <a-col :span="12">
                  <a-form-item label="昵称">
                    <a-input v-model:value="infoForm.nickname" allow-clear />
                  </a-form-item>
                </a-col>
                <a-col :span="12">
                  <a-form-item label="真实姓名">
                    <a-input v-model:value="infoForm.realName" allow-clear />
                  </a-form-item>
                </a-col>
                <a-col :span="12">
                  <a-form-item label="手机号">
                    <a-input v-model:value="infoForm.phone" allow-clear />
                  </a-form-item>
                </a-col>
                <a-col :span="24">
                  <a-form-item label="邮箱">
                    <a-input v-model:value="infoForm.email" allow-clear />
                  </a-form-item>
                </a-col>
              </a-row>
              <a-button type="primary" :loading="infoLoading" @click="onSaveInfo">保存资料</a-button>
            </a-form>
          </a-tab-pane>

          <a-tab-pane key="password" tab="修改密码">
            <a-form ref="pwdFormRef" :model="pwdForm" :rules="pwdRules" layout="vertical">
              <a-form-item label="当前密码" name="oldPassword">
                <a-input-password v-model:value="pwdForm.oldPassword" placeholder="请输入当前密码" />
              </a-form-item>
              <a-form-item label="新密码" name="newPassword">
                <a-input-password v-model:value="pwdForm.newPassword" placeholder="不少于 6 位" />
              </a-form-item>
              <a-form-item label="确认新密码" name="confirmPassword">
                <a-input-password v-model:value="pwdForm.confirmPassword" placeholder="请再次输入新密码" />
              </a-form-item>
              <a-button type="primary" :loading="pwdLoading" @click="onChangePassword">修改密码</a-button>
            </a-form>
          </a-tab-pane>
        </a-tabs>
      </section>

      <!-- 权限一览 -->
      <section class="app-card profile-perms">
        <header class="card-head">
          <h3 class="card-head__title">我的权限</h3>
          <a-tag color="purple">{{ permissions.length }} 项</a-tag>
        </header>
        <EmptyState v-if="!permissions.length" title="暂未分配权限" />
        <div v-else class="profile-perms__list">
          <a-tag v-for="perm in permissions" :key="perm" class="profile-perms__item">{{ perm }}</a-tag>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
/** 个人中心：资料维护、密码修改、权限查看与退出登录 */
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { CameraOutlined, LogoutOutlined } from '@ant-design/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import EmptyState from '@/components/EmptyState.vue'
import { changePassword } from '@/api/auth'
import { updateUser } from '@/api/system'
import { uploadAvatar as apiUploadAvatar } from '@/api/profile'
import { useUserStore } from '@/stores/user'
import { formatDateTime } from '@/utils/format'
import { confirmModal, toast } from '@/utils/feedback'
import UserAvatar from '@/components/UserAvatar.vue'

const router = useRouter()
const userStore = useUserStore()

const activeTab = ref('info')

const info = computed(() => userStore.info)
const roles = computed(() => userStore.roles)
const permissions = computed(() => userStore.permissions)
const nicknameChar = computed(() => (info.value?.nickname || info.value?.username || '?').slice(0, 1))

/* ---------------- 头像上传 ---------------- */
const avatarInputRef = ref<HTMLInputElement | null>(null)
const avatarUploading = ref(false)

function chooseAvatar(): void {
  avatarInputRef.value?.click()
}

async function onAvatarChange(e: Event): Promise<void> {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) return
  if (!/^image\/(jpeg|png|gif|webp)$/.test(file.type)) {
    toast.error('仅支持 jpg / png / gif / webp 图片')
    return
  }
  if (file.size > 5 * 1024 * 1024) {
    toast.error('图片不能超过 5MB')
    return
  }
  avatarUploading.value = true
  try {
    await apiUploadAvatar(file)
    await userStore.fetchInfo()
    toast.success('头像已更新')
  } catch {
    /* 拦截器已提示 */
  } finally {
    avatarUploading.value = false
  }
}

const ROLE_LABEL: Record<string, string> = {
  ADMIN: '超级管理员',
  MANAGER: '店长',
  STAFF: '店员',
  DM: '剧本主持人',
  PLAYER: '玩家'
}

function roleLabel(code: string): string {
  return ROLE_LABEL[code] ?? code
}

/* ---------------------- 资料 ---------------------- */
const infoFormRef = ref<any>(null)
const infoLoading = ref(false)
const infoForm = reactive({ nickname: '', realName: '', phone: '', email: '' })

async function onSaveInfo(): Promise<void> {
  if (!info.value?.id) {
    toast.warning('用户信息尚未加载完成')
    return
  }
  infoLoading.value = true
  try {
    await updateUser(info.value.id, infoForm)
    toast.success('资料已保存')
    await userStore.fetchInfo()
  } catch {
    /* 拦截器已提示 */
  } finally {
    infoLoading.value = false
  }
}

/* ---------------------- 密码 ---------------------- */
const pwdFormRef = ref<any>(null)
const pwdLoading = ref(false)
const pwdForm = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })

const pwdRules = {
  oldPassword: [{ required: true, message: '请输入当前密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '新密码不少于 6 位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: async (_rule: unknown, value: string) => {
        if (value !== pwdForm.newPassword) return Promise.reject(new Error('两次输入的新密码不一致'))
        return Promise.resolve()
      },
      trigger: 'blur'
    }
  ]
}

async function onChangePassword(): Promise<void> {
  try {
    await pwdFormRef.value?.validate()
  } catch {
    return
  }
  pwdLoading.value = true
  try {
    await changePassword({ oldPassword: pwdForm.oldPassword, newPassword: pwdForm.newPassword })
    toast.success('密码修改成功，请使用新密码重新登录')
    pwdForm.oldPassword = ''
    pwdForm.newPassword = ''
    pwdForm.confirmPassword = ''
    await userStore.logout()
    void router.replace('/login')
  } catch {
    /* 拦截器已提示 */
  } finally {
    pwdLoading.value = false
  }
}

/* ---------------------- 退出 ---------------------- */
async function onLogout(): Promise<void> {
  const ok = await confirmModal({
    title: '退出登录',
    content: '确认退出当前账号吗？',
    okText: '退出',
    danger: true
  })
  if (!ok) return
  await userStore.logout()
  toast.success('已退出登录')
  void router.replace('/login')
}

onMounted(async () => {
  if (!userStore.loaded) {
    try {
      await userStore.fetchInfo()
    } catch {
      /* 拦截器已提示 */
    }
  }
  infoForm.nickname = info.value?.nickname ?? ''
  infoForm.realName = info.value?.realName ?? ''
  infoForm.phone = info.value?.phone ?? ''
  infoForm.email = info.value?.email ?? ''
})
</script>

<style scoped>
.profile-overview {
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
}

.profile-overview__avatar {
  background: var(--c-brand);
  color: var(--c-text-inverse);
  font-size: var(--fs-2xl);
}

.profile-overview__name {
  margin: var(--sp-3) 0 var(--sp-1);
  font-size: var(--fs-lg);
  font-weight: var(--fw-semibold);
}

.profile-overview__roles {
  display: flex;
  gap: var(--sp-1);
  flex-wrap: wrap;
  justify-content: center;
  margin-top: var(--sp-2);
}

.profile-overview__stats {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--sp-2);
  width: 100%;
  margin: 0;
}

.profile-overview__stats dt {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.profile-overview__stats dd {
  margin: 2px 0 0;
  font-size: var(--fs-sm);
  font-weight: var(--fw-medium);
}

.profile-overview__logout { margin-top: var(--sp-4); }

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--sp-3);
}

.card-head__title {
  margin: 0;
  font-size: var(--fs-md);
  font-weight: var(--fw-semibold);
}

.profile-perms__list {
  display: flex;
  flex-wrap: wrap;
  gap: var(--sp-1);
  max-height: 420px;
  overflow-y: auto;
}

.profile-perms__item {
  font-family: var(--font-num);
  font-size: var(--fs-xs);
}

/* ---------- 头像（可点击上传） ---------- */
.profile-overview__avatar-btn {
  position: relative;
  display: block;
  margin: 0 auto;
  padding: 0;
  border: none;
  background: none;
  border-radius: 50%;
  cursor: pointer;
  line-height: 0;
  transition: transform var(--d-fast) var(--ease-out);
}

.profile-overview__avatar-btn:hover {
  transform: translateY(-1px);
}

.profile-overview__avatar-btn:disabled {
  cursor: progress;
}

.profile-overview__avatar-edit {
  position: absolute;
  right: -2px;
  bottom: -2px;
  width: 22px;
  height: 22px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  background: var(--c-brand);
  color: #fff;
  border: 2px solid var(--c-bg-elevated);
  font-size: 11px;
  line-height: 1;
  box-shadow: 0 2px 6px rgba(16, 24, 40, 0.18);
}

.profile-overview__file {
  display: none;
}
</style>
