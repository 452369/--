<!-- 发起拼局：选剧本 -> 选日期 -> 拉取可用时段 -> 确认人数（校验人数范围）-> 提交 -->
<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { groupApi, scriptApi } from '@/api'
import type { GroupSlotVO, ScriptQuery, ScriptVO } from '@/api/types'
import { useGroupStore } from '@/stores/group'
import { formatMoney, nextDays, toNum } from '@/utils/format'
import { asList } from '@/utils/normalize'
import { toastError, toastSuccess } from '@/utils/toast'

const route = useRoute()
const router = useRouter()
const groupStore = useGroupStore()

const days = nextDays(14)
const scriptId = ref<number>(Number(route.query.scriptId ?? 0) || 0)
const groupDate = ref<string>(String(route.query.date ?? days[0].date))
const timeSlotId = ref<number>(Number(route.query.timeSlotId ?? 0) || 0)
const needPlayers = ref<number>(6)
const remark = ref('')
const script = ref<ScriptVO | null>(null)
const scriptLoading = ref(false)

/** 剧本选择弹窗 */
const showPicker = ref(false)
const pickerKeyword = ref('')
const pickerList = ref<ScriptVO[]>([])
const pickerLoading = ref(false)

const minPlayers = computed(() => toNum(script.value?.minPlayers, 4))
const maxPlayers = computed(() => toNum(script.value?.maxPlayers, 8))
const pricePerPerson = computed(() => toNum(script.value?.price))
const totalAmount = computed(() => pricePerPerson.value * needPlayers.value)

const slots = computed(() => groupStore.slots)
const selectedSlot = computed(() => slots.value.find((item) => Number(item.timeSlotId ?? item.id) === timeSlotId.value) ?? null)

/** 人数范围校验 */
const playerError = computed(() => {
  if (!script.value) return ''
  if (needPlayers.value < minPlayers.value) return `该剧本最少 ${minPlayers.value} 人开局`
  if (needPlayers.value > maxPlayers.value) return `该剧本最多 ${maxPlayers.value} 人`
  return ''
})

const canSubmit = computed(
  () => Boolean(script.value) && Boolean(timeSlotId.value) && !playerError.value && !groupStore.submitting,
)

/** 加载剧本详情（人数范围 + 单价） */
async function loadScript(id: number): Promise<void> {
  if (!id) return
  scriptLoading.value = true
  try {
    const data = await scriptApi.detail(id)
    script.value = data
    const max = toNum(data.maxPlayers, 6)
    const min = toNum(data.minPlayers, 4)
    needPlayers.value = Math.min(Math.max(needPlayers.value, min), max) || max
  } catch {
    script.value = null
  } finally {
    scriptLoading.value = false
  }
}

/** 拉取可用时段（按剧本时长与已有拼局计算） */
async function loadSlots(): Promise<void> {
  if (!scriptId.value || !groupDate.value) return
  try {
    const list = await groupStore.fetchSlots(scriptId.value, groupDate.value)
    // 若 query 指定的时段不可用，则清空选择
    if (timeSlotId.value && !list.some((item) => Number(item.timeSlotId ?? item.id) === timeSlotId.value)) {
      timeSlotId.value = 0
    }
    if (!timeSlotId.value) {
      const first = list.find((item) => item.available !== false)
      if (first) timeSlotId.value = Number(first.timeSlotId ?? first.id)
    }
  } catch {
    timeSlotId.value = 0
  }
}

/** 剧本选择弹窗：轻量分页（取前 50 条 + 关键词） */
async function openPicker(): Promise<void> {
  showPicker.value = true
  await searchScripts()
}

async function searchScripts(): Promise<void> {
  pickerLoading.value = true
  try {
    const data = await scriptApi.page({
      page: 1,
      size: 50,
      keyword: pickerKeyword.value.trim(),
      status: 'ON_SHELF',
      sortBy: 'heat',
      sortOrder: 'desc',
    } as ScriptQuery)
    pickerList.value = data?.records ?? asList<ScriptVO>(data)
  } catch {
    pickerList.value = []
  } finally {
    pickerLoading.value = false
  }
}

function pickScript(item: ScriptVO): void {
  scriptId.value = item.id
  showPicker.value = false
  void loadScript(item.id)
}

function pickDate(date: string): void {
  groupDate.value = date
}

