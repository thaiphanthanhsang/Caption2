const assert=require('node:assert/strict'),fs=require('node:fs'),path=require('node:path');
const base='http://localhost:3002',prefix='/api/auth/office-hours',root=path.resolve(__dirname,'../..');
async function login(email){const cookies=new Map();const client={async request(url,method='GET',body){
 const r=await fetch(base+url,{method,headers:{Origin:base,'Content-Type':'application/json',Cookie:[...cookies].map(([k,v])=>k+'='+v).join('; ')},body:body===undefined?undefined:JSON.stringify(body),signal:AbortSignal.timeout(30000)});
 for(const c of r.headers.getSetCookie()){const p=c.split(';')[0],i=p.indexOf('=');cookies.set(p.slice(0,i),p.slice(i+1));}
 const data=await r.json();assert.equal(r.status,200,url+': '+JSON.stringify(data));return data;
 },api(url){return this.request(prefix+url);}};
 await client.request('/api/auth/login','POST',{email,password:'OfficeHours@2026'});return client;}
async function main(){
 const checks=[],admin=await login('admin@officehours.test');
 const users=await admin.api('/users?size=20');assert.ok(users.totalElements>=514);
 assert.ok((await admin.api('/lecturers?size=20')).totalElements>=27);
 const reports={};for(const name of ['advisor-load','no-show-rate','equity','policy-comparison'])reports[name]=await admin.api('/admin/analytics/'+name);
 assert.ok(reports['advisor-load'].length>=27);assert.ok(reports['no-show-rate'].noShow>1);
 checks.push('Admin pagination/directory and all four analytics endpoints accept the larger dataset');
 const experiments=await admin.api('/research/experiments?size=100');assert.ok(experiments.totalElements>=7);
 for(const spec of experiments.content.filter(e=>e.seed>=71101&&e.seed<=71106)){
  const detail=await admin.api('/research/experiments/'+spec.id);assert.equal(detail.results.length,4);
 }
 const lecturer=await login('gv.cntt01@showcase.officehours.test');assert.ok((await lecturer.api('/bookings')).totalElements>50);
 const student=await login('sv.cntt019@showcase.officehours.test');assert.ok((await student.api('/bookings')).totalElements>5);assert.ok((await student.api('/bookings/recurring')).length>0);
 for(const client of [lecturer,student]){await client.api('/notifications');await client.api('/users/me/dashboard-summary');}
 checks.push('New lecturer/student accounts, bookings, notifications, recurring and dashboard summaries work through BFF');
 const {chromium}=require(process.env.OFFICEHOURS_SMOKE_BROWSER_MODULE||path.resolve(__dirname,'../target/browser/node_modules/playwright'));
 const browser=await chromium.launch({executablePath:'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe',headless:true});
 try{for(const [email,route,api,label] of [
  ['admin@officehours.test','/dashboard/admin/research','/research/experiments','admin-research'],
  ['gv.cntt01@showcase.officehours.test','/dashboard/bookings','/bookings','lecturer-bookings'],
  ['sv.cntt019@showcase.officehours.test','/dashboard/bookings/recurring','/bookings/recurring','student-recurring']]){
   const context=await browser.newContext({viewport:{width:1440,height:1000}}),page=await context.newPage(),errors=[];page.on('pageerror',e=>errors.push(e.message));
   await page.goto(base+'/login');await page.locator('input[type=email]').fill(email);await page.locator('input[type=password]').fill('OfficeHours@2026');await page.locator('button[type=submit]').click();await page.waitForURL('**/dashboard');
   const loaded=page.waitForResponse(r=>r.url().includes(prefix+api)&&r.status()===200);await page.goto(base+route);await loaded;assert.ok((await page.locator('main').innerText()).length>50);assert.deepEqual(errors,[]);
   await page.screenshot({path:path.resolve(__dirname,'../target/showcase-'+label+'.png'),fullPage:true});await context.close();
  }}finally{await browser.close();}
 checks.push('Edge renders research, lecturer bookings and recurring with no page errors');
 const result={checkedAt:new Date().toISOString(),users:users.totalElements,experiments:experiments.totalElements,checks};fs.writeFileSync(path.resolve(__dirname,'../target/showcase-ui-result.json'),JSON.stringify(result,null,2));console.log(JSON.stringify(result,null,2));
}
main().catch(e=>{console.error(e.message);process.exitCode=1;});
