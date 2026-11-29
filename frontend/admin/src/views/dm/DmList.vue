<!--
  DM 档案
  ------------------------------------------------------------------
  页头（面包屑 + 主操作）→ 折叠筛选面板 → 卡片 / 表格二选一
  卡片：插画头像 + 等级徽章色阶 + 四列等宽数据 + 右上 ⋯ 操作
-->
<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { DownOutlined, MoreOutlined, PlusOutlined } from '@ant-design/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import DataTable from '@/components/DataTable.vue'
import StatusTag from '@/components/StatusTag.vue'
import MoneyText from '@/components/MoneyText.vue'
import EmptyState from '@/components/EmptyState.vue'
import ErrorState from '@/components/ErrorState.vue'
import UserAvatar from '@/components/UserAvatar.vue'
import { usePagedTable } from '@/composables/usePagedTable'
import { createDm, getDm, pageDms, updateDm, type DmItem } from '@/api/dm'
import { statusMeta } from '@/constants/status'
import { toast, confirmModal } from '@/utils/feedback'

const { rows, total, page, size, loading, errorMsg, filters, load, search, reset, changePage, handleTableChange } =
  usePagedTable({
    fetcher: (params) => pageDms(params),
    defaultFilters: { keyword: '', level: undefined, workStatus: undefined, genre: undefined }
  })

/* ---------------- 视图切换 ---------------- */
const viewMode = ref<'card' | 'table'>('card')

/* ---------------- 筛选项 ---------------- */
const GENRES = ['EMOTION', 'HORROR', 'REASONING', 'JOYFUL', 'HEALING', 'MECHANISM', 'HISTORY']

const levelOptions = (['JUNIOR', 'SENIOR', 'EXPERT', 'MASTER'] as const).map((value) => ({
  label: statusMeta('dmLevel', value).text,
  value
}))

const workStatusOptions = (['ON_DUTY', 'OFF_DUTY', 'LEAVE'] as const).map((value) => ({
  label: statusMeta('dmWorkStatus', value).text,
  value
}))

const genreOptions = GENRES.map((value) => ({ label: statusMeta('scriptCategory', value).text, value }))

/** 等级徽章色阶：大师=金 / 高级=紫 / 中级=蓝 / 初级=灰 */
const LEVEL_TONE: Record<string, string> = {
  MASTER: 'gold',
  EXPERT: 'brand',
  SENIOR: 'info',
  JUNIOR: 'tertiary'
}

function levelText(level?: string | null): string {
  return level ? statusMeta('dmLevel', level).text : '未评级'
}

function levelTone(level?: string | null): string {
  return level ? LEVEL_TONE[level] ?? 'tertiary' : 'tertiary'
}

function workText(status?: string | null): string {
  return status ? statusMeta('dmWorkStatus', status).text : '未知'
}

function workTone(status?: string | null): string {
  return status ? statusMeta('dmWorkStatus', status).tone : 'tertiary'
}

/** 后端 goodGenres 返回数组，历史版本是逗号字符串，两者都兼容 */
function genreList(value?: string | string[] | null): string[] {
  if (!value) return []
  if (Array.isArray(value)) return value.map((item) => String(item).trim()).filter(Boolean)
  return String(value)
    .split(',')
    .map((item) => item.trim())
    .filter(Boolean)
}

function categoryText(value: string): string {
  return statusMeta('scriptCategory', value).text
}

/** 评分保留两位（4.95 不能显示成 5），比率保留一位 */
function ratingNum(value: unknown): string {
  const n = Number(value ?? 0)
  return Number.isFinite(n) ? n.toFixed(2) : '0.00'
}

function rateNum(value: unknown): string {
  const n = Number(value ?? 0)
  return Number.isFinite(n) ? n.toFixed(1) : '0.0'
}

const hasFilter = computed(
  () =>
    Boolean(filters.keyword) ||
    Boolean(filters.level) ||
    Boolean(filters.workStatus) ||
    Boolean(filters.genre)
)

