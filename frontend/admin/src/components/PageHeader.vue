<!--
  页头（面包屑 + 标题 + 说明 + 右侧主操作）
  ------------------------------------------------------------------
  规则：主操作按钮只放在这里，不散落到内容卡片内部；
        面包屑与标题同区块，形成一体化页头。
-->
<template>
  <header class="ph">
    <div class="ph__main">
      <nav v-if="props.breadcrumb.length" class="ph__crumb" aria-label="面包屑">
        <template v-for="(item, index) in props.breadcrumb" :key="`${item}-${index}`">
          <span class="ph__crumb-item" :class="{ 'is-last': index === props.breadcrumb.length - 1 }">{{ item }}</span>
          <span v-if="index < props.breadcrumb.length - 1" class="ph__crumb-sep" aria-hidden="true">/</span>
        </template>
      </nav>

      <div class="ph__title-row">
        <h2 class="ph__title">{{ title }}</h2>
        <slot name="tag" />
      </div>
      <p v-if="subTitle" class="ph__sub">{{ subTitle }}</p>
    </div>

    <div class="ph__extra">
      <slot name="extra" />
    </div>
  </header>
</template>

<script setup lang="ts">
/** 页面标题区：面包屑 + 标题 + 副标题 + 右侧操作区插槽 */
interface Props {
  title: string
  subTitle?: string
  /** 面包屑层级，如 ['门店运营', 'DM 管理'] */
  breadcrumb?: string[]
}

const props = withDefaults(defineProps<Props>(), { subTitle: '', breadcrumb: () => [] })
</script>

<style scoped>
.ph {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--sp-4);
  padding-bottom: var(--sp-1);
}

.ph__main {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}

.ph__crumb {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
  line-height: 1.4;
}

.ph__crumb-item.is-last {
  color: var(--c-text-secondary);
}

.ph__crumb-sep {
  color: var(--c-border-strong);
}

.ph__title-row {
  display: flex;
  align-items: center;
  gap: var(--sp-3);
}

.ph__title {
  margin: 0;
  font-size: var(--fs-xl);
  font-weight: var(--fw-semibold);
  letter-spacing: -0.2px;
  color: var(--c-text-primary);
  line-height: 1.35;
}

.ph__sub {
  margin: 0;
  font-size: var(--fs-sm);
  color: var(--c-text-tertiary);
}

.ph__extra {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  flex-wrap: wrap;
  flex-shrink: 0;
}
</style>
