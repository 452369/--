<template>
  <div class="page">
    <PageHeader
      :title="isEdit ? '编辑剧本' : '新增剧本'"
      :sub-title="isEdit ? `剧本 ID：${scriptId}` : '分步填写剧本基础信息、人数定价与内容'"
    >
      <template #extra>
        <a-button @click="router.push('/scripts')">返回列表</a-button>
      </template>
    </PageHeader>

    <div class="app-card">
      <a-steps :current="step" class="script-form__steps" size="small">
        <a-step title="基础信息" description="编号 / 名称 / 题材" />
        <a-step title="人数与定价" description="人数范围 / 时长 / 价格" />
        <a-step title="内容与上架" description="简介 / 封面 / 状态" />
      </a-steps>

      <a-skeleton v-if="loading" active :paragraph="{ rows: 10 }" />

      <ErrorState v-else-if="loadError" :message="loadError" @retry="loadDetail" />

      <a-form
        v-else
        ref="formRef"
        :model="form"
        :rules="rules"
        layout="vertical"
        class="script-form"
      >
        <!-- 第 1 步 -->
        <div v-show="step === 0">
          <a-row :gutter="16">
            <a-col :span="8">
              <a-form-item label="剧本编号" name="code">
                <a-input v-model:value="form.code" placeholder="如 SC015" allow-clear />
              </a-form-item>
            </a-col>
            <a-col :span="16">
              <a-form-item label="剧本名称" name="name">
                <a-input v-model:value="form.name" placeholder="请输入剧本名称" allow-clear />
              </a-form-item>
            </a-col>
            <a-col :span="8">
              <a-form-item label="题材" name="category">
                <a-select v-model:value="form.category" :options="categoryOptions" placeholder="请选择题材" />
              </a-form-item>
            </a-col>
            <a-col :span="8">
              <a-form-item label="难度（1-5）" name="difficulty">
                <a-rate v-model:value="form.difficulty" :count="5" />
                <span class="muted-2 script-form__hint">{{ difficultyText(form.difficulty) }}</span>
              </a-form-item>
            </a-col>
            <a-col :span="8">
              <a-form-item label="作者" name="author">
                <a-input v-model:value="form.author" placeholder="作者名" allow-clear />
              </a-form-item>
            </a-col>
            <a-col :span="8">
              <a-form-item label="发行方" name="publisher">
                <a-input v-model:value="form.publisher" placeholder="发行方" allow-clear />
              </a-form-item>
            </a-col>
            <a-col :span="16">
              <a-form-item label="标签（逗号分隔）" name="tags">
                <a-input v-model:value="form.tags" placeholder="情感,沉浸,新手友好" allow-clear />
              </a-form-item>
            </a-col>
          </a-row>
        </div>

        <!-- 第 2 步 -->
        <div v-show="step === 1">
          <a-row :gutter="16">
            <a-col :span="6">
              <a-form-item label="最少人数" name="minPlayers">
                <a-input-number v-model:value="form.minPlayers" :min="1" :max="20" style="width: 100%" />
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item label="最多人数" name="maxPlayers">
                <a-input-number v-model:value="form.maxPlayers" :min="1" :max="20" style="width: 100%" />
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item label="时长（分钟）" name="durationMinutes">
                <a-input-number v-model:value="form.durationMinutes" :min="30" :step="30" style="width: 100%" />
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item label="库存套数" name="stock">
                <a-input-number v-model:value="form.stock" :min="0" style="width: 100%" />
              </a-form-item>
            </a-col>
            <a-col :span="8">
              <a-form-item label="单人价格（元）" name="price">
                <a-input-number v-model:value="form.price" :min="0" :precision="2" style="width: 100%" />
              </a-form-item>
            </a-col>
            <a-col :span="8">
              <a-form-item label="划线价（元）" name="originalPrice">
                <a-input-number v-model:value="form.originalPrice" :min="0" :precision="2" style="width: 100%" />
              </a-form-item>
            </a-col>
            <a-col :span="8">
              <a-form-item label="是否首页推荐" name="recommended">
                <a-switch v-model:checked="recommendedBool" checked-children="推荐" un-checked-children="不推荐" />
              </a-form-item>
            </a-col>
          </a-row>
        </div>

        <!-- 第 3 步 -->
        <div v-show="step === 2">
          <a-row :gutter="16">
            <a-col :span="16">
              <a-form-item label="剧本简介" name="intro">
                <a-textarea v-model:value="form.intro" :rows="3" placeholder="列表页展示的简介" />
              </a-form-item>
              <a-form-item label="故事背景" name="background">
                <a-textarea v-model:value="form.background" :rows="4" placeholder="故事背景（详情页展示）" />
              </a-form-item>
              <a-form-item label="封面图地址（可为空，前端自动使用占位图）" name="cover">
                <a-input v-model:value="form.cover" placeholder="https://... 或留空" allow-clear />
              </a-form-item>
            </a-col>
            <a-col :span="8">
              <a-form-item label="封面预览">
                <ScriptCover :name="form.name || '未命名'" :cover="form.cover" :category="form.category" size="lg" />
                <p class="muted-2 script-form__hint">未填写封面时使用渐变占位图（剧本名首字）</p>
              </a-form-item>
              <a-form-item label="上架状态" name="status">
                <a-select v-model:value="form.status" :options="statusOpts" />
              </a-form-item>
            </a-col>
          </a-row>
        </div>

        <div class="script-form__actions">
          <a-button v-if="step > 0" @click="step -= 1">上一步</a-button>
          <a-button v-if="step < 2" type="primary" @click="nextStep">下一步</a-button>
          <a-button v-else type="primary" :loading="submitting" @click="onSubmit">
            {{ isEdit ? '保存修改' : '创建剧本' }}
          </a-button>
          <a-button @click="router.push('/scripts')">取消</a-button>
        </div>
      </a-form>
    </div>
  </div>
