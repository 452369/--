<template>
  <div class="page">
    <PageHeader title="优惠券" sub-title="券模板维护、批量发放与券码核销">
      <template #extra>
        <a-button v-perm="'coupon:verify'" @click="verifyOpen = true">
          <template #icon><ScanOutlined /></template>
          券码核销
        </a-button>
        <a-button v-perm="'coupon:create'" type="primary" @click="openForm()">
          <template #icon><PlusOutlined /></template>
          创建优惠券
        </a-button>
      </template>
    </PageHeader>

    <SearchForm :model-value="filters" :fields="searchFields" :loading="loading" @search="search" @reset="reset" />

    <DataTable
      :columns="columns"
      :data-source="rows"
      :loading="loading"
      :error="errorMsg"
      :total="total"
      :page="page"
      :page-size="size"
      :scroll-x="1780"
      export-name="优惠券列表"
      @update:page="(v) => changePage(v)"
      @update:page-size="(v) => changePage(1, v)"
      @change="handleTableChange"
      @retry="load"
    >
      <template #toolbar>
        <a-tag color="purple">共 {{ total }} 个券模板</a-tag>
      </template>

      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'name'">
          <div class="coupon-name">{{ record.name }}</div>
          <div class="muted-2 coupon-desc">{{ record.description || '—' }}</div>
        </template>

        <template v-else-if="column.key === 'couponType'">
          <StatusTag dict="couponType" :value="record.couponType" :dot="false" />
        </template>

        <template v-else-if="column.key === 'value'">
          <span v-if="record.couponType === 'DISCOUNT'">
            {{ (Number(record.discountRate) * 10).toFixed(1) }} 折
            <span v-if="record.maxDiscount" class="muted-2">（最高减 {{ formatMoney(record.maxDiscount) }}）</span>
          </span>
          <MoneyText v-else :value="record.faceValue" bold />
        </template>

        <template v-else-if="column.key === 'thresholdAmount'">
          <span v-if="Number(record.thresholdAmount) > 0" class="num">
            满 {{ formatMoney(record.thresholdAmount) }}
          </span>
          <span v-else class="muted-2">无门槛</span>
        </template>

        <template v-else-if="column.key === 'issued'">
          <div class="num">
            {{ record.issuedCount }} / {{ record.totalCount < 0 ? '不限' : record.totalCount }}
          </div>
          <a-progress
            v-if="record.totalCount > 0"
            :percent="issuePercent(record)"
            size="small"
            :show-info="false"
          />
        </template>

        <template v-else-if="column.key === 'valid'">
          <span v-if="record.validType === 'RELATIVE'" class="num">领取后 {{ record.validDays }} 天有效</span>
          <span v-else class="num">
            {{ formatDate(record.startAt) }} ~ {{ formatDate(record.endAt) }}
          </span>
        </template>

        <template v-else-if="column.key === 'scope'">
          <a-tag v-if="record.scopeType === 'ALL'" color="purple">全场通用</a-tag>
          <a-tag v-else-if="record.scopeType === 'CATEGORY'">指定题材：{{ formatScopeIds(record.scopeIds) }}</a-tag>
          <a-tag v-else>指定剧本：{{ formatScopeIds(record.scopeIds) }}</a-tag>
          <a-tag :color="record.stackable ? 'green' : 'default'">
            {{ record.stackable ? '可叠加折扣' : '不可叠加' }}
          </a-tag>
        </template>

        <template v-else-if="column.key === 'status'">
          <StatusTag dict="couponTemplateStatus" :value="record.status" />
        </template>

        <template v-else-if="column.key === 'action'">
          <div class="row-actions">
            <a-button v-perm="'coupon:create'" type="link" size="small" @click="openForm(record)">编辑</a-button>
            <a-button v-perm="'coupon:issue'" type="link" size="small" @click="openIssue(record)">发放</a-button>
          </div>
        </template>
      </template>
    </DataTable>

    <!-- 创建 / 编辑 -->
    <a-modal
      v-model:open="formOpen"
      :title="form.id ? '编辑优惠券' : '创建优惠券'"
      :width="720"
      :confirm-loading="submitting"
      @ok="onSubmit"
    >
      <a-form ref="formRef" :model="form" :rules="formRules" layout="vertical">
        <a-row :gutter="16">
          <a-col :span="12">
            <a-form-item label="券名称" name="name">
              <a-input v-model:value="form.name" placeholder="如 满198减30" allow-clear />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="券类型" name="couponType">
              <a-select v-model:value="form.couponType" :options="typeOptions" />
            </a-form-item>
          </a-col>
          <a-col v-if="form.couponType !== 'DISCOUNT'" :span="8">
            <a-form-item label="面额（元）" name="faceValue">
              <a-input-number v-model:value="form.faceValue" :min="0" :precision="2" style="width: 100%" />
            </a-form-item>
          </a-col>
          <a-col v-else :span="8">
            <a-form-item label="折扣率（0.9 = 9 折）" name="discountRate">
              <a-input-number v-model:value="form.discountRate" :min="0" :max="1" :step="0.01" :precision="2" style="width: 100%" />
            </a-form-item>
          </a-col>
          <a-col :span="8">
            <a-form-item label="使用门槛（元）" name="thresholdAmount">
              <a-input-number v-model:value="form.thresholdAmount" :min="0" :precision="2" style="width: 100%" />
            </a-form-item>
          </a-col>
          <a-col :span="8">
            <a-form-item label="发行总量（-1 不限）" name="totalCount">
              <a-input-number v-model:value="form.totalCount" :min="-1" style="width: 100%" />
            </a-form-item>
          </a-col>
          <a-col :span="8">
            <a-form-item label="每人限领" name="perUserLimit">
              <a-input-number v-model:value="form.perUserLimit" :min="1" style="width: 100%" />
            </a-form-item>
          </a-col>
          <a-col :span="8">
            <a-form-item label="有效期类型" name="validType">
              <a-select
                v-model:value="form.validType"
                :options="[
                  { label: '固定区间', value: 'FIXED' },
                  { label: '领取后 N 天', value: 'RELATIVE' }
                ]"
              />
            </a-form-item>
          </a-col>
          <a-col v-if="form.validType === 'RELATIVE'" :span="8">
            <a-form-item label="有效天数" name="validDays">
              <a-input-number v-model:value="form.validDays" :min="1" style="width: 100%" />
            </a-form-item>
          </a-col>
          <template v-else>
            <a-col :span="8">
              <a-form-item label="开始时间" name="startAt">
                <a-date-picker v-model:value="form.startAt" show-time value-format="YYYY-MM-DD HH:mm:ss" style="width: 100%" />
              </a-form-item>
            </a-col>
            <a-col :span="8">
              <a-form-item label="结束时间" name="endAt">
                <a-date-picker v-model:value="form.endAt" show-time value-format="YYYY-MM-DD HH:mm:ss" style="width: 100%" />
              </a-form-item>
            </a-col>
          </template>
          <a-col :span="8">
            <a-form-item label="适用范围" name="scopeType">
              <a-select
                v-model:value="form.scopeType"
                :options="[
                  { label: '全场通用', value: 'ALL' },
                  { label: '指定题材', value: 'CATEGORY' },
                  { label: '指定剧本', value: 'SCRIPT' }
                ]"
              />
            </a-form-item>
          </a-col>
          <a-col v-if="form.scopeType !== 'ALL'" :span="16">
            <a-form-item label="范围 ID（逗号分隔）" name="scopeIds">
              <a-input v-model:value="form.scopeIds" placeholder="如 REASONING,MECHANISM 或 4,7,9" allow-clear />
            </a-form-item>
          </a-col>
          <a-col :span="8">
            <a-form-item label="可与会员折扣叠加" name="stackable">
              <a-switch v-model:checked="stackableBool" />
            </a-form-item>
          </a-col>
          <a-col :span="8">
            <a-form-item label="状态" name="status">
              <a-select
                v-model:value="form.status"
                :options="[
                  { label: '发放中', value: 1 },
                  { label: '停发', value: 0 }
                ]"
              />
            </a-form-item>
          </a-col>
          <a-col :span="24">
            <a-form-item label="说明" name="description">
              <a-textarea v-model:value="form.description" :rows="2" placeholder="券的使用说明" />
            </a-form-item>
          </a-col>
        </a-row>
      </a-form>
    </a-modal>

    <!-- 批量发放 -->
    <a-modal v-model:open="issueOpen" title="批量发放优惠券" :confirm-loading="issueSubmitting" @ok="onIssueSubmit">
      <a-alert
        v-if="issueTarget"
        class="coupon-alert"
        type="info"
        show-icon
        :message="`券模板：${issueTarget.name}（已发放 ${issueTarget.issuedCount} 张）`"
      />
      <a-form layout="vertical">
        <a-form-item label="选择会员（可多选）">
          <a-select
            v-model:value="issueUserIds"
            mode="multiple"
            placeholder="输入昵称 / 手机号搜索会员"
            :options="userOptions"
            :filter-option="filterOption"
            :loading="userLoading"
            option-filter-prop="label"
          />
        </a-form-item>
      </a-form>
    </a-modal>

    <!-- 券码核销 -->
    <a-modal v-model:open="verifyOpen" title="券码核销" :confirm-loading="verifySubmitting" @ok="onVerifySubmit">
      <a-form layout="vertical">
        <a-form-item label="券码">
          <a-input v-model:value="verifyForm.couponNo" placeholder="如 MC2024000001" allow-clear />
        </a-form-item>
        <a-form-item label="关联订单 ID（可选）">
          <a-input-number v-model:value="verifyForm.orderId" :min="1" style="width: 100%" />
        </a-form-item>
      </a-form>
      <a-alert v-if="verifyResult" class="coupon-alert" type="success" show-icon :message="`核销成功：${verifyResult}`" />
    </a-modal>
  </div>
