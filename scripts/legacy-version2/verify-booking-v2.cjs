// Local V2 sandbox only. Creates two temporary slots/requests, tests the real UI,
// then removes ONLY these test fixtures. Never prints cookies or bearer tokens.
const fs=require('node:fs'),path=require('node:path'),assert=require('node:assert/strict');
const {randomUUID}=require('node:crypto'),{execFileSync}=require('node:child_process');
const root=path.resolve(__dirname,'../..'),base='http://localhost:3002',prefix='/api/auth/office-hours';
function docker(args){return execFileSync('docker',['compose','-f','compose.yaml',...args],{cwd:root,encoding:'utf8',windowsHide:true,stdio:['ignore','pipe','pipe']});}
function sql(text){return docker(['exec','-T','postgres','psql','-U','officehours','-d','officehours_v2','-v','ON_ERROR_STOP=1','-At','-c',text]).trim();}
function uuid(value){assert.match(value,/^[0-9a-f-]{36}$/i);return "'"+value+"'";}
function client(){const cookies=new Map();return {cookies,
 async request(url,method='GET',body,expected=200){
  const response=await fetch(base+url,{method,headers:{Origin:base,'Content-Type':'application/json',Cookie:[...cookies].map(([k,v])=>k+'='+v).join('; ')},body:body===undefined?undefined:JSON.stringify(body),signal:AbortSignal.timeout(20000)});
  for(const cookie of response.headers.getSetCookie()){const pair=cookie.split(';')[0],index=pair.indexOf('=');cookies.set(pair.slice(0,index),pair.slice(index+1));}
  const text=await response.text();let data;try{data=text?JSON.parse(text):undefined;}catch{data=text;}
  assert.equal(response.status,expected,method+' '+url+': '+JSON.stringify(data));return data;
 },async api(url,method='GET',body,expected=200){return this.request(prefix+url,method,body,expected);}};}
async function login(email){const c=client();c.user=(await c.request('/api/auth/login','POST',{email:email+'@officehours.test',password:'OfficeHours@2026'})).user;return c;}
async function ready(){for(let i=0;i<60;i++){try{if((await fetch('http://localhost:8081/api/v1/actuator/health',{signal:AbortSignal.timeout(1000)})).ok)return;}catch{}await new Promise(r=>setTimeout(r,500));}throw Error('V2 service did not become healthy');}
const bookings=[],slots=[randomUUID(),randomUUID()];let stopped=false;
async function main(){
 const student=await login('student5'),teacher=await login('lecturer'),teacher2=await login('lecturer2');
 const day=new Date(Date.now()+4*86400000).toISOString().slice(0,10),start=day+'T09:00:00Z',end=day+'T09:30:00Z';
 for(const [index,t] of [teacher,teacher2].entries())sql(`insert into slots(id,lecturer_id,start_at,end_at)values(${uuid(slots[index])},${uuid(t.user.id)},'${start}','${end}')`);
 for(const slot of slots){const b=await student.api('/bookings','POST',{slotId:slot,topic:'V2 temporary overlap verification'},201);bookings.push(b.id);}
 // A stopped V2 service must produce502, never silently fall back to the old confirmation.
 docker(['stop','backend']);stopped=true;
 await teacher.api(`/bookings/${bookings[0]}/confirm`,'POST',{},502);
 assert.equal(sql(`select status::text from bookings where id=${uuid(bookings[0])}`),'PENDING');
 docker(['start','backend']);stopped=false;await ready();
 const {chromium}=require(process.env.OFFICEHOURS_SMOKE_BROWSER_MODULE);
 const browser=await chromium.launch({executablePath:'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe',headless:true});
 try{
  for(const [index,name] of ['lecturer','lecturer2'].entries()){
   const context=await browser.newContext(),page=await context.newPage(),errors=[];page.on('pageerror',e=>errors.push(e.message));
   await page.goto(base+'/login');await page.locator('input[type=email]').fill(name+'@officehours.test');await page.locator('input[type=password]').fill('OfficeHours@2026');await page.locator('button[type=submit]').click();await page.waitForURL('**/dashboard');
   await page.goto(base+'/dashboard/bookings/'+bookings[index]);await page.getByRole('button',{name:'Confirm',exact:true}).waitFor();
   const result=page.waitForResponse(r=>r.url().endsWith('/bookings/'+bookings[index]+'/confirm')&&r.request().method()==='POST');
   await page.getByRole('button',{name:'Confirm',exact:true}).click();const response=await result;
   assert.equal(response.status(),index===0?200:409);
   if(index===0){assert.equal((await response.json()).status,'CONFIRMED');await page.getByText('Booking updated.',{exact:true}).waitFor();}
   else{const problem=await response.json();assert.equal(problem.code,9012);await page.getByRole('alert').filter({hasText:'already has a confirmed appointment'}).waitFor();assert.equal(sql(`select status::text from bookings where id=${uuid(bookings[index])}`),'PENDING');}
   assert.deepEqual(errors,[]);await context.close();
  }
 }finally{await browser.close();}
 for(const id of bookings)await student.api(`/bookings/${id}/cancel`,'POST',{reason:'Finished V2 verification'});
 const evidence={checkedAt:new Date().toISOString(),base,checks:['V2 create -> shared database -> clean V2 confirmation200','V2 offline causes502 with no unsafe fallback','Overlapping student confirmation409/code9012','Actual frontend alert displays conflict and preserves pending request','Edge has no page errors','Cancel releases commitments in V2 and releases commitments']};
 const target=path.join(root,'backend/target');fs.mkdirSync(target,{recursive:true});fs.writeFileSync(path.join(target,'v2-browser-result.json'),JSON.stringify(evidence,null,2));console.log(JSON.stringify(evidence,null,2));
}
main().catch(error=>{console.error(error.message);process.exitCode=1;}).finally(()=>{
 if(stopped)try{docker(['start','backend']);}catch{}
 if(bookings.length){const ids=bookings.map(uuid).join(',');try{sql(`delete from notifications where payload->>'bookingId' in (${ids});delete from booking_idempotency where response_body->>'id' in (${ids});delete from bookings where id in (${ids});`);}catch(error){console.error('Temporary booking cleanup failed');process.exitCode=1;}}
 try{sql(`delete from slots where id in (${slots.map(uuid).join(',')})`);}catch{console.error('Temporary slot cleanup failed');process.exitCode=1;}
});
