# English / Chinese and customer AI assistant

Implemented on `feature/ai-assistant-i18n`, based on `1eae66a`. Inspection and an exact-file plan preceded application changes. No microservices, existing endpoints, schema, authentication rules, dependency versions, or configuration files were replaced.

## Features

- English remains the default. Choose **中文** on sign-in or in the workspace header. Selection persists in `fixflow.locale`, updates the document language, and uses Element Plus's built-in Chinese locale. Dates and CNY formatting follow the selected language. Existing forms retain their values when switching.
- All five pages, navigation, dialogs, static notifications, status labels and administration controls have Chinese interface text. A small Vue reactive helper uses English strings as stable keys; no additional i18n dependency or DOM rewriting is needed.
- Customer and property-manager accounts get a floating, keyboard-accessible assistant. Conversation state stays in memory, is bounded, and clears when authentication changes. Replies render as plain text.
- The assistant gives general FixFlow guidance. **My tickets** uses the existing authenticated `GET /service-ticket/tickets` API and displays real returned ticket numbers/statuses separately. Ticket data is not included in AI prompts. **Open booking form** opens the existing form; the customer must review it and click **Confirm booking**. The assistant has no mutation tools.
- `GET /service-ticket/assistant/status` reports configuration availability; it does not prove provider connectivity. `POST /service-ticket/assistant/chat` accepts `{language:"en"|"zh-CN", messages:[{role:"user"|"assistant",text:"..."}]}` and returns the existing `{code,message,data:{reply}}` envelope.

## Provider decision and limits

Checked official documentation on **2026-12-05**:

