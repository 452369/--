<!--
  拼局卡片
  ------------------------------------------------------------------
  顶部进度条 + 状态徽章（带图标）+ 成员头像堆叠（最多 4 + 剩余）
  + 等宽倒计时 + 缺口人数强调 + 报名按钮
-->
<script setup lang="ts">
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import type { GroupVO } from '@/api/types'
import { toNum } from '@/utils/format'

const props = withDefaults(
  defineProps<{
    group: GroupVO
    /** 是否展示报名按钮 */
    showAction?: boolean
    /** 当前用户是否已报名 */
    joined?: boolean
    /** 报名按钮 loading */
    joining?: boolean
  }>(),
  { showAction: true, joined: false, joining: false }
)

const emit = defineEmits<{ (e: 'click', group: GroupVO): void; (e: 'join', group: GroupVO): void }>()

const router = useRouter()

const need = computed(() => Math.max(1, toNum(props.group.needPlayers, 6)))
const current = computed(() => Math.max(0, toNum(props.group.currentPlayers)))
const percent = computed(() => Math.min(100, Math.round((current.value / need.value) * 100)))
const remaining = computed(() => Math.max(0, need.value - current.value))

const status = computed(() => String(props.group.status ?? ''))

/** 状态徽章：图标 + 文案，语义靠形状与文字双通道表达 */
const statusMeta = computed(() => {
  switch (status.value) {
    case 'WAITING_FORMING':
    case 'FORMING':
      return { text: '待成团', icon: 'clock-o', tone: 'waiting' }
    case 'FORMED':
    case 'LOCKED':
      return { text: '已成团', icon: 'passed', tone: 'formed' }
    case 'FINISHED':
    case 'COMPLETED':
      return { text: '已结束', icon: 'checked', tone: 'done' }
    case 'CANCELLED':
      return { text: '已解散', icon: 'close', tone: 'cancelled' }
    default:
      return { text: '进行中', icon: 'clock-o', tone: 'waiting' }
  }
})

const isWaiting = computed(() => ['WAITING_FORMING', 'FORMING'].includes(status.value))

/** 成员头像：优先服务端成员，其次按已报名人数生成 */
const memberList = computed(() => {
  const list = props.group.members ?? []
  if (list.length) {
    return list.map((item) => ({
      name: item.nickname || `玩家${item.userId}`,
      seed: item.userId ?? item.nickname,
      src: item.avatar ?? null
    }))
  }
  return Array.from({ length: current.value }, (_, index) => ({
    name: index === 0 ? props.group.initiatorName || '发起人' : `玩家${index + 1}`,
    seed: index === 0 ? props.group.initiatorName || '发起人' : `guest-${index}`
  }))
})

/** 开场时间：10-22 周三 23:30 */
const startText = computed(() => {
  const raw = props.group.groupDate ? String(props.group.groupDate) : ''
  const date = raw.length >= 10 ? raw.slice(5, 10) : raw
  const start = props.group.startTime ? String(props.group.startTime).slice(11, 16) : ''
  return [date, props.group.timeSlotName ?? '', start].filter(Boolean).join(' ')
})

function onJoin(event: Event): void {
  event.stopPropagation()
  emit('join', props.group)
}

function goCreate(): void {
  void router.push({ name: 'group-create', query: { scriptId: props.group.scriptId } })
}
</script>