/* ---------------- 卡片操作 ---------------- */
async function onToggleDuty(record: DmItem): Promise<void> {
  const next = record.workStatus === 'OFF_DUTY' ? 'ON_DUTY' : 'OFF_DUTY'
  const ok = await confirmModal({
    title: next === 'OFF_DUTY' ? '停用该 DM' : '恢复在岗',
    content:
      next === 'OFF_DUTY'
        ? `${record.stageName} 将不再出现在排班推荐中，已排班的场次不受影响，确定继续吗？`
        : `${record.stageName} 将恢复为在岗状态，可以继续被排班，确定继续吗？`
  })
  if (!ok) return
  try {
    await updateDm(record.id, { workStatus: next })
    toast.success(next === 'OFF_DUTY' ? '已停用' : '已恢复在岗')
    await load()
  } catch {
    /* 拦截器已提示 */
  }
}

/* ---------------- 表格列 ---------------- */
const columns = computed(() => [
  { title: '工号', key: 'dmNo', dataIndex: 'dmNo', width: 96 },
  { title: 'DM', key: 'stageName', dataIndex: 'stageName', width: 160 },
  { title: '等级', key: 'level', dataIndex: 'level', width: 96 },
  { title: '擅长题材', key: 'goodGenres', dataIndex: 'goodGenres', width: 220, exportText: (r: DmItem) => genreList(r.goodGenres).join('/') },
  { title: '评分', key: 'rating', dataIndex: 'rating', width: 84, align: 'right', sorter: true },
  { title: '好评率', key: 'goodRate', dataIndex: 'goodRate', width: 92, align: 'right', sorter: true },
  { title: '累计场次', key: 'totalSessions', dataIndex: 'totalSessions', width: 96, align: 'right', sorter: true },
  { title: '服务人次', key: 'totalPlayers', dataIndex: 'totalPlayers', width: 96, align: 'right' },
  { title: '单场费', key: 'sessionPrice', dataIndex: 'sessionPrice', width: 96, align: 'right' },
  { title: '在岗状态', key: 'workStatus', dataIndex: 'workStatus', width: 96 },
  { title: '操作', key: 'action', width: 130, fixed: 'right', hideInExport: true, hideInSetting: true }
])

/* ---------------- 表单 ---------------- */
const formOpen = ref(false)
const submitting = ref(false)
const formRef = ref<any>(null)
const genres = ref<string[]>([])

const form = reactive<Partial<DmItem> & { username?: string; password?: string }>({
  id: undefined,
  stageName: '',
  dmNo: '',
  level: 'JUNIOR',
  workStatus: 'ON_DUTY',
  phone: '',
  sessionPrice: 160,
  restMinutes: 30,
  entryDate: undefined,
  goodGenres: [],
  intro: '',
  username: '',
  password: '123456'
})

const rules = {
  stageName: [{ required: true, message: '请输入艺名', trigger: 'blur' }],
  dmNo: [{ required: true, message: '请输入 DM 工号', trigger: 'blur' }],
  level: [{ required: true, message: '请选择等级', trigger: 'change' }]
}

