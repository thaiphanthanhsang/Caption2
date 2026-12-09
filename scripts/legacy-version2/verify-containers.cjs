// Run AFTER: docker compose --profile demo up -d --build
// Reads the public local demo, tests auth/refresh/SSE and requests one reset email.
// Business fixtures and passwords are preserved. Tokens/mail bodies are never logged.
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const base = process.env.OFFICEHOURS_DEMO_URL || 'http://localhost:3002';
assert.ok(['localhost','127.0.0.1'].includes(new URL(base).hostname), 'Local demo only');
const prefix = '/api/auth/office-hours';
const password = 'OfficeHours@2026';
const delay = ms => new Promise(resolve => setTimeout(resolve,ms));
function client() {
  const jar = new Map();
  return { jar,
    async request(url, method='GET', body, expected=200) {
      const response=await fetch(base+url,{method,headers:{'Content-Type':'application/json',Origin:base,
        Cookie:[...jar].map(([k,v])=>`${k}=${v}`).join('; ')},
        body:body===undefined?undefined:JSON.stringify(body),signal:AbortSignal.timeout(45000)});
      for(const cookie of response.headers.getSetCookie()) {
        const [pair]=cookie.split(';'), i=pair.indexOf('=');
        if(pair.slice(i+1))jar.set(pair.slice(0,i),pair.slice(i+1)); else jar.delete(pair.slice(0,i));
      }
      const text=await response.text(); let value;
      try {value=text?JSON.parse(text):undefined;} catch {value=text;}
      assert.equal(response.status,expected,`${method} ${url}: ${String(JSON.stringify(value)).slice(0,250)}`);
      return {value,response};
    },
    async api(url,method='GET',body,expected=200) {return (await this.request(prefix+url,method,body,expected)).value;},
  };
}
async function login(email) {
  const c=client(), {value,response}=await c.request('/api/auth/login','POST',{email:email+'@officehours.test',password});
  assert.ok(value.user.id); assert.equal(value.accessToken,undefined);
  assert.ok(response.headers.getSetCookie().some(v=>v.startsWith('oh_v2_access_token=')&&/HttpOnly/i.test(v)));
  c.user=value.user; return c;
}
async function main() {
  const checks=[], sessions={};
  for(const name of ['admin','lecturer','lecturer2','lecturer3','student','student2','student3','student4','student5','student6']) sessions[name]=await login(name);
  checks.push('10 demo logins through container BFF; httpOnly cookies; no browser JWT');
  const admin=sessions.admin,student=sessions.student;
  const semester=await admin.api('/semesters/active'); assert.equal(semester.isActive ?? semester.active,true);
  const users=await admin.api('/users?size=100'); assert.equal(users.totalElements,10);
  assert.equal((await admin.api('/lecturers?size=100')).totalElements,3);
  const group=(await sessions.student2.api('/bookings')).content.find(b=>b.group);
  assert.ok(group); assert.equal((await sessions.student3.api(`/bookings/${group.id}`)).id,group.id);
  const hidden=await sessions.student5.api(`/bookings/${group.id}`,'GET',undefined,404); assert.equal(hidden.status,404);assert.ok(hidden.code);
  const series=await sessions.student6.api('/bookings/recurring');assert.equal(series[0].occurrences.length,3);
  assert.equal((await sessions.student3.api('/waitlist/me')).length,1);
  checks.push('Seeded users/semester/group membership privacy/recurring/waitlist');
  for(const report of ['advisor-load','no-show-rate','equity','policy-comparison']) await admin.api('/admin/analytics/'+report);
  assert.equal((await admin.api('/admin/analytics/no-show-rate')).noShow,1);
  const denied=await student.api('/admin/analytics/equity','GET',undefined,403);assert.equal(denied.status,403);assert.ok(denied.code);
  const policies=await admin.api('/allocation-policies');assert.equal(policies.length,4);
  const experiments=await admin.api('/research/experiments?size=100');assert.equal(experiments.totalElements,1);
  const experiment=await admin.api(`/research/experiments/${experiments.content[0].id}`);assert.equal(experiment.results.length,4);
  assert.equal((await admin.api(`/research/experiments/${experiment.id}/replay`,'POST')).matches,true);
  for (const origin of ['https://foreign.example','http://localhost:3001','null']) {
    const response=await fetch(base+prefix+`/research/experiments/${experiment.id}/replay`,{method:'POST',
      headers:{Origin:origin,Cookie:[...admin.jar].map(([k,v])=>`${k}=${v}`).join('; ')}});
    assert.equal(response.status,403,'Foreign/malformed origins must stay blocked');
  }
  for(const format of ['json','csv']) {
    const exported=await admin.request(`${prefix}/research/experiments/${experiment.id}/export?format=${format}`);
    assert.ok(exported.response.headers.get('content-disposition').includes('attachment'));
    assert.ok(format==='json'?exported.value.rawResults.length===4:exported.value.includes('waitlistEntryId'));
  }
  checks.push('Admin reports/403 ProblemDetail; four policies; saved research replay; JSON/CSV streaming');
  const oldRefresh=student.jar.get('oh_v2_refresh_token');student.jar.delete('oh_v2_access_token');
  await Promise.all([student.api('/bookings'),student.api('/notifications'),student.api('/users/me/dashboard-summary')]);
  assert.notEqual(student.jar.get('oh_v2_refresh_token'),oldRefresh);checks.push('Three parallel BFF requests refresh the cookie session');
  const abort=new AbortController(), timeout=setTimeout(()=>abort.abort(),15000);
  try {
    const response=await fetch(base+prefix+'/notifications/stream',{headers:{Cookie:[...student.jar].map(([k,v])=>`${k}=${v}`).join('; ')},signal:abort.signal});
    assert.equal(response.status,200);assert.match(response.headers.get('content-type'),/text\/event-stream/);
    const chunk=await response.body.getReader().read();assert.ok(new TextDecoder().decode(chunk.value).includes('data:'));
    checks.push('SSE data traverses backend and production Next container');
  } finally {clearTimeout(timeout);abort.abort();}
  const mailbox='http://localhost:8026/api/v1/messages';
  const before=await (await fetch(mailbox)).json();
  await student.request('/api/auth/forgot-password','POST',{email:'student@officehours.test'},202);
  let delivered=false;
  for(let attempt=0;attempt<30;attempt++) {
    const messages=await (await fetch(mailbox)).json();
    if(messages.total>before.total){delivered=true;break;} await delay(1000);
  }
  assert.ok(delivered,'Outbox reset email must be accepted by Mailpit');checks.push('Durable password-reset mail delivered to Mailpit container');
  const html=await (await fetch(base+'/login')).text(), asset=html.match(/src="([^\"]*\/_next\/static\/[^\"]+\.js[^\"]*)"/);
  assert.ok(asset);assert.equal((await fetch(new URL(asset[1].replaceAll('&amp;','&'),base))).status,200);
  checks.push('Standalone JS assets return200');
  if(process.env.OFFICEHOURS_SMOKE_BROWSER_MODULE) {
    const {chromium}=require(process.env.OFFICEHOURS_SMOKE_BROWSER_MODULE);
    const browser=await chromium.launch({executablePath:'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe',headless:true});
    try {
      for(const [email,route,api] of [
        ['admin','/dashboard/admin/research','/research/experiments'],
        ['lecturer','/dashboard/availability','/availability-rules'],
        ['student6','/dashboard/bookings/recurring','/bookings/recurring'],
      ]) {
        const context=await browser.newContext(),page=await context.newPage(),errors=[];
        page.on('pageerror',e=>errors.push(e.message));
        await page.goto(base+'/login');await page.locator('input[type=email]').fill(email+'@officehours.test');
        await page.locator('input[type=password]').fill(password);await page.locator('button[type=submit]').click();
        await page.waitForURL('**/dashboard');const loaded=page.waitForResponse(r=>r.url().includes(api)&&r.status()===200);
        await page.goto(base+route);await loaded;assert.ok((await page.locator('main').innerText()).length>50);assert.deepEqual(errors,[]);
        await context.close();
      }
      checks.push('Edge: actual forms and rendered pages for Admin/Lecturer/Student; no page errors');
    } finally {await browser.close();}
  }
  const evidence={checkedAt:new Date().toISOString(),base,experimentId:experiment.id,checks};
  fs.mkdirSync(path.resolve(__dirname,'../target'),{recursive:true});
  fs.writeFileSync(path.resolve(__dirname,'../target/docker-smoke-result.json'),JSON.stringify(evidence,null,2));
  console.log(JSON.stringify(evidence,null,2));
}
main().catch(error=>{console.error(error.message);process.exitCode=1;});
