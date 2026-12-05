<script setup>
import LanguageSelector from '../components/LanguageSelector.vue'
import { tr, locale } from '../i18n'
import { computed, ref } from 'vue'
import WorkspaceTools from './WorkspaceTools.vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { ElMessage } from 'element-plus'
import { Calendar, Tickets, Warning, Plus, Grid, QuestionFilled, ArrowDown, Tools, House, UserFilled } from '@element-plus/icons-vue'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const helpOpen = ref(false)
const workspaceTools=ref(null)
const now = new Date()
const today = computed(() => new Intl.DateTimeFormat(locale.value, { weekday: 'long', month: 'short', day: 'numeric' }).format(now))
const role = computed(() => auth.user?.role || 'CUSTOMER')
const navigation = computed(() => {
  const items = []
  if (['CUSTOMER','PROPERTY_MANAGER','DISPATCHER','ADMIN'].includes(role.value)) items.push({ label: 'New booking', to: '/booking', icon: Plus })
  if (['DISPATCHER','ADMIN','TECHNICIAN'].includes(role.value)) items.push({ label: 'Dispatch board', to: '/dispatch', icon: Grid })
  if (['CUSTOMER','PROPERTY_MANAGER'].includes(role.value)) items.push({ label: 'My tickets', to: '/dispatch', icon: Tickets })
  if (['DISPATCHER','ADMIN'].includes(role.value)) items.push({ label: 'Exception queue', to: '/exceptions', icon: Warning })
  return items
})
const pageTitle = computed(() => ({ booking: 'Customer booking', dispatch: role.value === 'TECHNICIAN' ? 'My schedule' : ['CUSTOMER','PROPERTY_MANAGER'].includes(role.value) ? 'My tickets' : 'Dispatch board', exceptions: 'Exception queue', ticket: 'Ticket detail' }[route.name] || 'FixFlow'))
function active(item) { return route.path === item.to || (item.to === '/dispatch' && route.name === 'ticket') }
function openHelp() { helpOpen.value = true }
function logout() { auth.signOut(); ElMessage.success(tr('You have signed out.')); router.push({ name: 'sign-in' }) }
</script>
<template>
  <div class="app-frame">
    <aside class="sidebar">
      <RouterLink class="brand-lockup" to="/">
        <span class="brand-mark"><Tools :size="19" /></span>
        <span class="brand-copy"><b>fixflow</b><small>{{ tr("SERVICE OPERATIONS") }}</small></span>
      </RouterLink>
      <div class="workspace-label">{{ tr("WORKSPACE") }}</div>
      <nav class="side-nav">
        <RouterLink v-for="item in navigation" :key="item.label" :to="item.to" class="nav-link" :class="{ selected: active(item) }">
          <el-icon><component :is="item.icon" /></el-icon><span>{{ tr(item.label) }}</span><span v-if="item.label === 'Exception queue'" class="nav-dot"></span>
        </RouterLink>
      </nav>
      <div class="sidebar-spacer"></div>
      <button class="help-link" @click="openHelp"><el-icon><QuestionFilled /></el-icon><span>{{ tr("Help & shortcuts") }}</span><span class="kbd">?</span></button>
      <div class="sidebar-foot"><span class="online-dot"></span><span>{{ tr("Local demo workspace") }}</span></div>
    </aside>
    <div class="main-column">
      <header class="topbar">
        <div class="topbar-title"><button class="mobile-menu" @click="router.push(navigation[0]?.to || '/booking')"><el-icon><House /></el-icon></button><span>{{ tr(pageTitle) }}</span><span class="crumb-sep">/</span><span class="crumb-current">{{ tr("FixFlow workspace") }}</span></div>
        <div class="topbar-actions"><LanguageSelector /><div class="date-label"><el-icon><Calendar /></el-icon><span>{{ today }}</span></div><div class="topbar-divider"></div><el-dropdown trigger="click" @command="command => command === 'logout' ? logout() : workspaceTools.open()">
          <button class="profile-trigger"><span class="avatar">{{ auth.user?.fullName?.slice(0,1) || 'F' }}</span><span class="profile-name"><b>{{ auth.user?.fullName || 'FixFlow user' }}</b><small>{{ tr(role.replace('_',' ').toLowerCase()) }}</small></span><el-icon class="dropdown-arrow"><ArrowDown /></el-icon></button>
          <template #dropdown><el-dropdown-menu><el-dropdown-item command="tools">{{ tr("Statements & administration") }}</el-dropdown-item><el-dropdown-item command="logout">{{ tr("Sign out") }}</el-dropdown-item></el-dropdown-menu></template>
        </el-dropdown></div>
      </header>
      <main class="page-area"><slot /></main>
    </div>
    <nav class="mobile-nav"><RouterLink v-for="item in navigation.slice(0,4)" :key="item.label" :to="item.to" :class="{ selected: active(item) }"><el-icon><component :is="item.icon" /></el-icon><span>{{ tr(item.label.replace('New ','')) }}</span></RouterLink></nav>
    <WorkspaceTools ref="workspaceTools" />
    <el-dialog v-model="helpOpen" :title="tr('Quick help')" width="min(480px, 92vw)" class="fixflow-dialog">
      <div class="help-content"><p>{{ tr("Use the workspace to place repair bookings, dispatch technicians, and review exceptions.") }}</p><ul><li><b>G</b> {{ tr("Booking and dispatch lists show live service data.") }}</li><li><b>{{ tr("Ticket detail") }}</b> {{ tr("contains diagnosis, approvals, invoice, and warranty.") }}</li><li><b>{{ tr("Exception queue") }}</b> {{ tr("is available to dispatch and admin roles.") }}</li></ul><p class="muted">{{ tr("Need access? Ask your FixFlow workspace administrator.") }}</p></div>
      <template #footer><el-button type="primary" @click="helpOpen=false">{{ tr("Got it") }}</el-button></template>
    </el-dialog>
  </div>
</template>

