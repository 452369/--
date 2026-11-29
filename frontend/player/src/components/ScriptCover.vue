<!--
  剧本封面（统一入口）
  ------------------------------------------------------------------
  真实封面：assets/covers 登记 或 数据库 cover 字段 -> 直接 <img>
  排版占位：按题材选主题底纹 + 竖排剧名 + 题材角标 + 英文水印
  后续替换真实图片只改 assets/covers/index.ts，本组件无需改动。
-->
<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { coverInitial, coverTheme, resolveCover, coverTitle } from '@/utils/cover'
import { SCRIPT_CATEGORY, dictLabel } from '@/utils/dict'

const props = withDefaults(
  defineProps<{
    id?: number | string | null
    name?: string | null
    category?: string | null
    /** 数据库封面字段 */
    src?: string | null
    /** 宽度：数字按 px，字符串原样 */
    width?: number | string
    /** 高度：缺省按 3:4 推导 */
    height?: number | string
    radius?: string
    /** 是否显示题材角标 */
    showCategory?: boolean
    /** 是否显示英文水印 */
    showWatermark?: boolean
    /** 真实图片适配方式：海报展示用 contain，背景氛围图用 cover */
    fit?: 'cover' | 'contain'
    /** 尺寸档：影响字号与排版方式 */
    size?: 'xs' | 'sm' | 'md' | 'lg'
  }>(),
  {
    id: null,
    name: '',
    category: null,
    src: null,
    width: 108,
    height: undefined,
    radius: 'var(--r-md)',
    showCategory: true,
    showWatermark: true,
    fit: 'cover',
    size: 'md'
  }
)

const broken = ref(false)
watch(() => [props.src, props.id, props.name], () => { broken.value = false })

/** 解析后的真实封面地址（无登记则为 null） */
const imageSrc = computed(() => resolveCover({ id: props.id, name: props.name, cover: props.src }))
const useImage = computed(() => Boolean(imageSrc.value) && !broken.value)

const theme = computed(() => coverTheme(props.category))
/** 小封面可用竖向空间有限，按宽度控制标题字数 */
const title = computed(() => {
  const full = coverTitle(props.name)
  const w = typeof props.width === 'number' ? props.width : 108
  if (w < 70) return full.slice(0, 2)
  if (w < 96) return full.slice(0, 6)
  return full
})
const initial = computed(() => coverInitial(props.name))

const boxStyle = computed(() => {
  const w = typeof props.width === 'number' ? `${props.width}px` : props.width
  const h =
    props.height === undefined
      ? typeof props.width === 'number'
        ? `${Math.round(props.width * (4 / 3))}px`
        : undefined
      : typeof props.height === 'number'
        ? `${props.height}px`
        : props.height
  return {
    width: w,
    height: h,
    borderRadius: props.radius,
    '--cover-from': theme.value.from,
    '--cover-to': theme.value.to,
    '--cover-accent': theme.value.accent
  } as Record<string, string>
})

/** 竖排标题字号随封面宽度缩放 */
const titleStyle = computed(() => {
  const base = props.size === 'lg' ? 0.19 : props.size === 'sm' ? 0.135 : props.size === 'xs' ? 0.16 : 0.15
  const w = typeof props.width === 'number' ? props.width : 108
  const px = Math.max(8, Math.min(30, w * base))
  return { fontSize: `${px.toFixed(1)}px`, letterSpacing: `${Math.max(1, px * 0.14).toFixed(1)}px` }
})

/** 角标显示中文题材，底纹仍用枚举选主题 */
const categoryText = computed(() =>
  props.category ? dictLabel(SCRIPT_CATEGORY, props.category) || props.category : ''
)
</script>

