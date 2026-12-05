<script setup>
import { computed, nextTick, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { assistant } from '../api/assistant'
import { api } from '../api/fixflow'
import { locale, tr } from '../i18n'

const auth = useAuthStore(), router = useRouter(), route = useRoute()
const eligible = computed(() => auth.signedIn && ['CUSTOMER', 'PROPERTY_MANAGER'].includes(auth.user?.role))
const open = ref(false), available = ref(false), checking = ref(false), busy = ref(false), input = ref('')
const messages = ref([]), tickets = ref(null), ticketBusy = ref(false), error = ref(''), ticketError = ref('')
const inputElement = ref(null), conversation = ref(null)
let generation = 0
watch(() => auth.token, () => {
  generation++; open.value = false; available.value = false; messages.value = []; tickets.value = null
  input.value = ''; error.value = ''; ticketError.value = ''; busy.value = false; checking.value = false; ticketBusy.value = false
})
async function show() {
  open.value = true; checking.value = true; error.value = ''; const current = generation
  try { const status = await assistant.status(); if(current === generation) available.value = status.available }
  catch { if(current === generation) error.value = 'The AI assistant is temporarily unavailable. Please use the booking form or My tickets.' }
  finally { if(current === generation) { checking.value = false; await nextTick(); inputElement.value?.focus() } }
}
async function send() {
  const text = input.value.trim()
  if(!text || busy.value || !available.value) return
  const current = generation; busy.value = true; error.value = ''
  const pending = {role:'user',text}
  // Bound provider context independently of the visible transcript (8,000 characters).
  const history = [...messages.value.slice(-4).map(m => ({role:m.role,text:m.text.slice(0,1500)})), pending]
  messages.value = [...messages.value.slice(-19), pending]; input.value = ''
  try {
    const result = await assistant.chat(history, locale.value)
    if(current === generation) messages.value.push({role:'assistant',text:result.reply})
  } catch(e) {
    if(current === generation) { messages.value.pop(); input.value = text; error.value = e.message }
  } finally {
    if(current === generation) {
      busy.value = false; await nextTick(); conversation.value?.scrollTo(0, conversation.value.scrollHeight); inputElement.value?.focus()
    }
  }
}
async function loadTickets() {
  const current = generation; ticketBusy.value = true; ticketError.value = ''; tickets.value = null
  try { const result = await api.tickets(); if(current === generation) tickets.value = result }
  catch { if(current === generation) ticketError.value = 'Unable to load tickets. Please try again.' }
  finally { if(current === generation) ticketBusy.value = false }
}
function navigate(path) { open.value = false; router.push(path) }
function close() { open.value = false; nextTick(() => document.getElementById('assistant-toggle')?.focus()) }
</script>
<template>
  <div v-if="eligible" class="assistant-widget" :class="{ 'ticket-page': route.name === 'ticket' }">
    <button id="assistant-toggle" class="assistant-toggle" :aria-expanded="open" aria-controls="assistant-panel" @click="open ? close() : show()">{{ tr('AI assistant') }}</button>
    <section v-if="open" id="assistant-panel" class="assistant-panel" role="dialog" :aria-label="tr('AI assistant')" @keydown.esc.stop="close">
      <header><b>{{ tr('AI assistant') }}</b><button :aria-label="tr('Close assistant')" @click="close">×</button></header>
      <p class="assistant-notice">{{ tr('AI guidance only. It cannot access or change your account. Verify advice before acting.') }}</p>
      <p class="assistant-privacy">{{ tr('Messages go to Google Gemini. Free-tier messages may be used to improve its products. Do not send personal or payment details.') }}</p>
      <div class="assistant-actions"><button @click="navigate('/booking')">{{ tr('Open booking form') }}</button><button :disabled="ticketBusy" @click="loadTickets">{{ tr('My tickets') }}</button></div>
      <p class="assistant-hint">{{ tr('Review the form and click Confirm booking yourself. Nothing is submitted from this chat.') }}</p>
      <div class="assistant-conversation" ref="conversation" aria-live="polite" :aria-busy="busy || checking || ticketBusy">
        <p v-if="checking">{{ tr('Connecting…') }}</p>
        <p v-else-if="!available">{{ tr('The AI assistant is not configured yet. You can still book and view tickets.') }}</p>
        <div v-if="tickets !== null" class="assistant-tickets"><b>{{ tr('Verified ticket results from FixFlow') }}</b><p v-if="!tickets.length">{{ tr('No tickets yet.') }}</p><button v-for="ticket in tickets" :key="ticket.id" @click="navigate(`/tickets/${ticket.id}`)">{{ ticket.ticketNumber }} · {{ tr(ticket.state.replaceAll('_',' ')) }}</button></div>
        <p v-if="ticketError" role="alert">{{ tr(ticketError) }}</p>
        <div v-for="(message,index) in messages" :key="index" class="assistant-message" :class="message.role"><b>{{ tr(message.role === 'user' ? 'You' : 'AI guidance') }}</b><p>{{ message.text }}</p></div>
        <p v-if="busy">{{ tr('Thinking…') }}</p><p v-if="error" role="alert">{{ tr(error) }}</p>
      </div>
      <form class="assistant-compose" @submit.prevent="send"><textarea ref="inputElement" v-model="input" :aria-label="tr('Message to assistant')" :placeholder="tr('Ask about booking a repair…')" maxlength="2000" rows="2" :disabled="!available || busy || checking"/><button type="submit" :disabled="!available || busy || checking || !input.trim()">{{ tr('Send') }}</button></form>
    </section>
  </div>
</template>
<style scoped>
.assistant-widget{position:fixed;right:20px;bottom:24px;z-index:1990}.assistant-widget.ticket-page{bottom:92px}.ticket-page .assistant-panel{max-height:calc(100dvh - 240px)}.assistant-toggle{background:#173d53;color:white;border:0;border-radius:28px;padding:14px 18px;box-shadow:0 4px 16px #163c5333;cursor:pointer}.assistant-panel{position:absolute;right:0;bottom:58px;width:min(380px,calc(100vw - 24px));max-height:calc(100dvh - 180px);display:flex;flex-direction:column;overflow:auto;background:#fff;border:1px solid #d9e0e8;border-radius:14px;box-shadow:0 10px 40px #173d5333;padding:16px;box-sizing:border-box;color:#24364b}.assistant-panel header{display:flex;align-items:center;justify-content:space-between}.assistant-panel button{cursor:pointer;font:inherit}.assistant-panel header button{border:0;background:transparent;font-size:24px}.assistant-notice,.assistant-privacy,.assistant-hint{font-size:12px;line-height:1.45;margin:6px 0}.assistant-privacy{color:#64748b}.assistant-actions{display:flex;gap:8px;margin:6px 0}.assistant-actions button,.assistant-tickets button{border:1px solid #d9e0e8;background:#f4f8fa;border-radius:6px;padding:7px}.assistant-conversation{overflow:auto;min-height:40px;font-size:13px;overflow-wrap:anywhere}.assistant-message{background:#f1f5f8;padding:9px;border-radius:8px;margin:8px 0}.assistant-message.user{background:#e6f4f0}.assistant-message p{white-space:pre-wrap;margin:5px 0}.assistant-tickets button{display:block;width:100%;margin:5px 0;text-align:left}.assistant-compose{flex-shrink:0;display:flex;gap:8px;margin-top:10px}.assistant-compose textarea{min-width:0;flex:1;resize:none;font:inherit;font-size:13px;border:1px solid #bdcbd5;border-radius:6px;padding:8px}.assistant-compose button{background:#173d53;color:white;border:0;border-radius:6px;padding:8px}.assistant-panel button:disabled{opacity:.5;cursor:default}@media(max-width:768px){.assistant-widget{right:12px;bottom:82px}.assistant-widget.ticket-page{bottom:148px}.assistant-panel{max-height:calc(100dvh - 170px)}}
</style>
