<!-- DM 卡片：首字头像 + 等级/评分/擅长题材 -->
<script setup lang="ts">
import { computed } from 'vue'
import type { DmVO } from '@/api/types'
import { dictLabel, SCRIPT_CATEGORY } from '@/utils/dict'
import { formatMoney, toNum } from '@/utils/format'
import { toStringList } from '@/utils/normalize'
import UserAvatar from './UserAvatar.vue'

const props = withDefaults(
  defineProps<{
    dm: DmVO
    /** 排名（榜单场景） */
    rank?: number
    compact?: boolean
  }>(),
  { rank: 0, compact: false },
)

const emit = defineEmits<{ (e: 'click', dm: DmVO): void }>()

const genres = computed(() =>
  toStringList(props.dm.goodGenres)
    .slice(0, 3)
    .map((item) => dictLabel(SCRIPT_CATEGORY, item))
)
</script>

<template>
  <article class="dm-card card card--press card--hoverable" :class="{ 'is-compact': props.compact }" role="button" tabindex="0" @click="emit('click', props.dm)">
    <div class="dm-card__avatar">
      <UserAvatar :name="props.dm.stageName" :seed="props.dm.id ?? props.dm.stageName" :src="props.dm.avatar" :size="56" />
      <i v-if="props.rank > 0" class="dm-card__rank num">{{ props.rank }}</i>
    </div>

    <div class="dm-card__main">
      <div class="row--between">
        <h3 class="dm-card__name serif ellipsis">{{ props.dm.stageName }}</h3>
        <StatusTag kind="dm" :value="props.dm.level" />
      </div>

      <ul class="dm-card__meta">
        <li class="text-gold">
          <van-icon name="star" size="12" />
          <span class="num">{{ toNum(props.dm.rating).toFixed(1) }}</span>
        </li>
        <li>
          <van-icon name="good-job-o" size="12" />
          <span class="num">{{ toNum(props.dm.goodRate).toFixed(0) }}%</span>
        </li>
        <li>
          <van-icon name="play-circle-o" size="12" />
          <span class="num">{{ props.dm.totalSessions ?? 0 }} 场</span>
        </li>
      </ul>

      <div v-if="genres.length" class="dm-card__genres">
        <span v-for="genre in genres" :key="genre" class="dm-card__genre">{{ genre }}</span>
      </div>

      <p v-if="props.dm.intro && !props.compact" class="dm-card__intro clamp-2">{{ props.dm.intro }}</p>
    </div>

    <div class="dm-card__price">
      <span class="dm-card__price-label">带本费</span>
      <span class="num">{{ formatMoney(props.dm.sessionPrice) }}</span>
    </div>
  </article>
</template>

<style scoped>
.dm-card {
  display: flex;
  align-items: center;
  gap: var(--sp-3);
  padding: var(--sp-3);
  cursor: pointer;
}

.dm-card.is-compact {
  padding: var(--sp-2);
}

.dm-card__avatar {
  position: relative;
  width: 56px;
  height: 56px;
  border-radius: 50%;
  flex-shrink: 0;
  overflow: hidden;
}

.dm-card__rank {
  position: absolute;
  left: 0;
  bottom: 0;
  right: 0;
  text-align: center;
  font-size: 10px;
  font-style: normal;
  background: rgba(8, 8, 13, 0.68);
  color: var(--c-gold);
}

.dm-card__main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.dm-card__name {
  font-size: var(--fs-md);
  font-weight: var(--fw-semibold);
  max-width: 60%;
}

.dm-card__meta {
  display: flex;
  align-items: center;
  gap: var(--sp-3);
  font-size: var(--fs-xs);
  color: var(--c-text-secondary);
}

.dm-card__meta li {
  display: inline-flex;
  align-items: center;
  gap: 3px;
}

.dm-card__genres {
  display: flex;
  gap: 5px;
  flex-wrap: wrap;
}

.dm-card__genre {
  padding: 1px 7px;
  border-radius: var(--r-full);
  font-size: var(--fs-xs);
  color: var(--c-brand-hover);
  background: var(--c-brand-soft);
}

.dm-card__intro {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
  line-height: 1.5;
}

.dm-card__price {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 2px;
  font-size: var(--fs-base);
  color: var(--c-gold);
  font-weight: var(--fw-semibold);
  flex-shrink: 0;
}

.dm-card__price-label {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
  font-weight: var(--fw-normal);
}
</style>
