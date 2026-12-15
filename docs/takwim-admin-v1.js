'use strict';
const TakwimAdmin=(()=>{
 const e=id=>document.getElementById(id);let adapter=null,busy=false;
 function msg(t,err=false){e('takwimMsg').textContent=t;e('takwimMsg').className=err?'error':'success';}
 async function run(fn){if(!adapter||busy)return;busy=true;try{await fn();}catch(err){if(err.status===401&&adapter.expired)adapter.expired();msg(err.message||'Ralat takwim',true);}finally{busy=false;}}
 async function load(){const d=Takwim.normalize(await adapter.read(),true),rows=d.prayerTime,today=Store.day();const years={};for(const x of rows)years[x.date.slice(0,4)]=(years[x.date.slice(0,4)]||0)+1;const summary=Object.entries(years).map(([y,n])=>y+': '+n+' hari').join(' · ');const current=rows.some(x=>x.date===today);e('takwimStatus').textContent=rows.length?rows.length+' rekod · '+rows[0].date+' hingga '+rows[rows.length-1].date+' · '+summary+' · '+(current?'Data hari ini tersedia.':'Data hari ini TIADA.'):'Belum ada takwim. Sila import fail JAKIM.';e('takwimStatus').className=current?'success':'error';}
 async function importRaw(raw){if(typeof raw!=='string'||raw.length>1800000)throw Error('Fail terlalu besar.');const d=Takwim.normalize(JSON.parse(raw.replace(/^\uFEFF/,''))),a=d.prayerTime;if(!confirm('Import '+a.length+' tarikh KDH02 ('+a[0].date+' hingga '+a[a.length-1].date+')? Tarikh sama akan dikemas kini.'))return;await adapter.write(d);await load();msg('Takwim berjaya disimpan. Dashboard boleh digunakan offline.');}
 function init(a){adapter=a;e('takwimDownload').hidden=!!a.pick;return run(load);}
 e('takwimImport').onclick=()=>{if(!adapter||busy)return;if(adapter.pick)adapter.pick();else e('takwimFile').click();};
 e('takwimFile').onchange=()=>run(async()=>{const f=e('takwimFile').files[0];try{if(!f)return;if(f.size>1800000)throw Error('Fail terlalu besar.');await importRaw(await f.text());}finally{e('takwimFile').value='';}});
 e('takwimReload').onclick=()=>run(load);
 e('takwimExport').onclick=()=>run(async()=>{if(adapter.exportFile){adapter.exportFile();return;}const d=await adapter.read();const url=URL.createObjectURL(new Blob([JSON.stringify(d,null,2)],{type:'application/json'}));const a=document.createElement('a');a.href=url;a.download='takwim-KDH02.json';a.click();setTimeout(()=>URL.revokeObjectURL(url),1000);});
 window.receiveTakwim=raw=>run(()=>importRaw(raw));
 window.takwimPickError=t=>msg(t,true);
 return {init};
})();