function openForm(record?: DmItem): void {
  if (record) {
    Object.assign(form, { ...record })
    genres.value = genreList(record.goodGenres)
  } else {
    Object.assign(form, {
      id: undefined,
      stageName: '',
      dmNo: '',
      level: 'JUNIOR',
      workStatus: 'ON_DUTY',
      phone: '',
      sessionPrice: 160,
      restMinutes: 30,
      entryDate: undefined,
      goodGenres: [],
      intro: '',
      username: '',
      password: '123456'
    })
    genres.value = []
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
  // 后端 DmSaveDTO.goodGenres 是 List<String>，必须传数组
  const payload = { ...form, goodGenres: genres.value }
  try {
    if (form.id) {
      await updateDm(form.id, payload)
      toast.success('保存成功')
    } else {
      await createDm(payload)
      toast.success('新增成功')
    }
    formOpen.value = false
    await load()
  } catch {
    /* 拦截器已提示 */
  } finally {
    submitting.value = false
  }
}

/* ---------------- 详情 ---------------- */
const detailOpen = ref(false)
const detailLoading = ref(false)
const detailError = ref('')
const detail = ref<DmItem | null>(null)
const detailId = ref<number | undefined>(undefined)

async function loadDetail(id?: number): Promise<void> {
  if (!id) return
  detailLoading.value = true
  detailError.value = ''
  try {
    detail.value = await getDm(id)
  } catch (e) {
    detail.value = null
    detailError.value = (e as Error).message || 'DM 详情加载失败'
  } finally {
    detailLoading.value = false
  }
}

function openDetail(record: DmItem): void {
  detailId.value = record.id
  detailOpen.value = true
  void loadDetail(record.id)
}
</script>

<template>
  <div class="page dm-page">
    <PageHeader
      title="DM 档案"
      sub-title="DM 等级、擅长题材、带本数据与账号管理"
      :breadcrumb="['门店运营', 'DM 管理']"
    >
      <template #extra>
        <a-segmented
          v-model:value="viewMode"
          :options="[
            { label: '卡片', value: 'card' },
            { label: '表格', value: 'table' }
          ]"
        />
        <a-button v-perm="'dm:create'" type="primary" @click="openForm()">
          <template #icon><PlusOutlined /></template>
          新增 DM
        </a-button>
      </template>
    </PageHeader>

    <!-- 筛选：一行四项 + 右对齐操作 -->
    <section class="dm-filter">
      <div class="dm-filter__fields">
        <label class="dm-filter__field">
          <span class="dm-filter__label">关键字</span>
          <a-input
            v-model:value="filters.keyword"
            placeholder="艺名 / 工号 / 手机号"
            allow-clear
            @press-enter="search"
          />
        </label>
        <label class="dm-filter__field">
          <span class="dm-filter__label">等级</span>
          <a-select
            v-model:value="filters.level"
            placeholder="全部等级"
            allow-clear
            :options="levelOptions"
          />
        </label>
        <label class="dm-filter__field">
          <span class="dm-filter__label">在岗状态</span>
          <a-select
            v-model:value="filters.workStatus"
            placeholder="全部状态"
            allow-clear
            :options="workStatusOptions"
          />
        </label>
        <label class="dm-filter__field">
          <span class="dm-filter__label">擅长题材</span>
          <a-select
            v-model:value="filters.genre"
            placeholder="全部题材"
            allow-clear
            show-search
            :options="genreOptions"
          />
        </label>
      </div>

      <div class="dm-filter__actions">
        <a-button v-if="hasFilter" type="text" @click="reset">重置</a-button>
        <a-button type="primary" :loading="loading" @click="search">查询</a-button>
      </div>
    </section>

    <!-- 错误态 -->
    <ErrorState v-if="errorMsg" :message="errorMsg" :loading="loading" @retry="load" />

    <template v-else>
      <!-- ============ 卡片视图 ============ -->
      <div v-if="viewMode === 'card'">
        <div v-if="loading && !rows.length" class="dm-grid">
          <div v-for="n in 4" :key="n" class="dm-card dm-card--skeleton">
            <a-skeleton avatar active :paragraph="{ rows: 3 }" />
          </div>
        </div>

        <EmptyState
          v-else-if="!rows.length"
          title="没有符合条件的 DM"
          description="换个筛选条件，或新增一位 DM"
        />

        <div v-else class="dm-grid">
          <article v-for="item in rows" :key="item.id" class="dm-card">
            <header class="dm-card__head">
              <UserAvatar :name="item.stageName" :seed="item.id" :src="item.avatar" :size="44" />

              <div class="dm-card__id">
                <h3 class="dm-card__name">{{ item.stageName }}</h3>
                <p class="dm-card__no num">{{ item.dmNo }}</p>
              </div>

              <a-dropdown trigger="click" placement="bottomRight">
                <button class="dm-card__more" type="button" aria-label="更多操作">
                  <MoreOutlined />
                </button>
                <template #overlay>
                  <a-menu>
                    <a-menu-item v-perm="'dm:update'" @click="openForm(item)">编辑资料</a-menu-item>
                    <a-menu-item @click="openDetail(item)">查看详情</a-menu-item>
                    <a-menu-divider />
                    <a-menu-item :danger="item.workStatus !== 'OFF_DUTY'" @click="onToggleDuty(item)">
                      {{ item.workStatus === 'OFF_DUTY' ? '恢复在岗' : '停用该 DM' }}
                    </a-menu-item>
                  </a-menu>
                </template>
              </a-dropdown>
            </header>

            <div class="dm-card__badges">
              <span class="lvl" :class="`lvl--${levelTone(item.level)}`">
                {{ levelText(item.level) }}
              </span>
              <span class="duty" :class="`duty--${workTone(item.workStatus)}`">
                <i class="duty__dot" />
                {{ workText(item.workStatus) }}
              </span>
              <span
                v-for="genre in genreList(item.goodGenres).slice(0, 2)"
                :key="genre"
                class="dm-card__genre"
              >
                {{ categoryText(genre) }}
              </span>
              <span v-if="genreList(item.goodGenres).length > 2" class="dm-card__genre dm-card__genre--rest">
                +{{ genreList(item.goodGenres).length - 2 }}
              </span>
            </div>

            <!-- 四列等宽数据 -->
            <dl class="dm-card__stats">
              <div>
                <dt>评分</dt>
                <dd class="num">{{ ratingNum(item.rating) }}</dd>
              </div>
              <div>
                <dt>好评率</dt>
                <dd class="num">{{ rateNum(item.goodRate) }}<i>%</i></dd>
              </div>
              <div>
                <dt>累计场次</dt>
                <dd class="num">{{ item.totalSessions ?? 0 }}</dd>
              </div>
              <div>
                <dt>服务人次</dt>
                <dd class="num">{{ item.totalPlayers ?? 0 }}</dd>
              </div>
            </dl>

            <footer class="dm-card__foot">
              <span class="dm-card__price">
                单场 <MoneyText :value="item.sessionPrice" />
              </span>
              <button class="dm-card__link" type="button" @click="openDetail(item)">查看带本明细</button>
            </footer>
          </article>
        </div>

        <!-- 分页：右下角显示总数 -->
        <div v-if="rows.length" class="dm-pager">
          <span class="dm-pager__total">共 <b class="num">{{ total }}</b> 位 DM</span>
          <a-pagination
            :current="page"
            :page-size="size"
            :total="total"
            :show-size-changer="true"
            :page-size-options="['12', '24', '48']"
            size="small"
            @change="(p: number) => changePage(p)"
            @show-size-change="(_p: number, s: number) => changePage(1, s)"
          />
        </div>
      </div>

      <!-- ============ 表格视图 ============ -->
      <DataTable
        v-else
        :columns="columns"
        :data-source="rows"
        :loading="loading"
        :total="total"
        :page="page"
        :page-size="size"
        :scroll-x="1340"
        export-name="DM 档案"
        :show-column-setting="false"
        @update:page="(v) => changePage(v)"
        @update:page-size="(v) => changePage(1, v)"
        @change="handleTableChange"
        @retry="load"
      >
        <template #toolbar>
          <span class="dm-toolbar__count">共 <b class="num">{{ total }}</b> 位 DM</span>
        </template>

        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'stageName'">
            <div class="dm-cell-name">
              <UserAvatar :name="record.stageName" :seed="record.id" :src="record.avatar" :size="26" />
              <span>{{ record.stageName }}</span>
            </div>
          </template>
          <template v-else-if="column.key === 'level'">
            <span class="lvl" :class="`lvl--${levelTone(record.level)}`">{{ levelText(record.level) }}</span>
          </template>
          <template v-else-if="column.key === 'goodGenres'">
            <span class="dm-cell-genres">{{ genreList(record.goodGenres).map(categoryText).join(' / ') || '—' }}</span>
          </template>
          <template v-else-if="column.key === 'workStatus'">
            <span class="duty" :class="`duty--${workTone(record.workStatus)}`">
              <i class="duty__dot" />
              {{ workText(record.workStatus) }}
            </span>
          </template>
          <template v-else-if="column.key === 'sessionPrice'">
            <MoneyText :value="record.sessionPrice" />
          </template>
          <template v-else-if="column.key === 'action'">
            <div class="dm-cell-actions">
              <a-button v-perm="'dm:update'" type="link" size="small" @click="openForm(record)">编辑</a-button>
              <a-button type="link" size="small" @click="openDetail(record)">详情</a-button>
            </div>
          </template>
        </template>
      </DataTable>
    </template>

    <!-- ============ 新增 / 编辑 ============ -->
    <a-modal
      v-model:open="formOpen"
      :title="form.id ? '编辑 DM' : '新增 DM'"
      :width="680"
      :confirm-loading="submitting"
      @ok="onSubmit"
    >
      <a-form ref="formRef" :model="form" :rules="rules" layout="vertical">
        <a-row :gutter="16">
          <a-col :span="12">
            <a-form-item label="艺名" name="stageName">
              <a-input v-model:value="form.stageName" placeholder="对外展示名称" allow-clear />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="DM 工号" name="dmNo">
              <a-input v-model:value="form.dmNo" placeholder="如 DM005" allow-clear />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="等级" name="level">
              <a-select v-model:value="form.level" :options="levelOptions" />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="在岗状态" name="workStatus">
              <a-select v-model:value="form.workStatus" :options="workStatusOptions" />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="手机号" name="phone">
              <a-input v-model:value="form.phone" placeholder="联系电话" allow-clear />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="单场带本费（元）" name="sessionPrice">
              <a-input-number v-model:value="form.sessionPrice" :min="0" :precision="2" style="width: 100%" />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="场间休息（分钟）" name="restMinutes">
              <a-input-number v-model:value="form.restMinutes" :min="0" style="width: 100%" />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="入职日期" name="entryDate">
              <a-date-picker v-model:value="form.entryDate" value-format="YYYY-MM-DD" style="width: 100%" />
            </a-form-item>
          </a-col>
          <a-col :span="24">
            <a-form-item label="擅长题材" name="goodGenres">
              <a-select v-model:value="genres" mode="multiple" placeholder="可多选" :options="genreOptions" />
            </a-form-item>
          </a-col>
          <a-col v-if="!form.id" :span="12">
            <a-form-item label="登录账号" name="username">
              <a-input v-model:value="form.username" placeholder="同时创建系统账号" allow-clear />
            </a-form-item>
          </a-col>
          <a-col v-if="!form.id" :span="12">
            <a-form-item label="初始密码" name="password">
              <a-input-password v-model:value="form.password" placeholder="默认 123456" />
            </a-form-item>
          </a-col>
          <a-col :span="24">
            <a-form-item label="简介" name="intro">
              <a-textarea v-model:value="form.intro" :rows="3" placeholder="带本风格、经验等" />
            </a-form-item>
          </a-col>
        </a-row>
      </a-form>
    </a-modal>

    <!-- ============ 详情 ============ -->
    <a-drawer v-model:open="detailOpen" title="DM 详情" :width="560" destroy-on-close>
      <a-skeleton v-if="detailLoading" active :paragraph="{ rows: 8 }" />
      <ErrorState v-else-if="detailError" :message="detailError" @retry="() => loadDetail(detailId)" />
      <template v-else-if="detail">
        <div class="dm-detail-head">
          <UserAvatar :name="detail.stageName" :seed="detail.id" :src="detail.avatar" :size="56" />
          <div>
            <h3 class="dm-detail-head__name">{{ detail.stageName }}</h3>
            <p class="dm-detail-head__no num">{{ detail.dmNo }} · {{ levelText(detail.level) }}</p>
          </div>
        </div>
        <a-descriptions :column="2" size="small" bordered>
          <a-descriptions-item label="状态">
            <span class="duty" :class="`duty--${workTone(detail.workStatus)}`">
              <i class="duty__dot" />
              {{ workText(detail.workStatus) }}
            </span>
          </a-descriptions-item>
          <a-descriptions-item label="手机号">
            <span class="num">{{ detail.phone || '—' }}</span>
          </a-descriptions-item>
          <a-descriptions-item label="单场费">
            <MoneyText :value="detail.sessionPrice" />
          </a-descriptions-item>
          <a-descriptions-item label="评分">
            <span class="num">{{ ratingNum(detail.rating) }}（{{ detail.ratingCount }} 次）</span>
          </a-descriptions-item>
          <a-descriptions-item label="好评率">
            <span class="num">{{ rateNum(detail.goodRate) }}%</span>
          </a-descriptions-item>
          <a-descriptions-item label="累计场次">
            <span class="num">{{ detail.totalSessions }}</span>
          </a-descriptions-item>
          <a-descriptions-item label="服务人次">
            <span class="num">{{ detail.totalPlayers }}</span>
          </a-descriptions-item>
          <a-descriptions-item label="场间休息">
            <span class="num">{{ detail.restMinutes }} 分钟</span>
          </a-descriptions-item>
          <a-descriptions-item label="擅长题材" :span="2">
            {{ genreList(detail.goodGenres).map(categoryText).join('、') || '—' }}
          </a-descriptions-item>
          <a-descriptions-item label="简介" :span="2">{{ detail.intro || '—' }}</a-descriptions-item>
        </a-descriptions>
      </template>
      <EmptyState v-else title="暂无 DM 数据" />
    </a-drawer>
  </div>
