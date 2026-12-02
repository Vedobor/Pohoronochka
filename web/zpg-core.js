(function(root,factory){if(typeof module==='object')module.exports=factory(require('./core.js'),require('./service-story.js'));else root.ZPG=factory(root.Core,root.ServiceStory)})(this,(C,Story)=>{
 'use strict';
 const DAY=86400000,HOUR=3600000,SPEED=30;
 const cities=['Тверь','Тула','Рязань','Пенза','Самара','Саратов','Воронеж','Ростов-на-Дону','Волгоград','Миллерово','Липецк','Тамбов','Казань','Владимир','Ярославль'];
  function rng(seed){let n=seed>>>0;return ()=>{n+=0x6D2B79F5;let t=n;t=Math.imul(t^t>>>15,t|1);t^=t+Math.imul(t^t>>>7,t|61);return ((t^t>>>14)>>>0)/4294967296}}
 function seed(){if(typeof crypto!=='undefined'&&crypto.getRandomValues){const a=new Uint32Array(1);crypto.getRandomValues(a);return a[0]}return Math.floor(Math.random()*4294967296)}

  function makeRoute(f,kind,at,r){const shuffled=cities.slice();for(let i=shuffled.length-1;i>0;i--){const j=Math.floor(r()*(i+1));[shuffled[i],shuffled[j]]=[shuffled[j],shuffled[i]]}const stops=shuffled.slice(0,4),duration=DAY*(9+r()*3),offsets=[0,.12,.31,.50,.72,.89,1];const labels=kind==='paper'?['Принята почтой','Покинула сортировочный центр','Прибыла на сортировку','Передана в следующий узел','Прибыла в отделение','Передана почтальону','Получена']:['Принят к перевозке','Передан в транспортный узел','Прибыл на перевалочный пункт','Отправлен в регион','Прибыл на склад выдачи','Передан на доставку','Доставлен'];const locations=['Пункт отправления',...stops,f.recipient?.postalCode?'Отделение '+f.recipient.postalCode:'Отделение получателя',f.recipient?f.recipient.postalCode+', '+f.recipient.address+' · '+f.recipient.username:'Адрес получателя'];return {kind,number:(kind==='paper'?'PH-':'G200-')+f.id.toUpperCase(),at,eta:at+Math.round(duration),stage:0,steps:labels.map((label,i)=>({at:at+Math.round(duration*offsets[i]),label,city:locations[i]}))}}

 function labels(f){const discharge=f.zpg?.outcome==='discharge';return {document:discharge?'Свидетельство о списании':'Электронная похоронка',paper:discharge?'Свидетельство о списании':'Бумажная похоронка',cargo:discharge?'Самовар':'Груз 200',title:discharge?'Поздравляем! Ваш боец списан! Ожидайте своего самовара':'Поздравляем! Ваш боец 200!',body:discharge?'Ожидайте своего самовара':'Ожидайте доставки груза!',arrival:discharge?'Поздравляем, самовар прибыл!':'Поздравляем, груз 200 прибыл!'};}
 function rewardable(f){return ['death','discharge'].includes(f.zpg?.outcome)}
 function conversionEntry(f,e){
  const z=f.zpg;
  if(z.conversionStatus===undefined){
   f.history.push({id:f.id+'-service-start',status:100,text:'Служба начата. Изменения статусов поступают автоматически.',at:Math.min(z.startedAt,e.at),kind:'status'});
   z.conversionStatus=100;
  }
  if(e.status===z.conversionStatus)return;
  const text=({100:'Возвращён в строй. Служба продолжается.',300:'Ранение зарегистрировано. Статус 300.',400:'Отклонение от маршрута зарегистрировано.',500:'СОЧ 500. Запущен поиск и возврат.',200:'Поздравляем! Ваш боец 200! Ожидайте доставки груза!',600:'Списан по ранению. Свидетельство о списании сформировано.',700:'Служба завершена без выплаты и билета.'})[e.status]||'Статус службы обновлён.';
  f.history.push({id:e.id+'-status',status:e.status,text,at:e.at,kind:'status'});z.conversionStatus=e.status;
 }
 // Split the saved 1.11 history once, without regenerating plans or replaying side effects.
 function migrateJournal(f){const z=f.zpg;if(z.historyRevision===1)return false;
  const old=f.history;f.history=[];z.journal=[];delete z.conversionStatus;
  for(const [i,h] of old.entries()){
   if(h.kind==='service'||(!h.kind&&i>0)){
    const entry={...h,id:h.id||f.id+'-archive-'+i,kind:'service'};z.journal.push(entry);conversionEntry(f,entry);
   }else f.history.push(!h.kind&&i===0?{...h,text:h.text||'Досье оформлено',kind:'dossier'}:h);
  }
  f.history.sort((a,b)=>a.at-b.at);z.historyRevision=1;return true;
 }
 function statusLabel(f){const z=f.zpg,n=Story.nodes[z?.current];if(['dispatch','rearDispatch'].includes(z.current))return 'Направляется в часть';if(!n)return C.statuses[f.status]?.name||'Служба';if(z.current==='hit')return z.journal?.at(-1)?.text||n.text;if(n.resume||n.pool||['returned','recovered'].includes(z.current))return z.base==='position'?'На позиции':'В штурмах';return n.text;}
 function record(s,f,status,text,at,kind='service',id){
  id=id||f.id+'-'+kind+'-'+at+'-'+f.history.length;
  const list=kind==='service'?f.zpg.journal:f.history;
  if(list.some(h=>h.id===id))return;
  const entry={id,status,text,at,kind};list.push(entry);
  if(kind==='service')conversionEntry(f,entry);
  const death=kind==='service'&&status===200,discharge=kind==='service'&&status===600;
  s.events.unshift({id,fighter:f.id,at,title:death?'Ваш боец 200':discharge?'Поздравляем! Ваш боец списан! Ожидайте своего самовара':kind==='service'?'ZVOдка службы':kind==='paper'?labels(f).paper:kind==='cargo'?labels(f).cargo:'История конверсии',body:(death?'Поздравляем! Ваш боец 200! Ожидайте доставки груза! ':'')+f.name+' · '+text,kind:status===200?'wine':C.statuses[status]?.tone||'olive',read:false});
  s.events.sort((a,b)=>b.at-a.at);s.events=s.events.slice(0,150);
 }
 const hitVariants=['Петушнули дроном','Петушнули ракетой','Петушнули снарядом','Петушнули пулей'];
 function hitText(seed,id){let hash=seed>>>0;for(const c of id)hash=Math.imul(hash^c.charCodeAt(0),16777619);return hitVariants[Math.floor(rng(hash)()*hitVariants.length)];}
 function deathCause(f){const journal=f.zpg.journal||[],last=journal.at(-1);if(['200','Ваш боец 200'].includes(last?.text)){for(let i=journal.length-2;i>=0;i--){const text=journal[i].text;if(/петушнули /i.test(text))return text;if(!['Ранен','В госпитале'].includes(text))break;}}return last?.text||'Обстоятельства в сводке не указаны';}
 // Update copy without rerolling any outcome, deadline, route or event ID.
 function refreshStoryCopy(f,s){const z=f.zpg;if(z.copyRevision===1)return false;
  const replacements=new Map();for(const e of z.plan||[]){const old=e.text;if(e.node==='hit'&&e.text==='Петушнули')e.text=hitText(z.seed,e.id);if(e.node==='dead'&&e.text==='200')e.text='Ваш боец 200';if(old!==e.text)replacements.set(f.id+'-v2-'+e.id,e.text);}
  for(const e of z.journal||[]){const old=e.text;e.text=replacements.get(e.id)||(old==='Петушнули'?hitText(z.seed,e.id):old==='200'?'Ваш боец 200':old);if(old!==e.text)replacements.set(e.id,e.text);}
  for(const e of s?.events||[]){if(e.fighter!==f.id||!replacements.has(e.id))continue;const prefix=e.body.lastIndexOf(' · ');if(prefix>=0)e.body=e.body.slice(0,prefix+3)+replacements.get(e.id);}
  if(z.notice){if(['200','Ваш боец 200'].includes(z.notice.cause))z.notice.cause=deathCause(f);z.notice.circumstances=z.journal?.slice(-2).map(e=>e.text).join(' → ')||z.notice.circumstances;}
  z.copyRevision=1;return true;
 }
 function notice(f,at){return {number:(f.zpg.outcome==='discharge'?'SP-':'EP-')+f.id.toUpperCase(),title:labels(f).document,at,name:f.fullName||f.name,birthDate:f.birthDate||'',cause:deathCause(f),circumstances:f.zpg.journal?.slice(-2).map(e=>e.text).join(' → ')||'',recipient:f.recipient?{...f.recipient}:null,personalNumber:f.personalNumber||'',contractRegion:f.contractRegion||'',role:f.role,type:f.type,openedAt:null,acknowledgedAt:null}}
 function start(f,now,randomSeed=seed(),legacy=false,random,initial='dispatch'){
  const r=random||rng(randomSeed),plan=Story.plan(now,r,initial),last=plan.at(-1);
  const z=f.zpg={version:2,rulesRevision:3,historyRevision:1,journal:[],seed:randomSeed,startedAt:now,lastAt:now,speed:SPEED,cursor:0,plan,current:null,pending:plan[0].id,endedAt:null,outcome:null,deathPresented:false,specialPresented:[],sector:'В пути',legacy};
  // Reserved schedules are hidden until the terminal entry is committed.
  z.deathAt=last.at;z.plannedOutcome=last.terminal;
  if(['death','discharge'].includes(last.terminal)){z.paper=makeRoute(f,'paper',last.at,r);z.cargo=makeRoute(f,'cargo',last.at,r);if(last.terminal==='discharge')z.cargo.number='SAM-'+f.id.toUpperCase();else if(r()<.02){z.cargo.lost=true;z.cargo.steps=z.cargo.steps.slice(0,4);z.cargo.steps[3].label='Тело бойца было утеряно';z.cargo.eta=z.cargo.steps[3].at;}}
  refreshStoryCopy(f);f.deadline=plan[0].at;f.status=100;f.outside=false;f.severe=false;f.eligible=false;delete f.timerNotified;return z;
 }
 function initialize(f,now=Date.now(),randomSeed=seed(),random,initial='dispatch'){
  // Core's initial placeholder is dossier metadata, not an out-of-order service entry.
  for(const h of f.history)if(!h.text){h.text='Досье оформлено';h.kind='dossier'}
  start(f,now,randomSeed,false,random,initial);return f;
 }
 function ensure(s,now=Date.now()){
  let changed=false;
  for(const f of s.fighters){if(f.zpg?.version===2){if(migrateJournal(f))changed=true;if(!f.zpg.legacyPlan&&refreshStoryCopy(f,s))changed=true;continue;}changed=true;f.history=f.history||[];
   for(const h of f.history)if(!f.zpg&&!h.text)h.text=C.statuses[h.status]?.name||'Статус из архива';
   const previous=f.zpg,wasDead=f.status===200,awarded=s.payments.some(p=>p.fighter===f.id)||s.tickets.some(t=>t.fighter===f.id);
   if(previous?.version===1&&wasDead){
    // Keep documents, acknowledged claims, routes, history, and native event IDs intact.
    Object.assign(previous,{version:2,outcome:'death',plannedOutcome:'death',endedAt:previous.deathAt,current:'legacyDeath',pending:null,specialPresented:[],legacyPlan:true});
    previous.notice=previous.notice||notice(f,previous.deathAt);migrateJournal(f);continue;
   }
   const z=start(f,now,seed(),true);z.legacyRewards=awarded;
   if(wasDead){const at=f.history.find(h=>h.status===200)?.at||now;z.plan=[];z.pending=null;z.outcome='death';z.plannedOutcome='death';z.current='legacyDeath';z.endedAt=at;z.deathAt=at;z.deathPresented=true;f.status=200;f.deadline=at;
    const r=rng(z.seed);z.paper=makeRoute(f,'paper',at,r);z.cargo=makeRoute(f,'cargo',at,r);z.notice=notice(f,at);if(awarded)z.notice.acknowledgedAt=at;
    const shipment=s.shipments?.find(p=>p.fighter===f.id);if(shipment?.stage===4){z.paper.stage=6;z.paper.eta=Math.min(now,z.paper.eta);z.paper.steps=z.paper.steps.map(e=>({...e,at:Math.min(e.at,now)}));}
   }else if(previous){
    // Existing service history is retained; resume an injury in its branch.
    const initial=f.history.at(-1)?.status===300?'wounded':'continue',r=rng(z.seed);
    z.plan=Story.plan(now+Story.timing.stepMin,r,initial);z.pending=z.plan[0].id;z.deathAt=z.plan.at(-1).at;z.plannedOutcome=z.plan.at(-1).terminal;z.startedAt=previous.startedAt||now;
    if(['death','discharge'].includes(z.plannedOutcome)){z.paper=makeRoute(f,'paper',z.deathAt,r);z.cargo=makeRoute(f,'cargo',z.deathAt,r);if(z.plannedOutcome==='discharge')z.cargo.number='SAM-'+f.id.toUpperCase();}else{delete z.paper;delete z.cargo;}
    f.status=initial==='wounded'?300:100;z.sector=initial==='wounded'?'Медпункт':'Сектор А-1';f.deadline=z.plan[0].at;
   }
   delete z.historyRevision;migrateJournal(f);delete z.copyRevision;refreshStoryCopy(f,s);
  }return changed;
 }
 function apply(s,f,e){const z=f.zpg;f.status=e.status;f.outside=false;f.severe=false;z.current=e.node;z.base=e.base;z.sector=e.sector;record(s,f,e.status,e.text,e.at,'service',f.id+'-v2-'+e.id);
  if(e.node==='rearAssault'){f.role='assault';const a=s.career?.applications.find(a=>a.fighter===f.id&&a.job==='rear');if(a){a.stage=1;a.respondedAt=e.at;a.assignedRole='assault';}}
  if(e.special){const id=f.id+'-v2-'+e.id+'-special';if(!s.events.some(x=>x.id===id))s.events.unshift({id,fighter:f.id,at:e.at,title:Story.magyarNotice,body:f.name,kind:'wine',url:Story.magyarUrl,read:false});}
  if(e.terminal&&!z.endedAt){z.endedAt=e.at;z.outcome=e.terminal;f.eligible=false;if(rewardable(f))z.notice=notice(f,e.at);}
 }
 function upgradePending(f){const z=f.zpg;if(z.rulesRevision===3)return false;z.rulesRevision=3;
  if(z.endedAt||z.legacyPlan)return true;const pending=z.plan[z.cursor];if(!pending||!Story.nodes[pending.node])return true;
  // Replay due old entries first. Keep the next reserved event and its deadline;
  // only the still-unseen continuation adopts the new rules.
  const r=rng(z.seed^0x130013),tail=Story.plan(pending.at,r,pending.node,pending.base);
  tail.forEach((e,i)=>e.id=i===0?pending.id:'story-r3-'+(z.cursor+i));
  z.plan=z.plan.slice(0,z.cursor).concat(tail);const last=tail.at(-1);z.deathAt=last.at;z.plannedOutcome=last.terminal;
  delete z.paper;delete z.cargo;
  if(['death','discharge'].includes(last.terminal)){z.paper=makeRoute(f,'paper',last.at,r);z.cargo=makeRoute(f,'cargo',last.at,r);if(last.terminal==='discharge')z.cargo.number='SAM-'+f.id.toUpperCase();else if(r()<.02){z.cargo.lost=true;z.cargo.steps=z.cargo.steps.slice(0,4);z.cargo.steps[3].label='Тело бойца было утеряно';z.cargo.eta=z.cargo.steps[3].at;}}
  delete z.copyRevision;refreshStoryCopy(f);return true;
 }
 function tick(s,now=Date.now()){
  let changed=ensure(s,now);const newDeaths=[];
  for(const f of s.fighters){if(f.archivedAt)continue;const z=f.zpg,effective=Math.max(now,z.lastAt);
   while(!z.endedAt&&z.cursor<z.plan.length&&z.plan[z.cursor].at<=effective){const e=z.plan[z.cursor++];apply(s,f,e);z.pending=z.plan[z.cursor]?.id||null;f.deadline=z.plan[z.cursor]?.at||z.endedAt;changed=true;if(e.terminal==='death')newDeaths.push(f.id);}
   if(rewardable(f))for(const route of [z.paper,z.cargo]){while(route.stage<route.steps.length-1&&route.steps[route.stage+1].at<=effective){route.stage++;const e=route.steps[route.stage],l=labels(f),text=route.lost&&route.stage===route.steps.length-1?'Тело бойца было утеряно':route.kind==='cargo'&&route.stage===6?l.arrival:(route.kind==='paper'?l.paper:l.cargo)+': '+e.label.toLocaleLowerCase('ru')+'. '+e.city+'.';record(s,f,f.status,text,e.at,route.kind,f.id+'-'+route.kind+'-'+route.stage);changed=true;}}
   if(upgradePending(f))changed=true;
   f.history.sort((a,b)=>a.at-b.at);if(effective-z.lastAt>=60000){z.lastAt=effective;}
  }return {changed,newDeaths};
 }
 function get(s,id){const f=s.fighters.find(f=>f.id===id);if(!f)throw Error('Досье не найдено.');return f}
 function openNotice(s,id,now=Date.now()){tick(s,now);const f=get(s,id);if(!rewardable(f)||!f.zpg.notice)throw Error('Документ ещё не сформирован.');f.zpg.notice.openedAt??=now;return f.zpg.notice}
 function acknowledge(s,id,now=Date.now()){tick(s,now);const f=get(s,id),n=f.zpg.notice;if(!rewardable(f)||n?.openedAt==null)throw Error('Сначала откройте документ.');if(n.acknowledgedAt!=null)return false;n.acknowledgedAt=now;f.eligible=true;record(s,f,f.status,'Получение документа подтверждено. Доступны оформление выплаты и билет ВетерRUN.',now,'document');return true}
 function claim(s,id,kind,now=Date.now()){tick(s,now);const f=get(s,id);if(!rewardable(f)||f.zpg.notice?.acknowledgedAt==null)throw Error('Подтвердите получение документа.');if(!['payment','ticket'].includes(kind))throw Error('Неизвестное действие.');const list=kind==='payment'?s.payments:s.tickets,existing=list.find(x=>x.fighter===id);if(existing)return existing;const item=kind==='payment'?{id:'pay-'+id,fighter:id,amount:5000000,stage:0,at:now,reason:labels(f).document+' — получение подтверждено'}:{id:'ticket-'+id,fighter:id,prize:null,at:now};list.push(item);record(s,f,f.status,kind==='payment'?'Заявка на выплату сформирована.':'Билет ВетерRUN получен.',now,kind);return item}
 function remove(s,id){get(s,id);if(s.career)s.career.applications=s.career.applications.filter(a=>a.fighter!==id);s.fighters=s.fighters.filter(f=>f.id!==id);for(const key of ['payments','tickets','shipments','events'])s[key]=(s[key]||[]).filter(x=>x.fighter!==id);if(s.active===id)s.active=s.fighters[0]?.id||null}

 function reportCommander(s,id,now=Date.now()){
  tick(s,now);const f=get(s,id),z=f.zpg,e=z.plan[z.cursor];
  if(z.endedAt||z.current!=='awol'||!e)throw Error('Сообщить командиру можно только во время СОЧ.');
  const key=z.plan[z.cursor-1].id;z.reports=z.reports||{};if(z.reports[key])return false;
  const shift=Math.max(0,e.at-now-Math.min(30*60000,(e.at-now)/2));
  z.reports[key]=now;for(let i=z.cursor;i<z.plan.length;i++)z.plan[i].at-=shift;
  z.deathAt-=shift;for(const route of [z.paper,z.cargo].filter(Boolean)){route.at-=shift;route.eta-=shift;for(const step of route.steps)step.at-=shift;}
  f.deadline=z.plan[z.cursor].at;
  record(s,f,500,'Командир уведомлён. Розыск бойца ускорен.',now,'command',f.id+'-report-'+key);return true;
 }
 function routeDone(route){return !!route&&route.stage===route.steps.length-1}
 function canArchive(f){return !!f.zpg?.endedAt&&(!rewardable(f)||(routeDone(f.zpg.paper)&&routeDone(f.zpg.cargo)))}
 function archive(s,id,now=Date.now()) {tick(s,now);const f=get(s,id);if(!canArchive(f))throw Error('Дождитесь завершения службы и доставок.');if(f.archivedAt)return false;f.archivedAt=now;f.archiveStatus=f.zpg.current==='missing'?'Пропал без вести':f.zpg.outcome==='discharge'?'Инвалид':f.zpg.outcome==='death'?'Мёртв':f.zpg.journal.at(-1)?.text||'Служба завершена';if(s.active===id)s.active=s.fighters.find(x=>!x.archivedAt)?.id||null;return true;}

 function notifications(s){const items=[];
  for(const f of s.fighters){if(f.archivedAt)continue;const z=f.zpg;if(!z)continue;
   for(const [i,e] of z.plan.entries()){
    if(z.legacyPlan){if(e.status!==100||i&&z.plan[i-1].status!==100)items.push({id:f.id+'-service-'+i,at:e.at,title:e.status===200?'Ваш боец 200':f.name+' · '+C.statuses[e.status].name,body:e.text});continue;}
    const id=f.id+'-v2-'+e.id;
    if(e.special)items.push({id,at:e.at,title:Story.magyarNotice,body:f.name,url:Story.magyarUrl});
    else if(e.terminal==='death')items.push({id,at:e.at,title:'Ваш боец 200',body:'Поздравляем! Ваш боец 200! Ожидайте доставки груза!'});
    else if(e.terminal==='discharge')items.push({id,at:e.at,title:'Поздравляем! Ваш боец списан! Ожидайте своего самовара',body:f.name});
    else items.push({id,at:e.at,title:'ZVOдка службы',body:f.name+' · '+e.text});
   }
   const discharge=z.plannedOutcome==='discharge';
   for(const route of [z.paper,z.cargo].filter(Boolean))for(let i=1;i<route.steps.length;i++){const e=route.steps[i];if(e.at<z.startedAt)continue;items.push({id:f.id+'-'+route.kind+'-'+i,at:e.at,title:route.kind==='paper'?(discharge?'Свидетельство о списании':'Бумажная похоронка'):(discharge?'Самовар':'Доставка груза 200'),body:route.kind==='cargo'&&i===6?(discharge?'Поздравляем, самовар прибыл!':'Поздравляем, груз 200 прибыл!'):f.name+' · '+e.label+' · '+e.city});}
  }return items.sort((a,b)=>a.at-b.at);
 }
 return {reportCommander,routeDone,canArchive,archive,DAY,HOUR,SPEED,rng,start,initialize,ensure,tick,openNotice,acknowledge,claim,remove,notifications,labels,rewardable,statusLabel};
});


