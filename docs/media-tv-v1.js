'use strict';
(()=>{
 const image=document.getElementById('slideImage'),video=document.getElementById('slideVideo'),dots=document.getElementById('slideDots');let raw='',active=[],index=0,config=Media.empty(),timer=null,watch=null,serial=0,objectUrl='',polling=false;
 function clear(){clearTimeout(timer);clearInterval(watch);image.onload=image.onerror=null;video.onended=video.onerror=video.onplaying=null;video.pause();video.removeAttribute('src');video.load();if(objectUrl){URL.revokeObjectURL(objectUrl);objectUrl='';}}
 function fallback(){video.hidden=true;image.hidden=false;image.classList.add('logo');image.src='logo.webp';image.alt='Lencana sekolah';}
 function next(n){if(n!==serial)return;index=(index+1)%Math.max(1,active.length);render();}
 function delay(n,ms){clearTimeout(timer);timer=setTimeout(()=>next(n),ms);}
 async function render(){const n=++serial;clear();const item=active[index];dots.textContent='';if(!item){fallback();return;}if(active.length>1)active.forEach((_,i)=>{const dot=document.createElement('span');dot.className='slide-dot'+(i===index?' active':'');dots.append(dot);});try{const src=Store.native?WardenNative.mediaUrl(item.id):await Media.previewUrl(item);if(n!==serial){if(!Store.native&&src)URL.revokeObjectURL(src);return;}if(!src)throw Error('Fail tiada');if(!Store.native)objectUrl=src;
 if(Media.isVideo(item)){image.hidden=true;video.hidden=false;video.muted=true;video.loop=false;video.onended=()=>next(n);video.onerror=()=>{if(n===serial){fallback();delay(n,5000);}};let last=-1,progress=Date.now();watch=setInterval(()=>{if(n!==serial)return;if(video.currentTime>last+.05){last=video.currentTime;progress=Date.now();}else if(Date.now()-progress>30000){fallback();next(n);}},3000);video.src=src;const p=video.play();if(p&&p.catch)p.catch(()=>{if(n===serial){fallback();delay(n,5000);}});}
 else{video.hidden=true;image.hidden=false;image.classList.remove('logo');image.alt=item.name;image.onload=()=>{if(n===serial)delay(n,config.seconds*1000);};image.onerror=()=>{if(n===serial){fallback();delay(n,5000);}};delay(n,20000);image.src=src;}
 }catch(e){if(n===serial){fallback();delay(n,5000);}}}
 async function update(){if(polling)return;polling=true;try{const d=Media.validate(Store.native?JSON.parse(WardenNative.readMedia()):(await Media.previewRead()).data),s=JSON.stringify(d);if(s!==raw){raw=s;config=d;active=d.enabled?d.items.filter(x=>x.enabled):[];index=0;render();}}catch(e){if(!raw)fallback();}finally{polling=false;}}
 window.addEventListener('storage',update);window.addEventListener('focus',update);window.addEventListener('pagehide',()=>{serial++;clear();});fallback();update();setInterval(update,5000);
})();
