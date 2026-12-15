'use strict';
(()=>{const gear=document.getElementById('settingsLink');if(typeof WardenNative!=='undefined'&&typeof WardenNative.showSettings==='function'){gear.addEventListener('click',e=>{e.preventDefault();WardenNative.showSettings();});}})();
