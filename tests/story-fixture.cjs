const assert=require('node:assert/strict'),S=require('../web/service-story'),C=require('../web/core'),Z=require('../web/zpg-core');
const NOW=1800000000000,INTRO=['dispatch','arrival','positionIntro','continue'];
function roll(group,key){const entries=Object.entries(S.weights[group]);assert.ok(key in S.weights[group],group+': '+key);let start=0;for(const [k,w] of entries){if(k===key)return (start+w/2)/entries.reduce((n,[,v])=>n+v,0);start+=w}}
function tapeFor(path){const tape=[];let base='position';for(let i=0;i<path.length-1;i++){
 const n=S.nodes[path[i]],target=path[i+1];base=n.base||base;
 if(!n.delay&&!['arrival','positionIntro'].includes(path[i]))tape.push(.5);
 const group=n.choice||n.pool||(n.resume?base:'position');let id=n.next;
 if(!id){id=target;if(['pit','tree','basement'].includes(target))id='punish';if(['abused','abusedBy','abuseDeath'].includes(target))id='abuse';if(['hit','magyar'].includes(target))id='hit';if(['returnPosition','returnAssault'].includes(target))id='return';tape.push(roll(group,id));}
 if(id==='punish')tape.push(roll('punishment',target));if(id==='abuse')tape.push(roll('abuse',target));if(id==='hit')tape.push(roll('hitText',target));
 }return tape;
}
function create(tail=['hit','dead']){const path=[...INTRO,...tail],tape=tapeFor(path);let i=0;const s=C.blank(),f=C.addFighter(s,{name:'Тест',type:'contract',personalNumber:'АБ-001',contractRegion:'Тула'});Z.initialize(f,NOW,42,()=>tape[i++]??.5);assert.deepEqual(f.zpg.plan.map(e=>e.node),path);return {s,f,path};}
function step(s,f,node,occurrence=0){const e=f.zpg.plan.filter(e=>e.node===node)[occurrence];assert.ok(e,node);Z.tick(s,e.at);return e.at}
module.exports={create,step,NOW,INTRO,roll,tapeFor};
