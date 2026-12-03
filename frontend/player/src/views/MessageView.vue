<!-- 消息中心：消息列表 + 未读标记 + 标记已读 -->
<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { messageApi } from '@/api'
import type { MessageVO, PageQuery } from '@/api/types'
import { usePagedList } from '@/composables/usePagedList'
import { formatDateTime, fromNow, toNum } from '@/utils/format'

const router = useRouter()
const activeTab = ref<'ALL' | 'UNREAD'>('ALL')
const unreadCount = ref(0)
const expandedId = ref<number>(0)

const paging = usePagedList<MessageVO>((params) => messageApi.page(params as unknown as PageQuery), {
  pageSize: 10,
  params: () => (activeTab.value === 'UNREAD' ? { readFlag: 0 } : {}),
})

const list = computed(() => paging.list.value)

function isRead(message: MessageVO): boolean {
  return message.readFlag === 1 || message.readFlag === true
}

async function loadUnread(): Promise<void> {
  unreadCount.value = toNum(await messageApi.unreadCount().catch(() => 0))
}

async function toggle(message: MessageVO): Promise<void> {
  if (!isRead(message)) {
    try {
      await messageApi.read(message.id)
      message.readFlag = 1
      await loadUnread()
    } catch {
      /* 已读失败不阻塞阅读 */
    }
  }
  const type = String(message.msgType ?? '')
  // 带业务单据的消息直接进对应详情，纯公告才就地展开
  if (message.bizId && type.startsWith('GROUP')) {
    void router.push({ name: 'group-detail', params: { id: String(message.bizId) } })
    return
  }
  if (message.bizId && type.startsWith('ORDER')) {
    void router.push({ name: 'order-detail', params: { id: String(message.bizId) } })
    return
  }
  expandedId.value = expandedId.value === message.id ? 0 : message.id
}

async function readAll(): Promise<void> {
  // 走整表置已读：前端只加载了当前页，逐条标记会漏掉其余未读
  await messageApi.readAll().catch(() => undefined)
  await paging.reload()
  await loadUnread()
}

watch(activeTab, () => {
  void paging.reload()
})

onMounted(() => {
  void loadUnread()
})
</script>

<template>
  <div class="messages page">
    <NavBar title="消息中心">
      <template #right>
        <span class="messages__read-all" @click="readAll">全部已读</span>
      </template>
    </NavBar>

    <div class="messages__tabs">
      <button class="chip" :class="{ 'is-active': activeTab === 'ALL' }" type="button" @click="activeTab = 'ALL'">
        全部消息
      </button>
      <button class="chip" :class="{ 'is-active': activeTab === 'UNREAD' }" type="button" @click="activeTab = 'UNREAD'">
        未读 {{ unreadCount > 0 ? '(' + unreadCount + ')' : '' }}
      </button>
    </div>

    <div class="messages__body">
      <van-pull-refresh v-model="paging.refreshing.value" @refresh="paging.refresh">
        <SkeletonList v-if="!paging.firstLoaded.value" :count="4" variant="row" />
        <ErrorState v-else-if="paging.error.value && !list.length" message="消息加载失败" @retry="paging.reload" />
        <EmptyState
          v-else-if="paging.firstLoaded.value && !list.length"
          description="暂无消息"
          tip="拼局成团、开场提醒都会在这里通知你"
        />

        <div v-else class="stack stagger">
          <article
            v-for="item in list"
            :key="item.id"
            class="message card card--press"
            :class="{ 'is-unread': !isRead(item) }"
            @click="toggle(item)"
          >
            <header class="row--between">
              <div class="row message__head">
                <StatusTag kind="msg" :value="item.msgType" />
                <h3 class="message__title ellipsis">{{ item.title }}</h3>
              </div>
              <span class="message__time">{{ fromNow(item.createdAt) }}</span>
            </header>

            <p class="message__content" :class="{ 'is-collapsed': expandedId !== item.id }">{{ item.content }}</p>

            <footer class="message__foot">
              <span class="num">{{ formatDateTime(item.createdAt) }}</span>
              <span v-if="!isRead(item)" class="message__dot">未读</span>
              <span v-else class="text-tertiary">已读</span>
            </footer>
          </article>

          <van-list
            v-model:loading="paging.loading.value"
            :finished="paging.finished.value"
            :error="paging.error.value"
            :immediate-check="false"
            finished-text="没有更多消息了"
            error-text="加载失败，点击重试"
            @load="paging.loadMore"
          />
        </div>
      </van-pull-refresh>
    </div>
  </div>
</template>

<style scoped>
.messages__read-all {
  font-size: var(--fs-sm);
  color: var(--c-brand-hover);
}

.messages__tabs {
  display: flex;
  gap: var(--sp-2);
  padding: var(--sp-3) var(--page-x);
}

.chip {
  padding: 5px 12px;
  border-radius: var(--r-full);
  border: 1px solid var(--c-border);
  background: var(--c-w-a05);
  color: var(--c-text-secondary);
  font-size: var(--fs-xs);
  cursor: pointer;
}

.chip.is-active {
  border-color: var(--c-brand-a50);
  background: var(--c-brand-soft);
  color: var(--c-brand-hover);
}

.messages__body {
  padding: 0 var(--page-x) var(--sp-6);
}

.message {
  display: flex;
  flex-direction: column;
  gap: var(--sp-2);
  cursor: pointer;
  position: relative;
}

.message.is-unread::before {
  content: '';
  position: absolute;
  left: 0;
  top: 16px;
  bottom: 16px;
  width: 3px;
  border-radius: var(--r-full);
  background: var(--g-brand);
}

.message__head {
  gap: var(--sp-2);
  min-width: 0;
}

.message__title {
  font-size: var(--fs-base);
  font-weight: var(--fw-medium);
  color: var(--c-text-primary);
  max-width: 170px;
}

.message__time {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
  flex-shrink: 0;
}

.message__content {
  font-size: var(--fs-sm);
  color: var(--c-text-secondary);
  line-height: 1.6;
  transition: max-height var(--d-slow) var(--ease-out);
}

.message__content.is-collapsed {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.message__foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
  padding-top: var(--sp-2);
  border-top: 1px dashed var(--c-border);
}

.message__dot {
  color: var(--c-accent);
}
</style>
