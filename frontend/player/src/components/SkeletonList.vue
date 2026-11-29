<!-- 骨架屏：列表/剧本卡片/详情三种形态 -->
<script setup lang="ts">
withDefaults(
  defineProps<{
    count?: number
    variant?: 'card' | 'script' | 'row' | 'detail'
  }>(),
  { count: 4, variant: 'card' },
)
</script>

<template>
  <div class="skeleton-list" aria-busy="true" aria-label="加载中">
    <div v-for="i in count" :key="i" class="skeleton-list__item">
      <!-- 剧本卡：左封面 + 右信息 -->
      <template v-if="variant === 'script'">
        <div class="skeleton-block skeleton-list__cover" />
        <div class="skeleton-list__main">
          <div class="skeleton-block" style="width: 55%; height: 16px" />
          <div class="skeleton-block" style="width: 80%; height: 12px" />
          <div class="skeleton-block" style="width: 40%; height: 12px" />
          <div class="skeleton-block" style="width: 30%; height: 16px" />
        </div>
      </template>

      <!-- 通用卡片 -->
      <template v-else-if="variant === 'card'">
        <div class="skeleton-list__main">
          <div class="row--between">
            <div class="skeleton-block" style="width: 46%; height: 16px" />
            <div class="skeleton-block" style="width: 56px; height: 18px; border-radius: 999px" />
          </div>
          <div class="skeleton-block" style="width: 100%; height: 8px; border-radius: 999px" />
          <div class="skeleton-block" style="width: 70%; height: 12px" />
          <div class="skeleton-block" style="width: 34%; height: 14px" />
        </div>
      </template>

      <!-- 单行 -->
      <template v-else-if="variant === 'row'">
        <div class="skeleton-block skeleton-list__avatar" />
        <div class="skeleton-list__main">
          <div class="skeleton-block" style="width: 60%; height: 14px" />
          <div class="skeleton-block" style="width: 35%; height: 12px" />
        </div>
      </template>

      <!-- 详情 -->
      <template v-else>
        <div class="skeleton-block skeleton-list__banner" />
        <div class="skeleton-list__main">
          <div class="skeleton-block" style="width: 50%; height: 18px" />
          <div class="skeleton-block" style="width: 100%; height: 12px" />
          <div class="skeleton-block" style="width: 92%; height: 12px" />
          <div class="skeleton-block" style="width: 76%; height: 12px" />
        </div>
      </template>
    </div>
  </div>
</template>

<style scoped>
.skeleton-list {
  display: flex;
  flex-direction: column;
  gap: var(--sp-3);
  padding: var(--sp-3) var(--page-x);
}

.skeleton-list__item {
  display: flex;
  gap: var(--sp-3);
  padding: var(--sp-4);
  background: var(--c-bg-elevated);
  border: 1px solid var(--c-border);
  border-radius: var(--r-lg);
}

.skeleton-list__main {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: var(--sp-3);
  min-width: 0;
}

.skeleton-list__cover {
  width: 84px;
  height: 108px;
  border-radius: var(--r-md);
  flex-shrink: 0;
}

.skeleton-list__avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  flex-shrink: 0;
}

.skeleton-list__banner {
  width: 100%;
  height: 120px;
  border-radius: var(--r-md);
}
</style>
