<!-- 倒计时：纯文本或方块样式，结束时抛出 end 事件 -->
<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { countdownParts } from '@/utils/format'

const props = withDefaults(
  defineProps<{
    /** 目标时间 */
    target?: string | number | Date | null
    /** 前缀文案 */
    prefix?: string
    /** 方块样式 */
    boxed?: boolean
    /** 小于 1 小时是否高亮告警 */
    highlight?: boolean
  }>(),
  { target: null, prefix: '', boxed: false, highlight: true },
)

const emit = defineEmits<{ (e: 'end'): void }>()

const parts = ref(countdownParts(props.target))
let timer: ReturnType<typeof setInterval> | undefined

const urgent = computed(() => props.highlight && !parts.value.ended && parts.value.days === 0 && parts.value.hours < 1)

function tick(): void {
  const next = countdownParts(props.target)
  if (!parts.value.ended && next.ended) emit('end')
  parts.value = next
}

watch(
  () => props.target,
  () => {
    parts.value = countdownParts(props.target)
  },
)

onMounted(() => {
  timer = setInterval(tick, 1000)
})

onBeforeUnmount(() => {
  if (timer) clearInterval(timer)
})
</script>

<template>
  <span class="countdown" :class="{ 'is-urgent': urgent, 'is-ended': parts.ended }">
    <span v-if="props.prefix" class="countdown__prefix">{{ props.prefix }}</span>

    <template v-if="props.boxed && !parts.ended">
      <span class="countdown__box num">{{ String(parts.hours).padStart(2, '0') }}</span>
      <span class="countdown__sep">:</span>
      <span class="countdown__box num">{{ String(parts.minutes).padStart(2, '0') }}</span>
      <span class="countdown__sep">:</span>
      <span class="countdown__box num">{{ String(parts.seconds).padStart(2, '0') }}</span>
    </template>

    <span v-else class="countdown__text num">{{ parts.text }}</span>
  </span>
</template>

<style scoped>
.countdown {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  font-size: var(--fs-sm);
  color: var(--c-text-secondary);
}

.countdown__prefix {
  margin-right: 2px;
}

.countdown__text {
  font-weight: var(--fw-medium);
  letter-spacing: 0.4px;
}

.countdown__box {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 22px;
  padding: 1px 4px;
  border-radius: var(--r-xs);
  background: var(--c-w-a08);
  color: var(--c-text-primary);
  font-size: var(--fs-xs);
}

.countdown__sep {
  color: var(--c-text-tertiary);
  font-size: var(--fs-xs);
}

.is-urgent {
  color: var(--c-warning);
}

.is-urgent .countdown__box {
  background: var(--c-warning-soft);
  color: var(--c-warning);
}

.is-ended {
  color: var(--c-text-tertiary);
}
</style>