async function onSubmit(): Promise<void> {
  if (!script.value) {
    toastError('请先选择剧本')
    return
  }
  if (!timeSlotId.value) {
    toastError('请选择可预约时段')
    return
  }
  if (playerError.value) {
    toastError(playerError.value)
    return
  }
  try {
    const created = await groupStore.createGroup({
      scriptId: scriptId.value,
      groupDate: groupDate.value,
      timeSlotId: timeSlotId.value,
      // 后端 GroupCreateDTO 的字段是 players，写成 needPlayers 会被 Jackson 丢弃
      players: needPlayers.value,
      remark: remark.value.trim() || undefined,
      autoFullCar: true,
    })
    toastSuccess('拼局已创建，先完成支付锁定名额')
    const id = created?.id
    const orderId = (created as { myOrderId?: number | null } | null)?.myOrderId
    if (orderId) {
      // 报名即下单：创建后直接进收银台，避免订单烂在列表里
      await router.replace({ name: 'order-pay', params: { id: String(orderId) } })
    } else if (id) {
      await router.replace({ name: 'group-detail', params: { id: String(id) } })
    } else {
      await router.replace({ name: 'groups' })
    }
  } catch {
    /* 错误提示已由 axios 统一处理 */
  }
}

watch(groupDate, () => {
  void loadSlots()
})

onMounted(async () => {
  if (scriptId.value) {
    await loadScript(scriptId.value)
    await loadSlots()
  } else {
    void openPicker()
  }
})
</script>

