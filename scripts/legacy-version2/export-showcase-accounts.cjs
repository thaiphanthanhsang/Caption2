const {execFileSync}=require('node:child_process');
const fs=require('node:fs'),path=require('node:path');
const root=path.resolve(__dirname,'../..');
const csv=execFileSync('docker',['compose','exec','-T','postgres','psql','-U','officehours','-d','officehours_v2','-v','ON_ERROR_STOP=1','-c',"COPY (SELECT email,full_name,role,department FROM users WHERE email::text LIKE '%@showcase.officehours.test' ORDER BY role,department,email) TO STDOUT WITH CSV HEADER"],{cwd:root,encoding:'utf8',windowsHide:true});
// UTF-8 BOM helps Excel on Windows preserve Vietnamese names. No password hashes or tokens.
fs.writeFileSync(path.join(root,'database/showcase-accounts.csv'),'\uFEFF'+csv,'utf8');
console.log('Exported synthetic showcase accounts to database/showcase-accounts.csv.');