</template>

<script setup lang="ts">
/** 优惠券：模板管理 + 批量发放 + 券码核销 */
import { computed, onMounted, reactive, ref } from 'vue'
import { PlusOutlined, ScanOutlined } from '@ant-design/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import SearchForm from '@/components/SearchForm.vue'
import DataTable from '@/components/DataTable.vue'
import StatusTag from '@/components/StatusTag.vue'
import MoneyText from '@/components/MoneyText.vue'
import type { SearchField } from '@/components/types'
import { usePagedTable } from '@/composables/usePagedTable'
import { createCoupon, issueCoupon, pageCoupons, updateCoupon, verifyCoupon, type CouponItem } from '@/api/marketing'
import { pageUsers } from '@/api/system'
import { formatDate, formatMoney } from '@/utils/format'
import { statusOptions } from '@/constants/status'
import { toast } from '@/utils/feedback'

const { rows, total, page, size, loading, errorMsg, filters, load, search, reset, changePage, handleTableChange } =
  usePagedTable({
    fetcher: (params) => pageCoupons(params),
    defaultFilters: { keyword: '', couponType: undefined, status: undefined }
  })

const searchFields: SearchField[] = [
  { field: 'keyword', label: '券名称', placeholder: '输入券名称搜索', span: 8 },
  { field: 'couponType', label: '券类型', type: 'select', span: 5, options: statusOptions('couponType') },
  {
    field: 'status',
    label: '状态',
    type: 'select',
    span: 5,
    options: [
      { label: '发放中', value: 1 },
      { label: '停发', value: 0 }
    ]
  }
]

