<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { ElMessage } from 'element-plus'
import { ArrowRight, CircleCheck, Lock, Tools } from '@element-plus/icons-vue'

const auth = useAuthStore(); const router=useRouter(); const route=useRoute(); const busy=ref(false); const showPass=ref(false)
const form=reactive({phone:'13900000001',password:'FixFlow!23'})
const demos=[
 {label:'Customer',phone:'13900000001',hint:'Mia Chen'},
 {label:'Dispatcher',phone:'13800000001',hint:'Dispatch desk'},
 {label:'Technician',phone:'13700000001',hint:'Alex Rivera'},
 {label:'Administrator',phone:'13800000002',hint:'Operations'}
]
function selectDemo(item){form.phone=item.phone;form.password='FixFlow!23'}
async function submit(){if(!/^\d{8,15}$/.test(form.phone)){ElMessage.warning('Enter a valid phone number.');return}if(!form.password){ElMessage.warning('Enter your password.');return}busy.value=true;try{await auth.signIn({phone:form.phone,password:form.password});ElMessage.success('Welcome back to FixFlow.');router.replace(route.query.next || (['DISPATCHER','ADMIN'].includes(auth.user.role)?'/dispatch':'/booking'))}catch(e){ElMessage.error(e.message)}finally{busy.value=false}}
</script>
<template>
  <div class="signin-page">
    <section class="signin-story">
      <div class="story-top"><RouterLink to="/sign-in" class="signin-brand"><span class="brand-mark"><Tools :size="19" /></span><span>fixflow</span></RouterLink><span class="edition-tag">FIELD SERVICE PLATFORM</span></div>
      <div class="story-content">
        <div class="eyebrow"><span class="eyebrow-line"></span>REPAIR OPERATIONS, IN SYNC</div>
        <h1>Every repair.<br /><em>Right on time.</em></h1>
        <p class="story-lead">A clear view of every visit, every technician, and every part — from the first booking to the final invoice.</p>
        <div class="story-points"><div><span class="point-icon"><CircleCheck /></span><span><b>Certified technicians</b><small>Matched by skill and service zone</small></span></div><div><span class="point-icon"><Lock /></span><span><b>Capacity, held with care</b><small>Visits and parts are reserved together</small></span></div></div>
      </div>
      <div class="story-bottom"><span>FIXFLOW HOME SERVICES</span><span>© 2026 FixFlow</span></div>
      <div class="story-orbit orbit-one"></div><div class="story-orbit orbit-two"></div>
    </section>
    <section class="signin-panel">
      <div class="signin-form-wrap">
        <div class="form-heading"><span class="mobile-brand"><span class="brand-mark"><Tools :size="18" /></span>fixflow</span><span class="eyebrow">WELCOME BACK</span><h2>Sign in to your workspace</h2><p>Enter your account details to continue.</p></div>
        <el-form class="signin-form" @submit.prevent="submit">
          <el-form-item label="Phone number"><el-input v-model="form.phone" size="large" placeholder="Your phone number" autocomplete="username" @keyup.enter="submit"><template #prefix><span class="phone-prefix">+86</span></template></el-input></el-form-item>
          <el-form-item label="Password"><el-input v-model="form.password" size="large" :type="showPass?'text':'password'" placeholder="Enter your password" autocomplete="current-password" @keyup.enter="submit"><template #suffix><button type="button" class="text-toggle" @click="showPass=!showPass">{{ showPass?'Hide':'Show' }}</button></template></el-input></el-form-item>
          <button type="button" class="forgot-link" @click="ElMessage.info('Ask your workspace administrator to reset your password.')">Forgot password?</button>
          <el-button class="signin-submit" type="primary" size="large" :loading="busy" @click="submit">Sign in <el-icon v-if="!busy"><ArrowRight /></el-icon></el-button>
        </el-form>
        <div class="demo-access"><div class="demo-heading"><span>DEMO ACCESS</span><span>Choose a role to autofill</span></div><div class="demo-grid"><button v-for="demo in demos" :key="demo.phone" type="button" class="demo-chip" @click="selectDemo(demo)"><span class="demo-avatar">{{ demo.label.slice(0,1) }}</span><span><b>{{ demo.label }}</b><small>{{ demo.hint }}</small></span></button></div><p class="demo-password">Password for demo accounts: <b>FixFlow!23</b></p></div>
        <p class="signin-footer">By continuing, you agree to the FixFlow workspace terms and privacy policy.</p>
      </div>
    </section>
  </div>
</template>
