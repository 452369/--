<!-- 写评价：必须基于已完成订单 + 1-5 星评分（剧本/DM）+ 剧透开关 -->
<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { orderApi, reviewApi } from '@/api'
import type { OrderVO } from '@/api/types'
import { useCommunityStore } from '@/stores/community'
import { formatDateTime } from '@/utils/format'
import { asList } from '@/utils/normalize'
import { toastError, toastSuccess } from '@/utils/toast'

const route = useRoute()
const router = useRouter()
const store = useCommunityStore()

const orderId = ref<number>(Number(route.query.orderId ?? 0) || 0)
const order = ref<OrderVO | null>(null)
const completedOrders = ref<OrderVO[]>([])
const showPicker = ref(false)
const loading = ref(true)
const submitting = ref(false)

const form = ref({
  score: 5,
  dmScore: 5,
  content: '',
  isSpoiler: false,
})

const contentError = computed(() => (form.value.content.trim().length < 10 ? '剧评至少 10 个字，写点真实的感受吧' : ''))
const canSubmit = computed(() => Boolean(orderId.value) && !contentError.value && !submitting.value)

const scoreText = computed(() => {
  const map: Record<number, string> = { 1: '失望', 2: '一般', 3: '还行', 4: '推荐', 5: '神作' }
  return map[form.value.score] ?? ''
})

async function loadOrders(): Promise<void> {
  const data = await orderApi.page({ page: 1, size: 20, status: 'COMPLETED', mine: true })
  completedOrders.value = data?.records ?? asList<OrderVO>(data)
}

async function loadOrder(id: number): Promise<void> {
  if (!id) return
  try {
    order.value = await orderApi.detail(id)
    if (order.value.scriptName && !form.value.content) {
      form.value.content = ''
    }
  } catch {
    order.value = null
    orderId.value = 0
  }
}

function pickOrder(item: OrderVO): void {
  orderId.value = item.id
  order.value = item
  showPicker.value = false
}

