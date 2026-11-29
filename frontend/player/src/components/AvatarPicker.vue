<!--
  头像选择器
  ------------------------------------------------------------------
  · 12 款预设插画（preset:0 ~ preset:11），选中即生效
  · 底部「上传照片」走 POST /profile/avatar，支持 jpg/png/gif/webp，≤5MB
  · 上传成功后由父组件刷新资料
-->
<script setup lang="ts">
import { ref } from 'vue'
import UserAvatar from './UserAvatar.vue'
import { useUserStore } from '@/stores/user'
import { toastError } from '@/utils/toast'

const props = withDefaults(
  defineProps<{
    open: boolean
    /** 当前头像值：preset:N 或图片地址 */
    current?: string | null
    /** 未设置头像时用于生成插画的种子 */
    seed?: string | number | null
    name?: string | null
  }>(),
  { current: null, seed: null, name: '' }
)

const emit = defineEmits<{
  (e: 'update:open', value: boolean): void
  (e: 'pick', value: string): void
  (e: 'uploaded', url: string): void
}>()

const userStore = useUserStore()

const PRESET_COUNT = 12
const presets = Array.from({ length: PRESET_COUNT }, (_, i) => `preset:${i}`)

const fileRef = ref<HTMLInputElement | null>(null)
const uploading = ref(false)

function pick(value: string): void {
  emit('pick', value)
  emit('update:open', false)
}

function chooseFile(): void {
  fileRef.value?.click()
}

async function onFileChange(e: Event): Promise<void> {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) return

  if (!/^image\/(jpeg|png|gif|webp)$/.test(file.type)) {
    toastError('仅支持 jpg / png / gif / webp 图片')
    return
  }
  if (file.size > 5 * 1024 * 1024) {
    toastError('图片不能超过 5MB')
    return
  }

  uploading.value = true
  try {
    // 走 store 的上传方法，内部会同步刷新用户资料
    const url = await userStore.uploadAvatar(file)
    emit('uploaded', url)
    emit('update:open', false)
  } catch {
    /* 拦截器已提示 */
  } finally {
    uploading.value = false
  }
}
</script>

<template>
  <van-popup
    :show="props.open"
    position="bottom"
    round
    :style="{ background: 'var(--c-bg-elevated)' }"
    @update:show="(v: boolean) => emit('update:open', v)"
  >
    <div class="picker">
      <header class="picker__head">
        <h3 class="picker__title">更换头像</h3>
        <button class="picker__close" type="button" aria-label="关闭" @click="emit('update:open', false)">
          <van-icon name="cross" size="16" />
        </button>
      </header>

      <p class="picker__hint">选择一个头像，或上传你自己的照片</p>

      <div class="picker__grid">
        <button
          v-for="item in presets"
          :key="item"
          class="picker__cell"
          :class="{ 'is-active': props.current === item }"
          type="button"
          @click="pick(item)"
        >
          <UserAvatar :src="item" :size="52" :seed="props.seed" :name="props.name" :ring="false" />
        </button>
      </div>

      <button class="picker__upload" type="button" :disabled="uploading" @click="chooseFile">
        <van-loading v-if="uploading" size="16" />
        <van-icon v-else name="photograph" size="18" />
        {{ uploading ? '上传中...' : '从相册选择' }}
      </button>

      <input
        ref="fileRef"
        type="file"
        accept="image/jpeg,image/png,image/gif,image/webp"
        class="picker__file"
        @change="onFileChange"
      />
    </div>
  </van-popup>
</template>

<style scoped>
.picker {
  padding: var(--sp-4) var(--page-x) calc(var(--safe-bottom) + var(--sp-5));
}

.picker__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--sp-2);
}

.picker__title {
  margin: 0;
  font-size: var(--fs-md);
  font-weight: var(--fw-semibold);
  color: var(--c-text-primary);
}

.picker__close {
  width: 28px;
  height: 28px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border: none;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.06);
  color: var(--c-text-secondary);
}

.picker__hint {
  margin: 0 0 var(--sp-4);
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.picker__grid {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: var(--sp-3);
}

.picker__cell {
  position: relative;
  padding: 0;
  border: none;
  background: none;
  border-radius: 50%;
  overflow: hidden;
  cursor: pointer;
  transition: transform var(--d-fast) var(--ease-out);
}

.picker__cell:active {
  transform: scale(0.92);
}

.picker__cell.is-active {
  box-shadow: 0 0 0 2px var(--c-brand), 0 0 12px rgba(124, 58, 237, 0.45);
}

.picker__upload {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: var(--sp-2);
  width: 100%;
  margin-top: var(--sp-5);
  padding: 12px;
  border-radius: var(--r-btn);
  border: 1px solid var(--c-border-brand);
  background: var(--c-brand-soft);
  color: #ddd6fe;
  font-size: var(--fs-sm);
  font-weight: var(--fw-medium);
}

.picker__upload:disabled {
  opacity: 0.6;
}

.picker__file {
  display: none;
}

@media (max-width: 359px) {
  .picker__grid {
    grid-template-columns: repeat(4, minmax(0, 1fr));
  }
}
</style>
