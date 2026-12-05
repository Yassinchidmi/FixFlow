<script setup>
import { locale, setLocale } from '../i18n'
</script>
<template>
  <select class="language-selector" :value="locale" aria-label="Language / 语言" @change="setLocale($event.target.value)">
    <option value="en">English</option>
    <option value="zh-CN">中文</option>
  </select>
</template>
<style scoped>
.language-selector{font:inherit;font-size:13px;border:1px solid #d9e0e8;border-radius:6px;padding:7px;background:white;color:#24364b;max-width:100px}
</style>
