<!-- 拼车详情：帖子内容 + 回复列表 + 回复输入 + 状态管理 -->
<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { carpoolApi } from '@/api'
import type { CarpoolReplyVO, CarpoolVO } from '@/api/types'
import { useCommunityStore } from '@/stores/community'
import { useUserStore } from '@/stores/user'
import { formatDate, fromNow, toNum } from '@/utils/format'
import { confirm, toastSuccess } from '@/utils/toast'
import { toAvatarItem, userNameOf } from '@/utils/user'

const route = useRoute()
const router = useRouter()
const store = useCommunityStore()
const userStore = useUserStore()

const postId = computed(() => String(route.params.id ?? ''))
const post = ref<CarpoolVO | null>(null)
const replies = ref<CarpoolReplyVO[]>([])
const loading = ref(true)
const error = ref(false)
const replyText = ref('')
const sending = ref(false)
const showReply = ref(false)

const isOwner = computed(
  () => Boolean(userStore.profile?.id) && Number(post.value?.userId) === Number(userStore.profile?.id),
)

const statusActions = [
  { value: 'RECRUITING', label: '重新招募' },
  { value: 'FULL', label: '标记满员' },
  { value: 'CLOSED', label: '关闭帖子' },
]

async function load(): Promise<void> {
  loading.value = true
  error.value = false
  try {
    post.value = await carpoolApi.detail(postId.value)
    replies.value = await store.fetchReplies(postId.value)
  } catch {
    error.value = true
  } finally {
    loading.value = false
  }
}

async function submitReply(): Promise<void> {
  if (!userStore.isLogin) {
    void router.push({ name: 'login', query: { redirect: route.fullPath } })
    return
  }
  const content = replyText.value.trim()
  if (content.length < 2) return
  sending.value = true
  try {
    await store.reply(postId.value, content)
    replyText.value = ''
    showReply.value = false
    toastSuccess('回复成功')
    replies.value = await store.fetchReplies(postId.value)
    if (post.value) post.value.replyCount = replies.value.length
  } finally {
    sending.value = false
  }
}

async function changeStatus(status: string, label: string): Promise<void> {
  const ok = await confirm({ title: label, message: '确定将帖子状态改为「' + label + '」吗？' })
  if (!ok) return
  await store.updateCarpoolStatus(postId.value, status)
  toastSuccess('状态已更新')
  await load()
}

async function copyContact(): Promise<void> {
  const contact = post.value?.contact || ''
  if (!contact) return
  try {
    await navigator.clipboard.writeText(contact)
    toastSuccess('联系方式已复制')
  } catch {
    toastSuccess('联系方式：' + contact)
  }
}

onMounted(() => {
  void load()
})
</script>

