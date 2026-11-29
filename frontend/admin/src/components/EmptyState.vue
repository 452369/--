<template>
  <div class="empty-state" role="status" :aria-label="title">
    <div class="empty-state__icon" aria-hidden="true">
      <slot name="icon"><InboxOutlined /></slot>
    </div>
    <p class="empty-state__title">{{ title }}</p>
    <p v-if="description" class="empty-state__desc">{{ description }}</p>
    <div v-if="$slots.action" class="empty-state__action">
      <slot name="action" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { InboxOutlined } from '@ant-design/icons-vue'

/** 空状态：表格/图表/列表统一使用 */
interface Props {
  title?: string
  description?: string
}

withDefaults(defineProps<Props>(), {
  title: '暂无数据',
  description: ''
})
</script>

<style scoped>
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: var(--sp-2);
  padding: var(--sp-8) var(--sp-4);
  text-align: center;
}

.empty-state__icon {
  font-size: var(--fs-3xl);
  color: var(--c-text-tertiary);
  opacity: .7;
}

.empty-state__title {
  margin: 0;
  font-size: var(--fs-base);
  font-weight: var(--fw-medium);
  color: var(--c-text-secondary);
}

.empty-state__desc {
  margin: 0;
  font-size: var(--fs-sm);
  color: var(--c-text-tertiary);
  max-width: 420px;
}

.empty-state__action {
  margin-top: var(--sp-2);
}
</style>
