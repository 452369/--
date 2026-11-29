<!-- 发布拼车帖：标题/内容/剧本/日期/时段/缺人数/联系方式 -->
<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { carpoolApi, groupApi, scriptApi } from '@/api'
import type { GroupSlotVO, ScriptQuery, ScriptVO } from '@/api/types'
import { nextDays } from '@/utils/format'
import { asList } from '@/utils/normalize'
import { toastError, toastSuccess } from '@/utils/toast'

const router = useRouter()

const days = nextDays(14)
const form = ref({
  title: '',
  content: '',
  scriptId: 0,
  playDate: days[0].date,
  timeSlotId: 0,
  needPlayers: 2,
  contact: '',
})
const submitting = ref(false)
const script = ref<ScriptVO | null>(null)
const slots = ref<GroupSlotVO[]>([])
const slotsLoading = ref(false)

const showPicker = ref(false)
const pickerKeyword = ref('')
const pickerList = ref<ScriptVO[]>([])
const pickerLoading = ref(false)

const titleError = computed(() => (form.value.title.trim().length < 4 ? '标题至少 4 个字' : ''))
const contentError = computed(() => (form.value.content.trim().length < 5 ? '请填写更详细的内容' : ''))
const contactError = computed(() => (form.value.contact.trim().length < 2 ? '请填写联系方式（微信/手机号）' : ''))
const canSubmit = computed(
  () => !titleError.value && !contentError.value && !contactError.value && !submitting.value,
)

async function loadSlots(): Promise<void> {
  if (!form.value.scriptId) return
  slotsLoading.value = true
  try {
    const data = await groupApi.slots({ scriptId: form.value.scriptId, date: form.value.playDate })
    slots.value = asList<GroupSlotVO>(data)
    form.value.timeSlotId = Number(slots.value[0]?.timeSlotId ?? slots.value[0]?.id ?? 0)
  } catch {
    slots.value = []
  } finally {
    slotsLoading.value = false
  }
}

async function searchScripts(): Promise<void> {
  pickerLoading.value = true
  try {
    const data = await scriptApi.page({
      page: 1,
      size: 50,
      keyword: pickerKeyword.value.trim(),
      status: 'ON_SHELF',
    } as ScriptQuery)
    pickerList.value = data?.records ?? asList<ScriptVO>(data)
  } catch {
    pickerList.value = []
  } finally {
    pickerLoading.value = false
  }
}

async function openPicker(): Promise<void> {
  showPicker.value = true
  await searchScripts()
}

function pickScript(item: ScriptVO): void {
  script.value = item
  form.value.scriptId = item.id
  if (!form.value.title) form.value.title = '【拼车】' + item.name + ' ' + days[0].day + ' 缺人'
  showPicker.value = false
  void loadSlots()
}

async function onSubmit(): Promise<void> {
  if (!canSubmit.value) {
    toastError(titleError.value || contentError.value || contactError.value)
    return
  }
  if (!form.value.scriptId) {
    toastError('请选择剧本')
    return
  }
  submitting.value = true
  try {
    const created = await carpoolApi.create({
      title: form.value.title.trim(),
      content: form.value.content.trim(),
      scriptId: form.value.scriptId,
      playDate: form.value.playDate,
      timeSlotId: form.value.timeSlotId || null,
      needPlayers: form.value.needPlayers,
      contact: form.value.contact.trim(),
    })
    toastSuccess('发布成功，等待同好回复')
    const id = created?.id
    if (id) await router.replace({ name: 'community-detail', params: { id: String(id) } })
    else await router.replace({ name: 'community' })
  } finally {
    submitting.value = false
  }
}

watch(
  () => form.value.playDate,
  () => {
    void loadSlots()
  },
)

onMounted(() => {
  void openPicker()
})
</script>

