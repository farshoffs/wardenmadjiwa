'use strict';
const Store=(()=>{
 const native=typeof WardenNative!=='undefined', key='warden-madjiwa-v2', empty=()=>({wardens:[],duty:{}}), prayerKey='warden-prayers-v2';let nativeRaw='';
 function read(){const raw=native?WardenNative.readData():localStorage.getItem(key);if(native)nativeRaw=raw;return raw?JSON.parse(raw):empty();}
 function write(d){const raw=JSON.stringify(d);if(native){if(!WardenNative.writeDataIfCurrent(raw,nativeRaw))throw Error('Data berubah atau sesi tamat. Pilih semula tarikh untuk memuatkan data terkini.');nativeRaw=raw;}else localStorage.setItem(key,raw);}
 function day(){const p={};new Intl.DateTimeFormat('en-GB',{timeZone:'Asia/Kuala_Lumpur',year:'numeric',month:'2-digit',day:'2-digit'}).formatToParts(new Date()).forEach(x=>p[x.type]=x.value);return p.year+'-'+p.month+'-'+p.day;}
 function prayer(d){try{const row=native?JSON.parse(WardenNative.prayerDay(d)):Takwim.previewRead().prayerTime.find(x=>x.date===d);return Takwim.display(row);}catch(e){return null;}}
 function validate(d){if(!d||!Array.isArray(d.wardens)||!d.duty||typeof d.duty!=='object'||Array.isArray(d.duty)||d.wardens.length>2000)throw Error('Fail data tidak sah.');let ids=new Set(),names=new Set();for(const w of d.wardens){if(!w||typeof w.id!=='string'||!w.id||ids.has(w.id)||typeof w.name!=='string'||!w.name.trim()||w.name.length>150||names.has(w.name.trim().toLowerCase()))throw Error('Senarai warden tidak sah.');ids.add(w.id);names.add(w.name.trim().toLowerCase());}for(const [date,chosen] of Object.entries(d.duty)){if(!/^\d{4}-\d{2}-\d{2}$/.test(date)||isNaN(Date.parse(date))||new Date(date).toISOString().slice(0,10)!==date||!Array.isArray(chosen)||chosen.length>30||new Set(chosen).size!==chosen.length||chosen.some(x=>!ids.has(x)))throw Error('Jadual tidak sah.');}return {wardens:d.wardens.map(w=>({id:w.id,name:w.name.trim()})),duty:d.duty};}
 return {native,read,write,day,prayer,validate};
})();
