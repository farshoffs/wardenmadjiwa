'use strict';
const AnnouncementAdmin=(()=>{
 const e=id=>document.getElementById(id);let adapter=null,revision='',busy=false;
 function msg(t,error=false){e('announcementMsg').textContent=t;e('announcementMsg').className=error?'error':'success';}
 async function run(fn){if(!adapter||busy)return;busy=true;e('announcementSave').disabled=true;e('announcementReload').disabled=true;try{await fn();}catch(err){if(err.status===401&&adapter.expired)adapter.expired();if(err.status===409){try{await load();}catch(ignore){}}msg(err.message||'Ralat hebahan',true);}finally{busy=false;e('announcementSave').disabled=false;e('announcementReload').disabled=false;}}
 async function load(){const j=await adapter.read(),d=Announcement.validate(j.data);revision=j.revision;e('announcementEnabled').checked=d.enabled;e('announcementInput').value=d.text;e('announcementSpeed').value=d.speed;}
 function init(a){adapter=a;return run(load);}
 e('announcementReload').onclick=()=>run(async()=>{await load();msg('Hebahan dimuat semula.');});
 e('announcementSave').onclick=()=>run(async()=>{const d=Announcement.validate({enabled:e('announcementEnabled').checked,text:e('announcementInput').value,speed:e('announcementSpeed').value});await adapter.write(d,revision);await load();msg('Hebahan disimpan. TV dikemas kini secara automatik.');});
 return {init};
})();