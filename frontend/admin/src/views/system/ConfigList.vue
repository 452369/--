<template>
  <div class="page">
    <PageHeader title="参数配置" sub-title="订单 / 拼局 / DM / 会员 / 营销等业务规则可配置项">
      <template #extra>
        <a-input
          v-model:value="keyword"
          placeholder="搜索配置项名称 / Key"
          allow-clear
          style="width: 220px"
        >
          <template #prefix><SearchOutlined /></template>
        </a-input>
        <a-button :loading="loading" @click="load">
          <template #icon><ReloadOutlined /></template>
          重新加载
        </a-button>
        <a-button v-perm="'system:config'" type="primary" :loading="saving" :disabled="!dirtyCount" @click="onSave">
          <template #icon><SaveOutlined /></template>
          保存修改（{{ dirtyCount }}）
        </a-button>
      </template>
    </PageHeader>

    <SkeletonTable v-if="loading" :rows="8" :columns="3" />

    <ErrorState v-else-if="errorMsg" :message="errorMsg" :loading="loading" @retry="load" />

    <EmptyState v-else-if="!configs.length" title="暂无配置项" description="请确认后端已初始化 sys_config 数据" />

    <a-tabs v-else v-model:activeKey="activeGroup" class="config-tabs">
      <a-tab-pane v-for="group in groups" :key="group.key" :tab="group.label">
        <section class="app-card config-card">
          <a-form layout="vertical">
            <a-row :gutter="24">
              <a-col v-for="item in group.items" :key="item.configKey" :span="12">
                <a-form-item :label="item.configName">
                  <div class="config-field">
                    <a-switch
                      v-if="item.valueType === 'BOOL'"
                      :checked="edits[item.configKey] === 'true'"
                      :disabled="!item.editable"
                      @update:checked="setEdit(item.configKey, $event ? 'true' : 'false')"
                    />
                    <a-input-number
                      v-else-if="item.valueType === 'INT' || item.valueType === 'DECIMAL'"
                      :value="numValue(item.configKey)"
                      :disabled="!item.editable"
                      :precision="item.valueType === 'DECIMAL' ? 2 : 0"
                      style="width: 220px"
                      @update:value="onValueChange(item.configKey, $event)"
                    />
                    <a-textarea
                      v-else-if="item.valueType === 'JSON'"
                      :value="edits[item.configKey]"
                      :rows="3"
                      :disabled="!item.editable"
                      @update:value="onValueChange(item.configKey, $event)"
                    />
                    <a-input
                      v-else
                      :value="edits[item.configKey]"
                      :disabled="!item.editable"
                      @update:value="onValueChange(item.configKey, $event)"
                    />
                    <a-tag :color="dirtyKeys.includes(item.configKey) ? 'orange' : 'default'" class="config-field__tag">
                      {{ dirtyKeys.includes(item.configKey) ? '已修改' : (item.editable ? '可编辑' : '只读') }}
                    </a-tag>
                  </div>
                  <p class="config-remark">
                    <span class="num config-key">{{ item.configKey }}</span>
                    <span v-if="item.remark"> · {{ item.remark }}</span>
                  </p>
                </a-form-item>
              </a-col>
            </a-row>
          </a-form>
        </section>
      </a-tab-pane>
    </a-tabs>
  </div>
</template>

<script setup lang="ts">
/** 系统参数配置：按分组渲染表单，批量保存 PUT /system/configs */
import { computed, onMounted, reactive, ref } from 'vue'
import { ReloadOutlined, SaveOutlined, SearchOutlined } from '@ant-design/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import SkeletonTable from '@/components/SkeletonTable.vue'
import EmptyState from '@/components/EmptyState.vue'
import ErrorState from '@/components/ErrorState.vue'
import { listConfigs, saveConfigs, type SysConfigItem } from '@/api/system'
import { toNumber } from '@/utils/format'
import { confirmModal, toast } from '@/utils/feedback'

const GROUP_LABEL: Record<string, string> = {
  COMMON: '通用',
  ORDER: '订单',
  GROUP: '拼局',
  DM: 'DM',
  MEMBER: '会员',
  MARKETING: '营销',
  NOTIFY: '通知',
  COMMUNITY: '社区',
  STATISTICS: '统计',
  CONTACT: '联系方式'
}

const configs = ref<SysConfigItem[]>([])
const loading = ref(false)
const saving = ref(false)
const errorMsg = ref('')
const keyword = ref('')
const activeGroup = ref('ORDER')

/** 编辑中的值：configKey -> string */
const edits = reactive<Record<string, string>>({})

const filtered = computed(() => {
  const kw = keyword.value.trim().toLowerCase()
  if (!kw) return configs.value
  return configs.value.filter(
    (item) =>
      item.configName.toLowerCase().includes(kw) ||
      item.configKey.toLowerCase().includes(kw)
  )
})

const groups = computed(() => {
  const map = new Map<string, SysConfigItem[]>()
  filtered.value.forEach((item) => {
    const key = item.configGroup || 'COMMON'
    if (!map.has(key)) map.set(key, [])
    map.get(key)?.push(item)
  })
  return Array.from(map.entries()).map(([key, items]) => ({
    key,
    label: `${GROUP_LABEL[key] ?? key}（${items.length}）`,
    items
  }))
})

const dirtyKeys = computed(() =>
  configs.value
    .filter((item) => String(edits[item.configKey] ?? '') !== String(item.configValue ?? ''))
    .map((item) => item.configKey)
)

const dirtyCount = computed(() => dirtyKeys.value.length)

function setEdit(key: string, value: string): void {
  edits[key] = value
}

/** 表单控件统一入口：把各种类型的值归一化为字符串存储 */
function onValueChange(key: string, value: unknown): void {
  setEdit(key, value === null || value === undefined ? '' : String(value))
}

function numValue(key: string): number | null {
  const value = edits[key]
  const n = toNumber(value)
  return n === null ? null : n
}

async function load(): Promise<void> {
  loading.value = true
  errorMsg.value = ''
  try {
    const res = await listConfigs()
    configs.value = Array.isArray(res) ? res : []
    Object.keys(edits).forEach((key) => delete edits[key])
    configs.value.forEach((item) => {
      edits[item.configKey] = item.configValue ?? ''
    })
    if (groups.value.length && !groups.value.some((group) => group.key === activeGroup.value)) {
      activeGroup.value = groups.value[0].key
    }
  } catch (e) {
    configs.value = []
    errorMsg.value = (e as Error).message || '配置加载失败'
  } finally {
    loading.value = false
  }
}

async function onSave(): Promise<void> {
  if (!dirtyCount.value) return
  const ok = await confirmModal({
    title: '保存配置',
    content: `确认保存 ${dirtyCount.value} 项配置修改吗？修改将立即影响业务规则。`
  })
  if (!ok) return
  saving.value = true
  try {
    const items = configs.value
      .filter((item) => item.editable)
      .map((item) => ({ configKey: item.configKey, configValue: String(edits[item.configKey] ?? '') }))
    await saveConfigs(items)
    toast.success('配置已保存')
    await load()
  } catch {
    /* 拦截器已提示 */
  } finally {
    saving.value = false
  }
}

onMounted(() => {
  void load()
})
</script>

<style scoped>
.config-tabs :deep(.ant-tabs-nav) { margin-bottom: var(--sp-4); }

.config-card { padding-top: var(--sp-5); }

.config-field {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  flex-wrap: wrap;
}

.config-field__tag { margin-left: var(--sp-1); }

.config-remark {
  margin: var(--sp-1) 0 0;
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.config-key { font-family: var(--font-num); }
</style>
