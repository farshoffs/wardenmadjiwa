'use strict';
const Slides=(()=>{
 const key='warden-slides-v1', MAX=6, IMAGE=115000;
 const empty=()=>({enabled:true,seconds:5,items:[]});
 function validate(d){
  if(!d||typeof d.enabled!=='boolean'||!Number.isInteger(d.seconds)||d.seconds<3||d.seconds>60||!Array.isArray(d.items)||d.items.length>MAX)throw Error('Tetapan slideshow tidak sah.');
  const ids=new Set();
  const items=d.items.map(x=>{if(!x||typeof x.id!=='string'||!/^[a-zA-Z0-9_-]{1,64}$/.test(x.id)||ids.has(x.id)||typeof x.name!=='string'||x.name.length>100||typeof x.enabled!=='boolean'||typeof x.src!=='string'||x.src.length>IMAGE||!/^data:image\/jpeg;base64,[A-Za-z0-9+/]+={0,2}$/.test(x.src))throw Error('Gambar tidak sah atau terlalu besar.');ids.add(x.id);return {id:x.id,name:x.name,enabled:x.enabled,src:x.src};});
  return {enabled:d.enabled,seconds:d.seconds,items};
 }
 function previewRead(){const s=localStorage.getItem(key);return s?validate(JSON.parse(s)):empty();}
 function previewWrite(d){localStorage.setItem(key,JSON.stringify(validate(d)));}
 function compress(file){return new Promise((resolve,reject)=>{
  if(!file||!/^image\/(jpeg|png|webp)$/.test(file.type)||file.size>15000000){reject(Error('Pilih JPG, PNG atau WebP sehingga 15 MB.'));return;}
  const reader=new FileReader();reader.onerror=()=>reject(Error('Fail tidak dapat dibaca.'));reader.onload=()=>{const img=new Image();img.onerror=()=>reject(Error('Gambar tidak dapat dibuka.'));img.onload=()=>{try{let size=Math.min(720,Math.max(img.width,img.height));const canvas=document.createElement('canvas'),ctx=canvas.getContext('2d');for(let n=0;n<9;n++){const scale=Math.min(1,size/Math.max(img.width,img.height));canvas.width=Math.max(1,Math.round(img.width*scale));canvas.height=Math.max(1,Math.round(img.height*scale));ctx.fillStyle='#ffffff';ctx.fillRect(0,0,canvas.width,canvas.height);ctx.drawImage(img,0,0,canvas.width,canvas.height);for(const q of [.82,.65,.48]){const src=canvas.toDataURL('image/jpeg',q);if(src.length<=IMAGE){resolve(src);return;}}size=Math.max(120,Math.floor(size*.75));}reject(Error('Gambar terlalu besar selepas dimampatkan.'));}catch(e){reject(e);}};img.src=reader.result;};reader.readAsDataURL(file);
 });}
 return {empty,validate,previewRead,previewWrite,compress,MAX};
})();
