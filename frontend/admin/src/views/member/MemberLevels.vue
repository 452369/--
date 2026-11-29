<template>
  <div class="page">
    <PageHeader title="等级与储值规则" sub-title="会员等级权益、折扣率与储值赠额配置">
      <template #extra>
        <a-button v-perm="'member:level'" @click="openRuleForm()">
          <template #icon><PlusOutlined /></template>
          新增储值规则
        </a-button>
        <a-button v-perm="'member:level'" type="primary" @click="openLevelForm()">
          <template #icon><PlusOutlined /></template>
          新增等级
        </a-button>
      </template>
    </PageHeader>

    <div class="grid grid-2">
      <!-- 会员等级 -->
      <section class="app-card">
        <header class="card-head">
          <h3 class="card-head__title">会员等级</h3>
          <a-tag color="purple">{{ levels.length }} 个等级</a-tag>
        </header>

        <SkeletonTable v-if="levelLoading" :rows="4" :columns="4" />
        <ErrorState v-else-if="levelError" :message="levelError" @retry="loadLevels" />
        <EmptyState v-else-if="!levels.length" title="暂无会员等级" description="请点击右上角新增等级" />
        <a-table v-else :data-source="levels" :columns="levelColumns" :pagination="false" row-key="id" size="small">
          <template #bodyCell="{ column, record }">
            <template v-if="column.key === 'discountRate'">
              <span class="num">{{ (Number(record.discountRate) * 10).toFixed(1) }} 折</span>
            </template>
            <template v-else-if="column.key === 'upgradeAmount'">
              <MoneyText :value="record.upgradeAmount" />
            </template>
            <template v-else-if="column.key === 'pointsRate'">
              <span class="num">{{ Number(record.pointsRate).toFixed(2) }} 倍</span>
            </template>
            <template v-else-if="column.key === 'action'">
              <a-button v-perm="'member:level'" type="link" size="small" @click="openLevelForm(record)">编辑</a-button>
            </template>
          </template>
        </a-table>
      </section>

      <!-- 储值规则 -->
      <section class="app-card">
        <header class="card-head">
          <h3 class="card-head__title">储值赠额规则</h3>
          <a-tag color="purple">{{ rules.length }} 条规则</a-tag>
        </header>

        <SkeletonTable v-if="ruleLoading" :rows="4" :columns="4" />
        <ErrorState v-else-if="ruleError" :message="ruleError" @retry="loadRules" />
        <EmptyState v-else-if="!rules.length" title="暂无储值规则" description="请点击右上角新增规则" />
        <a-table v-else :data-source="rules" :columns="ruleColumns" :pagination="false" row-key="id" size="small">
          <template #bodyCell="{ column, record }">
            <template v-if="column.key === 'rechargeAmount'">
              <MoneyText :value="record.rechargeAmount" bold />
            </template>
            <template v-else-if="column.key === 'giftAmount'">
              <MoneyText :value="record.giftAmount" colored />
            </template>
            <template v-else-if="column.key === 'giftPoints'">
              <span class="num">{{ formatNumber(record.giftPoints) }}</span>
            </template>
            <template v-else-if="column.key === 'status'">
              <StatusTag :dict="'couponTemplateStatus'" :value="record.status" />
            </template>
            <template v-else-if="column.key === 'action'">
              <a-button v-perm="'member:level'" type="link" size="small" @click="openRuleForm(record)">编辑</a-button>
            </template>
          </template>
        </a-table>
      </section>
    </div>

    <!-- 等级表单 -->
    <a-modal
      v-model:open="levelOpen"
      :title="levelForm.id ? '编辑会员等级' : '新增会员等级'"
      :confirm-loading="levelSubmitting"
      @ok="onLevelSubmit"
    >
      <a-form ref="levelFormRef" :model="levelForm" :rules="levelRules" layout="vertical">
        <a-row :gutter="16">
          <a-col :span="12">
            <a-form-item label="等级编码" name="code">
              <a-input v-model:value="levelForm.code" placeholder="如 GOLD" allow-clear />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="等级名称" name="name">
              <a-input v-model:value="levelForm.name" placeholder="如 黄金会员" allow-clear />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="排序" name="levelOrder">
              <a-input-number v-model:value="levelForm.levelOrder" :min="1" style="width: 100%" />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="折扣率（0.9 = 9 折）" name="discountRate">
              <a-input-number v-model:value="levelForm.discountRate" :min="0" :max="1" :step="0.01" :precision="2" style="width: 100%" />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="升级所需累计消费" name="upgradeAmount">
              <a-input-number v-model:value="levelForm.upgradeAmount" :min="0" :precision="2" style="width: 100%" />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="积分倍率" name="pointsRate">
              <a-input-number v-model:value="levelForm.pointsRate" :min="1" :step="0.1" :precision="2" style="width: 100%" />
            </a-form-item>
          </a-col>
          <a-col :span="24">
            <a-form-item label="权益说明" name="benefits">
              <a-textarea v-model:value="levelForm.benefits" :rows="3" placeholder="如：全本9折，免费果盘" />
            </a-form-item>
          </a-col>
        </a-row>
      </a-form>
    </a-modal>

    <!-- 储值规则表单 -->
    <a-modal
      v-model:open="ruleOpen"
      :title="ruleForm.id ? '编辑储值规则' : '新增储值规则'"
      :confirm-loading="ruleSubmitting"
      @ok="onRuleSubmit"
    >
      <a-form ref="ruleFormRef" :model="ruleForm" :rules="ruleFormRules" layout="vertical">
        <a-row :gutter="16">
          <a-col :span="24">
            <a-form-item label="规则名称" name="name">
              <a-input v-model:value="ruleForm.name" placeholder="如 充500送80" allow-clear />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="充值金额（元）" name="rechargeAmount">
              <a-input-number v-model:value="ruleForm.rechargeAmount" :min="0" :precision="2" style="width: 100%" />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="赠送金额（元）" name="giftAmount">
              <a-input-number v-model:value="ruleForm.giftAmount" :min="0" :precision="2" style="width: 100%" />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="赠送积分" name="giftPoints">
              <a-input-number v-model:value="ruleForm.giftPoints" :min="0" style="width: 100%" />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="状态" name="status">
              <a-select
                v-model:value="ruleForm.status"
                :options="[
                  { label: '启用', value: 1 },
                  { label: '停用', value: 0 }
                ]"
              />
            </a-form-item>
          </a-col>
        </a-row>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