</template>

<style scoped>
.dm-page {
  gap: var(--sp-4);
}

/* ==================== 筛选面板 ==================== */
.dm-filter {
  display: flex;
  align-items: flex-end;
  gap: var(--sp-3);
  padding: var(--sp-4);
  background: var(--c-bg-elevated);
  border: 1px solid var(--c-border);
  border-radius: var(--r-md);
}

.dm-filter__fields {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--sp-3);
  flex: 1;
  min-width: 0;
}

.dm-filter__field {
  display: flex;
  flex-direction: column;
  gap: 6px;
  min-width: 0;
}

.dm-filter__label {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.dm-filter__actions {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
  flex-shrink: 0;
}

/* ==================== 卡片网格 ==================== */
.dm-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: var(--sp-4);
}

.dm-card {
  display: flex;
  flex-direction: column;
  gap: var(--sp-3);
  padding: var(--sp-4);
  background: var(--c-bg-elevated);
  border: 1px solid var(--c-border);
  border-radius: var(--r-md);
  box-shadow: var(--sh-1);
  transition:
    box-shadow var(--d-fast) var(--ease-out),
    border-color var(--d-fast) var(--ease-out);
}

.dm-card:hover {
  border-color: var(--c-border-hover);
  box-shadow: var(--sh-2);
}

