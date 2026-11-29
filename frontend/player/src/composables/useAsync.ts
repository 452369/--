/**
 * 详情类页面的异步状态封装：loading / error / data / 重试
 */
import { onMounted, ref, type Ref } from 'vue'

export interface UseAsyncReturn<T> {
  data: Ref<T | null>
  loading: Ref<boolean>
  error: Ref<boolean>
  errorMessage: Ref<string>
  run: () => Promise<T | null>
  setData: (value: T | null) => void
}

export function useAsync<T>(fn: () => Promise<T>, options: { immediate?: boolean } = {}): UseAsyncReturn<T> {
  const data = ref<T | null>(null) as Ref<T | null>
  const loading = ref(false)
  const error = ref(false)
  const errorMessage = ref('')

  async function run(): Promise<T | null> {
    loading.value = true
    error.value = false
    errorMessage.value = ''
    try {
      const result = await fn()
      data.value = result
      return result
    } catch (e) {
      error.value = true
      errorMessage.value = e instanceof Error ? e.message : '加载失败'
      return null
    } finally {
      loading.value = false
    }
  }

  function setData(value: T | null): void {
    data.value = value
  }

  if (options.immediate !== false) {
    onMounted(run)
  }

  return { data, loading, error, errorMessage, run, setData }
}