const columns = [
  { title: '券名称', key: 'name', dataIndex: 'name', width: 240, fixed: 'left' },
  { title: '类型', key: 'couponType', dataIndex: 'couponType', width: 100, exportText: (r: CouponItem) => r.couponType },
  { title: '面额/折扣', key: 'value', dataIndex: 'faceValue', width: 180, sorter: true },
  { title: '使用门槛', key: 'thresholdAmount', dataIndex: 'thresholdAmount', width: 120, align: 'right', sorter: true, exportText: (r: CouponItem) => String(r.thresholdAmount) },
  { title: '发放进度', key: 'issued', dataIndex: 'issuedCount', width: 160, sorter: true },
  { title: '有效期', key: 'valid', width: 200 },
  { title: '适用范围', key: 'scope', width: 260, exportText: (r: CouponItem) => `${r.scopeType}:${formatScopeIds(r.scopeIds)}` },
  { title: '状态', key: 'status', dataIndex: 'status', width: 100, exportText: (r: CouponItem) => (r.status === 1 ? '发放中' : '停发') },
  { title: '操作', key: 'action', width: 140, fixed: 'right', hideInExport: true, hideInSetting: true }
]

function issuePercent(record: CouponItem): number {
  if (!record.totalCount || record.totalCount <= 0) return 0
  return Math.min(100, Math.round((record.issuedCount / record.totalCount) * 100))
}

function formatScopeIds(value: CouponItem['scopeIds']): string {
  return Array.isArray(value) ? value.join(',') : String(value ?? '')
}

/* ---------------------- 表单 ---------------------- */
const formOpen = ref(false)
const submitting = ref(false)
const formRef = ref<any>(null)

const typeOptions = statusOptions('couponType')

/** 表单里的 scopeIds 用逗号分隔字符串绑定输入框，提交时再拆成数组 */
type CouponForm = Omit<Partial<CouponItem>, 'scopeIds'> & { scopeIds: string }

const form = reactive<CouponForm>({
  id: undefined,
  name: '',
  couponType: 'FULL_REDUCE',
  faceValue: 30,
  discountRate: 1,
  thresholdAmount: 198,
  maxDiscount: undefined,
  totalCount: 500,
  perUserLimit: 1,
  validType: 'FIXED',
  startAt: undefined,
  endAt: undefined,
  validDays: 30,
  scopeType: 'ALL',
  scopeIds: '',
  stackable: 1,
  description: '',
  status: 1
})

const stackableBool = computed({
  get: () => form.stackable === 1,
  set: (value: boolean) => {
    form.stackable = value ? 1 : 0
  }
})

