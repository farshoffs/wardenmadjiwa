'use strict';
const Announcement=(()=>{
 const KEY='warden-announcement-v1',DEFAULT_TEXT='Selamat datang ke SM Sains Sultan Mohamad Jiwa.';
 const empty=()=>({enabled:true,text:DEFAULT_TEXT,speed:'normal'});
 function validate(d){if(!d||typeof d.enabled!=='boolean'||typeof d.text!=='string'||d.text.length>2000||!['slow','normal','fast'].includes(d.speed))throw Error('Tetapan hebahan tidak sah. Maksimum 2,000 aksara.');return {enabled:d.enabled,text:d.text.trim(),speed:d.speed};}
 function previewRead(){const raw=localStorage.getItem(KEY);return raw?validate(JSON.parse(raw)):empty();}
 function previewWrite(d){localStorage.setItem(KEY,JSON.stringify(validate(d)));}
 return {empty,validate,previewRead,previewWrite};
})();