const fs=require('fs'),{execFileSync}=require('child_process'),assert=require('node:assert/strict');
const adb=(...args)=>execFileSync('.tools/platform-tools/platform-tools/adb.exe',['-s','emulator-5554',...args],{timeout:45000});
const sleep=ms=>new Promise(r=>setTimeout(r,ms));
async function nodes(){for(let i=0;i<6;i++){try{const result=adb('shell','uiautomator','dump','/sdcard/v17-window.xml').toString();if(!result.includes('dumped'))throw Error('Dump unavailable');const xml=adb('shell','cat','/sdcard/v17-window.xml').toString(),ns=[...xml.matchAll(/<node\b([^>]+)>/g)].map(m=>Object.fromEntries([...m[1].matchAll(/([\w-]+)="([^"]*)"/g)].map(a=>[a[1],a[2].replaceAll('&amp;','&').replaceAll('&quot;','"')])));if(ns.filter(n=>n.text||n['content-desc']).length>2)return ns}catch{}await sleep(1000)}throw Error('UI not ready')}
const label=n=>n.text||n['content-desc']||'';
async function tap(text,{prefix=false,clickable=true}={}){const ns=await nodes();for(const n of ns.reverse()){const t=label(n);if((prefix?t.startsWith(text):t===text)&&(!clickable||n.clickable==='true')){const [x,y,r,b]=n.bounds.match(/\d+/g).map(Number);if(r>x&&b>y){adb('shell','input','tap',String(Math.round((x+r)/2)),String(Math.round((y+b)/2)));await sleep(600);return}}}throw Error('Control missing: '+text+'\n'+ns.map(label).filter(Boolean).join('\n'))}
async function dump(){console.log((await nodes()).map(n=>({text:label(n),type:n.class,id:n['resource-id'],bounds:n.bounds,clickable:n.clickable})).filter(n=>n.text||n.type==='android.widget.EditText'))}
module.exports={adb,sleep,nodes,label,tap,dump,fs,assert};
if(require.main===module)dump().catch(e=>{console.error(e);process.exit(1)});