const formRules = {
  name: [{ required: true, message: '请输入券名称', trigger: 'blur' }],
  couponType: [{ required: true, message: '请选择券类型', trigger: 'change' }]
}

function openForm(record?: CouponItem): void {
  if (record) {
    Object.assign(form, {
      ...record,
      // 后端返回数组，输入框绑定字符串
      scopeIds: Array.isArray(record.scopeIds) ? record.scopeIds.join(',') : (record.scopeIds ?? '')
    })
  } else {
    Object.assign(form, {
      id: undefined,
      name: '',
      couponType: 'FULL_REDUCE',
      faceValue: 30,
      discountRate: 1,
      thresholdAmount: 198,
      maxDiscount: undefined,
      totalCount: 500,
      perUserLimit: 1,
      validType: 'FIXED',
      startAt: undefined,
      endAt: undefined,
      validDays: 30,
      scopeType: 'ALL',
      scopeIds: '',
      stackable: 1,
      description: '',
      status: 1
    })
  }
  formOpen.value = true
}

async function onSubmit(): Promise<void> {
  try {
    await formRef.value?.validate()
  } catch {
    return
  }
  submitting.value = true
  try {
    // 输入框是逗号分隔字符串，后端 CouponSaveDTO.scopeIds 是 List<String>
    const payload = {
      ...form,
      scopeIds: String(form.scopeIds ?? '')
        .split(',')
        .map((item) => item.trim())
        .filter(Boolean)
    }
    if (form.id) {
      await updateCoupon(form.id, payload)
      toast.success('保存成功')
    } else {
      await createCoupon(payload)
      toast.success('创建成功')
    }
    formOpen.value = false
    await load()
  } catch {
    /* 拦截器已提示 */
  } finally {
    submitting.value = false
  }
}

/* ---------------------- 发放 ---------------------- */
const issueOpen = ref(false)
const issueSubmitting = ref(false)
const issueTarget = ref<CouponItem | null>(null)
const issueUserIds = ref<number[]>([])
const userOptions = ref<{ label: string; value: number }[]>([])
const userLoading = ref(false)

onMounted(async () => {
  userLoading.value = true
  try {
    const res = await pageUsers({ page: 1, size: 100 })
    userOptions.value = (res.records ?? []).map((item) => ({
      label: `${item.nickname || item.username}（${item.phone || item.username}）`,
      value: item.id
    }))
  } catch {
    /* 下拉为空时仍可发放给已知 ID（此处仅提示） */
  } finally {
    userLoading.value = false
  }
})

function openIssue(record: CouponItem): void {
  issueTarget.value = record
  issueUserIds.value = []
  issueOpen.value = true
}

async function onIssueSubmit(): Promise<void> {
  if (!issueTarget.value) return
  if (!issueUserIds.value.length) {
    toast.warning('请选择至少一个会员')
    return
  }
  issueSubmitting.value = true
  try {
    const res = await issueCoupon(issueTarget.value.id, issueUserIds.value)
    toast.success(`发放成功${res?.issued ? ` ${res.issued} 张` : ''}`)
    issueOpen.value = false
    await load()
  } catch {
    /* 拦截器已提示 */
  } finally {
    issueSubmitting.value = false
  }
}

/* ---------------------- 核销 ---------------------- */
const verifyOpen = ref(false)
const verifySubmitting = ref(false)
const verifyResult = ref('')
const verifyForm = reactive<{ couponNo: string; orderId: number | undefined }>({ couponNo: '', orderId: undefined })

async function onVerifySubmit(): Promise<void> {
  if (!verifyForm.couponNo.trim()) {
    toast.warning('请输入券码')
    return
  }
  verifySubmitting.value = true
  verifyResult.value = ''
  try {
    const res = await verifyCoupon(verifyForm.couponNo.trim(), verifyForm.orderId)
    verifyResult.value = String((res as Record<string, unknown>)?.couponNo ?? verifyForm.couponNo.trim())
    toast.success('核销成功')
    verifyForm.couponNo = ''
  } catch {
    /* 拦截器已提示 */
  } finally {
    verifySubmitting.value = false
  }
}

function filterOption(input: string, option: { label: string }): boolean {
  return String(option.label).toLowerCase().includes(input.toLowerCase())
}
</script>

<style scoped>
.coupon-name { font-weight: var(--fw-medium); color: var(--c-text-primary); }
.coupon-desc { font-size: var(--fs-xs); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; max-width: 220px; }
.coupon-alert { margin-bottom: var(--sp-3); }

.row-actions {
  display: flex;
  align-items: center;
  gap: var(--sp-1);
  flex-wrap: wrap;
}
</style>
