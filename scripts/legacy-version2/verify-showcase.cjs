// Local demo only. --scratch clones the demo, loads twice, validates and drops only its clone.
const {execFileSync}=require('node:child_process');
const fs=require('node:fs'),path=require('node:path'),assert=require('node:assert/strict');
const root=path.resolve(__dirname,'../..'),scratch=process.argv.includes('--scratch');
const db=scratch?'officehours_showcase_seed_test':'officehours_v2';let created=false;
const baseline=process.argv.find(arg=>arg.startsWith('--baseline-dump='));
function docker(args){return execFileSync('docker',['compose',...args],{cwd:root,windowsHide:true,encoding:'utf8',stdio:['ignore','pipe','pipe']});}
function pg(args){return docker(['exec','-T','postgres',...args]);}
function sql(text){return pg(['psql','-U','officehours','-d',db,'-At','-v','ON_ERROR_STOP=1','-c',text]).trim();}
function counts(){return JSON.parse(sql(`select json_build_object('users',(select count(*) from users),'lecturers',(select count(*) from users where role='LECTURER'),'students',(select count(*) from users where role='STUDENT'),'slots',(select count(*) from slots),'bookings',(select count(*) from bookings),'groups',(select count(*) from bookings where is_group),'members',(select count(*) from booking_participants),'recurring',(select count(*) from recurring_bookings),'waitlist',(select count(*) from waitlist_entries),'notifications',(select count(*) from notifications),'meetingRecords',(select count(*) from meeting_records),'events',(select count(*) from booking_events))`));}
try{
 if(scratch){assert.equal(pg(['psql','-U','officehours','-d','postgres','-At','-c',`select count(*) from pg_database where datname='${db}'`]).trim(),'0');
  if(baseline){const file=path.resolve(root,baseline.slice('--baseline-dump='.length));assert.ok(fs.existsSync(file));docker(['cp',file,'postgres:/tmp/showcase-before.dump']);}
  else pg(['pg_dump','-U','officehours','-d','officehours_v2','-Fc','-f','/tmp/showcase-before.dump']);
  pg(['createdb','-U','officehours',db]);created=true;
  pg(['pg_restore','-U','officehours','-d',db,'--no-owner','--no-privileges','--exit-on-error','/tmp/showcase-before.dump']);
  docker(['cp','./database/showcase-data.sql','postgres:/tmp/showcase-data.sql']);
  pg(['psql','-U','officehours','-d',db,'-v','ON_ERROR_STOP=1','-f','/tmp/showcase-data.sql']);
 }
 const result=counts();assert.ok(result.users>=514&&result.slots>3000&&result.bookings>1500);
 assert.equal(sql("select count(*) from users where email::text like 'gv.%@showcase.officehours.test'"),'24');
 assert.equal(sql("select count(*) from users where email::text like 'sv.%@showcase.officehours.test'"),'480');
 assert.equal(sql("select count(*) from booking_commitments a join booking_commitments b on a.user_id=b.user_id and a.booking_id<b.booking_id and a.time_range&&b.time_range"),'0');
 assert.equal(sql("select count(*) from bookings b join slots s on s.id=b.slot_id where b.status in ('COMPLETED','NO_SHOW') and s.end_at>now()"),'0');
 assert.equal(sql("select count(*) from booking_participants p join bookings b on b.id=p.booking_id join slots s on s.id=b.slot_id where not b.is_group or p.student_id=b.student_id"),'0');
 assert.equal(sql("select count(*) from notifications where dedup_key like 'showcase-v1:%' and read_at<created_at"),'0');
 assert.equal(sql("select count(*) from bookings b join slots s on s.id=b.slot_id where b.is_group and (1+(select count(*) from booking_participants p where p.booking_id=b.id))>s.capacity"),'0');
 assert.equal(sql("select count(*) from bookings b join slots s on s.id=b.slot_id where exists(select 1 from users u where u.id=b.student_id and u.email::text like '%@showcase.officehours.test') and exists(select 1 from schedule_entries e where e.semester_id=b.semester_id and e.user_id in (b.student_id,b.lecturer_id) and e.day_of_week=extract(isodow from s.start_at at time zone 'Asia/Ho_Chi_Minh') and e.start_time<(s.end_at at time zone 'Asia/Ho_Chi_Minh')::time and e.end_time>(s.start_at at time zone 'Asia/Ho_Chi_Minh')::time)"),'0');
 if(scratch){pg(['psql','-U','officehours','-d',db,'-v','ON_ERROR_STOP=1','-f','/tmp/showcase-data.sql']);assert.deepEqual(counts(),result);}
 const evidence={checkedAt:new Date().toISOString(),scratch,counts:result,checks:['504 additional accounts','No confirmed overlaps','No future completed/no-show','Valid group membership/capacity','Study/teaching does not overlap office hours',...(scratch?['Repeated seed keeps counts']:[])]};
 fs.mkdirSync(path.resolve(__dirname,'../target'),{recursive:true});fs.writeFileSync(path.resolve(__dirname,scratch?'../target/showcase-scratch-result.json':'../target/showcase-result.json'),JSON.stringify(evidence,null,2));console.log(JSON.stringify(evidence,null,2));
}catch(error){console.error(error.stderr?.toString()||error.message);process.exitCode=1;}
finally{if(created)pg(['dropdb','-U','officehours',db]);}
