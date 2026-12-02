<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { api } from '../api/fixflow'
import { Refresh, Search, ArrowRight, Box, Clock, CircleCheck, Warning } from '@element-plus/icons-vue'
const router=useRouter(),rows=ref([]),loading=ref(false),error=ref(''),filter=ref('ALL')
const filtered=computed(()=>rows.value.filter(row=>filter.value==='ALL'||(filter.value==='SLA'&&row.slaBreached)||(filter.value===row.state)))
const partsCount=computed(()=>rows.value.filter(r=>r.state==='AWAITING_PARTS').length)
const approvalCount=computed(()=>rows.value.filter(r=>r.state==='APPROVAL_PENDING').length)
const slaCount=computed(()=>rows.value.filter(r=>r.slaBreached).length)
function money(v){return new Intl.NumberFormat('en-US',{style:'currency',currency:'CNY',maximumFractionDigits:0}).format(Number(v||0))}
function statusClass(s){return (s||'').toLowerCase().replaceAll('_','-')}
async function load(){loading.value=true;error.value='';try{rows.value=await api.exceptions()||[]}catch(e){error.value=e.message}finally{loading.value=false}}
async function retry(row){try{await ElMessageBox.confirm(`Retry resource reservation for ${row.ticketNumber}?`,'Resolve booking exception',{confirmButtonText:'Retry booking',cancelButtonText:'Review ticket'});const result=await api.retryBooking(row.id);ElMessage.success(result.message);await load()}catch(e){if(e==='cancel'||e==='close'){router.push(`/tickets/${row.id}`)}else ElMessage.error(e.message)}}
onMounted(load)
</script>
<template>
  <div class="page-stack exception-page">
    <section class="page-intro"><div><div class="eyebrow"><span class="eyebrow-line"></span>OPERATIONS CONTROL</div><h1>Exception queue</h1><p>Resolve bookings that need parts, approvals, or an SLA credit before they drift.</p></div><el-button class="soft-button" :loading="loading" @click="load"><el-icon><Refresh /></el-icon> Refresh queue</el-button></section>
    <el-alert v-if="error" :title="error" type="error" show-icon :closable="false" class="inline-alert" />
    <section class="exception-summary"><button class="exception-filter" :class="{selected:filter==='ALL'}" @click="filter='ALL'"><span class="exception-summary-icon all"><el-icon><Search /></el-icon></span><span><small>All exceptions</small><b>{{ rows.length }}</b></span></button><button class="exception-filter" :class="{selected:filter==='AWAITING_PARTS'}" @click="filter='AWAITING_PARTS'"><span class="exception-summary-icon parts"><el-icon><Box /></el-icon></span><span><small>Awaiting parts</small><b>{{ partsCount }}</b></span></button><button class="exception-filter" :class="{selected:filter==='APPROVAL_PENDING'}" @click="filter='APPROVAL_PENDING'"><span class="exception-summary-icon approval"><el-icon><Clock /></el-icon></span><span><small>Quote approval</small><b>{{ approvalCount }}</b></span></button><button class="exception-filter" :class="{selected:filter==='SLA'}" @click="filter='SLA'"><span class="exception-summary-icon sla"><el-icon><Warning /></el-icon></span><span><small>SLA credit</small><b>{{ slaCount }}</b></span></button></section>
    <section class="surface-card exception-list-card"><div class="section-head"><div><div class="section-kicker">ACTION REQUIRED</div><h2>{{ filter==='ALL'?'Open exceptions':filter==='SLA'?'SLA breaches':filter.replaceAll('_',' ') }}</h2><p>Each item includes the next step and the resource that needs attention.</p></div><span class="queue-updated"><span class="online-dot"></span> Live from ticket service</span></div>
      <el-skeleton v-if="loading" :rows="4" animated />
      <template v-else-if="filtered.length"><div class="exception-table desktop-table"><el-table :data="filtered" row-key="id" class="fixflow-table">
        <el-table-column label="TICKET" min-width="150"><template #default="{row}"><div class="ticket-cell"><b>{{ row.ticketNumber }}</b><small>{{ row.customerName }} · {{ row.appliance }}</small></div></template></el-table-column>
        <el-table-column label="EXCEPTION" min-width="175"><template #default="{row}"><span v-if="row.slaBreached" class="exception-type sla"><el-icon><Warning /></el-icon> SLA credit due</span><span v-else-if="row.state==='AWAITING_PARTS'" class="exception-type parts"><el-icon><Box /></el-icon> Part unavailable</span><span v-else-if="row.state==='APPROVAL_PENDING'" class="exception-type approval"><el-icon><Clock /></el-icon> Quote approval</span><span v-else class="exception-type draft"><el-icon><Clock /></el-icon> Booking incomplete</span></template></el-table-column>
        <el-table-column label="STATUS" min-width="150"><template #default="{row}"><span class="status-pill" :class="statusClass(row.state)"><i></i>{{ row.state?.replaceAll('_',' ') }}</span></template></el-table-column>
        <el-table-column label="ASSIGNEE / VISIT" min-width="170"><template #default="{row}"><div class="ticket-cell"><b>{{ row.technicianName||'Not assigned' }}</b><small>{{ row.serviceDate||'Date pending' }} · {{ row.timeWindow||'No window' }}</small></div></template></el-table-column>
        <el-table-column label="ESTIMATE" min-width="110"><template #default="{row}"><b>{{ money(row.estimate) }}</b></template></el-table-column>
        <el-table-column label="NEXT STEP" min-width="180"><template #default="{row}"><span class="next-step-text">{{ row.state==='AWAITING_PARTS'?'Check stock, then retry booking.':row.state==='APPROVAL_PENDING'?'Review quote with the customer.':row.slaBreached?'Confirm the SLA credit was applied.':'Inspect and retry the booking.' }}</span></template></el-table-column>
        <el-table-column label="" width="170" align="right"><template #default="{row}"><el-button v-if="['AWAITING_PARTS','DRAFT'].includes(row.state)" type="primary" link @click="retry(row)">Retry booking</el-button><el-button v-else link @click="router.push(`/tickets/${row.id}`)">Review <el-icon><ArrowRight /></el-icon></el-button></template></el-table-column>
      </el-table></div><div class="mobile-exception-list"><article v-for="row in filtered" :key="row.id" class="mobile-exception-card"><div class="mobile-ticket-top"><b>{{ row.ticketNumber }}</b><span class="status-pill" :class="statusClass(row.state)"><i></i>{{ row.state.replaceAll('_',' ') }}</span></div><span class="exception-type" :class="row.slaBreached?'sla':row.state==='AWAITING_PARTS'?'parts':'approval'">{{ row.slaBreached?'SLA credit due':row.state==='AWAITING_PARTS'?'Part unavailable':'Quote approval' }}</span><p>{{ row.customerName }} · {{ row.appliance }}</p><div class="mobile-exception-actions"><b>{{ money(row.estimate) }}</b><el-button v-if="['AWAITING_PARTS','DRAFT'].includes(row.state)" type="primary" size="small" @click="retry(row)">Retry booking</el-button><el-button v-else size="small" @click="router.push(`/tickets/${row.id}`)">Review</el-button></div></article></div></template>
      <el-empty v-else description="The exception queue is clear."><el-icon class="queue-clear-icon"><CircleCheck /></el-icon><p class="muted">New parts, approval, and SLA issues will appear here.</p></el-empty>
    </section>
  </div>
</template>
