/**
 * 权限指令 v-perm
 * 用法：v-perm="'group:create'" / v-perm="['order:cancel','order:refund']"（任一命中即可）
 * 无权限时移除元素（权限未知时不误伤，见 user store hasPerm）。
 */
import type { App, Directive, DirectiveBinding } from 'vue'
import { useUserStore } from '@/stores/user'

type PermValue = string | string[] | undefined

function apply(el: HTMLElement, binding: DirectiveBinding<PermValue>): void {
  const store = useUserStore()
  if (store.hasPerm(binding.value)) return
  // 无权限：从 DOM 中移除，避免「闪现」
  el.parentNode?.removeChild(el)
}

export const permDirective: Directive<HTMLElement, PermValue> = {
  mounted(el, binding) {
    apply(el, binding)
  },
}

/** 注册全局指令 */
export function setupDirectives(app: App): void {
  app.directive('perm', permDirective)
}
