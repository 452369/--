<template>
  <div class="script-cover" :class="`script-cover--${size}`" :style="boxStyle">
    <img
      v-if="showImage"
      :src="String(cover)"
      :alt="`${name} 封面`"
      class="script-cover__img"
      @error="broken = true"
    />

    <!-- 无封面时：深色主题底纹 + 竖排剧名，与玩家端视觉同族（不再是纯色块 + 首字） -->
    <div v-else class="script-cover__fallback" :style="{ background: gradient }" aria-hidden="true">
      <span class="script-cover__pattern" />
      <span class="script-cover__title serif">{{ char }}</span>
      <span class="script-cover__ring" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'

/** 剧本封面（含占位图兜底） */
interface Props {
  name: string
  cover?: string | null
  /** 题材：用于占位封面配色，缺省按名称哈希 */
  category?: string | null
  size?: 'sm' | 'md' | 'lg'
  width?: number
  height?: number
}

const props = withDefaults(defineProps<Props>(), {
  cover: '',
  category: null,
  size: 'md',
  width: 0,
  height: 0
})

const broken = ref(false)
const showImage = computed(() => !!props.cover && !broken.value)

/** 竖排只放前 4 个字，超出会撑破小封面 */
const char = computed(() => {
  const cleaned = String(props.name || '未命名').replace(/[《》【】\[\]()（）\s·—\-]/g, '')
  return (cleaned || '本').slice(0, 4)
})

/** 题材配色：与玩家端 ScriptCover 的色系保持一致 */
const THEMES: Record<string, string> = {
  EMOTION: 'linear-gradient(158deg, #4c1d95 0%, #1a0b2e 100%)',
  HORROR: 'linear-gradient(158deg, #450a0a 0%, #140608 100%)',
  REASONING: 'linear-gradient(158deg, #1e1b4b 0%, #0a0a1f 100%)',
  JOYFUL: 'linear-gradient(158deg, #78350f 0%, #1c1006 100%)',
  HEALING: 'linear-gradient(158deg, #134e4a 0%, #06140f 100%)',
  MECHANISM: 'linear-gradient(158deg, #164e63 0%, #06131a 100%)',
  HISTORY: 'linear-gradient(158deg, #422006 0%, #170d04 100%)'
}

const FALLBACK_THEMES = [
  'linear-gradient(158deg, #3b1d6e 0%, #150c25 100%)',
  'linear-gradient(158deg, #4a1d3a 0%, #160b14 100%)',
  'linear-gradient(158deg, #1d2b4a 0%, #0a0f1a 100%)',
  'linear-gradient(158deg, #1d3f38 0%, #081410 100%)'
]

const gradient = computed(() => {
  const category = (props.category || '').toUpperCase()
  if (THEMES[category]) return THEMES[category]
  const text = props.name || '本'
  let hash = 0
  for (let i = 0; i < text.length; i += 1) {
    hash = (hash * 31 + text.charCodeAt(i)) % 9973
  }
  return FALLBACK_THEMES[hash % FALLBACK_THEMES.length]
})

const boxStyle = computed(() => {
  const style: Record<string, string> = {}
  if (props.width) style.width = `${props.width}px`
  if (props.height) style.height = `${props.height}px`
  return style
})
</script>

<style scoped>
.script-cover {
  position: relative;
  overflow: hidden;
  border-radius: var(--r-sm);
  background: var(--c-bg-sunken);
  flex: none;
}

.script-cover--sm { width: 40px; height: 52px; }
.script-cover--md { width: 56px; height: 74px; }
.script-cover--lg { width: 88px; height: 116px; }

.script-cover__img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

/* ---------- 占位封面 ---------- */
.script-cover__fallback {
  position: relative;
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
}

/* 斜向细纹底，模拟印刷质感 */
.script-cover__pattern {
  position: absolute;
  inset: 0;
  background-image: repeating-linear-gradient(
    112deg,
    rgba(255, 255, 255, 0.14) 0 1px,
    transparent 1px 9px
  );
  mask-image: linear-gradient(180deg, #000 0%, transparent 78%);
}

/* 竖排剧名 */
.script-cover__title {
  position: relative;
  writing-mode: vertical-rl;
  text-orientation: upright;
  font-weight: 700;
  line-height: 1.05;
  letter-spacing: 1px;
  color: rgba(255, 255, 255, 0.95);
  text-shadow: 0 1px 0 rgba(0, 0, 0, 0.4), 0 3px 12px rgba(0, 0, 0, 0.5);
  max-height: 82%;
  overflow: hidden;
  white-space: nowrap;
}

/* 内描边 */
.script-cover__ring {
  position: absolute;
  inset: 4px;
  border: 1px solid rgba(255, 255, 255, 0.18);
  border-radius: 3px;
  pointer-events: none;
}

/* 尺寸档：字号随封面缩放 */
.script-cover--sm .script-cover__title { font-size: 9px; letter-spacing: 0.5px; }
.script-cover--md .script-cover__title { font-size: 11px; }
.script-cover--lg .script-cover__title { font-size: 15px; letter-spacing: 1.5px; }

.script-cover--sm .script-cover__ring { inset: 3px; }
</style>