</template>

<script setup lang="ts">
/** 剧本表单：分步填写，创建 / 编辑复用；人数范围与价格做前端校验 */
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import PageHeader from '@/components/PageHeader.vue'
import ScriptCover from '@/components/ScriptCover.vue'
import ErrorState from '@/components/ErrorState.vue'
import { createScript, getScript, updateScript, type ScriptItem } from '@/api/script'
import { useDictStore } from '@/stores/dict'
import { toNumber } from '@/utils/format'
import { difficultyText, statusOptions } from '@/constants/status'
import { toast } from '@/utils/feedback'

const route = useRoute()
const router = useRouter()
const dictStore = useDictStore()

const scriptId = computed(() => route.params.id as string | undefined)
const isEdit = computed(() => !!scriptId.value)

const step = ref(0)
const loading = ref(false)
const submitting = ref(false)
const loadError = ref('')
const formRef = ref<any>(null)

const form = reactive<Partial<ScriptItem>>({
  code: '',
  name: '',
  category: undefined,
  difficulty: 3,
  minPlayers: 6,
  maxPlayers: 6,
  durationMinutes: 240,
  price: 158,
  originalPrice: undefined,
  cover: '',
  tags: '',
  author: '',
  publisher: '',
  intro: '',
  background: '',
  status: 'DRAFT',
  stock: 1,
  recommended: 0
})

const recommendedBool = computed({
  get: () => form.recommended === 1,
  set: (value: boolean) => {
    form.recommended = value ? 1 : 0
  }
})

const categoryOptions = computed(() =>
  (dictStore.categories.length ? dictStore.categories : statusOptions('scriptCategory')).map((item) => ({
    label: String(item.label),
    value: String(item.value)
  }))
)

const statusOpts = computed(() =>
  (dictStore.scriptStatuses.length ? dictStore.scriptStatuses : statusOptions('script')).map((item) => ({
    label: String(item.label),
    value: String(item.value)
  }))
)

const rules = {
  code: [{ required: true, message: '请输入剧本编号', trigger: 'blur' }],
  name: [{ required: true, message: '请输入剧本名称', trigger: 'blur' }],
  category: [{ required: true, message: '请选择题材', trigger: 'change' }],
  minPlayers: [{ required: true, message: '请输入最少人数', trigger: 'change' }],
  maxPlayers: [
    { required: true, message: '请输入最多人数', trigger: 'change' },
    {
      validator: async (_rule: unknown, value: number) => {
        const min = toNumber(form.minPlayers) ?? 0
        if (value && min && value < min) {
          return Promise.reject(new Error('最多人数不能小于最少人数'))
        }
        return Promise.resolve()
      },
      trigger: 'change'
    }
  ],
  durationMinutes: [{ required: true, message: '请输入时长', trigger: 'change' }],
  price: [{ required: true, message: '请输入单人价格', trigger: 'change' }]
}

/* ---------------------- 分步校验 ---------------------- */
const STEP_FIELDS: string[][] = [
  ['code', 'name', 'category'],
  ['minPlayers', 'maxPlayers', 'durationMinutes', 'price']
]

async function nextStep(): Promise<void> {
  try {
    await formRef.value?.validate(STEP_FIELDS[step.value])
    step.value = Math.min(2, step.value + 1)
  } catch {
    /* 校验失败，停留当前步骤 */
  }
}

/* ---------------------- 数据加载与提交 ---------------------- */
async function loadDetail(): Promise<void> {
  if (!scriptId.value) return
  loading.value = true
  loadError.value = ''
  try {
    const detail = await getScript(scriptId.value)
    Object.assign(form, {
      ...detail,
      cover: detail.cover ?? '',
      tags: detail.tags ?? '',
      author: detail.author ?? '',
      publisher: detail.publisher ?? '',
      intro: detail.intro ?? '',
      background: detail.background ?? ''
    })
  } catch (e) {
    loadError.value = (e as Error).message || '剧本详情加载失败'
  } finally {
    loading.value = false
  }
}

async function onSubmit(): Promise<void> {
  try {
    await formRef.value?.validate()
  } catch {
    toast.warning('请先完善带 * 的必填项')
    return
  }
  submitting.value = true
  try {
    if (isEdit.value && scriptId.value) {
      await updateScript(scriptId.value, form)
      toast.success('保存成功')
    } else {
      await createScript(form)
      toast.success('创建成功')
    }
    await router.push('/scripts')
  } catch {
    /* 拦截器已提示 */
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  void dictStore.loadScriptDict()
  void loadDetail()
})
</script>

<style scoped>
.script-form__steps {
  margin-bottom: var(--sp-6);
  max-width: 860px;
}

.script-form { max-width: 1080px; }

.script-form__hint {
  margin-left: var(--sp-2);
  font-size: var(--fs-xs);
}

.script-form__actions {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  padding-top: var(--sp-4);
  border-top: 1px solid var(--c-border);
  margin-top: var(--sp-2);
}
</style>
