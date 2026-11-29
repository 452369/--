<!--
  封面占位（兼容层）
  ------------------------------------------------------------------
  历史调用点保留本组件；内部统一委托给 ScriptCover：
  - 有真实封面 -> 直接显示
  - 无封面 -> 主题底纹 + 竖排剧名 + 题材角标（不再是纯色块 + 单个大字）
  新代码建议直接用 ScriptCover，并传入 id / category。
-->
<script setup lang="ts">
import { computed } from 'vue'
import ScriptCover from './ScriptCover.vue'

const props = withDefaults(
  defineProps<{
    id?: number | string | null
    name?: string | null
    category?: string | null
    /** 封面图 URL，存在时优先展示 */
    src?: string | null
    width?: number | string
    height?: number | string
    radius?: string
    /** 兼容旧参数：新组件按宽度自适应，不再接收固定字号 */
    fontSize?: string
    ring?: boolean
  }>(),
  { id: null, name: '', category: null, src: null, width: 84, height: undefined, radius: 'var(--r-md)', fontSize: '', ring: true }
)

/** 按宽度推导尺寸档：<70 用缩略图排版，>=120 用大图排版 */
const coverSize = computed(() => {
  const w = typeof props.width === 'number' ? props.width : 84
  if (w < 70) return 'xs'
  if (w >= 120) return 'lg'
  if (w < 96) return 'sm'
  return 'md'
})

/** 旧调用多传 fontSize，这里丢弃，避免透传到 DOM */
const { fontSize: _fontSize, ...rest } = props
</script>

<template>
  <ScriptCover
    v-bind="rest"
    :show-category="Boolean(props.category)"
    :size="coverSize"
  />
</template>
