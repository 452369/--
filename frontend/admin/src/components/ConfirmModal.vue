<template>
  <a-modal
    :open="open"
    :title="title"
    :width="width"
    :confirm-loading="confirmLoading"
    :ok-text="okText"
    :cancel-text="cancelText"
    :ok-button-props="okButtonProps"
    :mask-closable="false"
    centered
    @ok="emit('confirm')"
    @cancel="emit('cancel')"
  >
    <div class="confirm-modal__body">
      <span v-if="danger" class="confirm-modal__icon" aria-hidden="true"><ExclamationCircleFilled /></span>
      <div class="confirm-modal__content">
        <p v-if="content" class="confirm-modal__text">{{ content }}</p>
        <slot />
      </div>
    </div>
  </a-modal>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { ExclamationCircleFilled } from '@ant-design/icons-vue'

/** 声明式确认弹窗（需要表单/自定义内容的二次确认场景使用） */
interface Props {
  open: boolean
  title?: string
  content?: string
  okText?: string
  cancelText?: string
  /** 危险操作：红色主按钮 + 警示图标 */
  danger?: boolean
  confirmLoading?: boolean
  width?: number
}

const props = withDefaults(defineProps<Props>(), {
  title: '操作确认',
  content: '',
  okText: '确定',
  cancelText: '取消',
  danger: false,
  confirmLoading: false,
  width: 440
})

const emit = defineEmits<{
  (e: 'update:open', value: boolean): void
  (e: 'confirm'): void
  (e: 'cancel'): void
}>()

const okButtonProps = computed(() => ({ danger: props.danger }))
</script>

<style scoped>
.confirm-modal__body {
  display: flex;
  align-items: flex-start;
  gap: var(--sp-3);
}

.confirm-modal__icon {
  color: var(--c-danger);
  font-size: var(--fs-lg);
  line-height: 1.4;
}

.confirm-modal__content { flex: 1; }

.confirm-modal__text {
  margin: 0;
  color: var(--c-text-secondary);
  word-break: break-all;
}
</style>
