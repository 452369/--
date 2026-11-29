<!--
  用户头像（管理端）
  ------------------------------------------------------------------
  与玩家端同一套确定性插画算法，仅调整浅色主题下的明度。
  禁止纯色字母头像；同一 seed 永远得到同一张脸。
-->
<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { avatarInitial, avatarSpec } from '@/utils/avatar'

const props = withDefaults(
  defineProps<{
    name?: string | null
    seed?: string | number | null
    src?: string | null
    size?: number
    shape?: 'circle' | 'rounded'
  }>(),
  { name: '', seed: null, src: null, size: 36, shape: 'circle' }
)

const broken = ref(false)
watch(() => props.src, () => { broken.value = false })

/** preset:N 是预设插画标识，不是图片地址 */
const presetSeed = computed(() => {
  const raw = props.src
  return typeof raw === 'string' && raw.startsWith('preset:') ? raw : null
})

const imgSrc = computed(() => {
  if (broken.value || !props.src || presetSeed.value) return null
  return props.src
})

const spec = computed(() => avatarSpec(presetSeed.value ?? props.seed ?? props.name))
const initial = computed(() => avatarInitial(props.name))

const boxStyle = computed(() => ({
  width: `${props.size}px`,
  height: `${props.size}px`,
  borderRadius: props.shape === 'circle' ? '50%' : `${Math.max(6, props.size * 0.28)}px`
}))
</script>

<template>
  <span class="uav" :style="boxStyle" :title="props.name || undefined">
    <img v-if="imgSrc" :src="imgSrc" :alt="props.name || '头像'" class="uav__img" @error="broken = true" />
    <svg v-else class="uav__svg" viewBox="0 0 64 64" role="img" :aria-label="props.name || '用户头像'">
      <rect width="64" height="64" :fill="spec.bg" />
      <path d="M4 64c0-13 12.5-20 28-20s28 7 28 20z" :fill="spec.cloth" />
      <path d="M26 45h12v4a6 6 0 0 1-12 0z" fill="rgba(0,0,0,.16)" />
      <rect x="27" y="36" width="10" height="12" rx="4" :fill="spec.skin" />
      <rect x="27" y="36" width="10" height="5" rx="2" fill="rgba(0,0,0,.1)" />
      <ellipse cx="18.5" cy="28" rx="3" ry="4" :fill="spec.skin" />
      <ellipse cx="45.5" cy="28" rx="3" ry="4" :fill="spec.skin" />
      <ellipse cx="32" cy="26" rx="13.5" ry="15" :fill="spec.skin" />

      <template v-if="spec.hairStyle === 0">
        <path d="M18 24c0-10 6-15 14-15s14 5 14 15c0-4-2-7-4-8-3 3-15 4-20 1-2 2-4 4-4 7z" :fill="spec.hair" />
      </template>
      <template v-else-if="spec.hairStyle === 1">
        <path d="M18 25c0-11 6-16 14-16s14 5 14 16c0-6-3-9-6-9-3 4-13 5-16 2-3 1-6 4-6 7z" :fill="spec.hair" />
        <path d="M32 9c5 0 9 3 11 8-4-2-8-2-11-1-3-1-7-1-11 1 2-5 6-8 11-8z" :fill="spec.hair" />
      </template>
      <template v-else-if="spec.hairStyle === 2">
        <path d="M17 26c0-12 7-17 15-17s15 5 15 17c0-7-3-10-6-11-3 4-15 5-18 1-3 2-6 5-6 10z" :fill="spec.hair" />
        <circle cx="32" cy="6.5" r="4.5" :fill="spec.hair" />
      </template>
      <template v-else>
        <path d="M16 25c0-12 7-18 16-18s16 6 16 18z" :fill="spec.cloth" />
        <path d="M16 25h32c0 2-3 3-16 3s-16-1-16-3z" fill="rgba(0,0,0,.2)" />
      </template>

      <circle cx="26.5" cy="27" r="1.9" fill="#241a2e" />
      <circle cx="37.5" cy="27" r="1.9" fill="#241a2e" />
      <circle cx="27.2" cy="26.3" r="0.7" fill="rgba(255,255,255,.7)" />
      <circle cx="38.2" cy="26.3" r="0.7" fill="rgba(255,255,255,.7)" />
      <path d="M23.5 22.5q3-1.4 6 0" stroke="#241a2e" stroke-width="1.2" fill="none" stroke-linecap="round" />
      <path d="M34.5 22.5q3-1.4 6 0" stroke="#241a2e" stroke-width="1.2" fill="none" stroke-linecap="round" />
      <path d="M32 29v3" stroke="rgba(0,0,0,.2)" stroke-width="1.1" stroke-linecap="round" />

      <path
        v-if="spec.mouth === 0"
        d="M28.5 35q3.5 2.6 7 0"
        stroke="#8b3a44"
        stroke-width="1.4"
        fill="none"
        stroke-linecap="round"
      />
      <path v-else-if="spec.mouth === 1" d="M29 35.5h6" stroke="#8b3a44" stroke-width="1.4" stroke-linecap="round" />
      <path
        v-else
        d="M28 34.5q4 4 8 0"
        stroke="#8b3a44"
        stroke-width="1.5"
        fill="rgba(139,58,68,.3)"
        stroke-linecap="round"
      />

      <template v-if="spec.glasses">
        <rect x="21" y="23.5" width="11" height="8" rx="3.5" fill="none" stroke="rgba(255,255,255,.6)" stroke-width="1.2" />
        <rect x="32" y="23.5" width="11" height="8" rx="3.5" fill="none" stroke="rgba(255,255,255,.6)" stroke-width="1.2" />
        <path d="M32 27h0.5" stroke="rgba(255,255,255,.6)" stroke-width="1.2" />
      </template>
    </svg>
    <span class="uav__fallback">{{ initial }}</span>
  </span>
</template>

<style scoped>
.uav {
  position: relative;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  overflow: hidden;
  background: var(--c-bg-sunken);
  box-shadow: inset 0 0 0 1px rgba(16, 24, 40, 0.06);
  vertical-align: middle;
}

.uav__svg,
.uav__img {
  width: 100%;
  height: 100%;
  display: block;
  object-fit: cover;
}

.uav__fallback {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 40%;
  font-weight: var(--fw-semibold);
  opacity: 0;
  pointer-events: none;
}
</style>
