<!--
  剧本卡片（列表主卡）
  ------------------------------------------------------------------
  左：3:4「剧本盒」封面（可替换真实图，见 assets/covers）
  右：剧名 / 题材（≤2 + N）/ 人数 / 时长 / 难度点 / 评分 / 价格
  交互：按压时封面轻微放大 + 整卡阴影抬升，150ms
-->
<script setup lang="ts">
import { computed } from 'vue'
import type { ScriptVO } from '@/api/types'
import { DIFFICULTY, SCRIPT_CATEGORY, dictLabel } from '@/utils/dict'
import { toNum } from '@/utils/format'
import { toStringList } from '@/utils/normalize'
import ScriptCover from './ScriptCover.vue'

const props = withDefaults(
  defineProps<{
    script: ScriptVO
    showStatus?: boolean
    /** 紧凑模式（横滑推荐位 / 窄屏） */
    compact?: boolean
  }>(),
  { showStatus: false, compact: false }
)

const emit = defineEmits<{ (e: 'click', script: ScriptVO): void }>()

/** 题材标签：主题材 + 自定义标签，最多 2 个，其余收进 +N */
const labelList = computed(() => {
  const cat = props.script.category ? dictLabel(SCRIPT_CATEGORY, props.script.category) : ''
  // 题材标签与自定义标签可能重名，统一去重后再取前两个
  return Array.from(new Set([cat, ...toStringList(props.script.tags)].filter(Boolean)))
})

const visibleLabels = computed(() => labelList.value.slice(0, 2))
const restLabelCount = computed(() => Math.max(0, labelList.value.length - 2))

const difficulty = computed(() => Math.min(5, Math.max(0, Math.round(toNum(props.script.difficulty, 3)))))
const difficultyText = computed(() => dictLabel(DIFFICULTY, String(difficulty.value)) || '待定')

/** 人数：4-6人 / 6人 */
const playerText = computed(() => {
  const min = props.script.minPlayers
  const max = props.script.maxPlayers
  if (!min && !max) return ''
  if (!min || !max || min === max) return `${max ?? min}人`
  return `${min}-${max}人`
})

/** 时长：约4h / 约4.5h / 45min */
const durationText = computed(() => {
  const m = toNum(props.script.durationMinutes)
  if (m <= 0) return ''
  if (m < 60) return `约${m}min`
  const hours = m / 60
  return `约${Number.isInteger(hours) ? hours : Number(hours.toFixed(1))}h`
})

const ratingText = computed(() => {
  const r = toNum(props.script.rating)
  return r > 0 ? r.toFixed(1) : ''
})
const ratingCount = computed(() => toNum(props.script.ratingCount))
</script>

<template>
  <article
    class="sc"
    :class="{ 'sc--compact': props.compact }"
    role="button"
    tabindex="0"
    @click="emit('click', props.script)"
    @keydown.enter="emit('click', props.script)"
  >
    <div class="sc__cover">
      <ScriptCover
        :id="props.script.id"
        :name="props.script.name"
        :category="props.script.category"
        :src="props.script.cover"
        :width="props.compact ? 76 : 88"
        :size="props.compact ? 'sm' : 'md'"
      />
    </div>

    <div class="sc__main">
      <header class="sc__head">
        <h3 class="sc__name serif ellipsis">{{ props.script.name }}</h3>
        <span v-if="ratingText" class="sc__rating">
          <van-icon name="star" size="11" />
          <b class="num">{{ ratingText }}</b>
          <i class="num" v-if="ratingCount">({{ ratingCount }})</i>
        </span>
      </header>

      <div class="sc__labels">
        <span v-for="label in visibleLabels" :key="label" class="sc__label">{{ label }}</span>
        <span v-if="restLabelCount > 0" class="sc__label sc__label--rest">+{{ restLabelCount }}</span>
        <span v-if="props.showStatus && props.script.status" class="sc__label sc__label--status">
          {{ props.script.status === 'ON_SHELF' ? '可预约' : '暂停预约' }}
        </span>
      </div>

      <div class="sc__meta">
        <span v-if="playerText" class="sc__meta-item num">{{ playerText }}</span>
        <span v-if="playerText && durationText" class="sc__dot">·</span>
        <span v-if="durationText" class="sc__meta-item num">{{ durationText }}</span>
        <span class="sc__dot">·</span>
        <!-- 难度点：实心圆点，形状本身表达高低，不靠颜色 -->
        <span class="sc__difficulty" :aria-label="`难度 ${difficulty} 星，${difficultyText}`">
          <i v-for="n in 5" :key="n" class="sc__pip" :class="{ 'is-on': n <= difficulty }" />
          <em class="sc__difficulty-text">{{ difficultyText }}</em>
        </span>
      </div>

      <footer class="sc__foot">
        <p class="sc__price">
          <span class="sc__price-symbol">¥</span>
          <b class="num">{{ toNum(props.script.price).toFixed(2) }}</b>
          <span class="sc__price-unit">/人</span>
        </p>
        <span v-if="toNum(props.script.heat) > 0" class="sc__heat num">
          <van-icon name="fire-o" size="11" />
          {{ toNum(props.script.heat) }}
        </span>
      </footer>
    </div>
  </article>
