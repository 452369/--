<!--
  头像堆叠层（拼局成员 / 剧评人 / 点赞人）
  ------------------------------------------------------------------
  每个头像走 UserAvatar 的确定性插画，不再用纯色字母。
  支持超出 +N 与未报名空位（虚线圆）。
-->
<script setup lang="ts">
import { computed } from 'vue'
import UserAvatar from './UserAvatar.vue'

interface AvatarItem {
  name?: string | null
  seed?: string | number | null
  src?: string | null
}

const props = withDefaults(
  defineProps<{
    users?: Array<AvatarItem | string>
    /** 最多展示个数，超出显示 +N */
    max?: number
    size?: number
    /** 空位数量（未报名名额） */
    empty?: number
    /** 是否显示白色描边（叠在浅色卡片上时使用） */
    ring?: boolean
  }>(),
  { users: () => [], max: 4, size: 26, empty: 0, ring: true }
)

const normalized = computed<AvatarItem[]>(() =>
  props.users.map((item) => (typeof item === 'string' ? { name: item } : item))
)
const visible = computed(() => normalized.value.slice(0, props.max))
const restCount = computed(() => Math.max(0, normalized.value.length - props.max))
const emptyList = computed(() => Array.from({ length: Math.min(props.empty, 5) }, (_, i) => i))

const overlap = computed(() => `-${Math.round(props.size * 0.3)}px`)
</script>

<template>
  <div class="avatars" :style="{ height: `${props.size}px` }">
    <span
      v-for="(item, index) in visible"
      :key="index"
      class="avatars__slot"
      :style="{ marginLeft: index === 0 ? '0' : overlap }"
    >
      <UserAvatar :name="item.name" :seed="item.seed ?? item.name" :src="item.src" :size="props.size" :ring="props.ring" />
    </span>

    <span
      v-if="restCount > 0"
      class="avatars__slot avatars__rest"
      :style="{
        width: `${props.size}px`,
        height: `${props.size}px`,
        marginLeft: overlap,
        fontSize: `${Math.max(10, props.size * 0.36)}px`
      }"
    >
      +{{ restCount }}
    </span>

    <span
      v-for="slot in emptyList"
      :key="`empty-${slot}`"
      class="avatars__slot avatars__empty"
      :style="{ width: `${props.size}px`, height: `${props.size}px`, marginLeft: overlap }"
    >
      <van-icon name="plus" :size="Math.max(10, props.size * 0.45)" />
    </span>
  </div>
</template>

<style scoped>
.avatars {
  display: flex;
  align-items: center;
}

.avatars__slot {
  position: relative;
  display: inline-flex;
  flex-shrink: 0;
  border-radius: 50%;
  box-shadow: 0 0 0 2px var(--c-bg-elevated);
}

.avatars__rest {
  align-items: center;
  justify-content: center;
  background: var(--c-bg-hover);
  color: var(--c-text-secondary);
  font-weight: var(--fw-semibold);
  font-variant-numeric: tabular-nums;
}

.avatars__empty {
  align-items: center;
  justify-content: center;
  background: transparent;
  border: 1px dashed var(--c-border-strong);
  color: var(--c-text-tertiary);
}
</style>
