<template>
  <div class="error-state" role="alert">
    <div class="error-state__icon" aria-hidden="true"><WarningOutlined /></div>
    <p class="error-state__title">{{ title }}</p>
    <p class="error-state__desc">{{ message }}</p>
    <a-button type="primary" ghost size="small" :loading="loading" @click="emit('retry')">
      {{ retryText }}
    </a-button>
  </div>
</template>

<script setup lang="ts">
import { WarningOutlined } from '@ant-design/icons-vue'

/** 错误状态：请求失败时替代表格/图表内容，提供重试入口 */
interface Props {
  message?: string
  title?: string
  retryText?: string
  loading?: boolean
}

withDefaults(defineProps<Props>(), {
  message: '数据加载失败，请稍后重试',
  title: '出错了',
  retryText: '重新加载',
  loading: false
})

const emit = defineEmits<{ (e: 'retry'): void }>()
</script>

<style scoped>
.error-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: var(--sp-2);
  padding: var(--sp-8) var(--sp-4);
  text-align: center;
}

.error-state__icon {
  font-size: var(--fs-3xl);
  color: var(--c-danger);
}

.error-state__title {
  margin: 0;
  font-size: var(--fs-base);
  font-weight: var(--fw-semibold);
  color: var(--c-text-primary);
}

.error-state__desc {
  margin: 0 0 var(--sp-2);
  font-size: var(--fs-sm);
  color: var(--c-text-tertiary);
  max-width: 460px;
  word-break: break-all;
}
</style>
