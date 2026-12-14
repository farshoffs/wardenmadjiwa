'use strict';
const Store=(()=>{
 const native=typeof WardenNative!=='undefined', key='warden-madjiwa-v2', empty=()=>({wardens:[],duty:{}}), prayerKey='warden-prayers-v2';let nativeRaw='';
 function read(){const raw=native?WardenNative.readData():localStorage.getItem(key);if(native)nativeRaw=raw;return raw?JSON.parse(raw):empty();}
 function write(d){const raw=JSON.stringify(d);if(native){if(!WardenNative.writeDataIfCurrent(raw,nativeRaw))throw Error('Data berubah atau sesi tamat. Pilih semula tarikh untuk memuatkan data terkini.');nativeRaw=raw;}else localStorage.setItem(key,raw);}
 function day(){const p={};new Intl.DateTimeFormat('en-GB',{timeZone:'Asia/Kuala_Lumpur',year:'numeric',month:'2-digit',day:'2-digit'}).formatToParts(new Date()).forEach(x=>p[x.type]=x.value);return p.year+'-'+p.month+'-'+p.day;}
 const keys=['fajr','syuruk','dhuhr','asr','maghrib','isha'], months=['Jan','Feb','Mar','Apr','May','Jun','Jul','Aug','Sep','Oct','Nov','Dec'];
 function parsePrayer(raw,d){try{const rows=JSON.parse(raw).prayerTime||[], [y,m,a]=d.split('-'),date=a+'-'+months[Number(m)-1]+'-'+y, row=rows.find(x=>String(x.date).toLowerCase()===date.toLowerCase());if(!row)return null;const out={};for(const k of keys){if(!/^(?:[01]\d|2[0-3]):[0-5]\d(?::[0-5]\d)?$/.test(row[k]))return null;out[k]=row[k].slice(0,5);}return out;}catch(e){return null;}}
 let last=0, busy=false;
 function prayer(d){const month=d.slice(0,7);if(native)return parsePrayer(WardenNative.prayer(month),d);let raw='';try{raw=localStorage.getItem(prayerKey+'-'+month)||'';}catch(e){}
 if(!busy&&Date.now()-last>300000){busy=true;last=Date.now();fetch('https://www.e-solat.gov.my/index.php?r=esolatApi/takwimsolat&period=month&zone=KDH02',{cache:'no-store'}).then(res=>{if(!res.ok)throw Error();return res.text();}).then(s=>{if(parsePrayer(s,d))localStorage.setItem(prayerKey+'-'+month,s);}).catch(()=>{}).finally(()=>busy=false);}
 return parsePrayer(raw,d);}
 function validate(d){if(!d||!Array.isArray(d.wardens)||!d.duty||typeof d.duty!=='object'||Array.isArray(d.duty)||d.wardens.length>2000)throw Error('Fail data tidak sah.');let ids=new Set(),names=new Set();for(const w of d.wardens){if(!w||typeof w.id!=='string'||!w.id||ids.has(w.id)||typeof w.name!=='string'||!w.name.trim()||w.name.length>150||names.has(w.name.trim().toLowerCase()))throw Error('Senarai warden tidak sah.');ids.add(w.id);names.add(w.name.trim().toLowerCase());}for(const [date,chosen] of Object.entries(d.duty)){if(!/^\d{4}-\d{2}-\d{2}$/.test(date)||isNaN(Date.parse(date))||new Date(date).toISOString().slice(0,10)!==date||!Array.isArray(chosen)||chosen.length>30||new Set(chosen).size!==chosen.length||chosen.some(x=>!ids.has(x)))throw Error('Jadual tidak sah.');}return {wardens:d.wardens.map(w=>({id:w.id,name:w.name.trim()})),duty:d.duty};}
 return {native,read,write,day,prayer,validate};
})();
