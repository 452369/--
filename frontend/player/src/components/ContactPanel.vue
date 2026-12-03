<!-- 联系门店 / 客服：仿美团底部操作弹层，数据来自 /system/contact -->
<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { contactApi } from '@/api'
import type { ContactVO } from '@/api'
import { toastError, toastSuccess } from '@/utils/toast'

const props = withDefaults(
  defineProps<{
    open: boolean
    mode?: 'store' | 'service'
  }>(),
  { mode: 'store' }
)

const emit = defineEmits<{
  (e: 'update:open', value: boolean): void
}>()

const info = ref<ContactVO | null>(null)
const loading = ref(false)

const isStore = computed(() => props.mode === 'store')
const title = computed(() => (isStore.value ? '联系门店' : '联系客服'))

async function load(): Promise<void> {
  if (info.value) return
  loading.value = true
  try {
    info.value = await contactApi.get()
  } catch {
    toastError('联系方式加载失败')
  } finally {
    loading.value = false
  }
}

watch(
  () => props.open,
  (value) => {
    if (value) void load()
  }
)

function close(): void {
  emit('update:open', false)
}

function tel(phone: string): void {
  if (!phone) return
  window.location.href = `tel:${phone.replace(/\s/g, '')}`
}

async function copy(text: string, label: string): Promise<void> {
  if (!text) return
  try {
    if (navigator.clipboard?.writeText) {
      await navigator.clipboard.writeText(text)
    } else {
      const el = document.createElement('textarea')
      el.value = text
      el.style.position = 'fixed'
      el.style.opacity = '0'
      document.body.appendChild(el)
      el.select()
      document.execCommand('copy')
      document.body.removeChild(el)
    }
    toastSuccess(`${label}已复制`)
  } catch {
    toastError('复制失败，请手动复制')
  }
}
</script>

<template>
  <van-popup
    :show="open"
    position="bottom"
    round
    close-on-click-overlay
    @update:show="emit('update:open', $event)"
  >
    <div class="sheet">
      <header class="sheet__head">
        <span class="sheet__spacer" />
        <span class="sheet__title">{{ title }}</span>
        <button class="sheet__close" type="button" aria-label="关闭" @click="close">
          <van-icon name="cross" size="15" />
        </button>
      </header>

      <div v-if="loading && !info" class="sheet__loading">正在获取联系方式...</div>

      <template v-else-if="info">
        <div class="sheet__group">
          <button
            v-if="isStore"
            class="sheet__item"
            type="button"
            @click="tel(info.storePhone)"
          >
            <span class="sheet__icon"><van-icon name="phone-o" size="20" /></span>
            <span class="sheet__body">
              <span class="sheet__label">拨打门店电话</span>
              <span class="sheet__desc num">{{ info.storePhone }}</span>
            </span>
            <van-icon class="sheet__arrow" name="arrow" size="14" />
          </button>

          <button
            v-if="isStore"
            class="sheet__item"
            type="button"
            @click="copy(info.storeAddress, '门店地址')"
          >
            <span class="sheet__icon"><van-icon name="location-o" size="20" /></span>
            <span class="sheet__body">
              <span class="sheet__label">复制门店地址</span>
              <span class="sheet__desc">{{ info.storeAddress }}</span>
            </span>
            <van-icon class="sheet__arrow" name="arrow" size="14" />
          </button>

          <button
            class="sheet__item"
            type="button"
            @click="copy(isStore ? info.storePhone : info.servicePhone, isStore ? '门店电话' : '客服电话')"
          >
            <span class="sheet__icon"><van-icon name="service-o" size="20" /></span>
            <span class="sheet__body">
              <span class="sheet__label">{{ isStore ? '复制门店电话' : '客服电话' }}</span>
              <span class="sheet__desc num">{{ isStore ? info.storePhone : info.servicePhone }}</span>
            </span>
            <van-icon class="sheet__arrow" name="arrow" size="14" />
          </button>

          <button
            v-if="!isStore"
            class="sheet__item"
            type="button"
            @click="copy(info.serviceWechat, '客服微信')"
          >
            <span class="sheet__icon"><van-icon name="chat-o" size="20" /></span>
            <span class="sheet__body">
              <span class="sheet__label">复制客服微信</span>
              <span class="sheet__desc num">{{ info.serviceWechat }}</span>
            </span>
            <van-icon class="sheet__arrow" name="arrow" size="14" />
          </button>

          <div class="sheet__item sheet__item--static">
            <span class="sheet__icon"><van-icon name="clock-o" size="20" /></span>
            <span class="sheet__body">
              <span class="sheet__label">{{ isStore ? '营业时间' : '服务时间' }}</span>
              <span class="sheet__desc">{{ isStore ? info.storeHours : info.serviceHours }}</span>
            </span>
          </div>
        </div>

        <p v-if="isStore" class="sheet__tip">{{ info.storeName }}</p>
      </template>

      <div v-else class="sheet__loading">暂未获取到联系方式</div>

      <button class="sheet__cancel" type="button" @click="close">取消</button>
    </div>
  </van-popup>
</template>

<style scoped>
.sheet {
  padding: var(--sp-3) var(--page-x) calc(var(--sp-3) + var(--safe-bottom));
}

.sheet__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--sp-3);
}

.sheet__spacer,
.sheet__close {
  width: 28px;
  height: 28px;
  flex: none;
}

.sheet__title {
  font-size: var(--fs-sm);
  font-weight: var(--fw-semibold);
}

.sheet__close {
  border: 0;
  border-radius: 50%;
  background: var(--c-bg-elevated);
  color: var(--c-text-tertiary);
  display: grid;
  place-items: center;
}

.sheet__loading {
  padding: var(--sp-5) 0;
  text-align: center;
  font-size: var(--fs-sm);
  color: var(--c-text-tertiary);
}

.sheet__group {
  border-radius: var(--r-lg);
  overflow: hidden;
  background: var(--c-bg-elevated);
}

.sheet__item {
  display: flex;
  align-items: center;
  gap: var(--sp-3);
  width: 100%;
  padding: 12px var(--sp-3);
  border: 0;
  background: none;
  color: inherit;
  font-family: inherit;
  text-align: left;
}

button.sheet__item {
  cursor: pointer;
}

button.sheet__item:active {
  background: var(--c-brand-soft);
}

.sheet__item + .sheet__item {
  border-top: 1px solid var(--c-border);
}

.sheet__item--static {
  cursor: default;
}

.sheet__icon {
  width: 34px;
  height: 34px;
  flex: none;
  display: grid;
  place-items: center;
  border-radius: var(--r-md);
  background: var(--c-brand-soft);
  color: var(--c-brand-hover);
}

.sheet__body {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.sheet__label {
  font-size: var(--fs-sm);
  color: var(--c-text-primary);
  line-height: 1.3;
}

.sheet__desc {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
  line-height: 1.3;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.sheet__arrow {
  flex: none;
  color: var(--c-text-tertiary);
}

.sheet__tip {
  margin: var(--sp-2) 0 0;
  text-align: center;
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.sheet__cancel {
  width: 100%;
  margin-top: var(--sp-3);
  padding: 12px 0;
  border: 0;
  border-radius: var(--r-lg);
  background: var(--c-bg-elevated);
  color: var(--c-text-secondary);
  font-family: inherit;
  font-size: var(--fs-sm);
  cursor: pointer;
}
</style>