<template>
  <article
    class="gc"
    role="button"
    tabindex="0"
    @click="emit('click', props.group)"
    @keydown.enter="emit('click', props.group)"
  >
    <div class="gc__main">
      <ScriptCover
        class="gc__cover"
        :id="props.group.scriptId"
        :name="props.group.scriptName"
        :category="props.group.scriptCategory"
        :src="props.group.scriptCover"
        :width="84"
        :height="112"
        radius="10px"
        size="sm"
        fit="contain"
        :show-category="false"
        :show-watermark="false"
      />

      <div class="gc__content">
        <header class="gc__head">
          <h3 class="gc__name serif ellipsis">{{ props.group.scriptName || `剧本 #${props.group.scriptId}` }}</h3>
          <span class="gc__status" :class="`gc__status--${statusMeta.tone}`">
            <i />{{ statusMeta.text }}
          </span>
        </header>

        <p class="gc__time">
          <van-icon name="calendar-o" size="13" />
          <span class="num ellipsis">{{ startText || '时间待定' }}</span>
        </p>

        <div class="gc__info">
          <span class="gc__price">
            <small>¥</small><b class="num">{{ toNum(props.group.pricePerPerson).toFixed(0) }}</b><i>/人</i>
          </span>
          <span class="gc__slots">
            <em v-if="remaining > 0" class="gc__slots-gap num">还差 {{ remaining }} 人</em>
            <em v-else class="gc__slots-full">已满员</em>
            <span class="gc__slots-total num">{{ current }}/{{ need }}</span>
          </span>
        </div>

        <div class="gc__members">
          <AvatarStack :users="memberList" :max="3" :size="24" :empty="Math.min(remaining, 2)" />
          <span class="gc__member-label">已加入 {{ current }} 人</span>
        </div>

        <div class="gc__progress" role="progressbar" :aria-valuenow="percent" aria-valuemin="0" aria-valuemax="100">
          <span class="gc__progress-bar" :style="{ width: `${percent}%` }" />
        </div>
      </div>
    </div>

    <footer class="gc__foot">
      <CountDown
        v-if="isWaiting"
        :target="props.group.deadlineAt"
        prefix="报名截止"
        :highlight="true"
        class="gc__countdown"
      />
      <span v-else class="gc__countdown gc__countdown--muted num">{{ startText }}</span>

      <div class="gc__actions">
        <van-button v-if="props.joined" class="gc__join" size="small" plain disabled>已加入</van-button>
        <van-button v-else-if="!isWaiting || remaining === 0" class="gc__join" size="small" plain disabled>
          {{ remaining === 0 ? '已满员' : '不可报名' }}
        </van-button>
        <van-button
          v-else-if="props.showAction"
          class="gc__join"
          type="primary"
          size="small"
          :loading="props.joining"
          @click="onJoin"
        >
          加入拼局
        </van-button>
        <van-button v-else class="gc__join" size="small" plain @click.stop="goCreate">发起同款</van-button>
      </div>
    </footer>
  </article>
</template>

<style scoped>
.gc {
  position: relative;
  display: flex;
  flex-direction: column;
  gap: var(--sp-3);
  padding: var(--sp-4);
  background: var(--c-bg-elevated);
  border: 1px solid var(--c-border-subtle);
  border-radius: var(--r-lg);
  overflow: hidden;
  cursor: pointer;
  transition:
    box-shadow var(--d-fast) var(--ease-out),
    border-color var(--d-fast) var(--ease-out);
  -webkit-tap-highlight-color: transparent;
}

.gc:active {
  box-shadow: var(--sh-2);
  border-color: var(--c-border-strong);
}

/* ---------- 进度条 ---------- */
.gc__progress {
  position: absolute;
  inset: 0 0 auto 0;
  height: 2px;
  background: var(--c-border-subtle);
}

.gc__progress-bar {
  display: block;
  height: 100%;
  border-radius: 0 var(--r-full) var(--r-full) 0;
  background: var(--g-brand);
  transition: width var(--d-slow) var(--ease-spring);
}

/* ---------- 头部 ---------- */
.gc__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-2);
}

.gc__name {
  margin: 0;
  font-size: var(--fs-md);
  font-weight: var(--fw-semibold);
  color: var(--c-text-primary);
  min-width: 0;
}

.gc__status {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  flex-shrink: 0;
  padding: 2px 8px;
  border-radius: var(--r-tag);
  font-size: var(--fs-xs);
  line-height: 1.6;
  white-space: nowrap;
  border: 1px solid transparent;
}

.gc__status--waiting {
  color: #e9d5ff;
  background: var(--c-brand-soft-2);
  border-color: var(--c-border-brand);
}

.gc__status--formed {
  color: var(--c-success);
  background: var(--c-success-soft);
  border-color: rgba(45, 212, 160, 0.3);
}

.gc__status--done {
  color: var(--c-text-secondary);
  background: var(--c-bg-raised);
  border-color: var(--c-border-subtle);
}

.gc__status--cancelled {
  color: var(--c-text-tertiary);
  background: var(--c-bg-raised);
  border-color: var(--c-border-subtle);
}

/* ---------- 时间 / 价格 ---------- */
.gc__info {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-2);
  font-size: var(--fs-sm);
}

.gc__time {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  color: var(--c-text-secondary);
  font-variant-numeric: tabular-nums;
  min-width: 0;
}

.gc__price b {
  font-size: var(--fs-md);
  font-weight: var(--fw-semibold);
  color: var(--c-accent);
  font-variant-numeric: tabular-nums;
}

