<!-- 空状态 -->
<script setup lang="ts">
withDefaults(
  defineProps<{
    description?: string
    /** 次要说明 */
    tip?: string
    /** 操作按钮文案，为空则不展示 */
    actionText?: string
    icon?: string
    compact?: boolean
  }>(),
  { description: '还没有数据', tip: '', actionText: '', icon: '', compact: false },
)

defineEmits<{ (e: 'action'): void }>()
</script>

<template>
  <div class="empty-state" :class="{ 'is-compact': compact }">
    <div class="empty-state__icon" aria-hidden="true">
      <van-icon :name="icon || 'search'" size="26" />
    </div>
    <p class="empty-state__title serif">{{ description }}</p>
    <p v-if="tip" class="empty-state__tip">{{ tip }}</p>
    <van-button v-if="actionText" class="empty-state__action" type="primary" size="small" round @click="$emit('action')">
      {{ actionText }}
    </van-button>
  </div>
</template>

<style scoped>
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: var(--sp-3);
  padding: var(--sp-10) var(--sp-6);
  text-align: center;
}

.empty-state.is-compact {
  padding: var(--sp-6) var(--sp-4);
}

.empty-state__icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 64px;
  height: 64px;
  border-radius: 50%;
  color: var(--c-brand-hover);
  background: var(--c-brand-soft);
  box-shadow: inset 0 0 0 1px var(--c-brand-a28);
}

.empty-state__title {
  font-size: var(--fs-md);
  color: var(--c-text-primary);
}

.empty-state__tip {
  font-size: var(--fs-sm);
  color: var(--c-text-tertiary);
  max-width: 240px;
}

.empty-state__action {
  margin-top: var(--sp-2);
}
</style>
