import http from './http'
export const assistant = {
  status: () => http.get('/service-ticket/assistant/status'),
  chat: (messages, language) => http.post('/service-ticket/assistant/chat', { messages, language })
}