<template>
  <div class="post-detail page page--actionbar">
    <NavBar title="拼车详情" />

    <SkeletonList v-if="loading" :count="2" variant="card" />
    <ErrorState v-else-if="error || !post" message="帖子不存在或已删除" @retry="load" />

    <template v-else>
      <div class="post-detail__body">
        <article class="card post-detail__main">
          <header class="row--between">
            <h1 class="post-detail__title serif">{{ post.title }}</h1>
            <StatusTag kind="carpool" :value="post.status" dot />
          </header>

          <div class="row post-detail__author">
            <AvatarStack :users="[toAvatarItem(post)]" :size="26" />
            <span>{{ userNameOf(post) }}</span>
            <span class="text-tertiary">· {{ fromNow(post.createdAt) }}</span>
            <span class="text-tertiary">· {{ post.viewCount ?? 0 }} 次浏览</span>
          </div>

          <p class="post-detail__content">{{ post.content }}</p>

          <div class="post-detail__meta">
            <div class="meta-row">
              <span>剧本</span>
              <span>{{ post.scriptName || '未指定' }}</span>
            </div>
            <div class="meta-row">
              <span>开局时间</span>
              <span class="num">{{ formatDate(post.playDate) }} {{ post.timeSlotName || '' }}</span>
            </div>
            <div class="meta-row">
              <span>还缺人数</span>
              <span class="num text-accent">
                {{ (post.needPlayers ?? 0) > 0 ? `${post.needPlayers} 人` : '已凑齐' }}
              </span>
            </div>
            <div class="meta-row">
              <span>联系方式</span>
              <button class="post-detail__contact" type="button" @click="copyContact">
                {{ post.contact || '未填写' }}
                <van-icon v-if="post.contact" name="records" size="12" />
              </button>
            </div>
          </div>
        </article>

        <!-- 状态管理（仅作者） -->
        <section v-if="isOwner" class="card post-detail__manage">
          <SectionTitle title="帖子管理" :arrow="false" />
          <div class="post-detail__actions">
            <van-button
              v-for="item in statusActions"
              :key="item.value"
              size="small"
              round
              plain
              :disabled="post.status === item.value"
              @click="changeStatus(item.value, item.label)"
            >
              {{ item.label }}
            </van-button>
          </div>
        </section>

        <!-- 回复列表 -->
        <section class="post-detail__replies">
          <SectionTitle :title="'回复（' + replies.length + '）'" :arrow="false" />
          <EmptyState v-if="!replies.length" compact description="还没有人回复" tip="抢占沙发，约起来" />
          <div v-else class="stack">
            <div v-for="item in replies" :key="item.id" class="reply-item">
              <AvatarStack :users="[toAvatarItem(item)]" :size="30" />
              <div class="reply-item__main">
                <div class="row--between">
                  <span class="reply-item__name">{{ userNameOf(item) }}</span>
                  <span class="reply-item__time">{{ fromNow(item.createdAt) }}</span>
                </div>
                <p class="reply-item__content">{{ item.content }}</p>
              </div>
            </div>
          </div>
        </section>
      </div>

      <div class="action-bar">
        <van-field
          v-model="replyText"
          class="post-detail__input"
          placeholder="说点什么，约起来～"
          maxlength="120"
          :border="false"
        />
        <van-button round type="primary" :loading="sending" :disabled="replyText.trim().length < 2" @click="submitReply">
          回复
        </van-button>
      </div>
    </template>
  </div>
</template>

<style scoped>
.post-detail__body {
  padding: var(--sp-4) var(--page-x) 0;
  display: flex;
  flex-direction: column;
  gap: var(--sp-3);
}

.post-detail__main {
  display: flex;
  flex-direction: column;
  gap: var(--sp-3);
}

.post-detail__title {
  font-size: var(--fs-lg);
  font-weight: var(--fw-semibold);
  max-width: 68%;
}

.post-detail__author {
  font-size: var(--fs-xs);
  color: var(--c-text-secondary);
}

.post-detail__content {
  font-size: var(--fs-base);
  line-height: 1.7;
  color: var(--c-text-secondary);
  white-space: pre-wrap;
}

.post-detail__meta {
  display: flex;
  flex-direction: column;
  gap: var(--sp-2);
  padding-top: var(--sp-3);
  border-top: 1px dashed var(--c-border);
}

.meta-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-3);
  font-size: var(--fs-sm);
}

.meta-row span:first-child {
  color: var(--c-text-secondary);
}

.post-detail__contact {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  border: none;
  background: transparent;
  color: var(--c-brand-hover);
  font-size: var(--fs-sm);
  cursor: pointer;
}

.post-detail__manage {
  display: flex;
  flex-direction: column;
  gap: var(--sp-2);
}

.post-detail__actions {
  display: flex;
  gap: var(--sp-2);
  flex-wrap: wrap;
}

.post-detail__replies {
  display: flex;
  flex-direction: column;
}

.reply-item {
  display: flex;
  gap: var(--sp-3);
  padding: var(--sp-3);
  border-radius: var(--r-md);
  background: var(--c-bg-elevated);
  border: 1px solid var(--c-border);
}

.reply-item__main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.reply-item__name {
  font-size: var(--fs-sm);
  color: var(--c-text-primary);
}

.reply-item__time {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.reply-item__content {
  font-size: var(--fs-sm);
  color: var(--c-text-secondary);
  line-height: 1.6;
}

.post-detail__input {
  flex: 1;
  padding: 8px var(--sp-4);
  border-radius: var(--r-full);
  background: var(--c-w-a06);
}
</style>
