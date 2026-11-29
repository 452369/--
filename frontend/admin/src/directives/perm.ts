/**
 * v-perm 按钮级权限指令
 * 用法：<a-button v-perm="'script:create'">新增</a-button>
 *      <a-button v-perm="['script:update','script:delete']">编辑</a-button>（任一命中即可）
 */
import type { App, Directive, DirectiveBinding } from 'vue'
import { useUserStore } from '@/stores/user'

function apply(el: HTMLElement, binding: DirectiveBinding): void {
  const value = binding.value as string | string[] | undefined
  if (!value) return
  // 指令作用在多根组件（Fragment）上时 el 可能是注释占位节点，此时无法操作 DOM，
  // 直接跳过而不是抛错；这类场景应把 v-perm 下移到具体的单根元素上。
  if (!(el instanceof HTMLElement)) return
  const userStore = useUserStore()
  if (userStore.hasPerm(value)) return
  // 无权限：移出 DOM，避免用户误操作
  el.remove()
}

const permDirective: Directive = {
  mounted: apply,
  updated: apply
}

export function setupPermissionDirective(app: App): void {
  app.directive('perm', permDirective)
}

export default permDirective