<template>
  <div class="carpool-create page page--actionbar">
    <NavBar title="发布拼车" />

    <div class="carpool-create__body">
      <section class="card stack">
        <van-field
          v-model="form.title"
          label="标题"
          placeholder="例如：【拼车】年轮 10/20 晚场 缺 2 人"
          maxlength="40"
          show-word-limit
          :error="Boolean(titleError && form.title)"
          :error-message="form.title ? titleError : ''"
        />
        <van-field
          v-model="form.content"
          rows="4"
          autosize
          label="内容"
          type="textarea"
          maxlength="300"
          show-word-limit
          placeholder="介绍一下同行伙伴、氛围偏好、是否需要新手友好..."
          :error="Boolean(contentError && form.content)"
          :error-message="form.content ? contentError : ''"
        />
      </section>

      <section class="card stack">
        <div class="row--between">
          <span class="carpool-create__label">剧本</span>
          <button class="carpool-create__picker" type="button" @click="openPicker">
            {{ script ? script.name : '选择剧本' }}
            <van-icon name="arrow" size="12" />
          </button>
        </div>

        <div class="carpool-create__label-row">开局日期</div>
        <div class="carpool-create__days">
          <button
            v-for="item in days"
            :key="item.date"
            class="day-item"
            :class="{ 'is-active': form.playDate === item.date }"
            type="button"
            @click="form.playDate = item.date"
          >
            <span class="day-item__label">{{ item.label }}</span>
            <span class="day-item__date num">{{ item.day }}</span>
          </button>
        </div>

        <div class="carpool-create__label-row">时段</div>
        <div v-if="slotsLoading" class="carpool-create__hint">加载中...</div>
        <div v-else-if="!slots.length" class="carpool-create__hint">暂无可用时段，可稍后再选</div>
        <div v-else class="carpool-create__slots">
          <button
            v-for="slot in slots"
            :key="String(slot.timeSlotId ?? slot.name)"
            class="slot-item"
            :class="{ 'is-active': form.timeSlotId === Number(slot.timeSlotId ?? slot.id) }"
            type="button"
            @click="form.timeSlotId = Number(slot.timeSlotId ?? slot.id)"
          >
            {{ slot.timeSlotName || slot.name }}
          </button>
        </div>

        <div class="row--between">
          <span class="carpool-create__label">还缺人数</span>
          <van-stepper v-model="form.needPlayers" :min="1" :max="10" integer button-size="26px" />
        </div>

        <van-field
          v-model="form.contact"
          label="联系方式"
          placeholder="微信号 / 手机号，仅同行可见"
          :error="Boolean(contactError && form.contact)"
          :error-message="form.contact ? contactError : ''"
        />
      </section>

      <p class="carpool-create__notice">
        文明拼车：请勿发布与剧本杀无关的内容，谢绝剧透，违规帖子将被下架。
      </p>
    </div>

    <div class="action-bar">
      <van-button round type="primary" block :disabled="!canSubmit" :loading="submitting" @click="onSubmit">
        发布拼车帖
      </van-button>
    </div>

    <van-popup v-model:show="showPicker" position="bottom" round :style="{ height: '72%' }">
      <div class="picker">
        <h3 class="picker__title serif">选择剧本</h3>
        <van-search v-model="pickerKeyword" placeholder="搜索剧本" shape="round" @search="searchScripts" />
        <div class="picker__list">
          <SkeletonList v-if="pickerLoading" :count="3" variant="row" />
          <EmptyState v-else-if="!pickerList.length" compact description="没有找到剧本" />
          <button
            v-for="item in pickerList"
            v-else
            :key="item.id"
            class="picker__item"
            :class="{ 'is-active': form.scriptId === item.id }"
            type="button"
            @click="pickScript(item)"
          >
            <CoverPlaceholder :name="item.name" :src="item.cover" :width="40" :height="52" />
            <div class="picker__item-main">
              <p class="picker__item-name ellipsis">{{ item.name }}</p>
              <p class="picker__item-meta">{{ item.category }} · {{ item.minPlayers }}-{{ item.maxPlayers }} 人</p>
            </div>
          </button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<style scoped>
.carpool-create__body {
  padding: var(--sp-4) var(--page-x) 0;
  display: flex;
  flex-direction: column;
  gap: var(--sp-3);
}

.carpool-create__label {
  font-size: var(--fs-base);
  color: var(--c-text-primary);
}

.carpool-create__label-row {
  font-size: var(--fs-sm);
  color: var(--c-text-secondary);
}

.carpool-create__picker {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  border: none;
  background: transparent;
  color: var(--c-brand-hover);
  font-size: var(--fs-sm);
  cursor: pointer;
}

.carpool-create__days {
  display: flex;
  gap: var(--sp-2);
  overflow-x: auto;
  padding-bottom: var(--sp-1);
}

.carpool-create__days::-webkit-scrollbar {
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

.carpool-create__slots {
  display: flex;
  flex-wrap: wrap;
  gap: var(--sp-2);
}

.slot-item {
  padding: 5px 12px;
  border-radius: var(--r-full);
  border: 1px solid var(--c-border);
  background: var(--c-w-a05);
  color: var(--c-text-secondary);
  font-size: var(--fs-xs);
  cursor: pointer;
}

.slot-item.is-active {
  border-color: var(--c-brand-a55);
  background: var(--c-brand-soft);
  color: var(--c-brand-hover);
}

.carpool-create__hint {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.carpool-create__notice {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
  line-height: 1.6;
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
</style>