.dm-card--skeleton {
  min-height: 200px;
}

.dm-card__head {
  display: flex;
  align-items: center;
  gap: var(--sp-3);
}

.dm-card__id {
  flex: 1;
  min-width: 0;
}

.dm-card__name {
  margin: 0;
  font-size: var(--fs-md);
  font-weight: var(--fw-semibold);
  color: var(--c-text-primary);
  line-height: 1.3;
}

.dm-card__no {
  margin: 2px 0 0;
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.dm-card__more {
  flex-shrink: 0;
  width: 28px;
  height: 28px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border: none;
  border-radius: var(--r-sm);
  background: transparent;
  color: var(--c-text-tertiary);
  cursor: pointer;
  transition: background var(--d-fast) var(--ease-out);
}

.dm-card__more:hover {
  background: var(--c-bg-sunken);
  color: var(--c-text-primary);
}

/* ==================== 徽章 ==================== */
.dm-card__badges {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
}

/* 等级徽章：统一形状，靠色阶区分权重 */
.lvl {
  display: inline-flex;
  align-items: center;
  padding: 1px 8px;
  border-radius: var(--r-tag);
  font-size: var(--fs-xs);
  font-weight: var(--fw-medium);
  line-height: 1.7;
  border: 1px solid transparent;
  white-space: nowrap;
}

.lvl--gold {
  color: #8a6100;
  background: #fdf6e3;
  border-color: #f0dfae;
}

.lvl--brand {
  color: #5744c9;
  background: var(--c-brand-soft);
  border-color: var(--c-brand-border);
}

.lvl--info {
  color: #1f5fd0;
  background: var(--c-info-soft);
  border-color: #cfe0fb;
}

.lvl--tertiary {
  color: var(--c-text-secondary);
  background: var(--c-bg-sunken);
  border-color: var(--c-border);
}

/* 在岗状态：圆点 + 文字，双通道 */
.duty {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: var(--fs-xs);
  color: var(--c-text-secondary);
  white-space: nowrap;
}

.duty__dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: currentColor;
}

