<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { api } from '../api/fixflow'
import { useAuthStore } from '../stores/auth'
import { ArrowRight, Calendar, Clock, Refresh, Search, CircleCheck, Setting, Warning, Lightning, Box } from '@element-plus/icons-vue'

const auth=useAuthStore(),router=useRouter(),loading=ref(false),governanceOpen=ref(false),probeBusy=ref(false),markupBusy=ref(false)
const tickets=ref([]),slotRows=ref([]),technicians=ref([]),error=ref(''),probe=ref(null)
const today=new Date(Date.now()-new Date().getTimezoneOffset()*60000).toISOString().slice(0,10)
const filters=reactive({search:'',state:'',date:today})
const role=computed(()=>auth.user?.role||'CUSTOMER'),isOps=computed(()=>['DISPATCHER','ADMIN'].includes(role.value)),isAdmin=computed(()=>role.value==='ADMIN')
const activeCount=computed(()=>tickets.value.filter(t=>!['CLOSED','CANCELLED','REJECTED','INVOICED'].includes(t.state)).length)
const scheduledCount=computed(()=>tickets.value.filter(t=>t.state==='SCHEDULED'&&t.serviceDate===filters.date).length)
const exceptionCount=computed(()=>tickets.value.filter(t=>['AWAITING_PARTS','APPROVAL_PENDING'].includes(t.state)||t.slaBreached).length)
const openSlots=computed(()=>slotRows.value.filter(s=>s.state==='OPEN').length)
const groups=computed(()=>technicians.value.map(tech=>({tech,slots:slotRows.value.filter(slot=>slot.technicianId===tech.id)})))
function money(v){return new Intl.NumberFormat('en-US',{style:'currency',currency:'CNY',maximumFractionDigits:0}).format(Number(v||0))}
function shortDate(v){return v?new Intl.DateTimeFormat('en',{month:'short',day:'numeric'}).format(new Date(`${v}T12:00:00`)):'—'}
function time(v){return v?new Intl.DateTimeFormat('en',{hour:'numeric',minute:'2-digit'}).format(new Date(v)):'—'}
function statusClass(s){return (s||'').toLowerCase().replaceAll('_','-')}
async function refresh(){loading.value=true;error.value='';try{const params={search:filters.search||undefined,state:filters.state||undefined};const [rows,slots,staff]=await Promise.all([api.tickets(params),api.slotBoard(filters.date),api.technicians()]);tickets.value=rows||[];slotRows.value=slots||[];technicians.value=staff||[]}catch(e){error.value=e.message}finally{loading.value=false}}
async function dispatchTicket(ticket){try{await ElMessageBox.confirm(`Dispatch ${ticket.ticketNumber} to ${ticket.technicianName}?`, 'Confirm dispatch', {confirmButtonText:'Dispatch visit',cancelButtonText:'Keep scheduled',type:'info'});await api.dispatch(ticket.id);ElMessage.success('Technician dispatched.');await refresh()}catch(e){if(e!=='cancel'&&e!=='close')ElMessage.error(e.message)}}
async function openTicket(slot){if(slot.ticketId)router.push(`/tickets/${slot.ticketId}`)}
async function runProbe(kind){probeBusy.value=true;probe.value=null;try{probe.value=kind==='lb'?await api.loadBalanceProbe(8):kind==='fallback'?await api.fallbackProbe(true):await api.cacheProbe('FRIDGE_COMPRESSOR');if(kind==='cache')probe.value={capability:'Spring Cache',observations:[probe.value.cacheHitBeforeProbe?'Cache hit':'Cache warmed',`TTL ${probe.value.ttlSeconds}s`],message:'Repeated part pricing is cached; stock is always read live.'};ElMessage.success(kind==='lb'?'Load balancer probe completed.':kind==='fallback'?'Sentinel fallback returned safely.':'Quote cache probe completed.')}catch(e){ElMessage.error(e.message)}finally{probeBusy.value=false}}
async function updateMarkup(){markupBusy.value=true;try{const result=await api.changeMarkup(Number(markup.value));ElMessage.success(result.message);probe.value={capability:'Nacos Config',observations:[`Markup ${result.markupPercent}%`],message:'Published to Nacos. The next quote uses the refreshed value.'}}catch(e){ElMessage.error(e.message)}finally{markupBusy.value=false}}
const markup=ref(18)
watch(()=>filters.date,()=>refresh())
onMounted(refresh)
</script>
<template>
  <div class="page-stack board-page">
    <section class="page-intro"><div><div class="eyebrow"><span class="eyebrow-line"></span>{{ isOps?'TODAY AT A GLANCE':'SERVICE OVERVIEW' }}</div><h1>{{ isOps?'Dispatch board':role==='TECHNICIAN'?'My service schedule':'Your repair tickets' }}</h1><p>{{ isOps?'Coordinate technician capacity, confirmed visits, and service exceptions.':role==='TECHNICIAN'?'Your assigned visits and repair actions in one place.':'Track your upcoming and completed appliance repairs.' }}</p></div><div class="intro-actions"><el-button v-if="isOps" class="soft-button" @click="governanceOpen=true"><el-icon><CircleCheck /></el-icon> Governance lab</el-button><el-button class="soft-button" :loading="loading" @click="refresh"><el-icon><Refresh /></el-icon> Refresh</el-button></div></section>
    <el-alert v-if="error" :title="error" type="error" show-icon :closable="false" class="inline-alert" />
    <section class="metrics-grid">
      <div class="metric-card surface-card"><span class="metric-icon metric-navy"><el-icon><Box /></el-icon></span><div><small>Open tickets</small><b>{{ activeCount }}</b><span class="metric-note">Across active work stages</span></div></div>
      <div class="metric-card surface-card"><span class="metric-icon metric-teal"><el-icon><Calendar /></el-icon></span><div><small>Scheduled on selected date</small><b>{{ scheduledCount }}</b><span class="metric-note">Ready for technician dispatch</span></div></div>
      <div class="metric-card surface-card"><span class="metric-icon metric-amber"><el-icon><Warning /></el-icon></span><div><small>Needs attention</small><b>{{ exceptionCount }}</b><span class="metric-note">Parts, approvals, or SLA</span></div></div>
      <div class="metric-card surface-card"><span class="metric-icon metric-blue"><el-icon><CircleCheck /></el-icon></span><div><small>Open visit windows</small><b>{{ openSlots }}</b><span class="metric-note">Across {{ technicians.length }} technicians</span></div></div>
    </section>
    <section v-if="isOps" class="surface-card schedule-card">
      <div class="section-head"><div><div class="section-kicker">CAPACITY & AVAILABILITY</div><h2>Technician schedule</h2><p>Six two-hour visit windows per technician each day.</p></div><div class="schedule-controls"><el-date-picker v-model="filters.date" type="date" value-format="YYYY-MM-DD" size="default" class="date-filter"/><span class="schedule-legend"><i class="legend-dot open"></i> Open <i class="legend-dot booked"></i> Booked</span></div></div>
      <div v-if="loading" class="schedule-loading"><el-skeleton :rows="2" animated /></div>
      <div v-else class="schedule-scroll"><div v-for="group in groups" :key="group.tech.id" class="schedule-row"><div class="schedule-tech"><span class="tech-avatar small">{{ group.tech.name.split(' ').map(n=>n[0]).join('') }}</span><span><b>{{ group.tech.name }}</b><small>{{ group.tech.zones.join(' · ') }} · ★ {{ group.tech.rating }}</small></span></div><div class="schedule-slots"><button v-for="slot in group.slots" :key="slot.id" class="schedule-slot" :class="statusClass(slot.state)" :disabled="slot.state==='HELD'" :title="slot.state==='BOOKED'?`Open ticket ${slot.ticketId}`:slot.state.toLowerCase()" @click="openTicket(slot)"><span>{{ slot.window?.slice(0,5) }}</span><small>{{ slot.state==='OPEN'?'Available':slot.state==='BOOKED'?'Assigned':slot.state==='HELD'?'Held':'—' }}</small></button></div></div></div>
    </section>
    <section class="surface-card ticket-list-card">
      <div class="section-head list-head"><div><div class="section-kicker">{{ isOps?'LIVE OPERATIONS':'REPAIR ACTIVITY' }}</div><h2>{{ isOps?'Service tickets':'Your tickets' }}</h2><p>{{ isOps?'Search, filter, dispatch, or open a service ticket.':'Your bookings and service updates appear here.' }}</p></div><div class="list-actions"><el-input v-model="filters.search" placeholder="Search ticket, customer, fault" clearable class="search-input" @keyup.enter="refresh"><template #prefix><el-icon><Search /></el-icon></template></el-input><el-select v-model="filters.state" placeholder="All statuses" clearable class="status-filter"><el-option v-for="state in ['DRAFT','SCHEDULED','DISPATCHED','ON_SITE','DIAGNOSED','APPROVAL_PENDING','APPROVED','REPAIRING','AWAITING_PARTS','INVOICED','CLOSED','CANCELLED']" :key="state" :label="state.replaceAll('_',' ')" :value="state"/></el-select><el-button type="primary" @click="refresh">Apply</el-button></div></div>
      <el-skeleton v-if="loading" :rows="5" animated />
      <template v-else-if="tickets.length">
        <div class="desktop-table"><el-table :data="tickets" row-key="id" @row-click="row=>router.push(`/tickets/${row.id}`)" class="fixflow-table">
          <el-table-column label="TICKET" min-width="155"><template #default="{row}"><div class="ticket-cell"><b>{{ row.ticketNumber }}</b><small>{{ row.faultCode }} · {{ shortDate(row.serviceDate) }}</small></div></template></el-table-column>
          <el-table-column label="CUSTOMER / APPLIANCE" min-width="190"><template #default="{row}"><div class="ticket-cell"><b>{{ row.customerName }}</b><small>{{ row.appliance }}</small></div></template></el-table-column>
          <el-table-column label="TECHNICIAN" min-width="150"><template #default="{row}"><div class="tech-table-cell"><span class="tech-avatar tiny">{{ row.technicianName?.split(' ').map(n=>n[0]).join('')||'—' }}</span><span>{{ row.technicianName||'Unassigned' }}</span></div></template></el-table-column>
          <el-table-column label="VISIT WINDOW" min-width="135"><template #default="{row}"><div class="ticket-cell"><b>{{ shortDate(row.serviceDate) }}</b><small>{{ row.timeWindow||'Window pending' }}</small></div></template></el-table-column>
          <el-table-column label="ESTIMATE" min-width="105"><template #default="{row}"><b>{{ money(row.estimate) }}</b></template></el-table-column>
          <el-table-column label="STATUS" min-width="145"><template #default="{row}"><span class="status-pill" :class="statusClass(row.state)"><i></i>{{ row.state?.replaceAll('_',' ') }}</span></template></el-table-column>
          <el-table-column label="" width="145" align="right"><template #default="{row}"><el-button v-if="isOps&&row.state==='SCHEDULED'" class="table-action" type="primary" link @click.stop="dispatchTicket(row)">Dispatch</el-button><el-button class="table-action" link @click.stop="router.push(`/tickets/${row.id}`)">View <el-icon><ArrowRight /></el-icon></el-button></template></el-table-column>
        </el-table></div>
        <div class="mobile-ticket-list"><button v-for="row in tickets" :key="row.id" class="mobile-ticket-card" @click="router.push(`/tickets/${row.id}`)"><div class="mobile-ticket-top"><b>{{ row.ticketNumber }}</b><span class="status-pill" :class="statusClass(row.state)"><i></i>{{ row.state?.replaceAll('_',' ') }}</span></div><p>{{ row.customerName }} · {{ row.appliance }}</p><div><span>{{ shortDate(row.serviceDate) }} · {{ row.timeWindow||'Window pending' }}</span><b>{{ money(row.estimate) }}</b></div><el-button v-if="isOps&&row.state==='SCHEDULED'" size="small" type="primary" @click.stop="dispatchTicket(row)">Dispatch</el-button></button></div>
      </template>
      <el-empty v-else description="No tickets match these filters." :image-size="90"><el-button v-if="['CUSTOMER','PROPERTY_MANAGER'].includes(role)" type="primary" @click="router.push('/booking')">Book a repair visit</el-button></el-empty>
    </section>
    <el-drawer v-model="governanceOpen" title="Governance lab" direction="rtl" size="min(480px, 94vw)" class="fixflow-drawer">
      <div class="governance-intro"><span class="governance-mark"><el-icon><CircleCheck /></el-icon></span><div><b>Live platform checks</b><p>Each probe runs against a real FixFlow service through Nacos discovery and the gateway.</p></div></div>
      <div class="probe-list">
        <div class="probe-item"><div class="probe-copy"><span class="probe-symbol"><el-icon><Refresh /></el-icon></span><span><b>Load balancing</b><small>Resolve the technician service repeatedly.</small></span></div><el-button size="small" :loading="probeBusy" @click="runProbe('lb')">Run probe</el-button></div>
        <div class="probe-item"><div class="probe-copy"><span class="probe-symbol amber"><el-icon><Lightning /></el-icon></span><span><b>Sentinel fallback</b><small>Trigger a safe fallback response.</small></span></div><el-button size="small" :loading="probeBusy" @click="runProbe('fallback')">Run probe</el-button></div>
        <div class="probe-item"><div class="probe-copy"><span class="probe-symbol blue"><el-icon><Box /></el-icon></span><span><b>Quote cache</b><small>Request the same part pricing twice.</small></span></div><el-button size="small" :loading="probeBusy" @click="runProbe('cache')">Run probe</el-button></div>
        <div v-if="isAdmin" class="markup-control"><div><b>Nacos part markup</b><small>Publish a new value; prices refresh without restart.</small></div><div class="markup-row"><el-input-number v-model="markup" :min="0" :max="100" :step="1"/><span>%</span><el-button type="primary" :loading="markupBusy" @click="updateMarkup">Publish</el-button></div></div>
      </div>
      <div v-if="probe" class="probe-result"><div><span class="result-live"></span>{{ probe.capability }}</div><p>{{ probe.message }}</p><code>{{ probe.observations?.join(' → ') }}</code></div>
      <div class="governance-foot"><span class="online-dot"></span>Gateway authentication is active for this session.</div>
    </el-drawer>
  </div>
</template>