<template>
  <div class="create page page--actionbar">
    <NavBar title="发起拼局" />

    <div class="create__body">
      <!-- Step 1 选剧本 -->
      <section class="create__step card">
        <header class="create__step-head">
          <span class="create__step-no">1</span>
          <h2 class="create__step-title serif">选择剧本</h2>
        </header>

        <SkeletonList v-if="scriptLoading" :count="1" variant="row" />
        <div v-else-if="script" class="create__script" @click="openPicker">
          <CoverPlaceholder :name="script.name" :src="script.cover" :width="62" :height="82" />
          <div class="create__script-main">
            <p class="create__script-name serif">{{ script.name }}</p>
            <p class="create__script-meta">
              {{ script.category }} · {{ minPlayers }}-{{ maxPlayers }} 人 · {{ Math.round(toNum(script.durationMinutes) / 60) }} 小时
            </p>
            <PriceText :value="script.price" unit="/人" size="sm" :show-original="false" />
          </div>
          <span class="create__change">更换</span>
        </div>
        <van-button v-else block round plain @click="openPicker">选择剧本</van-button>
      </section>

      <!-- Step 2 选日期 -->
      <section class="create__step card">
        <header class="create__step-head">
          <span class="create__step-no">2</span>
          <h2 class="create__step-title serif">选择日期</h2>
        </header>
        <div class="create__days">
          <button
            v-for="item in days"
            :key="item.date"
            class="day-item"
            :class="{ 'is-active': groupDate === item.date }"
            type="button"
            @click="pickDate(item.date)"
          >
            <span class="day-item__label">{{ item.label }}</span>
            <span class="day-item__date num">{{ item.day }}</span>
          </button>
        </div>
      </section>

      <!-- Step 3 选时段 -->
      <section class="create__step card">
        <header class="create__step-head">
          <span class="create__step-no">3</span>
          <h2 class="create__step-title serif">选择时段</h2>
          <span v-if="groupStore.slotsLoading" class="create__step-tip">加载中...</span>
        </header>

        <div v-if="!scriptId" class="create__hint">请先选择剧本</div>
        <SkeletonList v-else-if="groupStore.slotsLoading" :count="1" variant="row" />
        <EmptyState v-else-if="!slots.length" compact description="该日期暂无可约时段" tip="换一天试试看" />
        <div v-else class="create__slots">
          <button
            v-for="slot in slots"
            :key="String(slot.timeSlotId ?? slot.name)"
            class="slot-item"
            :class="{
              'is-active': timeSlotId === Number(slot.timeSlotId ?? slot.id),
              'is-disabled': slot.available === false,
            }"
            type="button"
            :disabled="slot.available === false"
            @click="timeSlotId = Number(slot.timeSlotId ?? slot.id)"
          >
            <span class="slot-item__name">{{ slot.timeSlotName || slot.name || '时段' }}</span>
            <span class="slot-item__time num">
              {{ (slot.startTime || '').slice(11, 16) || '--:--' }}-{{ (slot.endTime || '').slice(11, 16) || '--:--' }}
            </span>
            <span v-if="slot.available === false" class="slot-item__badge">已占用</span>
            <span v-else-if="slot.remaining !== undefined" class="slot-item__badge is-ok">余 {{ slot.remaining }}</span>
          </button>
        </div>
      </section>

      <!-- Step 4 人数与备注 -->
      <section class="create__step card">
        <header class="create__step-head">
          <span class="create__step-no">4</span>
          <h2 class="create__step-title serif">确认人数</h2>
        </header>

        <div class="create__players">
          <div>
            <p class="create__players-label">目标人数</p>
            <p class="create__players-range">
              该剧本人数范围：{{ minPlayers }} - {{ maxPlayers }} 人
            </p>
          </div>
          <van-stepper
            v-model="needPlayers"
            :min="minPlayers"
            :max="maxPlayers"
            integer
            :long-press="false"
            button-size="26px"
          />
        </div>

        <p v-if="playerError" class="create__error" role="alert">
          <van-icon name="warning-o" size="12" />
          {{ playerError }}
        </p>

        <van-field
          v-model="remark"
          rows="2"
          autosize
          label="备注"
          type="textarea"
          maxlength="80"
          placeholder="例如：新手场，欢迎小白（选填）"
          show-word-limit
          class="create__remark"
        />
      </section>

      <!-- 汇总 -->
      <section class="create__summary card">
        <div class="row--between">
          <span class="text-secondary">剧本</span>
          <span>{{ script?.name || '未选择' }}</span>
        </div>
        <div class="row--between">
          <span class="text-secondary">时间</span>
          <span class="num">{{ groupDate }} {{ selectedSlot ? (selectedSlot.startTime || '').slice(11, 16) : '--:--' }}</span>
        </div>
        <div class="row--between">
          <span class="text-secondary">人数</span>
          <span class="num">{{ needPlayers }} 人</span>
        </div>
        <div class="row--between create__summary-total">
          <span class="text-secondary">预计总额</span>
          <span class="num">{{ formatMoney(totalAmount) }}</span>
        </div>
        <p class="create__summary-tip">
          实际支付金额以结算页为准（会员折扣 / 优惠券 / 积分抵扣）
        </p>
      </section>
    </div>

    <div class="action-bar">
      <div class="create__bar">
        <span class="create__bar-label">预计</span>
        <span class="create__bar-value num">{{ formatMoney(totalAmount) }}</span>
      </div>
      <van-button
        round
        type="primary"
        block
        :disabled="!canSubmit"
        :loading="groupStore.submitting"
        loading-text="创建中..."
        @click="onSubmit"
      >
        立即发起拼局
      </van-button>
    </div>

    <!-- 剧本选择弹窗 -->
    <van-popup v-model:show="showPicker" position="bottom" round :style="{ height: '76%' }">
      <div class="picker">
        <h3 class="picker__title serif">选择剧本</h3>
        <van-search
          v-model="pickerKeyword"
          placeholder="搜索剧本"
          shape="round"
          @search="searchScripts"
          @clear="searchScripts"
        />
        <div class="picker__list">
          <SkeletonList v-if="pickerLoading" :count="3" variant="row" />
          <EmptyState v-else-if="!pickerList.length" compact description="没有找到剧本" />
          <button
            v-for="item in pickerList"
            v-else
            :key="item.id"
            class="picker__item"
            :class="{ 'is-active': scriptId === item.id }"
            type="button"
            @click="pickScript(item)"
          >
            <CoverPlaceholder :name="item.name" :src="item.cover" :width="40" :height="52" />
            <div class="picker__item-main">
              <p class="picker__item-name ellipsis">{{ item.name }}</p>
              <p class="picker__item-meta">
                {{ item.category }} · {{ item.minPlayers }}-{{ item.maxPlayers }} 人
              </p>
            </div>
            <span class="picker__item-price num">{{ formatMoney(item.price) }}</span>
          </button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<style scoped>
.create__body {
  padding: var(--sp-4) var(--page-x) 0;
  display: flex;
  flex-direction: column;
  gap: var(--sp-3);
}

.create__step {
  display: flex;
  flex-direction: column;
  gap: var(--sp-3);
}

.create__step-head {
  display: flex;
  align-items: center;
  gap: var(--sp-2);
}

.create__step-no {
  width: 20px;
  height: 20px;
  border-radius: 50%;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: var(--fs-xs);
  font-weight: var(--fw-bold);
  color: var(--c-text-on-brand);
  background: var(--g-brand);
}

.create__step-title {
  font-size: var(--fs-md);
  font-weight: var(--fw-semibold);
}

