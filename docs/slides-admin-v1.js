'use strict';
const SlideAdmin=(()=>{
 const e=id=>document.getElementById(id);let current=Slides.empty(),rev='',adapter=null,busy=false;
 function msg(t,error=false){e('slideMsg').textContent=t;e('slideMsg').className=error?'error':'success';}
 async function run(fn){if(busy)return;busy=true;e('slidePanel').setAttribute('aria-busy','true');try{await fn();}catch(err){if(err.status===409){try{await load();}catch(ignore){}}if(err.status===401&&adapter.expired)adapter.expired();msg(err.message||'Ralat slideshow',true);}finally{busy=false;e('slidePanel').removeAttribute('aria-busy');}}
 function button(text,handler,disabled=false,cls='secondary'){const b=document.createElement('button');b.textContent=text;b.className=cls;b.disabled=disabled;b.onclick=()=>run(handler);return b;}
 function render(){e('slideEnabled').checked=current.enabled;e('slideSeconds').value=current.seconds;e('slideAdd').disabled=current.items.length>=Slides.MAX;const list=e('slideList');list.textContent='';if(!current.items.length)list.textContent='Tiada gambar. Logo sekolah akan digunakan.';
 current.items.forEach((x,i)=>{const row=document.createElement('div');row.className='slide-row';const img=document.createElement('img');img.src=x.src;img.alt=x.name;const name=document.createElement('span');name.className='slide-name';name.textContent=(i+1)+'. '+x.name;const label=document.createElement('label');const check=document.createElement('input');check.type='checkbox';check.checked=x.enabled;check.onchange=()=>run(async()=>{const d=copy();d.items[i].enabled=check.checked;await save(d);});label.append(check,document.createTextNode('Aktif'));row.append(img,name,label,button('↑',async()=>move(i,-1),i===0),button('↓',async()=>move(i,1),i===current.items.length-1),button('Padam',async()=>{if(!confirm('Padam gambar ini?'))return;const d=copy();d.items.splice(i,1);await save(d);},false,'danger'));list.append(row);});}
 function copy(){return JSON.parse(JSON.stringify(current));}
 async function load(){const j=await adapter.read();current=Slides.validate(j.data);rev=j.revision;render();}
 async function save(d){await adapter.write(Slides.validate(d),rev);await load();msg('Slideshow disimpan.');}
 async function move(i,step){const d=copy();[d.items[i],d.items[i+step]]=[d.items[i+step],d.items[i]];await save(d);}
 async function add(src,name){if(current.items.length>=Slides.MAX)throw Error('Maksimum 6 gambar.');const d=copy();d.items.push({id:Date.now().toString(36)+'-'+Math.random().toString(36).slice(2),name:(name||'Gambar').slice(0,100),enabled:true,src});await save(d);}
 function init(a){adapter=a;return run(load);}
 e('slideReload').onclick=()=>run(load);
 e('slideSave').onclick=()=>run(async()=>{const d=copy();d.enabled=e('slideEnabled').checked;d.seconds=Number(e('slideSeconds').value);await save(d);});
 e('slideAdd').onclick=()=>{if(busy||!adapter)return;if(adapter.pick)adapter.pick();else e('slideFile').click();};
 e('slideFile').onchange=()=>run(async()=>{const f=e('slideFile').files[0];try{if(f)await add(await Slides.compress(f),f.name);}finally{e('slideFile').value='';}});
 window.receiveSlide=(src,name)=>run(()=>add(src,name));window.slidePickError=t=>msg(t,true);
 return {init};
})();