.duty--success {
  color: var(--c-success);
}

.duty--warning {
  color: var(--c-warning);
}

.duty--tertiary {
  color: var(--c-text-tertiary);
}

.dm-card__genre {
  padding: 1px 7px;
  border-radius: var(--r-tag);
  font-size: var(--fs-xs);
  color: var(--c-text-secondary);
  background: var(--c-bg-sunken);
  white-space: nowrap;
}

.dm-card__genre--rest {
  color: var(--c-text-tertiary);
  background: transparent;
  border: 1px dashed var(--c-border-strong);
}

/* ==================== 四列数据 ==================== */
.dm-card__stats {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--sp-2);
  margin: 0;
  padding: var(--sp-3) 0;
  border-top: 1px solid var(--c-border);
  border-bottom: 1px solid var(--c-border);
}

.dm-card__stats > div {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
}

.dm-card__stats dt {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.dm-card__stats dd {
  margin: 0;
  font-size: var(--fs-md);
  font-weight: var(--fw-semibold);
  color: var(--c-text-primary);
  font-variant-numeric: tabular-nums;
  font-feature-settings: "tnum";
}

.dm-card__stats dd i {
  margin-left: 1px;
  font-size: var(--fs-xs);
  font-style: normal;
  font-weight: var(--fw-normal);
  color: var(--c-text-tertiary);
}

.dm-card__foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-2);
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.dm-card__price {
  display: inline-flex;
  align-items: center;
  gap: 3px;
}

