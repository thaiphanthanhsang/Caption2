// Local Docker demo only. Creates and drops only the two dedicated scratch databases below.
const {execFileSync}=require('node:child_process');
const fs=require('node:fs'),path=require('node:path'),assert=require('node:assert/strict');
const root=path.resolve(__dirname,'../..');
function docker(args){return execFileSync('docker',['compose',...args],{cwd:root,encoding:'utf8',windowsHide:true,stdio:['ignore','pipe','pipe']});}
function pg(args){return docker(['exec','-T','postgres',...args]);}
function sql(db,text){return pg(['psql','-U','officehours','-d',db,'-At','-v','ON_ERROR_STOP=1','-c',text]).trim();}
const created=[];
function create(db){assert.equal(sql('postgres',`select count(*) from pg_database where datname='${db}'`),'0','Scratch DB already exists');pg(['createdb','-U','officehours',db]);created.push(db);}
function counts(db){return JSON.parse(sql(db,"select json_build_object('users',(select count(*) from users),'slots',(select count(*) from slots),'bookings',(select count(*) from bookings),'migrations',(select count(*) from flyway_schema_history where success))"));}
try{
 const restore='officehours_v2_restore_test',fresh='officehours_v2_seed_test';
 pg(['pg_dump','-U','officehours','-d','officehours_v2','-Fc','-f','/tmp/portability.dump']);
 create(restore);pg(['pg_restore','-U','officehours','-d',restore,'--no-owner','--no-privileges','--exit-on-error','--single-transaction','/tmp/portability.dump']);
 const restored=counts(restore);assert.deepEqual(restored,counts('officehours_v2'));
 pg(['pg_dump','-U','officehours','-d','officehours_v2','--schema-only','-f','/tmp/portability-schema.sql']);
 pg(['pg_dump','-U','officehours','-d','officehours_v2','--data-only','-t','flyway_schema_history','-f','/tmp/portability-history.sql']);
 docker(['cp','./database/demo-data.sql','postgres:/tmp/portability-seed.sql']);
 create(fresh);for(const file of ['schema','history','seed'])pg(['psql','-U','officehours','-d',fresh,'-v','ON_ERROR_STOP=1','-f',`/tmp/portability-${file}.sql`]);
 const seeded=counts(fresh);assert.deepEqual(seeded,{users:10,slots:373,bookings:10,migrations:19});
 pg(['psql','-U','officehours','-d',fresh,'-v','ON_ERROR_STOP=1','-f','/tmp/portability-seed.sql']);assert.deepEqual(counts(fresh),seeded);
 const result={checkedAt:new Date().toISOString(),restored,seeded,checks:['pg_dump/pg_restore retains data and migrations','Fresh seed on V19 schema','Repeated seed retains counts']};
 fs.mkdirSync(path.resolve(__dirname,'../target'),{recursive:true});fs.writeFileSync(path.resolve(__dirname,'../target/portability-result.json'),JSON.stringify(result,null,2));console.log(JSON.stringify(result,null,2));
}finally{for(const db of created.reverse())pg(['dropdb','-U','officehours',db]);}
