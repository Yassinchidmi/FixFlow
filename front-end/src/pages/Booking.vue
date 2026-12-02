<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { api } from '../api/fixflow'
import { Calendar, Check, Clock, Lock, Plus, Refrigerator, Tools, Money } from '@element-plus/icons-vue'

const auth=useAuthStore(),router=useRouter(),loading=ref(false),saving=ref(false),registerOpen=ref(false),registerBusy=ref(false)
const appliances=ref([]),addresses=ref([]),preview=ref(null),candidates=ref([]),selectedCandidate=ref(null),selectedSlot=ref(null),error=ref('')
const today=new Date().toISOString().slice(0,10)
const form=reactive({applianceId:'',serviceDate:today,priority:'STANDARD',partCode:'',faultCode:'GENERAL',description:''})
const appliance= computed(()=>appliances.value.find(a=>a.id===Number(form.applianceId)))
const slots=computed(()=>selectedCandidate.value?.openSlots||[])
const partOptions=computed(()=>{const category=appliance.value?.category;const catalog={REFRIGERATION:[{code:'FRIDGE_COMPRESSOR',label:'Compressor',price:'CNY 980'},{code:'FRIDGE_CONTROL',label:'Control board',price:'CNY 680'},{code:'FRIDGE_FAN',label:'Evaporator fan',price:'CNY 420'}],LAUNDRY:[{code:'WASHER_PUMP',label:'Drain pump',price:'CNY 380'},{code:'WASHER_BELT',label:'Drive belt',price:'CNY 240'},{code:'WASHER_VALVE',label:'Water inlet valve',price:'CNY 310'}],KITCHEN:[{code:'DISHWASHER_PUMP',label:'Dishwasher pump',price:'CNY 520'},{code:'OVEN_ELEMENT',label:'Heating element',price:'CNY 460'}]};return catalog[category]||[]})
const quote=computed(()=>preview.value?.part)
const estimatedTotal=computed(()=>preview.value?.estimatedTotal||0)
const register=reactive({category:'REFRIGERATION',brand:'',model:'',serialNumber:'',addressId:''})
const categoryOptions=[{label:'Refrigerator',value:'REFRIGERATION',part:'FRIDGE_COMPRESSOR',icon:Refrigerator},{label:'Washer / dryer',value:'LAUNDRY',part:'WASHER_PUMP',icon:Tools},{label:'Kitchen appliance',value:'KITCHEN',part:'DISHWASHER_PUMP',icon:Money}]
function money(value){return new Intl.NumberFormat('en-US',{style:'currency',currency:'CNY',maximumFractionDigits:0}).format(Number(value||0))}
function dateLabel(value){return new Intl.DateTimeFormat('en',{weekday:'short',month:'short',day:'numeric'}).format(new Date(`${value}T12:00:00`))}
async function loadAppliances(){loading.value=true;error.value='';try{const [items,addr]=await Promise.all([api.appliances(auth.user.id),api.addresses(auth.user.id)]);appliances.value=items||[];addresses.value=addr||[];if(!form.applianceId&&appliances.value.length)form.applianceId=String(appliances.value[0].id);if(!register.addressId&&addresses.value.length)register.addressId=String(addresses.value[0].id);if(!appliances.value.length)error.value='Add an appliance to your account before you book a visit.'}catch(e){error.value=e.message}finally{loading.value=false}}
async function refreshPreview(){if(!form.applianceId)return;loading.value=true;error.value='';preview.value=null;selectedCandidate.value=null;selectedSlot.value=null;try{preview.value=await api.bookingPreview({applianceId:form.applianceId,date:form.serviceDate,priority:form.priority,partCode:form.partCode||undefined});candidates.value=preview.value.candidates||[];form.partCode=preview.value.part?.code||form.partCode;if(candidates.value.length)selectedCandidate.value=candidates.value[0];selectedSlot.value=selectedCandidate.value?.openSlots?.[0]||null}catch(e){error.value=e.message}finally{loading.value=false}}
watch(()=>form.applianceId,async()=>{form.partCode='';await refreshPreview()})
watch(()=>[form.serviceDate,form.priority,form.partCode],()=>{if(form.applianceId)refreshPreview()})
watch(selectedCandidate,()=>{selectedSlot.value=selectedCandidate.value?.openSlots?.[0]||null})
async function submitBooking(){if(!form.applianceId){ElMessage.warning('Choose an appliance first.');return}if(!selectedCandidate.value||!selectedSlot.value){ElMessage.warning('Choose an available technician and visit window.');return}if(!form.description.trim()){ElMessage.warning('Describe what is wrong with the appliance.');return}saving.value=true;try{const result=await api.book({applianceId:Number(form.applianceId),faultCode:form.faultCode,description:form.description.trim(),priority:form.priority,serviceDate:form.serviceDate,timeWindow:selectedSlot.value.window,technicianId:selectedCandidate.value.technician.id,partCode:form.partCode,idempotencyKey:crypto.randomUUID(),priceCap:3000});ElMessage.success(result.message);router.push(`/tickets/${result.id}`)}catch(e){ElMessage.error(e.message);await refreshPreview()}finally{saving.value=false}}
async function addAppliance(){if(!register.brand.trim()||!register.model.trim()||!register.addressId){ElMessage.warning('Complete the appliance details and choose an address.');return}registerBusy.value=true;try{await api.addAppliance(auth.user.id,{...register,addressId:Number(register.addressId)});ElMessage.success('Appliance added to your account.');registerOpen.value=false;register.brand='';register.model='';register.serialNumber='';await loadAppliances();await refreshPreview()}catch(e){ElMessage.error(e.message)}finally{registerBusy.value=false}}
onMounted(async()=>{await loadAppliances();if(form.applianceId)await refreshPreview()})
</script>
<template>
  <div class="page-stack booking-page">
    <section class="page-intro booking-intro"><div><div class="eyebrow"><span class="eyebrow-line"></span>REPAIR VISIT</div><h1>Book a service visit</h1><p>We’ll match your appliance with a certified technician and secure the parts before confirming.</p></div><el-button class="soft-button" @click="registerOpen=true"><el-icon><Plus /></el-icon> Add appliance</el-button></section>
    <el-alert v-if="error" :title="error" type="error" show-icon :closable="false" class="inline-alert" />
    <div class="booking-layout">
      <section class="booking-form-card surface-card">
        <div class="card-heading"><div><span class="step-label">STEP 01</span><h2>Tell us about the repair</h2><p>Choose the appliance and a visit window that works for you.</p></div><span class="step-number">01</span></div>
        <div class="form-grid">
          <div class="field-span"><label class="field-label">Appliance</label><el-select v-model="form.applianceId" placeholder="Select a registered appliance" size="large" :loading="loading" class="full-width"><el-option v-for="item in appliances" :key="item.id" :value="String(item.id)" :label="`${item.brand} ${item.model}`"><div class="appliance-option"><span class="mini-appliance-icon"><el-icon><Refrigerator v-if="item.category==='REFRIGERATION'" /><Tools v-else /></el-icon></span><span><b>{{ item.brand }} {{ item.model }}</b><small>{{ item.category.toLowerCase().replace('_',' ') }} · {{ item.address?.zoneCode }}</small></span></div></el-option></el-select></div>
          <div><label class="field-label">Service date</label><el-date-picker v-model="form.serviceDate" type="date" value-format="YYYY-MM-DD" :disabled-date="d=>d<new Date(new Date().setHours(0,0,0,0))" placeholder="Choose a date" size="large" class="full-width" /></div>
          <div><label class="field-label">Service priority</label><el-select v-model="form.priority" size="large" class="full-width"><el-option label="Emergency · 4 hour SLA" value="EMERGENCY"/><el-option label="Standard · 24 hour SLA" value="STANDARD"/><el-option label="Scheduled · 48 hour SLA" value="SCHEDULED"/></el-select></div>
          <div><label class="field-label">Likely spare part</label><el-select v-model="form.partCode" size="large" class="full-width" placeholder="Choose a part for a faster estimate"><el-option v-for="part in partOptions" :key="part.code" :label="`${part.label} · ${part.price}`" :value="part.code" /></el-select></div>
          <div class="field-span"><label class="field-label">What’s happening?</label><el-input v-model="form.description" type="textarea" :rows="3" maxlength="500" show-word-limit placeholder="Describe the issue, when it started, and anything you’ve already tried." /></div>
          <div class="field-span"><div class="availability-header"><div><label class="field-label">Choose a certified technician</label><p class="field-hint">Matched to {{ appliance?.address?.zoneCode || 'your service zone' }} and {{ appliance?.category?.toLowerCase().replace('_',' ') || 'your appliance' }}.</p></div><span v-if="candidates.length" class="match-count">{{ candidates.length }} {{ candidates.length===1?'match':'matches' }}</span></div>
            <div v-if="loading" class="loading-line"><el-skeleton :rows="2" animated /></div>
            <div v-else-if="candidates.length" class="technician-grid"><button v-for="item in candidates" :key="item.technician.id" class="technician-card" :class="{ chosen:selectedCandidate?.technician.id===item.technician.id }" @click="selectedCandidate=item"><span class="tech-avatar">{{ item.technician.name.split(' ').map(n=>n[0]).join('') }}</span><span class="tech-info"><b>{{ item.technician.name }}</b><small>{{ item.technician.certifications.map(c=>c.toLowerCase()).join(' · ') }}</small><small class="tech-rating">★ {{ item.technician.rating }} <i>·</i> {{ item.openSlots.length }} windows</small></span><span class="select-check"><el-icon><Check /></el-icon></span></button></div>
            <el-empty v-else description="No certified technician slots for this date." :image-size="64" />
          </div>
          <div class="field-span"><div class="availability-header"><div><label class="field-label">Available windows</label><p class="field-hint">Your selected window will be held while the booking is secured.</p></div><span v-if="selectedSlot" class="field-hint"><el-icon><Clock /></el-icon> 2 hour visit</span></div>
            <div v-if="slots.length" class="slot-grid"><button v-for="slot in slots" :key="slot.id" class="slot-option" :class="{ chosen:selectedSlot?.id===slot.id }" @click="selectedSlot=slot"><span>{{ slot.window }}</span><span class="slot-check"><el-icon><Check /></el-icon></span></button></div><el-empty v-else description="Select a technician with an open window." :image-size="52" />
          </div>
        </div>
      </section>
      <aside class="booking-summary surface-card">
        <div class="summary-top"><span class="step-label">STEP 02</span><span class="secure-pill"><el-icon><Lock /></el-icon> Secure booking</span></div>
        <h2>Price preview</h2><p class="summary-sub">Your final quote is confirmed after diagnosis.</p>
        <div class="summary-appliance" v-if="appliance"><span class="summary-appliance-icon"><el-icon><Refrigerator v-if="appliance.category==='REFRIGERATION'"/><Tools v-else/></el-icon></span><span><b>{{ appliance.brand }} {{ appliance.model }}</b><small>{{ appliance.address?.zoneCode }} · {{ appliance.address?.line }}</small></span></div>
        <div class="price-lines"><div><span>Diagnostic visit</span><b>{{ money(preview?.diagnosticFee) }}</b></div><div><span>Estimated labour</span><b>{{ money(preview?.estimatedLabour) }}</b></div><div><span>{{ quote?.name || 'Expected spare part' }} <small v-if="quote?.markupPercent">({{ quote.markupPercent}}% margin)</small></span><b>{{ money(quote?.unitPrice) }}</b></div><div class="price-total"><span>Estimated total</span><b>{{ money(estimatedTotal) }}</b></div></div>
        <div v-if="quote" class="stock-note" :class="quote.availableStock>0?'stock-good':'stock-low'"><span class="stock-dot"></span><span v-if="quote.availableStock>0">{{ quote.availableStock }} part{{ quote.availableStock===1?'':'s' }} available · held when booking</span><span v-else>Out of stock · expected {{ quote.expectedArrivalDate }}</span></div>
        <div class="sla-card"><span class="sla-icon"><el-icon><Clock /></el-icon></span><span><b>{{ form.priority.toLowerCase() }} response</b><small>{{ form.priority==='EMERGENCY'?'4':form.priority==='SCHEDULED'?'48':'24' }} hour service-level target</small></span></div>
        <el-button type="primary" class="book-submit" size="large" :loading="saving" :disabled="!appliances.length" @click="submitBooking">Confirm booking <el-icon><Check /></el-icon></el-button>
        <p class="summary-footnote">No payment is taken now. A simulated authorization protects your visit and parts.</p>
      </aside>
    </div>
    <el-dialog v-model="registerOpen" title="Add an appliance" width="min(520px, 94vw)" class="fixflow-dialog">
      <div class="form-grid register-grid"><div><label class="field-label">Appliance type</label><el-select v-model="register.category" size="large" class="full-width"><el-option v-for="item in categoryOptions" :key="item.value" :label="item.label" :value="item.value"/></el-select></div><div><label class="field-label">Service address</label><el-select v-model="register.addressId" size="large" class="full-width"><el-option v-for="address in addresses" :key="address.id" :label="`${address.zoneCode} · ${address.line}`" :value="String(address.id)"/></el-select></div><div><label class="field-label">Brand</label><el-input v-model="register.brand" size="large" placeholder="e.g. Samsung"/></div><div><label class="field-label">Model</label><el-input v-model="register.model" size="large" placeholder="Model number"/></div><div class="field-span"><label class="field-label">Serial number <span class="muted">optional</span></label><el-input v-model="register.serialNumber" size="large" placeholder="Serial number"/></div></div>
      <template #footer><el-button @click="registerOpen=false">Cancel</el-button><el-button type="primary" :loading="registerBusy" @click="addAppliance">Save appliance</el-button></template>
    </el-dialog>
  </div>
</template>
