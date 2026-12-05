import { ref } from 'vue'
import zhCN from './locales/zh-CN'

export const locale = ref(localStorage.getItem('fixflow.locale') === 'zh-CN' ? 'zh-CN' : 'en')
document.documentElement.lang = locale.value
export function setLocale(value) {
  locale.value = value === 'zh-CN' ? 'zh-CN' : 'en'
  localStorage.setItem('fixflow.locale', locale.value)
  document.documentElement.lang = locale.value
}
// English source text is the fallback; identifiers and user data are never changed.
export function tr(text, params = {}) {
  const translated = locale.value === 'zh-CN' ? (zhCN[text] ?? text) : text
  return typeof translated === 'string'
    ? translated.replace(/\{(\w+)\}/g, (match, key) => params[key] ?? match)
    : translated
}
