<!-- 区块标题：衬线体标题 + 装饰竖条 + 右侧更多 -->
<script setup lang="ts">
withDefaults(
  defineProps<{
    title: string
    subtitle?: string
    /** 右侧文案 */
    moreText?: string
    /** 是否展示右侧箭头 */
    arrow?: boolean
    marker?: boolean
  }>(),
  { subtitle: '', moreText: '', arrow: true, marker: true },
)

defineEmits<{ (e: 'more'): void }>()
</script>

<template>
  <div class="section-title">
    <div class="section-title__left">
      <i v-if="marker" class="section-title__marker" aria-hidden="true" />
      <div class="section-title__heading">
        <h2 class="section-title__text serif">{{ title }}</h2>
        <span v-if="subtitle" class="section-title__sub">{{ subtitle }}</span>
      </div>
    </div>
    <button v-if="moreText || $slots.right" class="section-title__more" type="button" @click="$emit('more')">
      <slot name="right">{{ moreText }}</slot>
      <van-icon v-if="arrow && moreText" name="arrow" size="12" />
    </button>
  </div>
</template>

<style scoped>
.section-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-3);
  padding: 26px 0 14px;
}

.section-title__left {
  display: flex;
  align-items: stretch;
  gap: 10px;
  min-width: 0;
}

.section-title__heading {
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-width: 0;
}

.section-title__marker {
  width: 2px;
  min-height: 34px;
  border-radius: var(--r-full);
  background: var(--g-brand);
  opacity: 0.9;
}

.section-title__text {
  font-size: 19px;
  line-height: 1.25;
  font-weight: var(--fw-semibold);
  color: var(--c-text-primary);
  letter-spacing: 0.7px;
}

.section-title__sub {
  font-size: 11px;
  line-height: 1.4;
  color: var(--c-text-tertiary);
  letter-spacing: 0.2px;
}

.section-title__more {
  display: inline-flex;
  align-items: center;
  align-self: center;
  gap: 3px;
  flex-shrink: 0;
  padding: 6px 0 6px 8px;
  border: none;
  background: transparent;
  color: var(--c-text-secondary);
  font-size: var(--fs-xs);
  cursor: pointer;
  transition: color var(--d-fast) var(--ease-out);
}

.section-title__more:active {
  color: var(--c-brand-hover);
}
</style>
