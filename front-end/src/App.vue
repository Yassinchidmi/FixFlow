<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { locale } from './i18n'
import en from 'element-plus/es/locale/lang/en'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import AiAssistant from './components/AiAssistant.vue'
import AppShell from './components/AppShell.vue'
const route = useRoute()
const plain = computed(() => route.name === 'sign-in')
</script>
<template>
  <el-config-provider :locale="locale === 'zh-CN' ? zhCn : en">
  <RouterView v-if="plain" />
  <AppShell v-else><RouterView /><AiAssistant /></AppShell>
  </el-config-provider>
</template>