/** 会员等级与储值规则配置 */
import { onMounted, reactive, ref } from 'vue'
import { PlusOutlined } from '@ant-design/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import SkeletonTable from '@/components/SkeletonTable.vue'
import EmptyState from '@/components/EmptyState.vue'
import ErrorState from '@/components/ErrorState.vue'
import StatusTag from '@/components/StatusTag.vue'
import MoneyText from '@/components/MoneyText.vue'
import {
  createMemberLevel,
  createRechargeRule,
  listMemberLevels,
  listRechargeRules,
  updateMemberLevel,
  updateRechargeRule,
  type MemberLevel,
  type RechargeRule
} from '@/api/member'
import { formatNumber } from '@/utils/format'
import { toast } from '@/utils/feedback'

/* ---------------------- 等级 ---------------------- */
const levels = ref<MemberLevel[]>([])
const levelLoading = ref(false)
const levelError = ref('')

const levelColumns = [
  { title: '等级', key: 'name', dataIndex: 'name', width: 110 },
  { title: '折扣', key: 'discountRate', dataIndex: 'discountRate', width: 80, align: 'right' },
  { title: '升级门槛', key: 'upgradeAmount', dataIndex: 'upgradeAmount', width: 110, align: 'right' },
  { title: '积分倍率', key: 'pointsRate', dataIndex: 'pointsRate', width: 90, align: 'right' },
  { title: '操作', key: 'action', width: 80, align: 'center' }
]

async function loadLevels(): Promise<void> {
  levelLoading.value = true
  levelError.value = ''
  try {
    levels.value = await listMemberLevels()
  } catch (e) {
    levels.value = []
    levelError.value = (e as Error).message || '会员等级加载失败'
  } finally {
    levelLoading.value = false
  }
}