.gc__price i {
  margin-left: 1px;
  font-style: normal;
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

/* ---------- 成员 ---------- */
.gc__members {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-2);
}

.gc__slots {
  display: inline-flex;
  align-items: baseline;
  gap: var(--sp-2);
  flex-shrink: 0;
}

.gc__slots-gap {
  font-style: normal;
  font-size: var(--fs-sm);
  font-weight: var(--fw-semibold);
  color: var(--c-accent);
}

.gc__slots-full {
  font-style: normal;
  font-size: var(--fs-sm);
  font-weight: var(--fw-semibold);
  color: var(--c-success);
}

.gc__slots-total {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

/* ---------- 底部 ---------- */
.gc__foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-2);
  padding-top: var(--sp-3);
  border-top: 1px solid var(--c-border-subtle);
}

.gc__countdown {
  flex: 1;
  min-width: 0;
  font-variant-numeric: tabular-nums;
  font-feature-settings: "tnum";
  letter-spacing: 0.2px;
}

.gc__countdown--muted {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.gc__actions {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  flex-shrink: 0;
}

/* ==================== 海报拼局卡 ==================== */
.gc {
  gap: 12px;
  padding: 14px;
  border-color: var(--c-border-subtle);
  border-radius: var(--r-lg);
  background: linear-gradient(145deg, var(--c-bg-elevated), #13131d);
}

.gc:active {
  transform: scale(0.99);
  border-color: var(--c-border-strong);
  box-shadow: none;
}

.gc__main {
  display: flex;
  align-items: stretch;
  gap: 12px;
  min-width: 0;
}

.gc__cover {
  box-shadow: 0 8px 18px rgba(0, 0, 0, 0.34);
}

.gc__content {
  display: flex;
  flex: 1;
  flex-direction: column;
  min-width: 0;
}

.gc__head {
  gap: 6px;
}

.gc__name {
  font-size: 15px;
  line-height: 1.4;
  letter-spacing: 0.3px;
}

.gc__status {
  gap: 4px;
  padding: 2px 0;
  border: 0;
  background: transparent;
  font-size: 10px;
}

.gc__status i {
  width: 4px;
  height: 4px;
  border-radius: 50%;
  background: currentColor;
}

.gc__status--waiting {
  color: var(--c-brand-hover);
}

.gc__status--formed {
  color: var(--c-success);
}

.gc__time {
  display: flex;
  align-items: center;
  gap: 5px;
  min-width: 0;
  margin: 5px 0 0;
  color: var(--c-text-tertiary);
  font-size: 10px;
}

.gc__time :deep(.van-icon) {
  flex-shrink: 0;
}

.gc__info {
  margin-top: 7px;
  align-items: baseline;
}

.gc__price {
  display: inline-flex;
  align-items: baseline;
  white-space: nowrap;
}

.gc__price small {
  margin-right: 2px;
  color: var(--c-brand-hover);
  font-size: 10px;
}

.gc__price b {
  color: var(--c-text-primary);
  font-size: 19px;
  line-height: 1;
}

.gc__price i {
  font-size: 9px;
}

.gc__slots {
  gap: 5px;
}

.gc__slots-gap {
  color: var(--c-brand-hover);
  font-size: 11px;
}

.gc__slots-total {
  font-size: 10px;
}

.gc__members {
  margin-top: 8px;
}

.gc__member-label {
  color: var(--c-text-tertiary);
  font-size: 9px;
  white-space: nowrap;
}

.gc__progress {
  position: relative;
  inset: auto;
  height: 3px;
  margin-top: 8px;
  overflow: hidden;
  border-radius: var(--r-full);
  background: var(--c-bg-hover);
}

.gc__progress-bar {
  border-radius: var(--r-full);
}

.gc__foot {
  min-height: 32px;
  padding-top: 10px;
  border-color: var(--c-border-subtle);
}

.gc__countdown {
  font-size: 10px;
}

.gc__join {
  min-width: 82px;
  height: 32px;
  border-radius: 9px;
  font-size: 11px;
}

@media (max-width: 359px) {
  .gc {
    padding: 12px;
  }

  .gc__main {
    gap: 10px;
  }

  .gc__member-label {
    display: none;
  }
}

@media (hover: hover) {
  .gc:hover {
    border-color: var(--c-border-strong);
  }
}
</style>
