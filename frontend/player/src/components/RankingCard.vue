<!-- 榜单卡片：前三名金银铜样式，第一名带光晕 -->
<script setup lang="ts">
import { computed } from 'vue'
import ScriptCover from './ScriptCover.vue'
import UserAvatar from './UserAvatar.vue'

const props = withDefaults(
  defineProps<{
    /** 名次，从 1 开始 */
    rank: number
    title: string
    subtitle?: string
    /** 指标值（如 4.9 / 1320 热度） */
    metric?: string | number
    metricLabel?: string
    /** 标签 */
    tags?: string[]
    /** 头像形态（DM 榜） */
    avatar?: boolean
    /** 封面渐变种子 */
    seed?: string | number
    /** 真实封面图（剧本榜）或头像地址（DM 榜） */
    cover?: string | null
    /** 题材，用于无图时的排版封面配色 */
    category?: string | null
  }>(),
  { subtitle: '', metric: '', metricLabel: '', tags: () => [], avatar: false, seed: undefined, cover: null, category: null }
)

const emit = defineEmits<{ (e: 'click'): void }>()

/** 奖牌样式：1 金 / 2 银 / 3 铜 */
const medal = computed(() => {
  if (props.rank === 1) return { cls: 'is-gold', text: '金', gradient: 'var(--g-gold)' }
  if (props.rank === 2) return { cls: 'is-silver', text: '银', gradient: 'var(--g-silver)' }
  if (props.rank === 3) return { cls: 'is-bronze', text: '铜', gradient: 'var(--g-bronze)' }
  return { cls: 'is-plain', text: String(props.rank), gradient: 'transparent' }
})
</script>

<template>
  <article
    class="ranking-card card card--press"
    :class="[medal.cls, { 'is-top': props.rank === 1 }]"
    role="button"
    tabindex="0"
    @click="emit('click')"
  >
    <div class="ranking-card__medal" :style="{ background: medal.gradient }">
      <span v-if="props.rank <= 3" class="ranking-card__medal-text serif">{{ medal.text }}</span>
      <span v-else class="ranking-card__medal-text num">{{ medal.text }}</span>
    </div>

    <!-- DM 榜：圆形插画头像 -->
    <UserAvatar
      v-if="props.avatar"
      :name="props.title"
      :seed="props.seed ?? props.title"
      :src="props.cover"
      :size="46"
    />

    <!-- 剧本榜：3:4 真实封面，无图时回落到排版封面 -->
    <ScriptCover
      v-else
      :name="props.title"
      :src="props.cover"
      :category="props.category"
      :width="46"
      :height="58"
      size="xs"
      :show-category="false"
    />

    <div class="ranking-card__main">
      <h3 class="ranking-card__title serif ellipsis">{{ props.title }}</h3>
      <p v-if="props.subtitle" class="ranking-card__subtitle ellipsis">{{ props.subtitle }}</p>
      <div v-if="props.tags.length" class="ranking-card__tags">
        <span v-for="tag in props.tags" :key="tag">{{ tag }}</span>
      </div>
    </div>

    <div class="ranking-card__metric">
      <span class="ranking-card__metric-value num">{{ props.metric }}</span>
      <span class="ranking-card__metric-label">{{ props.metricLabel }}</span>
    </div>
  </article>
</template>

<style scoped>
.ranking-card {
  display: flex;
  align-items: center;
  gap: var(--sp-3);
  padding: var(--sp-3);
  cursor: pointer;
  position: relative;
  overflow: hidden;
}

.ranking-card.is-gold {
  border-color: var(--c-gold-a42);
  background-image: var(--g-surface-fade);
}

.ranking-card.is-top {
  box-shadow: var(--sh-2), var(--sh-glow-gold);
}

.ranking-card__medal {
  width: 26px;
  height: 26px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  box-shadow: var(--sh-1);
}

.ranking-card.is-plain .ranking-card__medal {
  background: var(--c-w-a06) !important;
}

.ranking-card__medal-text {
  font-size: var(--fs-xs);
  font-weight: var(--fw-bold);
  color: var(--c-text-inverse);
}

.ranking-card.is-plain .ranking-card__medal-text {
  color: var(--c-text-secondary);
}

.ranking-card__cover {
  width: 46px;
  height: 58px;
  border-radius: var(--r-sm);
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--c-w-a94);
  font-size: var(--fs-lg);
  font-weight: var(--fw-bold);
  box-shadow: inset 0 0 0 1px var(--c-w-a10);
}

.ranking-card__cover.is-avatar {
  width: 46px;
  height: 46px;
  border-radius: 50%;
}

.ranking-card__main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.ranking-card__title {
  font-size: var(--fs-md);
  font-weight: var(--fw-semibold);
}

.ranking-card__subtitle {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.ranking-card__tags {
  display: flex;
  gap: 5px;
  flex-wrap: wrap;
}

.ranking-card__tags span {
  padding: 1px 6px;
  border-radius: var(--r-full);
  font-size: var(--fs-xs);
  color: var(--c-text-secondary);
  background: var(--c-w-a06);
}

.ranking-card__metric {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  flex-shrink: 0;
}

.ranking-card__metric-value {
  font-size: var(--fs-lg);
  font-weight: var(--fw-bold);
  color: var(--c-gold);
}

.ranking-card__metric-label {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}
</style>