- [Gemini pricing](https://ai.google.dev/gemini-api/docs/pricing): `gemini-2.5-flash-lite` lists free input/output in its free tier. Free-tier submitted content may be used to improve Google's products; the widget discloses this before sending. A free tier is **not unlimited**.
- [Gemini rate limits](https://ai.google.dev/gemini-api/docs/rate-limits): request/token/day limits vary by model, account and project. Check actual allocations in AI Studio; no fixed free quota is promised here.
- [Native generateContent API](https://ai.google.dev/api/generate-content) and [OpenAI compatibility](https://ai.google.dev/gemini-api/docs/openai): both interfaces exist. Native REST with Java 21 `HttpClient` avoids Spring AI dependencies and version upgrades on the existing Spring Boot 3.5.0 stack.
- [Supported regions](https://ai.google.dev/gemini-api/docs/available-regions): availability must be checked for the deploying account and location. Mainland China was absent from the retrieved list. A Chinese UI does not imply Gemini availability in China. Do not rely on this provider for a mainland-China deployment without an eligible supported deployment arrangement.
- [OpenRouter limits](https://openrouter.ai/docs/api-reference/limits) describes model-dependent quotas and per-account free-model allowances, adding another provider/privacy boundary. It was considered but not added. The Groq limits page returned HTTP 403 during research, so its free allocation was not treated as verified.

A subsequent live setup on 2026-12-05 returned HTTP 404 for `gemini-2.5-flash-lite`: Google reported that it is no longer available to new users and recommended `gemini-3.5-flash-lite`. A native `generateContent` request to that replacement model succeeded with the supplied account. The application default is now `gemini-3.5-flash-lite`. The earlier pricing finding for 2.5 does not establish pricing or unlimited quota for 3.5; verify the current model pricing and account allocation in AI Studio.

Gemini is the single optional integration, conditional on account/region eligibility. No automatic provider fallback, paid subscription, or billing activation is performed. Without credentials, the assistant honestly reports that it is not configured; ticket links and booking remain usable.

## Run and demonstrate on Windows

The existing Java 21, Maven, Node and local Nacos installation are sufficient. In PowerShell:

```powershell
cd C:\Users\yassi\Downloads\FixFlow
git switch feature/ai-assistant-i18n
.\scripts\stop-all.ps1 -KeepNacos
.\scripts\build.ps1
.\scripts\run-demo.ps1
```

Stop services before packaging: Windows locks a running JAR. A complete demo restart resets the in-memory business data, as before.

Open `http://localhost:5173` in Chrome. Demo customer: `13900000001`, password `FixFlow!23`.

1. Select **中文**, sign in, and open the booking date picker. Switch back to **English**; entered form values remain unchanged. Reload to demonstrate language persistence.
2. Click **AI assistant**. Without a key, show the configuration notice, then **My tickets** to retrieve real tickets. Click a ticket to open its existing detail page.
3. Click **Open booking form**, fill the existing form, inspect the preview and explicitly confirm. Chat does not submit a ticket.

To enable real AI replies, obtain a Gemini API key in an eligible [Google AI Studio](https://aistudio.google.com/) account, inspect quota and data terms, then set it **only in the backend launch environment**. Do not put it in `VITE_*`, source control, frontend storage, screenshots or chat. PowerShell 7 can prompt without echoing or recording the key in command history:

```powershell
$env:FIXFLOW_AI_API_KEY = Read-Host 'Gemini API key' -MaskInput
$env:FIXFLOW_AI_MODEL = 'gemini-3.5-flash-lite' # optional; this is the default
.\scripts\run-demo.ps1 -Restart
Remove-Item Env:FIXFLOW_AI_API_KEY
```

The running ticket process inherits the key; removing the shell variable does not remove it from that process. Future restarts require setting it again. The integration uses a fixed HTTPS Google host and an API-key header, not a URL query parameter. Scripts need no configuration edits. On Windows PowerShell 5.1 use an OS/process secret configuration mechanism rather than a literal key in command history; `-MaskInput` is a PowerShell 7 option.

With the key configured, reopen the assistant and ask “How do I book a repair?” Switch to 中文 and ask “如何查看我的工单？” The reply language follows the selector for new requests. A quota, network, invalid-key or blocked-response failure is shown without a fabricated answer; regular application features remain available.

## Safety and maintenance boundaries

- The existing gateway authenticates JWTs and replaces identity headers. The existing ticket interceptor still requires the gateway/internal secret; the new controller additionally requires a customer role.
- The server controls system instructions and provider URL. It never accepts a client-supplied system role, API key, account identity or tool request. It sends only chat text, not JWTs, addresses, balances or ticket objects.
- Validation caps nine messages, 2,000 characters per message and 8,000 characters total. The browser sends the current message and at most four truncated historical messages. Provider generation is capped at 600 tokens, with a 3-second connection and 8-second request timeout.
- Per ticket-service process: six requests/account/minute, at most four simultaneous provider calls, and at most 1,000 recent account counters with expiry cleanup. These are local safeguards, not a shared production quota system or spending cap.
- Provider failures return safe envelope messages. Prompts, provider bodies and API keys are not logged by this integration. Model safety-blocked or incomplete responses are not shown as completed answers.
- Model text is probabilistic. Instructions prohibit claiming operations or inventing ticket facts, but cannot guarantee every generated sentence is correct. The UI labels replies as guidance and displays verified ticket results independently. No model output can execute an operation.
- User-entered content, names, catalog records, backend audit notes and unmatched backend messages remain in their original language. Existing chat responses do not get machine-translated when toggling language. Translate new UI text by adding a dictionary entry and calling `tr`; keep API enum values unchanged.

## Files changed

Created:

- `front-end/src/i18n.js`
- `front-end/src/locales/zh-CN.js`
- `front-end/src/components/LanguageSelector.vue`
- `front-end/src/components/AiAssistant.vue`
- `front-end/src/api/assistant.js`
- `front-end/tests/verify-ai-i18n.cjs`
- `service-ticket/src/main/java/com/fixflow/ticket/api/AssistantController.java`
- `service-ticket/src/main/java/com/fixflow/ticket/service/AssistantService.java`
- `service-ticket/src/test/java/com/fixflow/ticket/service/AssistantServiceTest.java`
- `docs/ai-assistant-i18n.md`

Modified:

- `front-end/src/App.vue`: Element Plus locale and assistant mounting.
- `front-end/src/components/AppShell.vue`: language selector and translated navigation/help.
- `front-end/src/components/WorkspaceTools.vue`: translated administration UI.
- `front-end/src/pages/SignIn.vue`, `Booking.vue`, `DispatchBoard.vue`, `ExceptionQueue.vue`, `TicketDetail.vue`: translated presentation text/formatting; existing business actions and payloads retained.
- `front-end/src/api/http.js`: known error translation using the existing interceptor.
- `README.md`: link to this guide.

## Verification

Baseline before feature implementation: frontend production build passed; initial backend packaging failed because Windows locked an already running customer JAR, and an API run timed out during that attempt. After stopping only FixFlow processes and rebuilding, all modules and eight existing unit tests passed, followed by 36 API checks, the recovery fault-injection check, nine browser workflows across six viewport sizes, and the administrator suite.

Final verification on 2026-12-05:

| Check | Result |
| --- | --- |
| Full `mvn clean verify` | PASS, all modules; 18 tests (8 original + 10 assistant) |
| `npm run build` | PASS; existing large-chunk warning remains |
| Language feature checks | PASS, 3 groups; 1440/390/320 px, persistence, date-picker locale and retained form input |
| Assistant feature checks | PASS, 5 groups; real gateway/roles/tickets, mocked generation/quota, plain-text rendering, logout reset, no ticket mutations, quote-approval controls remain accessible, mobile and landscape layouts |
| Original API acceptance | PASS, 36 checks |
| Recovery fault injection | PASS; stock, slot and balance restored after lost response and failed first cleanup |
| Original browser workflows | PASS, 9 workflows; six viewport sizes per required view |
| Original administrator suite | PASS, settlement, catalog, skills and four responsive widths |
| Diff whitespace validation | PASS |

During development, a translation quoting error was fixed before the successful build, and the first language-browser run timed out during Vite's one-time locale dependency optimization; reruns passed. No unresolved regression failures remain in the executed suites. Test evidence is in local `logs/ai-i18n`, `logs/ui`, and the task's `work/ai-i18n` folder; generated logs/screenshots are not committed.

Reproduce the checks (use a fresh complete demo start before the API acceptance suite, which consumes seeded inventory):

```powershell
# Stop before packaging; restart for integration/browser checks.
.\scripts\stop-all.ps1 -KeepNacos
mvn clean verify
.\scripts\run-demo.ps1
node scripts/verify-api.mjs
node scripts/verify-recovery.mjs
cd front-end
npm run build
node tests/verify-ai-i18n.cjs language
node tests/verify-ai-i18n.cjs assistant
node tests/verify-ui.cjs
node tests/verify-admin.cjs
```

Assistant unit tests use a controlled local HTTP provider to exercise native Gemini request formatting, response parsing, validation, authorization, rate limiting, provider errors, blocked responses and timeout handling. Browser tests label successful AI replies as mocked test data; authentication, disabled-provider behavior and ticket reads also exercise the real services. At the initial implementation stage no live generation was verified because no key was configured. On 2026-12-05, after the customer supplied a key, native Gemini generation, a real authenticated FixFlow assistant request, and a real Chrome website chat all passed using `gemini-3.5-flash-lite`. The key was supplied only through the launch environment and is not included in the repository. The runtime model override is set to the same model as the updated source default.