.create__step-tip {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.create__script {
  display: flex;
  align-items: center;
  gap: var(--sp-3);
  cursor: pointer;
}

.create__script-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.create__script-name {
  font-size: var(--fs-base);
  font-weight: var(--fw-semibold);
}

.create__script-meta {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.create__change {
  font-size: var(--fs-xs);
  color: var(--c-brand-hover);
  flex-shrink: 0;
}

.create__days {
  display: flex;
  gap: var(--sp-2);
  overflow-x: auto;
  padding-bottom: var(--sp-1);
}

.create__days::-webkit-scrollbar {
  display: none;
}

.day-item {
  flex-shrink: 0;
  min-width: 54px;
  padding: 7px 9px;
  border-radius: var(--r-md);
  border: 1px solid var(--c-border);
  background: var(--c-w-a05);
  color: var(--c-text-secondary);
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
  cursor: pointer;
}

.day-item.is-active {
  border-color: var(--c-brand-a55);
  background: var(--c-brand-soft);
  color: var(--c-brand-hover);
}

.day-item__label {
  font-size: var(--fs-xs);
}

.day-item__date {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.create__hint {
  font-size: var(--fs-sm);
  color: var(--c-text-tertiary);
}

.create__slots {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: var(--sp-2);
}

.slot-item {
  position: relative;
  padding: var(--sp-3);
  border-radius: var(--r-md);
  border: 1px solid var(--c-border);
  background: var(--c-w-a05);
  color: var(--c-text-secondary);
  display: flex;
  flex-direction: column;
  gap: 2px;
  cursor: pointer;
  text-align: left;
}

.slot-item.is-active {
  border-color: var(--c-brand-a55);
  background: var(--c-brand-soft);
  color: var(--c-brand-hover);
}

.slot-item.is-disabled {
  opacity: 0.45;
  cursor: not-allowed;
}

.slot-item__name {
  font-size: var(--fs-sm);
  font-weight: var(--fw-medium);
}

.slot-item__time {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.slot-item__badge {
  position: absolute;
  right: 6px;
  top: 6px;
  font-size: 10px;
  padding: 0 5px;
  border-radius: var(--r-full);
  background: var(--c-warning-soft);
  color: var(--c-warning);
}

.slot-item__badge.is-ok {
  background: var(--c-success-soft);
  color: var(--c-success);
}

.create__players {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-3);
}

.create__players-label {
  font-size: var(--fs-base);
}

.create__players-range {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.create__error {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: var(--fs-xs);
  color: var(--c-danger);
}

.create__remark {
  padding-left: 0;
  padding-right: 0;
}

.create__summary {
  display: flex;
  flex-direction: column;
  gap: var(--sp-2);
  font-size: var(--fs-sm);
}

.create__summary-total {
  padding-top: var(--sp-2);
  border-top: 1px dashed var(--c-border);
  font-size: var(--fs-md);
}

.create__summary-total span:last-child {
  color: var(--c-accent);
  font-weight: var(--fw-bold);
}

.create__summary-tip {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.action-bar {
  justify-content: space-between;
}

.create__bar {
  display: flex;
  flex-direction: column;
  flex-shrink: 0;
}

.create__bar-label {
  font-size: 10px;
  color: var(--c-text-tertiary);
}

.create__bar-value {
  font-size: var(--fs-lg);
  font-weight: var(--fw-bold);
  color: var(--c-accent);
}

.picker {
  height: 100%;
  display: flex;
  flex-direction: column;
  padding: var(--sp-4) var(--page-x) 0;
}

.picker__title {
  font-size: var(--fs-lg);
  font-weight: var(--fw-semibold);
  margin-bottom: var(--sp-2);
}

.picker__list {
  flex: 1;
  overflow-y: auto;
  padding: var(--sp-3) 0 calc(var(--sp-6) + var(--safe-bottom));
  display: flex;
  flex-direction: column;
  gap: var(--sp-2);
}

.picker__item {
  display: flex;
  align-items: center;
  gap: var(--sp-3);
  padding: var(--sp-2);
  border-radius: var(--r-md);
  border: 1px solid var(--c-border);
  background: var(--c-w-a03);
  cursor: pointer;
  text-align: left;
}

.picker__item.is-active {
  border-color: var(--c-brand-a50);
  background: var(--c-brand-soft);
}

.picker__item-main {
  flex: 1;
  min-width: 0;
}

.picker__item-name {
  font-size: var(--fs-base);
  color: var(--c-text-primary);
}

.picker__item-meta {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.picker__item-price {
  font-size: var(--fs-sm);
  color: var(--c-accent);
}
</style>