</template>

<style scoped>
.sc {
  position: relative;
  display: flex;
  gap: var(--sp-3);
  padding: var(--sp-3);
  background: var(--c-bg-elevated);
  border: 1px solid var(--c-border);
  border-radius: var(--r-lg);
  cursor: pointer;
  transition:
    box-shadow var(--d-fast) var(--ease-out),
    border-color var(--d-fast) var(--ease-out),
    transform var(--d-fast) var(--ease-out);
  -webkit-tap-highlight-color: transparent;
}

.sc:active {
  transform: scale(0.995);
  box-shadow: var(--sh-2);
  border-color: var(--c-border-strong);
}

.sc__cover {
  position: relative;
  flex-shrink: 0;
  overflow: hidden;
  border-radius: var(--r-md);
  transition: transform var(--d-fast) var(--ease-out);
}

.sc:active .sc__cover {
  transform: scale(1.02);
}

.sc__main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 2px 0;
}

/* ---------- 标题行 ---------- */
.sc__head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: var(--sp-2);
}

.sc__name {
  margin: 0;
  font-size: var(--fs-md);
  font-weight: var(--fw-semibold);
  color: var(--c-text-primary);
  line-height: var(--lh-tight);
  min-width: 0;
}

.sc__rating {
  display: inline-flex;
  align-items: baseline;
  gap: 2px;
  flex-shrink: 0;
  font-size: var(--fs-xs);
  color: var(--c-gold);
}

.sc__rating b {
  font-weight: var(--fw-semibold);
  font-variant-numeric: tabular-nums;
}

.sc__rating i {
  font-style: normal;
  color: var(--c-text-tertiary);
}

/* ---------- 标签 ---------- */
.sc__labels {
  display: flex;
  align-items: center;
  gap: 5px;
  flex-wrap: wrap;
}

.sc__label {
  padding: 1px 7px;
  border-radius: var(--r-tag);
  font-size: var(--fs-xs);
  line-height: 1.6;
  color: var(--c-text-secondary);
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid var(--c-border);
  white-space: nowrap;
}

.sc__label--rest {
  color: var(--c-text-tertiary);
  background: transparent;
  border-style: dashed;
}

.sc__label--status {
  color: var(--c-brand-hover);
  background: var(--c-brand-soft);
  border-color: var(--c-border-brand);
}

/* ---------- 元信息 ---------- */
.sc__meta {
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: var(--fs-xs);
  color: var(--c-text-secondary);
  flex-wrap: wrap;
}

.sc__meta-item {
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}

.sc__dot {
  color: var(--c-text-tertiary);
  opacity: 0.6;
}

.sc__difficulty {
  display: inline-flex;
  align-items: center;
  gap: 2.5px;
}

.sc__pip {
  width: 4px;
  height: 4px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.16);
  transition: background var(--d-fast) var(--ease-out);
}

.sc__pip.is-on {
  background: linear-gradient(135deg, var(--c-brand) 0%, var(--c-magenta) 100%);
}

.sc__difficulty-text {
  margin-left: 3px;
  font-style: normal;
  color: var(--c-text-tertiary);
  white-space: nowrap;
}

/* ---------- 价格 ---------- */
.sc__foot {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  margin-top: auto;
}

.sc__price {
  display: flex;
  align-items: baseline;
  gap: 1px;
  margin: 0;
  color: var(--c-accent);
}

.sc__price-symbol {
  font-size: var(--fs-xs);
  font-weight: var(--fw-medium);
}

.sc__price b {
  font-size: var(--fs-lg);
  font-weight: var(--fw-bold);
  letter-spacing: -0.3px;
  font-variant-numeric: tabular-nums;
}

.sc__price-unit {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
  margin-left: 1px;
}

.sc__heat {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

/* ---------- 紧凑模式 ---------- */
.sc--compact {
  padding: var(--sp-2);
  gap: var(--sp-2);
}

.sc--compact .sc__name {
  font-size: var(--fs-base);
}

.sc--compact .sc__price b {
  font-size: var(--fs-md);
}
</style>
