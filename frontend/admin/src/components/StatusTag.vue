<template>
  <span class="status-tag" :class="[`status-tag--${meta.tone}`]" :title="meta.hint || meta.text">
    <span v-if="dot" class="status-tag__dot" aria-hidden="true" />
    {{ text || meta.text }}
  </span>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { statusMeta } from '@/constants/status'

/** 状态标签：把后端状态枚举映射为语义色（不依赖颜色单独传达信息，始终带文字） */
interface Props {
  /** 字典名，见 src/constants/status.ts（如 group / session / order / script） */
  dict: string
  value: string | number | null | undefined
  /** 是否显示小圆点 */
  dot?: boolean
  /** 覆盖默认文案 */
  text?: string
}

const props = withDefaults(defineProps<Props>(), { dot: true, text: '' })

const meta = computed(() => statusMeta(props.dict, props.value))
</script>

<style scoped>
.status-tag {
  display: inline-flex;
  align-items: center;
  gap: var(--sp-1);
  padding: 1px var(--sp-2);
  border-radius: var(--r-xs);
  font-size: var(--fs-xs);
  line-height: 20px;
  white-space: nowrap;
  border: 1px solid transparent;
}

.status-tag__dot {
  width: 6px;
  height: 6px;
  border-radius: var(--r-full);
  background: currentColor;
  flex: none;
}

.status-tag--success { color: var(--c-success); background: var(--c-success-soft); border-color: var(--c-success-soft); }
.status-tag--warning { color: var(--c-warning); background: var(--c-warning-soft); border-color: var(--c-warning-soft); }
.status-tag--danger { color: var(--c-danger); background: var(--c-danger-soft); border-color: var(--c-danger-soft); }
.status-tag--info { color: var(--c-info); background: var(--c-info-soft); border-color: var(--c-info-soft); }
.status-tag--brand { color: var(--c-brand); background: var(--c-brand-soft); border-color: var(--c-brand-soft); }
.status-tag--accent { color: var(--c-accent); background: var(--c-accent-soft); border-color: var(--c-accent-soft); }
.status-tag--gold { color: var(--c-warning); background: var(--c-gold-soft); border-color: var(--c-gold-soft); }
.status-tag--tertiary { color: var(--c-text-tertiary); background: var(--c-bg-sunken); border-color: var(--c-bg-sunken); }
</style>
