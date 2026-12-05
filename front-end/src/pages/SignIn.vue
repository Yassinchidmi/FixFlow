<script setup>
import LanguageSelector from '../components/LanguageSelector.vue'
import { tr, locale } from '../i18n'
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { ElMessage } from 'element-plus'
import { ArrowRight, CircleCheck, Lock, Tools } from '@element-plus/icons-vue'

const auth = useAuthStore(); const router=useRouter(); const route=useRoute(); const busy=ref(false); const showPass=ref(false)
const signupOpen=ref(false);const signup=reactive({fullName:'',phone:'',password:'',zoneCode:'Zone A',postcode:'100001',addressLine:''})
async function createAccount(){busy.value=true;try{await auth.registerAccount(signup);ElMessage.success(tr('Account created. Add an appliance to book your first visit.'));router.replace('/booking')}catch(e){ElMessage.error(e.message)}finally{busy.value=false}}
const form=reactive({phone:'13900000001',password:'FixFlow!23'})
const demos=[
 {label:'Customer',phone:'13900000001',hint:'Mia Chen'},
 {label:'Dispatcher',phone:'13800000001',hint:'Dispatch desk'},
 {label:'Technician',phone:'13700000001',hint:'Alex Rivera'},
 {label:'Administrator',phone:'13800000002',hint:'Operations'}
]
function selectDemo(item){form.phone=item.phone;form.password='FixFlow!23'}
async function submit(){if(!/^\d{8,15}$/.test(form.phone)){ElMessage.warning(tr('Enter a valid phone number.'));return}if(!form.password){ElMessage.warning(tr('Enter your password.'));return}busy.value=true;try{await auth.signIn({phone:form.phone,password:form.password});ElMessage.success(tr('Welcome back to FixFlow.'));router.replace(route.query.next || (['DISPATCHER','ADMIN','TECHNICIAN'].includes(auth.user.role)?'/dispatch':'/booking'))}catch(e){ElMessage.error(e.message)}finally{busy.value=false}}
</script>
<template>
  <div class="signin-page">
    <section class="signin-story">
      <div class="story-top"><RouterLink to="/sign-in" class="signin-brand"><span class="brand-mark"><Tools :size="19" /></span><span>fixflow</span></RouterLink><span class="edition-tag">{{ tr("FIELD SERVICE PLATFORM") }}</span></div>
      <div class="story-content">
        <div class="eyebrow"><span class="eyebrow-line"></span>{{ tr("REPAIR OPERATIONS, IN SYNC") }}</div>
        <h1>{{ tr("Every repair.") }}<br /><em>{{ tr("Right on time.") }}</em></h1>
        <p class="story-lead">{{ tr("A clear view of every visit, every technician, and every part — from the first booking to the final invoice.") }}</p>
        <div class="story-points"><div><span class="point-icon"><CircleCheck /></span><span><b>{{ tr("Certified technicians") }}</b><small>{{ tr("Matched by skill and service zone") }}</small></span></div><div><span class="point-icon"><Lock /></span><span><b>{{ tr("Capacity, held with care") }}</b><small>{{ tr("Visits and parts are reserved together") }}</small></span></div></div>
      </div>
      <div class="story-bottom"><span>{{ tr("FIXFLOW HOME SERVICES") }}</span><span>{{ tr("© 2026 FixFlow") }}</span></div>
      <div class="story-orbit orbit-one"></div><div class="story-orbit orbit-two"></div>
    </section>
    <section class="signin-panel">
      <div class="signin-form-wrap">
        <LanguageSelector />
        <div class="form-heading"><span class="mobile-brand"><span class="brand-mark"><Tools :size="18" /></span>fixflow</span><span class="eyebrow">{{ tr("WELCOME BACK") }}</span><h2>{{ tr("Sign in to your workspace") }}</h2><p>{{ tr("Enter your account details to continue.") }}</p></div>
        <el-form class="signin-form" @submit.prevent="submit">
          <el-form-item :label="tr('Phone number')"><el-input v-model="form.phone" size="large" :placeholder="tr('Your phone number')" autocomplete="username" @keyup.enter="submit"><template #prefix><span class="phone-prefix">+86</span></template></el-input></el-form-item>
          <el-form-item :label="tr('Password')"><el-input v-model="form.password" size="large" :type="showPass?'text':'password'" :placeholder="tr('Enter your password')" autocomplete="current-password" @keyup.enter="submit"><template #suffix><button type="button" class="text-toggle" @click="showPass=!showPass">{{ tr(showPass?'Hide':'Show') }}</button></template></el-input></el-form-item>
          <button type="button" class="forgot-link" @click="ElMessage.info(tr('Ask your workspace administrator to reset your password.'))">{{ tr("Forgot password?") }}</button>
          <el-button class="signin-submit" type="primary" size="large" :loading="busy" @click="submit">{{ tr("Sign in") }} <el-icon v-if="!busy"><ArrowRight /></el-icon></el-button>
        </el-form>
        <el-button class="full-width" @click="signupOpen=true">{{ tr("Create a customer account") }}</el-button>
        <div class="demo-access"><div class="demo-heading"><span>{{ tr("DEMO ACCESS") }}</span><span>{{ tr("Choose a role to autofill") }}</span></div><div class="demo-grid"><button v-for="demo in demos" :key="demo.phone" type="button" class="demo-chip" @click="selectDemo(demo)"><span class="demo-avatar">{{ demo.label.slice(0,1) }}</span><span><b>{{ tr(demo.label) }}</b><small>{{ tr(demo.hint) }}</small></span></button></div><p class="demo-password">{{ tr("Password for demo accounts:") }} <b>FixFlow!23</b></p></div>
        <p class="signin-footer">{{ tr("Local demonstration workspace · Payments are simulated.") }}</p>
      </div>
    </section>
    <el-dialog v-model="signupOpen" :title="tr('Create your FixFlow account')" width="min(560px, 94vw)">
      <el-form label-position="top" @submit.prevent="createAccount"><div class="form-grid">
        <el-form-item :label="tr('Full name')"><el-input v-model="signup.fullName" maxlength="120" autocomplete="name"/></el-form-item>
        <el-form-item :label="tr('Phone number')"><el-input v-model="signup.phone" maxlength="15" autocomplete="tel"/></el-form-item>
        <el-form-item :label="tr('Password (at least 8 characters)')" class="field-span"><el-input v-model="signup.password" type="password" show-password maxlength="72" autocomplete="new-password"/></el-form-item>
        <el-form-item :label="tr('Service zone')"><el-select v-model="signup.zoneCode"><el-option :label="tr('Zone A')" value="Zone A"/><el-option :label="tr('Zone B')" value="Zone B"/></el-select></el-form-item>
        <el-form-item :label="tr('Postcode')"><el-input v-model="signup.postcode" maxlength="6"/></el-form-item>
        <el-form-item :label="tr('Service address')" class="field-span"><el-input v-model="signup.addressLine" maxlength="240"/></el-form-item>
      </div><p class="muted">{{ tr("New accounts start at zero. You can add simulated balance from the booking page.") }}</p></el-form>
      <template #footer><el-button @click="signupOpen=false">{{ tr("Cancel") }}</el-button><el-button type="primary" :loading="busy" @click="createAccount">{{ tr("Create account") }}</el-button></template>
    </el-dialog>
  </div>
</template>