async function onSubmit(): Promise<void> {
  if (!orderId.value) {
    toastError('请选择要评价的订单（必须基于已完成订单）')
    return
  }
  if (contentError.value) {
    toastError(contentError.value)
    return
  }
  submitting.value = true
  try {
    await store.createReview({
      orderId: orderId.value,
      score: form.value.score,
      dmScore: form.value.dmScore,
      content: form.value.content.trim(),
      isSpoiler: form.value.isSpoiler,
    })
    toastSuccess('评价已提交，感谢分享')
    await router.replace({ name: 'review-list', params: { scriptId: String(order.value?.scriptId ?? '') } })
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  loading.value = true
  try {
    if (orderId.value) await loadOrder(orderId.value)
    await loadOrders()
    if (!orderId.value && completedOrders.value.length) {
      // 未指定订单时，默认选第一条已完成订单
      pickOrder(completedOrders.value[0])
    }
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div class="review-create page page--actionbar">
    <NavBar title="写评价" />

    <SkeletonList v-if="loading" :count="2" variant="card" />

    <div v-else class="review-create__body">
      <EmptyState
        v-if="!completedOrders.length"
        description="暂无可评价的订单"
        tip="完成一场剧本后才能写评价哦"
        action-text="查看我的订单"
        @action="router.push({ name: 'orders' })"
      />

      <template v-else>
        <!-- 选择订单 -->
        <section class="card review-create__order" @click="showPicker = true">
          <div v-if="order" class="row review-create__order-row">
            <CoverPlaceholder :name="order.scriptName" :src="order.scriptCover" :width="52" :height="68" />
            <div class="review-create__order-main">
              <p class="review-create__order-name serif">{{ order.scriptName || '剧本 #' + order.scriptId }}</p>
              <p class="review-create__order-meta num">
                {{ order.orderNo || order.id }} · {{ formatDateTime(order.sessionStartTime || order.createdAt) }}
              </p>
            </div>
            <span class="review-create__change">更换订单</span>
          </div>
          <div v-else class="review-create__order-empty">请选择要评价的订单</div>
        </section>

        <!-- 评分 -->
        <section class="card review-create__rating">
          <SectionTitle title="剧本评分" :arrow="false" />
          <div class="review-create__rate">
            <van-rate v-model="form.score" :size="30" gutter="10" allow-half />
            <span class="review-create__rate-text serif">{{ scoreText }}</span>
          </div>

          <div class="review-create__rate-row">
            <span class="review-create__rate-label">DM 表现</span>
            <van-rate v-model="form.dmScore" :size="20" gutter="6" />
          </div>
        </section>

        <!-- 内容 -->
        <section class="card">
          <van-field
            v-model="form.content"
            rows="5"
            autosize
            type="textarea"
            maxlength="500"
            show-word-limit
            placeholder="说说剧情、DM 控场、房间氛围...（至少 10 个字）"
            :error="Boolean(contentError && form.content)"
            :error-message="form.content ? contentError : ''"
          />
          <div class="review-create__spoiler">
            <div>
              <p class="review-create__spoiler-title">包含剧透</p>
              <p class="review-create__spoiler-tip">开启后其他玩家需点击展开才能查看</p>
            </div>
            <van-switch v-model="form.isSpoiler" size="22px" />
          </div>
        </section>

        <p class="review-create__notice">
          真实评价才能帮助更多玩家，请勿包含人身攻击与广告内容。
        </p>
      </template>
    </div>

    <div class="action-bar" v-if="completedOrders.length">
      <van-button round type="primary" block :disabled="!canSubmit" :loading="submitting" @click="onSubmit">
        提交评价
      </van-button>
    </div>

    <!-- 订单选择 -->
    <van-popup v-model:show="showPicker" position="bottom" round :style="{ maxHeight: '70%' }">
      <div class="picker">
        <h3 class="picker__title serif">选择已完成订单</h3>
        <div class="picker__list">
          <button
            v-for="item in completedOrders"
            :key="item.id"
            class="picker__item"
            :class="{ 'is-active': orderId === item.id }"
            type="button"
            @click="pickOrder(item)"
          >
            <CoverPlaceholder :name="item.scriptName" :src="item.scriptCover" :width="40" :height="52" />
            <div class="picker__item-main">
              <p class="picker__item-name ellipsis">{{ item.scriptName || '剧本 #' + item.scriptId }}</p>
              <p class="picker__item-meta num">{{ item.orderNo || item.id }}</p>
            </div>
            <van-icon v-if="orderId === item.id" name="success" class="text-brand" />
          </button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<style scoped>
.review-create__body {
  padding: var(--sp-4) var(--page-x) 0;
  display: flex;
  flex-direction: column;
  gap: var(--sp-3);
}

.review-create__order {
  cursor: pointer;
}

.review-create__order-row {
  gap: var(--sp-3);
}

.review-create__order-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.review-create__order-name {
  font-size: var(--fs-md);
  font-weight: var(--fw-semibold);
}

.review-create__order-meta {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.review-create__change {
  font-size: var(--fs-xs);
  color: var(--c-brand-hover);
}

.review-create__order-empty {
  font-size: var(--fs-sm);
  color: var(--c-text-tertiary);
}

.review-create__rating {
  display: flex;
  flex-direction: column;
  gap: var(--sp-3);
}

.review-create__rate {
  display: flex;
  align-items: center;
  gap: var(--sp-3);
}

.review-create__rate-text {
  font-size: var(--fs-md);
  color: var(--c-gold);
}

.review-create__rate-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-top: var(--sp-2);
  border-top: 1px dashed var(--c-border);
}

.review-create__rate-label {
  font-size: var(--fs-sm);
  color: var(--c-text-secondary);
}

.review-create__spoiler {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--sp-3);
  margin-top: var(--sp-3);
  padding-top: var(--sp-3);
  border-top: 1px dashed var(--c-border);
}

.review-create__spoiler-title {
  font-size: var(--fs-base);
}

.review-create__spoiler-tip {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
}

.review-create__notice {
  font-size: var(--fs-xs);
  color: var(--c-text-tertiary);
  line-height: 1.6;
}

.picker {
  padding: var(--sp-4) var(--page-x) calc(var(--sp-5) + var(--safe-bottom));
  display: flex;
  flex-direction: column;
  gap: var(--sp-3);
  max-height: 70vh;
}

.picker__title {
  font-size: var(--fs-lg);
  font-weight: var(--fw-semibold);
}

.picker__list {
  display: flex;
  flex-direction: column;
  gap: var(--sp-2);
  overflow-y: auto;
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
