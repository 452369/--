<!-- 剧透折叠块：含剧透内容默认折叠，点击展开（防剧透） -->
<script setup lang="ts">
import { computed, ref, watch } from 'vue'

const props = withDefaults(
  defineProps<{
    content?: string | null
    /** 是否含剧透 */
    spoiler?: boolean | number
    /** 标题（非剧透折叠时的说明） */
    title?: string
    /** 折叠时展示的提示 */
    hint?: string
    /** 最大展开高度 */
    maxHeight?: number
  }>(),
  { content: '', spoiler: false, title: '剧情简介', hint: '本段含剧透内容，已为你折叠', maxHeight: 900 },
)

const isSpoiler = computed(() => props.spoiler === true || props.spoiler === 1)
const expanded = ref(!isSpoiler.value)

watch(isSpoiler, (value) => {
  expanded.value = !value
})

function toggle(): void {
  expanded.value = !expanded.value
}
</script>

<template>
  <div class="spoiler" :class="{ 'is-spoiler': isSpoiler }">
    <button
      v-if="isSpoiler"
      class="spoiler__toggle"
      type="button"
      :aria-expanded="expanded"
      @click="toggle"
    >
      <span class="spoiler__badge">
        <van-icon name="warning-o" size="12" />
        含剧透
      </span>
      <span class="spoiler__toggle-text">{{ expanded ? '收起内容' : hint }}</span>
      <van-icon :name="expanded ? 'arrow-up' : 'arrow-down'" size="12" />
    </button>

    <div
      class="spoiler__body"
      :style="{ maxHeight: expanded ? `${props.maxHeight}px` : '0px', opacity: expanded ? 1 : 0 }"
      :aria-hidden="!expanded"
    >
      <p class="spoiler__text">{{ props.content || '暂无内容' }}</p>
    </div>
  </div>
</template>

<style scoped>
.spoiler {
  display: flex;
  flex-direction: column;
  gap: var(--sp-2);
}

.spoiler__toggle {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  width: 100%;
  padding: var(--sp-2) var(--sp-3);
  border-radius: var(--r-md);
  border: 1px dashed var(--c-border-strong);
  background: var(--c-danger-a06);
  color: var(--c-text-secondary);
  font-size: var(--fs-xs);
  cursor: pointer;
  transition: background-color var(--d-base) var(--ease-out), border-color var(--d-base) var(--ease-out);
}

.spoiler__toggle:active {
  background: var(--c-danger-a12);
}

.spoiler__badge {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  padding: 1px 8px;
  border-radius: var(--r-full);
  background: var(--c-danger-soft);
  color: var(--c-danger);
  flex-shrink: 0;
}

.spoiler__toggle-text {
  flex: 1;
  text-align: left;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.spoiler__body {
  overflow: hidden;
  transition: max-height var(--d-slow) var(--ease-out), opacity var(--d-base) var(--ease-out);
}

.spoiler__text {
  font-size: var(--fs-base);
  line-height: 1.7;
  color: var(--c-text-secondary);
  white-space: pre-wrap;
  word-break: break-word;
}
</style>
