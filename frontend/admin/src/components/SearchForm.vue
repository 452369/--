<template>
  <a-form class="search-form" layout="vertical" @submit.prevent>
    <a-row :gutter="[16, 0]">
      <a-col v-for="item in fields" :key="item.field" :span="item.span ?? defaultSpan">
        <a-form-item :label="item.label">
          <!-- 文本 / 关键字 -->
          <a-input
            v-if="!item.type || item.type === 'input'"
            :value="getValue(item.field)"
            :placeholder="item.placeholder || `请输入${item.label}`"
            allow-clear
            @update:value="setValue(item.field, $event)"
            @press-enter="emit('search')"
          />

          <!-- 下拉选择 -->
          <a-select
            v-else-if="item.type === 'select'"
            :value="getValue(item.field)"
            :placeholder="item.placeholder || `请选择${item.label}`"
            :options="item.options ?? []"
            :allow-clear="item.allowClear !== false"
            :show-search="item.showSearch === true"
            option-filter-prop="label"
            @update:value="setValue(item.field, $event)"
          />

          <!-- 单日 -->
          <a-date-picker
            v-else-if="item.type === 'date'"
            :value="getValue(item.field)"
            value-format="YYYY-MM-DD"
            :placeholder="item.placeholder || '请选择日期'"
            allow-clear
            style="width: 100%"
            @update:value="setValue(item.field, $event)"
          />

          <!-- 日期区间 -->
          <a-range-picker
            v-else-if="item.type === 'dateRange'"
            :value="getValue(item.field)"
            value-format="YYYY-MM-DD"
            :placeholder="['开始日期', '结束日期']"
            allow-clear
            style="width: 100%"
            @update:value="setValue(item.field, $event)"
          />

          <!-- 数字 -->
          <a-input-number
            v-else-if="item.type === 'number'"
            :value="getValue(item.field)"
            :placeholder="item.placeholder || `请输入${item.label}`"
            :min="item.min"
            :max="item.max"
            style="width: 100%"
            @update:value="setValue(item.field, $event)"
          />

          <!-- 开关 -->
          <a-switch
            v-else-if="item.type === 'switch'"
            :checked="!!getValue(item.field)"
            @update:checked="setValue(item.field, $event)"
          />
        </a-form-item>
      </a-col>

      <a-col :span="actionsSpan" class="search-form__actions-col">
        <div class="search-form__actions">
          <a-button type="primary" :loading="loading" @click="emit('search')">
            <template #icon><SearchOutlined /></template>
            查询
          </a-button>
          <a-button @click="emit('reset')">
            <template #icon><ReloadOutlined /></template>
            重置
          </a-button>
          <slot name="actions" />
        </div>
      </a-col>
    </a-row>
  </a-form>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { ReloadOutlined, SearchOutlined } from '@ant-design/icons-vue'
import type { SearchField } from './types'

interface Props {
  /** 查询条件对象（由父组件持有，配合 usePagedTable 的 filters） */
  modelValue: Record<string, any>
  fields: SearchField[]
  loading?: boolean
  /** 一行展示几列，默认 4（1366 下自动降为 3 列） */
  cols?: number
}

const props = withDefaults(defineProps<Props>(), { loading: false, cols: 4 })

const emit = defineEmits<{
  (e: 'search'): void
  (e: 'reset'): void
}>()

const defaultSpan = computed(() => Math.max(4, Math.floor(24 / props.cols)))
/** 操作按钮列固定 6 栅格，保证按钮始终在同一行右侧 */
const actionsSpan = computed(() => 6)

/**
 * 直接修改父组件传入的响应式查询对象（来自 usePagedTable 的 reactive(filters)），
 * 因此父组件使用 :model-value 单向绑定即可，无需 v-model。
 */
function setValue(field: string, value: any): void {
  props.modelValue[field] = value
}

function getValue(field: string): any {
  return props.modelValue[field]
}
</script>

<style scoped>
.search-form {
  background: var(--c-bg-elevated);
  border: 1px solid var(--c-border);
  border-radius: var(--r-md);
  box-shadow: var(--sh-1);
  padding: var(--sp-4) var(--sp-4) 0;
}

.search-form :deep(.ant-form-item) { margin-bottom: var(--sp-4); }
.search-form :deep(.ant-form-item-label) { padding-bottom: var(--sp-1); }

.search-form__actions-col { margin-left: auto; }

.search-form__actions {
  display: flex;
  align-items: flex-end;
  gap: var(--sp-2);
  height: 100%;
  padding-bottom: var(--sp-4);
  justify-content: flex-end;
}
</style>
