import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { api } from '../api/fixflow'

export const useAuthStore = defineStore('auth', () => {
  const token = ref(localStorage.getItem('fixflow.token') || '')
  let savedUser=null;try{savedUser=JSON.parse(localStorage.getItem('fixflow.user')||'null')}catch{localStorage.removeItem('fixflow.user');localStorage.removeItem('fixflow.token')}
  const user = ref(savedUser)
  const signedIn = computed(() => Boolean(token.value && user.value))
  async function signIn(credentials) {
    const result = await api.login(credentials)
    token.value = result.token
    user.value = result.account
    localStorage.setItem('fixflow.token', result.token)
    localStorage.setItem('fixflow.user', JSON.stringify(result.account))
    return result.account
  }
  async function registerAccount(details) {
    const result=await api.register(details);token.value=result.token;user.value=result.account;
    localStorage.setItem('fixflow.token',result.token);localStorage.setItem('fixflow.user',JSON.stringify(result.account));return result.account;
  }
  function signOut() {
    token.value = ''
    user.value = null
    localStorage.removeItem('fixflow.token')
    localStorage.removeItem('fixflow.user')
  }
  return { token, user, signedIn, signIn, registerAccount, signOut }
})