.dm-card__link {
  border: none;
  background: transparent;
  padding: 0;
  color: var(--c-brand);
  font-size: var(--fs-xs);
  cursor: pointer;
}

.dm-card__link:hover {
  color: var(--c-brand-hover);
}

/* ==================== 分页 ==================== */
.dm-pager {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: var(--sp-3);
  margin-top: var(--sp-4);
}

.dm-pager__total {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.dm-pager__total b {
  color: var(--c-text-primary);
  font-weight: var(--fw-semibold);
}

/* ==================== 表格单元格 ==================== */
.dm-toolbar__count {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.dm-toolbar__count b {
  color: var(--c-text-primary);
}

.dm-cell-name {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
}

.dm-cell-genres {
  font-size: var(--fs-xs);
  color: var(--c-text-secondary);
}

.dm-cell-actions {
  display: flex;
  align-items: center;
  gap: 2px;
}

/* ==================== 详情头部 ==================== */
.dm-detail-head {
  display: flex;
  align-items: center;
  gap: var(--sp-3);
  margin-bottom: var(--sp-4);
}

.dm-detail-head__name {
  margin: 0;
  font-size: var(--fs-lg);
  font-weight: var(--fw-semibold);
}

.dm-detail-head__no {
  margin: 2px 0 0;
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

/* 仅在内容区确实放不下时才折行（1366 下 4 列仍可容纳） */
@media (max-width: 1100px) {
  .dm-filter {
    flex-wrap: wrap;
  }

  .dm-filter__fields {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .dm-filter__actions {
    width: 100%;
    justify-content: flex-end;
  }
}
</style>