<template>
  <div
    class="cover"
    :class="[`cover--${props.size}`, `cover--fit-${props.fit}`, { 'cover--img': useImage }]"
    :style="boxStyle"
    aria-hidden="true"
  >
    <!-- 真实封面 -->
    <img
      v-if="useImage"
      :src="imageSrc as string"
      :alt="props.name || '剧本封面'"
      class="cover__img"
      loading="lazy"
      @error="broken = true"
    />

    <!-- 排版占位 -->
    <template v-else>
      <!-- 主题底纹 -->
      <div class="cover__ground" />
      <div class="cover__pattern" :class="`cover__pattern--${theme.pattern}`" />
      <div class="cover__vignette" />

      <!-- 英文水印：竖排，极低对比，只做质感不做信息 -->
      <span v-if="props.showWatermark" class="cover__watermark">{{ theme.watermark }}</span>

      <!-- 题材角标 -->
      <span v-if="props.showCategory && categoryText" class="cover__badge">{{ categoryText }}</span>

      <!-- 竖排剧名 -->
      <div class="cover__title-wrap">
        <h4 class="cover__title serif" :style="titleStyle">{{ title }}</h4>
        <i class="cover__rule" />
      </div>

      <!-- 首字印章：右下角小方章，增加书本感 -->
      <span class="cover__seal serif">{{ initial }}</span>
    </template>
  </div>
</template>

