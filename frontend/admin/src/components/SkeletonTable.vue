<template>
  <div class="skeleton-table" aria-busy="true" aria-live="polite">
    <div class="skeleton-table__row skeleton-table__row--head">
      <span v-for="c in columnCount" :key="`h-${c}`" class="skeleton-table__cell" />
    </div>
    <div v-for="r in rowCount" :key="`r-${r}`" class="skeleton-table__row">
      <span v-for="c in columnCount" :key="`c-${r}-${c}`" class="skeleton-table__cell" />
    </div>
    <span class="skeleton-table__sr">数据加载中</span>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'

/** 骨架屏表格：列表页加载态统一使用 */
interface Props {
  rows?: number
  columns?: number
}

const props = withDefaults(defineProps<Props>(), {
  rows: 6,
  columns: 5
})

const rowCount = computed(() => Math.max(1, props.rows))
const columnCount = computed(() => Math.max(1, props.columns))
</script>

<style scoped>
.skeleton-table {
  width: 100%;
  border: 1px solid var(--c-border);
  border-radius: var(--r-md);
  overflow: hidden;
  background: var(--c-bg-elevated);
}

.skeleton-table__row {
  display: flex;
  gap: var(--sp-4);
  padding: var(--sp-3) var(--sp-4);
  border-bottom: 1px solid var(--c-border);
}

.skeleton-table__row:last-child { border-bottom: none; }
.skeleton-table__row--head { background: var(--c-bg-sunken); }

.skeleton-table__cell {
  flex: 1;
  height: 14px;
  border-radius: var(--r-xs);
  background: linear-gradient(90deg, var(--c-bg-sunken) 25%, var(--c-border) 37%, var(--c-bg-sunken) 63%);
  background-size: 400% 100%;
  animation: skeleton-loading 1.4s ease infinite;
}

.skeleton-table__row--head .skeleton-table__cell { max-width: 96px; }

.skeleton-table__sr {
  position: absolute;
  width: 1px;
  height: 1px;
  overflow: hidden;
  clip: rect(0 0 0 0);
}

@keyframes skeleton-loading {
  0% { background-position: 100% 50%; }
  100% { background-position: 0 50%; }
}

@media (prefers-reduced-motion: reduce) {
  .skeleton-table__cell { animation: none; }
}
</style>
