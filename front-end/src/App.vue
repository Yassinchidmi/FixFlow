<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import AppShell from './components/AppShell.vue'
const route = useRoute()
const plain = computed(() => route.name === 'sign-in')
</script>
<template>
  <RouterView v-if="plain" />
  <AppShell v-else><RouterView /></AppShell>
</template>