<style scoped>
.cover {
  position: relative;
  flex-shrink: 0;
  overflow: hidden;
  isolation: isolate;
  background: linear-gradient(158deg, var(--cover-from, #3b1d6e) 0%, var(--cover-to, #150c25) 100%);
  box-shadow:
    inset 0 0 0 1px rgba(255, 255, 255, 0.1),
    inset 0 1px 0 rgba(255, 255, 255, 0.14),
    0 2px 8px rgba(0, 0, 0, 0.4);
}

/* 真实封面：图片铺满，不叠任何装饰 */
.cover--img {
  background: var(--c-bg-hover);
}

.cover__img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.cover--fit-contain .cover__img {
  object-fit: contain;
  object-position: center;
  background: #101017;
}

/* ---------- 底纹层 ---------- */
.cover__ground {
  position: absolute;
  inset: 0;
  background:
    radial-gradient(120% 80% at 78% 6%, color-mix(in srgb, var(--cover-accent, #c4b5fd) 26%, transparent) 0%, transparent 58%),
    linear-gradient(200deg, transparent 38%, rgba(0, 0, 0, 0.45) 100%);
}

.cover__pattern {
  position: absolute;
  inset: 0;
  opacity: 0.5;
  mix-blend-mode: screen;
}

/* 同心圆：适合情感 / 欢乐本 */
.cover__pattern--rings {
  background-image: repeating-radial-gradient(
    circle at 82% 22%,
    color-mix(in srgb, var(--cover-accent, #fff) 22%, transparent) 0 1px,
    transparent 1px 14px
  );
  mask-image: linear-gradient(200deg, #000 0%, transparent 62%);
}

/* 斜线：适合恐怖 / 历史本 */
.cover__pattern--slashes {
  background-image: repeating-linear-gradient(
    112deg,
    color-mix(in srgb, var(--cover-accent, #fff) 20%, transparent) 0 1px,
    transparent 1px 11px
  );
  mask-image: linear-gradient(180deg, #000 0%, transparent 78%);
}

/* 网格：适合硬核 / 机制本 */
.cover__pattern--grid {
  background-image:
    repeating-linear-gradient(0deg, color-mix(in srgb, var(--cover-accent, #fff) 14%, transparent) 0 1px, transparent 1px 16px),
    repeating-linear-gradient(90deg, color-mix(in srgb, var(--cover-accent, #fff) 14%, transparent) 0 1px, transparent 1px 16px);
  mask-image: radial-gradient(90% 70% at 70% 20%, #000 0%, transparent 76%);
}

/* 颗粒：适合治愈本 */
.cover__pattern--dust {
  background-image:
    radial-gradient(color-mix(in srgb, var(--cover-accent, #fff) 30%, transparent) 0.8px, transparent 0.8px),
    radial-gradient(color-mix(in srgb, var(--cover-accent, #fff) 18%, transparent) 0.8px, transparent 0.8px);
  background-size: 9px 9px, 13px 13px;
  background-position: 0 0, 4px 5px;
  mask-image: linear-gradient(180deg, #000 10%, transparent 72%);
}

.cover__vignette {
  position: absolute;
  inset: 0;
  background:
    linear-gradient(180deg, rgba(0, 0, 0, 0) 44%, rgba(0, 0, 0, 0.62) 100%),
    radial-gradient(100% 70% at 50% 100%, rgba(0, 0, 0, 0.5) 0%, transparent 62%);
}

/* ---------- 英文水印 ---------- */
.cover__watermark {
  position: absolute;
  right: 7%;
  top: 34%;
  writing-mode: vertical-rl;
  font-family: var(--font-num);
  font-size: 8px;
  letter-spacing: 3px;
  font-weight: var(--fw-semibold);
  color: color-mix(in srgb, var(--cover-accent, #fff) 42%, transparent);
  opacity: 0.55;
  pointer-events: none;
}

/* ---------- 题材角标 ---------- */
.cover__badge {
  position: absolute;
  top: 7%;
  left: 8%;
  padding: 2px 6px;
  border-radius: var(--r-tag);
  font-size: 9px;
  line-height: 1.4;
  font-weight: var(--fw-medium);
  color: rgba(255, 255, 255, 0.92);
  background: rgba(0, 0, 0, 0.34);
  border: 1px solid rgba(255, 255, 255, 0.14);
  backdrop-filter: blur(6px);
  white-space: nowrap;
  max-width: 76%;
  overflow: hidden;
  text-overflow: ellipsis;
}

/* ---------- 竖排剧名 ---------- */
.cover__title-wrap {
  position: absolute;
  top: 15%;
  right: 10%;
  bottom: 10%;
  display: flex;
  flex-direction: row-reverse;
  align-items: flex-start;
  gap: 6px;
}

.cover__title {
  writing-mode: vertical-rl;
  text-orientation: upright;
  margin: 0;
  font-weight: var(--fw-bold);
  line-height: 1.1;
  color: rgba(255, 255, 255, 0.96);
  text-shadow:
    0 1px 0 rgba(0, 0, 0, 0.45),
    0 4px 16px rgba(0, 0, 0, 0.5);
  max-height: 100%;
  white-space: nowrap;
  overflow: hidden;
}

/* 竖线装饰：从标题下方延伸，模拟书脊线 */
.cover__rule {
  width: 1px;
  align-self: stretch;
  margin-top: 4px;
  background: linear-gradient(
    180deg,
    color-mix(in srgb, var(--cover-accent, #fff) 70%, transparent) 0%,
    transparent 100%
  );
  opacity: 0.5;
}

/* ---------- 首字印章 ---------- */
.cover__seal {
  position: absolute;
  left: 8%;
  bottom: 7%;
  width: 18%;
  aspect-ratio: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 10px;
  font-weight: var(--fw-bold);
  color: rgba(255, 255, 255, 0.9);
  border: 1px solid color-mix(in srgb, var(--cover-accent, #fff) 55%, transparent);
  border-radius: 2px;
  background: color-mix(in srgb, var(--cover-accent, #fff) 12%, transparent);
  letter-spacing: 0;
}

/* ---------- xs：缩略图（榜单 / 订单 46-70px）完全放弃竖排 ---------- */
.cover--xs .cover__title-wrap {
  position: absolute !important;
  inset: 0 !important;
  flex-direction: column !important;
  align-items: center !important;
  justify-content: center !important;
  gap: 0 !important;
}

.cover--xs .cover__title {
  writing-mode: horizontal-tb !important;
  text-orientation: mixed !important;
  font-size: 10px !important;
  line-height: 1.2 !important;
  letter-spacing: 0 !important;
  max-width: 88% !important;
  max-height: none !important;
  text-align: center !important;
  white-space: normal !important;
  overflow: hidden !important;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.cover--xs .cover__rule,
.cover--xs .cover__seal {
  display: none !important;
}

.cover--xs .cover__watermark {
  display: none !important;
}

/* ---------- 尺寸档 ---------- */
.cover--xs .cover__badge,
.cover--sm .cover__badge {
  font-size: 8px;
  padding: 1px 5px;
}

.cover--xs .cover__seal,
.cover--sm .cover__seal {
  display: none;
}

.cover--lg .cover__badge {
  font-size: 11px;
  padding: 3px 9px;
}

.cover--lg .cover__watermark {
  font-size: 10px;
}
</style>
