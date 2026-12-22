import type { Directive, DirectiveBinding } from 'vue'
import { useUserStore } from '@/stores/user'

/**
 * 按钮级权限指令：v-perm="'bill:generate'" 或 v-perm="['bill:generate', 'bill:adjust']"
 * 无权限时直接移除元素。
 */
function check(el: HTMLElement, binding: DirectiveBinding<string | string[]>): void {
  const store = useUserStore()
  const value = binding.value
  const codes = Array.isArray(value) ? value : [value]
  const allowed = codes.filter(Boolean).some((code) => store.hasPerm(code))
  if (!allowed && el.parentNode) {
    el.parentNode.removeChild(el)
  }
}

export const permission: Directive<HTMLElement, string | string[]> = {
  mounted(el, binding) {
    check(el, binding)
  }
}
