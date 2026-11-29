<!-- 导航栏封装：统一主题、返回逻辑与滚动透明效果 -->
<script setup lang="ts">
import { computed, onMounted, onBeforeUnmount, ref } from 'vue'
import { useRouter } from 'vue-router'
import { goBack } from '@/utils/navigation'

const props = withDefaults(
  defineProps<{
    title?: string
    /** 是否显示返回箭头 */
    back?: boolean
    leftText?: string
    rightText?: string
    fixed?: boolean
    placeholder?: boolean
    /** 透明导航（随滚动加深背景） */
    transparent?: boolean
    /** 是否展示底部分割线 */
    border?: boolean
  }>(),
  { title: '', back: true, leftText: '', rightText: '', fixed: true, placeholder: true, transparent: false, border: false },
)

const emit = defineEmits<{ (e: 'click-left'): void; (e: 'click-right'): void }>()

const router = useRouter()
const scrolled = ref(false)

const solid = computed(() => !props.transparent || scrolled.value)

function onScroll(): void {
  scrolled.value = window.scrollY > 24
}

function onClickLeft(): void {
  emit('click-left')
  // 应用内无上一页（如扫码直达详情）时回首页，避免直接退出 H5
  goBack(router)
}

onMounted(() => {
  if (props.transparent) window.addEventListener('scroll', onScroll, { passive: true })
})

onBeforeUnmount(() => {
  window.removeEventListener('scroll', onScroll)
})
</script>

<template>
  <van-nav-bar
    class="nav-bar"
    :class="{ 'is-solid': solid, 'is-border': props.border }"
    :title="props.title"
    :left-arrow="props.back"
    :left-text="props.leftText"
    :right-text="props.rightText"
    :fixed="props.fixed"
    :placeholder="props.placeholder"
    :z-index="100"
    @click-left="onClickLeft"
    @click-right="$emit('click-right')"
  >
    <template v-if="$slots.left" #left>
      <slot name="left" />
    </template>
    <template v-if="$slots.title" #title>
      <slot name="title" />
    </template>
    <template v-if="$slots.right" #right>
      <slot name="right" />
    </template>
  </van-nav-bar>
</template>

<style scoped>
.nav-bar {
  /* 覆盖 Vant 默认白底：透明态直接透出页面背景，滚动后才压深色毛玻璃 */
  --van-nav-bar-background: transparent;
  --van-nav-bar-title-text-color: var(--c-text-primary);
  --van-nav-bar-icon-color: var(--c-text-primary);
  --van-nav-bar-text-color: var(--c-text-primary);
  --van-nav-bar-title-font-size: var(--fs-md);
  background: transparent;
  transition: background-color var(--d-base) var(--ease-out), backdrop-filter var(--d-base) var(--ease-out);
}

.nav-bar.is-solid {
  --van-nav-bar-background: var(--c-nav-bg-a88);
  background: var(--c-nav-bg-a88);
  backdrop-filter: blur(14px);
}

.nav-bar.is-border {
  border-bottom: 1px solid var(--c-border);
}
</style>
