const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const {chromium} = require('playwright');
const base = process.env.FIXFLOW_UI_URL || 'http://localhost:5173';
const mode = process.argv[2] || 'language';
const output = path.resolve(__dirname, '../../logs/ai-i18n');
fs.mkdirSync(output, {recursive:true});
let browser, context, page; const errors = [], results = [];
async function check(name, run) { await run(); results.push(name); console.log('PASS', name); }
async function login(phone='13900000001') {
  await page.goto(base+'/sign-in');
  await page.locator('.language-selector').selectOption('en');
  await page.getByPlaceholder('Your phone number').fill(phone);
  await page.getByPlaceholder('Enter your password').fill('FixFlow!23');
  await page.getByRole('button',{name:'Sign in',exact:true}).click();
  await page.waitForURL(u=>!u.pathname.includes('sign-in'));
}
async function logout() {
  await page.locator('.language-selector').selectOption('en');
  await page.locator('.profile-trigger').click();
  await page.getByText('Sign out',{exact:true}).click();
  await page.waitForURL('**/sign-in');
}
async function layouts(name) {
  for(const width of [1440,390,320]) {
    await page.setViewportSize({width,height:900});
    await page.screenshot({path:path.join(output,`${name}-${width}.png`),fullPage:true});
    assert.ok(await page.evaluate(()=>document.documentElement.scrollWidth <= innerWidth+1),`Overflow at ${width}`);
  }
  await page.setViewportSize({width:1440,height:1000});
}
(async()=>{
  browser=await chromium.launch({channel:process.env.FIXFLOW_BROWSER||'chrome',headless:true});
  context=await browser.newContext({viewport:{width:1440,height:1000}}); page=await context.newPage();
  page.setDefaultTimeout(15000); page.on('pageerror',e=>errors.push(e.message));
  if(mode==='language') {
    await check('Chinese sign-in, persisted selection and English fallback',async()=>{
      await page.goto(base+'/sign-in'); await page.locator('.language-selector').selectOption('zh-CN');
      await page.getByRole('heading',{name:'登录您的工作区'}).waitFor(); await page.reload();
      assert.equal(await page.locator('html').getAttribute('lang'),'zh-CN');
      await page.getByPlaceholder('您的手机号码').waitFor(); await layouts('signin-zh');
    });
    await check('Chinese booking and Element Plus dates preserve customer input',async()=>{
      await login(); await page.locator('.technician-card').first().waitFor();
      const description=page.locator('.booking-form-card textarea');await description.fill('Keep my original repair description 原文');
      await page.locator('.language-selector').selectOption('zh-CN');
      await page.getByRole('heading',{name:'预约上门服务',exact:true}).waitFor();
      assert.equal(await description.inputValue(),'Keep my original repair description 原文');
      await page.locator('.el-date-editor input').click(); await page.getByRole('button',{name:'下个月'}).waitFor(); await page.keyboard.press('Escape');
      await layouts('booking-zh');
      await page.locator('.language-selector').selectOption('en');
      await page.getByRole('button',{name:'Confirm booking',exact:true}).waitFor();
      assert.equal(await description.inputValue(),'Keep my original repair description 原文');
    });
    await check('Chinese ticket list, details, statements and operations pages',async()=>{
      await page.goto(base+'/dispatch');await page.locator('.ticket-cell').first().waitFor();
      await page.locator('.language-selector').selectOption('zh-CN');
      await page.getByRole('heading',{name:'您的维修工单'}).waitFor();
      await page.locator('.desktop-table .el-table__body-wrapper .ticket-cell').first().click();
      await page.getByRole('heading',{name:'状态时间线'}).waitFor();await layouts('detail-zh');
      await page.locator('.profile-trigger').click();await page.getByText('账单与管理',{exact:true}).click();
      await page.getByRole('dialog',{name:'账单与管理'}).waitFor();await page.keyboard.press('Escape');
      await logout();await login('13800000002');await page.locator('.language-selector').selectOption('zh-CN');
      await page.getByRole('heading',{name:'调度看板',exact:true}).waitFor();await layouts('dispatch-zh');
      await page.goto(base+'/exceptions');await page.getByRole('heading',{name:'异常队列',exact:true}).waitFor();await layouts('exceptions-zh');
    });
  } else if(mode==='assistant') {
    await login();
    await check('Real gateway enforces login/role and safely reports missing provider key',async()=>{
      const result=await page.evaluate(async()=>{
        const url='http://localhost:7000/service-ticket/assistant/status';
        const anonymous=await fetch(url);
        const authenticated=await fetch(url,{headers:{Authorization:'Bearer '+localStorage.getItem('fixflow.token')}});
        return {anonymous:anonymous.status,body:await authenticated.json()};
      });
      assert.equal(result.anonymous,401);assert.equal(result.body.code,0);
      await page.getByRole('button',{name:'AI assistant',exact:true}).click();
      if(!result.body.data.available) {
        await page.getByText('The AI assistant is not configured yet. You can still book and view tickets.',{exact:true}).waitFor();
        assert.ok(await page.getByRole('button',{name:'Send',exact:true}).isDisabled());
        const disabled=await page.evaluate(async()=> (await fetch('http://localhost:7000/service-ticket/assistant/chat',{
          method:'POST',headers:{'Content-Type':'application/json',Authorization:'Bearer '+localStorage.getItem('fixflow.token')},
          body:JSON.stringify({language:'en',messages:[{role:'user',text:'How do I book?'}]})
        })).json());
        assert.equal(disabled.code,50310);
      }
      await page.getByRole('button',{name:'Close assistant'}).click();
    });
    let captured, mutationCount=0;
    page.on('request',req=>{if(req.method()==='POST'&&/\/service-ticket\/tickets(?:\/|$)/.test(req.url()))mutationCount++;});
    await page.route('**/service-ticket/assistant/status',route=>route.fulfill({json:{code:0,data:{available:true}}}));
    await page.route('**/service-ticket/assistant/chat',async route=>{
      captured=route.request().postDataJSON();
      await route.fulfill({json:{code:0,data:{reply:'Use the booking form. <img src=x onerror=alert(1)>'}}});
    });
    await check('Chat sends selected language, renders plain text and performs no ticket mutations',async()=>{
      await page.locator('.language-selector').selectOption('zh-CN');
      await page.getByRole('button',{name:'AI 助手',exact:true}).click();
      await page.getByRole('textbox',{name:'发送给助手的消息'}).fill('帮我预约维修');
      await page.getByRole('button',{name:'发送',exact:true}).click();
      await page.getByText('Use the booking form. <img src=x onerror=alert(1)>',{exact:true}).waitFor();
      assert.equal(captured.language,'zh-CN');assert.equal(captured.messages.at(-1).text,'帮我预约维修');
      assert.equal(await page.locator('.assistant-message img').count(),0);assert.equal(mutationCount,0);
      await layouts('assistant-zh');
      await page.setViewportSize({width:844,height:390});
      const panel=await page.locator('#assistant-panel').boundingBox();
      assert.ok(panel.y>=0 && panel.y+panel.height<=390,'Assistant fits landscape viewport');
      await page.screenshot({path:path.join(output,'assistant-landscape.png')});
      await page.setViewportSize({width:1440,height:1000});
    });
    await check('My tickets uses authenticated real API, booking requires existing confirmation',async()=>{
      const response=page.waitForResponse(r=>r.url().endsWith('/service-ticket/tickets')&&r.request().method()==='GET');
      await page.locator('.assistant-actions').getByRole('button',{name:'我的工单',exact:true}).click();
      const body=await (await response).json();assert.equal(body.code,0);
      await page.getByText('FixFlow 返回的真实工单',{exact:true}).waitFor();
      assert.equal(await page.locator('.assistant-tickets button').count(),body.data.length);
      await page.getByRole('button',{name:'打开预约表单'}).click();await page.waitForURL('**/booking');assert.equal(mutationCount,0);
    });
    await check('Assistant leaves existing quote-approval controls accessible',async()=>{
      const rows=await page.evaluate(async()=> (await (await fetch('http://localhost:7000/service-ticket/tickets',{
        headers:{Authorization:'Bearer '+localStorage.getItem('fixflow.token')}
      })).json()).data);
      assert.ok(rows.length);
      const id=rows[0].id;
      // Exercise an approval-pending presentation without changing the real ticket.
      await page.route(`**/service-ticket/tickets/${id}`,async route=>{
        const upstream=await route.fetch();const body=await upstream.json();
        assert.equal(body.code,0);body.data.state='APPROVAL_PENDING';body.data.quote=3500;
        await route.fulfill({json:body});
      });
      await page.goto(`${base}/tickets/${id}`);await page.locator('.approval-float').waitFor();
      for(const width of [1440,390,320]) {
        await page.setViewportSize({width,height:900});await page.locator('.approval-float').scrollIntoViewIfNeeded();
        const approval=await page.locator('.approval-float').boundingBox();
        const toggle=await page.locator('#assistant-toggle').boundingBox();
        assert.ok(toggle.y+toggle.height<=approval.y || toggle.x+toggle.width<=approval.x || toggle.x>=approval.x+approval.width,'Assistant overlaps approval controls');
      }
      await page.unroute(`**/service-ticket/tickets/${id}`);await page.setViewportSize({width:1440,height:1000});
      await page.goto(base+'/booking');assert.equal(mutationCount,0);
    });
    await check('Quota errors retain draft and no chat history leaks across logout',async()=>{
      await page.route('**/service-ticket/assistant/chat',route=>route.fulfill({json:{code:42901,message:'The AI provider quota is temporarily exhausted. Please try later.'}}));
      await page.getByRole('button',{name:'AI 助手',exact:true}).click();await page.getByRole('textbox',{name:'发送给助手的消息'}).fill('retry me');
      await page.getByRole('button',{name:'发送',exact:true}).click();await page.getByText('AI 服务额度暂时用尽，请稍后再试。',{exact:true}).waitFor();
      assert.equal(await page.getByRole('textbox',{name:'发送给助手的消息'}).inputValue(),'retry me');
      await page.getByRole('button',{name:'关闭助手'}).click();await logout();await login();
      await page.getByRole('button',{name:'AI assistant',exact:true}).click();assert.equal(await page.locator('.assistant-message').count(),0);
      await page.getByRole('button',{name:'Close assistant'}).click();await logout();await login('13800000001');
      assert.equal(await page.locator('#assistant-toggle').count(),0);
      // Remove the UI-only mock before exercising server authorization.
      await page.unroute('**/service-ticket/assistant/status');
      const real=await page.evaluate(async()=> (await fetch('http://localhost:7000/service-ticket/assistant/status',{headers:{Authorization:'Bearer '+localStorage.getItem('fixflow.token')}})).status);
      assert.equal(real,403);
    });
  } else throw new Error('Use language or assistant');
  assert.deepEqual(errors,[]); console.log(`${results.length} ${mode} feature checks passed.`);
})().catch(async e=>{console.error(e);process.exitCode=1;await page?.screenshot({path:path.join(output,`${mode}-failure.png`),fullPage:true});})
.finally(async()=>{fs.writeFileSync(path.join(output,`${mode}.json`),JSON.stringify({results,errors,passed:!process.exitCode},null,2));await context?.close();await browser?.close();});
