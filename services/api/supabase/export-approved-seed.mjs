// Read-only projection of the already-approved Android bundled seed. Never changes it.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
const root=path.resolve(path.dirname(fileURLToPath(import.meta.url)),'../../..');
const rows=JSON.parse(fs.readFileSync(path.join(root,'apps/android/app/src/main/assets/benefits.seed.json'),'utf8').replace(/^\uFEFF/,''));
const offset=Number(process.argv[2]??0),limit=Number(process.argv[3]??100);
if(!Number.isInteger(offset)||offset<0||!Number.isInteger(limit)||limit<1||limit>200)throw new Error('Invalid batch');
const sql=s=>s==null?'null':"'"+String(s).replaceAll("'","''")+"'";
const batch=rows.slice(offset,offset+limit);
if(!batch.length)throw new Error('Empty batch');
const values=batch.map(r=>{
 if(!/^[A-Za-z0-9_-]{1,160}$/.test(r.id)||!['ACTIVE','NEEDS_VERIFICATION','ENDED'].includes(r.status))throw new Error('Invalid approved row');
 return '('+[r.id,r.name,r.address,r.category,r.benefitDescription,r.sourceLabel,r.sourceUrl,r.lastVerifiedAt,r.status].map(sql).join(',')+')';
});
process.stdout.write('insert into public.businesses(id,name,address,category,description,source_label,source_url,verified_at,status) values\n'+values.join(',\n')+'\non conflict (id) do nothing;');
