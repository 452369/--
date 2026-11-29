<!-- 错误状态：文案 + 重试 -->
<script setup lang="ts">
withDefaults(
  defineProps<{
    message?: string
    tip?: string
    retryText?: string
    compact?: boolean
  }>(),
  { message: '加载失败', tip: '网络似乎不太稳定，请稍后重试', retryText: '重新加载', compact: false },
)

defineEmits<{ (e: 'retry'): void }>()
</script>

<template>
  <div class="error-state" :class="{ 'is-compact': compact }" role="alert">
    <div class="error-state__icon" aria-hidden="true">
      <van-icon name="warning-o" size="24" />
    </div>
    <p class="error-state__title">{{ message }}</p>
    <p v-if="tip" class="error-state__tip">{{ tip }}</p>
    <van-button class="error-state__retry" size="small" round plain type="primary" @click="$emit('retry')">
      {{ retryText }}
    </van-button>
  </div>
</template>

<style scoped>
.error-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: var(--sp-3);
  padding: var(--sp-10) var(--sp-6);
  text-align: center;
}

.error-state.is-compact {
  padding: var(--sp-6) var(--sp-4);
}

.error-state__icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 60px;
  height: 60px;
  border-radius: 50%;
  color: var(--c-danger);
  background: var(--c-danger-soft);
}

.error-state__title {
  font-size: var(--fs-md);
  color: var(--c-text-primary);
}

.error-state__tip {
  font-size: var(--fs-sm);
  color: var(--c-text-tertiary);
}
</style>
