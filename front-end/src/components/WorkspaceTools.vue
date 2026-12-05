<script setup>
import { tr, locale } from '../i18n'
import {ref} from 'vue'
import {useAuthStore} from '../stores/auth'
import {api} from '../api/fixflow'
import http from '../api/http'
import {ElMessage} from 'element-plus'
const auth=useAuthStore(), opened=ref(false), busy=ref(false), tab=ref('statement'), report=ref(null), catalog=ref([]), technicians=ref([])
const d=new Date(), month=ref(`${d.getFullYear()}-${String(d.getMonth()+1).padStart(2,'0')}`)
const money=n=>Number(n||0).toLocaleString(locale.value,{minimumFractionDigits:2,maximumFractionDigits:2})
async function load(){busy.value=true;try{report.value=await http.get('/service-ticket/reports/monthly',{params:{month:month.value}});if(auth.user?.role==='ADMIN'){catalog.value=await api.catalog();technicians.value=await api.technicians()}}finally{busy.value=false}}
async function open(){opened.value=true;await load()}
async function savePrice(p){await http.put(`/service-parts/admin/catalog/${p.code}`,{basePrice:p.basePrice});ElMessage.success(tr('Catalog price saved. Existing reservations retain their price.'));await load()}
async function saveSkills(t){await http.put(`/service-tech/tech/${t.id}/skills`,{zones:t.zones,certifications:t.certifications});ElMessage.success(tr('Technician coverage and certifications saved.'))}
async function settle(row){await http.post(`/service-ticket/reports/settle/${row.ticketId}`);ElMessage.success(tr('Simulated labour settlement acknowledged.'));await load()}
defineExpose({open})
</script>
<template>
<el-dialog v-model="opened" :title="tr('Statements & administration')" width="min(900px, 94vw)" class="fixflow-dialog">
<div v-loading="busy" class="workspace-tools">
<el-tabs v-model="tab">
<el-tab-pane :label="tr('Monthly statement')" name="statement">
<div class="tools-toolbar"><label for="statement-month">{{ tr("Statement month") }}</label><input id="statement-month" v-model="month" type="month" @change="load"><el-button @click="load">{{ tr("Refresh statement") }}</el-button></div>
<p>{{ tr("Invoices across your addresses. Technician accounts see only their completed jobs.") }}</p>
<div v-if="report" class="statement-totals"><b>{{ tr("Invoice total: ¥") }}{{money(report.invoiceTotal)}}</b><b>{{ tr("Gross labour: ¥") }}{{money(report.labourTotal)}}</b></div>
<p class="muted">{{ tr("Settlement records acknowledge gross labour per job for this demonstration. No money is transferred to a bank.") }}</p>
<el-empty v-if="report && !report.lines.length" :description="tr('No completed invoices for this month.')" :image-size="70"/>
<article v-for="row in report?.lines" :key="row.ticketId" class="tools-row">
<div><RouterLink :to="`/tickets/${row.ticketId}`" @click="opened=false"><b>{{row.ticketNumber}}</b></RouterLink><p>{{row.customer}} {{ tr("· Address") }} {{row.addressId}} · {{row.technician}}</p><p>{{ tr("Labour ¥") }}{{money(row.labour)}} {{ tr("· Parts ¥") }}{{money(row.parts)}} {{ tr("· Total ¥") }}{{money(row.total)}}</p></div>
<el-tag v-if="row.settled" type="success">{{ tr("Settlement acknowledged") }}</el-tag><el-button v-else-if="auth.user?.role==='ADMIN'" @click="settle(row)">{{ tr("Acknowledge settlement") }}</el-button><span v-else class="muted">{{ tr("Settlement pending") }}</span>
</article>
</el-tab-pane>
<el-tab-pane v-if="auth.user?.role==='ADMIN'" :label="tr('Catalog & skills')" name="maintenance">
<h3>{{ tr("Catalog prices") }}</h3><p>{{ tr("Set the base price. Central markup is managed in the dispatch board’s Governance lab.") }}</p>
<article v-for="part in catalog" :key="part.code" class="tools-row"><div><b>{{part.name}}</b><p>{{part.category}} · {{part.availableStock}} {{ tr("available") }}</p></div><div class="tools-toolbar"><el-input-number v-model="part.basePrice" :min="0" :max="1000000" :precision="2" :aria-label="`Base price for ${part.name}`"/><el-button @click="savePrice(part)">{{ tr("Save price") }}</el-button></div></article>
<h3>{{ tr("Technician certifications & coverage") }}</h3>
<article v-for="t in technicians" :key="t.id" class="tools-row skill-row"><b>{{t.name}}</b><el-select v-model="t.certifications" multiple :aria-label="`Certifications for ${t.name}`"><el-option v-for="c in ['REFRIGERATION','LAUNDRY','KITCHEN']" :key="c" :label="tr(c)" :value="c"/></el-select><el-select v-model="t.zones" multiple :aria-label="`Zones for ${t.name}`"><el-option v-for="z in ['Zone A','Zone B','Zone C']" :key="z" :label="tr(z)" :value="z"/></el-select><el-button @click="saveSkills(t)">{{ tr("Save skills") }}</el-button></article>
<p class="muted">{{ tr("Removing coverage is blocked while a technician has future assignments. Six daily slots and the 4 / 24 / 48-hour SLA tiers follow the approved business rules.") }}</p>
</el-tab-pane>
</el-tabs>
</div>
<template #footer><el-button @click="opened=false">{{ tr("Done") }}</el-button></template>
</el-dialog>
</template>
<style scoped>
.tools-toolbar{display:flex;gap:12px;align-items:center;flex-wrap:wrap}.tools-toolbar input{padding:8px;border:1px solid #d9e0e8;border-radius:6px}.tools-row{display:flex;align-items:center;justify-content:space-between;gap:16px;padding:18px 0;border-bottom:1px solid #e7ebef}.tools-row p{margin:6px 0;color:#64748b}.statement-totals{display:flex;gap:28px;flex-wrap:wrap;margin:20px 0}.skill-row{flex-wrap:wrap}.skill-row>b{width:100%}.skill-row .el-select{width:36%;min-width:160px}@media(max-width:600px){.tools-row{align-items:stretch;flex-direction:column}.skill-row .el-select{width:100%}.tools-toolbar .el-input-number{width:160px}}
</style>