const levelOpen = ref(false)
const levelSubmitting = ref(false)
const levelFormRef = ref<any>(null)
const levelForm = reactive<Partial<MemberLevel>>({
  id: undefined,
  code: '',
  name: '',
  levelOrder: 1,
  discountRate: 1,
  upgradeAmount: 0,
  pointsRate: 1,
  benefits: ''
})

const levelRules = {
  code: [{ required: true, message: '请输入等级编码', trigger: 'blur' }],
  name: [{ required: true, message: '请输入等级名称', trigger: 'blur' }]
}

function openLevelForm(record?: MemberLevel): void {
  if (record) {
    Object.assign(levelForm, { ...record })
  } else {
    Object.assign(levelForm, {
      id: undefined,
      code: '',
      name: '',
      levelOrder: levels.value.length + 1,
      discountRate: 1,
      upgradeAmount: 0,
      pointsRate: 1,
      benefits: ''
    })
  }
  levelOpen.value = true
}

async function onLevelSubmit(): Promise<void> {
  try {
    await levelFormRef.value?.validate()
  } catch {
    return
  }
  levelSubmitting.value = true
  try {
    if (levelForm.id) {
      await updateMemberLevel(levelForm.id, levelForm)
    } else {
      await createMemberLevel(levelForm)
    }
    toast.success('保存成功')
    levelOpen.value = false
    await loadLevels()
  } catch {
    /* 拦截器已提示 */
  } finally {
    levelSubmitting.value = false
  }
}

/* ---------------------- 储值规则 ---------------------- */
const rules = ref<RechargeRule[]>([])
const ruleLoading = ref(false)
const ruleError = ref('')

const ruleColumns = [
  { title: '规则名称', key: 'name', dataIndex: 'name' },
  { title: '充值金额', key: 'rechargeAmount', dataIndex: 'rechargeAmount', width: 110, align: 'right' },
  { title: '赠送金额', key: 'giftAmount', dataIndex: 'giftAmount', width: 110, align: 'right' },
  { title: '赠送积分', key: 'giftPoints', dataIndex: 'giftPoints', width: 100, align: 'right' },
  { title: '状态', key: 'status', dataIndex: 'status', width: 90 },
  { title: '操作', key: 'action', width: 80, align: 'center' }
]

async function loadRules(): Promise<void> {
  ruleLoading.value = true
  ruleError.value = ''
  try {
    rules.value = await listRechargeRules()
  } catch (e) {
    rules.value = []
    ruleError.value = (e as Error).message || '储值规则加载失败'
  } finally {
    ruleLoading.value = false
  }
}

const ruleOpen = ref(false)
const ruleSubmitting = ref(false)
const ruleFormRef = ref<any>(null)
const ruleForm = reactive<Partial<RechargeRule>>({
  id: undefined,
  name: '',
  rechargeAmount: 500,
  giftAmount: 80,
  giftPoints: 500,
  status: 1,
  sort: 1
})

const ruleFormRules = {
  name: [{ required: true, message: '请输入规则名称', trigger: 'blur' }],
  rechargeAmount: [{ required: true, message: '请输入充值金额', trigger: 'change' }]
}

function openRuleForm(record?: RechargeRule): void {
  if (record) {
    Object.assign(ruleForm, { ...record })
  } else {
    Object.assign(ruleForm, {
      id: undefined,
      name: '',
      rechargeAmount: 500,
      giftAmount: 80,
      giftPoints: 500,
      status: 1,
      sort: rules.value.length + 1
    })
  }
  ruleOpen.value = true
}

async function onRuleSubmit(): Promise<void> {
  try {
    await ruleFormRef.value?.validate()
  } catch {
    return
  }
  ruleSubmitting.value = true
  try {
    if (ruleForm.id) {
      await updateRechargeRule(ruleForm.id, ruleForm)
    } else {
      await createRechargeRule(ruleForm)
    }
    toast.success('保存成功')
    ruleOpen.value = false
    await loadRules()
  } catch {
    /* 拦截器已提示 */
  } finally {
    ruleSubmitting.value = false
  }
}

onMounted(() => {
  void loadLevels()
  void loadRules()
})
</script>

<style scoped>
.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--sp-3);
}

.card-head__title {
  margin: 0;
  font-size: var(--fs-md);
  font-weight: var(--fw-semibold);
}
</style>
