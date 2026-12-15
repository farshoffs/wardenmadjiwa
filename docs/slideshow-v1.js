'use strict';
(()=>{
 const image=document.getElementById('slideImage'),dots=document.getElementById('slideDots');let raw='',config=Slides.empty(),active=[],index=0,timer=null;
 function render(){const item=active[index];image.classList.toggle('logo',!item);image.src=item?item.src:'logo.webp';image.alt=item?item.name:'Lencana sekolah';dots.textContent='';if(active.length>1)active.forEach((_,i)=>{const dot=document.createElement('span');dot.className='slide-dot'+(i===index?' active':'');dots.append(dot);});}
 image.onerror=()=>{if(!image.classList.contains('logo')){image.classList.add('logo');image.src='logo.webp';}};
 function update(){try{const next=Store.native?WardenNative.readSlides():JSON.stringify(Slides.previewRead());if(raw===next)return;const d=Slides.validate(JSON.parse(next));raw=next;config=d;active=d.enabled?d.items.filter(x=>x.enabled):[];index=0;clearInterval(timer);render();if(active.length>1)timer=setInterval(()=>{index=(index+1)%active.length;render();},config.seconds*1000);}catch(e){/* keep last valid display */}}
 image.classList.add('logo');update();setInterval(update,5000);window.addEventListener('storage',update);window.addEventListener('focus',update);
})();
