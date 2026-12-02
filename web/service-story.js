(function(root,factory){if(typeof module==='object')module.exports=factory();else root.ServiceStory=factory()})(this,()=>{
 'use strict';
 // Relative weights within ONE choice; not population statistics.
 const weights={
  position:{awol:8,fridge:.25,continue:35,hit:20,assault:15,punish:18,abuse:5,drugs:4,truck:1,died:1,eaten:.5,cube:.5},
  assault:{awol:5,hit:60,captive:3,punish:20,abuse:7,drugs:6,truck:1,died:1,eaten:1,cube:1},
  exchangedAssault:{awol:5,hit:55,captive:3,selfWound:10,punish:20,abuse:5,drugs:4,truck:1,died:1,eaten:.5,cube:.5},
  awol:{found:95,shot:5}, awolOutcome:{zeroed:35,awolPit:32,awolBasement:30,arrest:3},
  hitText:{hit:90,magyar:10}, hitOutcome:{dead:55,wounded:45},
  wound:{dead:20,hospital:40,returned:25,missing:8,zeroed:6,discharged:1},
  hospital:{recovered:99,discharged:1},
  exchange:{treasonArrest:35,exchangePosition:50,exchangeService:15},
  treason:{traitor:50,forcedAssault:50},
  punishment:{pit:1,tree:1,basement:1}, punishmentOutcome:{return:1,zeroed:1,arrest:1},
  tribunal:{tribunalAssault:99,prison:1},
  abuse:{abusedBy:49.5,abused:49.5,abuseDeath:1},
  drugs:{return:60,punish:35,drugDeath:5}
 };
 const timing={arrival:10*60000,intro:10*60000,stepMin:6*3600000,stepMax:12*3600000,exchangeWait:24*3600000};
 const magyarUrl='https://t.me/robert_magyar';
 const magyarNotice='Ваш боец - йоблик дня. Поздравляем!';
 const nodes={
  rearDispatch:{text:'Отклик на вакансию «Тыловик (не штурм!)» принят. Боец направляется в часть',next:'rearArrival',delay:timing.arrival},
  rearArrival:{text:'Прибыл в часть на тыловую должность. Ожидает распределения',next:'rearAssault'},
  rearAssault:{text:'Тыловая вакансия закрыта. Ваш боец переведён в штурмовики и отправлен в штурм',base:'assault',pool:'assault'},
  awol:{text:'Боец пытается самовольно оставить позицию, статус 500',status:500,choice:'awol'},
  found:{text:'Ваш боец обнаружен и возвращен на позицию',base:'position',choice:'awolOutcome'},
  shot:{text:'Вашего бойца застрелили кадыровцы при попытке дезертирства',terminal:'death'},
  awolPit:{text:'Посажен в яму',next:'awolInPit'},awolInPit:{text:'Сидит в яме',next:'awolReturn'},
  awolBasement:{text:'Отправлен на подвал',next:'awolInBasement'},awolInBasement:{text:'На подвале',next:'awolReturn'},
  awolReturn:{text:'Возвращён на позицию',base:'position',next:'assault'},
  fridge:{text:'Ваш боец задохнулся в рефрижераторе с трупами, водитель забыл включить кондиционер. Поздравляем!',terminal:'death'},
  dispatch:{text:'Фиксация журнала службы начата. Боец направляется в назначенную часть',next:'arrival',delay:timing.arrival},
  arrival:{text:'Прибыл на ноль',next:'positionIntro'},
  positionIntro:{text:'На позиции',next:'continue'},
  continue:{text:'Служба продолжается',pool:'position'},
  hit:{text:'Петушнули',choice:'hitOutcome'},
  magyar:{text:'Вашего бойца петушнули Птахи Мадяра',choice:'hitOutcome',special:true},
  dead:{text:'Ваш боец 200',terminal:'death'}, wounded:{text:'Ранен',status:300,choice:'wound'},
  hospital:{text:'В госпитале',status:300,choice:'hospital'},
  returned:{text:'Вернули в строй',base:'position',pool:'position'},
  recovered:{text:'Вернулся в строй',base:'position',pool:'position'},
  missing:{text:'Пропал без вести',terminal:'death'},zeroed:{text:'Обнулен',terminal:'death'},
  discharged:{text:'Списан по ранению',terminal:'discharge'},
  assault:{text:'Отправлен в штурма',base:'assault',pool:'assault'},
  captive:{text:'Взят в плен',next:'waiting'}, waiting:{text:'В плену. Ждет обмена',choice:'exchange',delay:timing.exchangeWait},
  treasonArrest:{text:'Обменян. Арестован за госизмену',choice:'treason'},
  traitor:{text:'Ваш боец госизменник. Вы семья предателей',terminal:'traitor'},
  forcedAssault:{text:'Возвращен в штурма',base:'assault',next:'hit'},
  exchangePosition:{text:'Обменян. Возвращён на позицию',next:'exchangedAssault'},
  exchangedAssault:{text:'В штурма',base:'exchangedAssault',pool:'exchangedAssault'},
  selfWound:{text:'Ранен',status:300,next:'selfZero'}, selfZero:{text:'Обнулился',terminal:'death'},
  exchangeService:{text:'Обменян. Возвращён в строй',next:'zeroed'},
  pit:{text:'Посажен в яму',next:'inPit'},inPit:{text:'Сидит в яме',next:'wetPit'},
  wetPit:{text:'Обоссан в яме',choice:'punishmentOutcome'},
  tree:{text:'Примотан скотчем к дереву голым и избит',next:'onTree'},onTree:{text:'Висит на дереве',choice:'punishmentOutcome'},
  basement:{text:'Отправлен на подвал и избит',next:'inBasement'},inBasement:{text:'На подвале',choice:'punishmentOutcome'},
  returnPosition:{text:'Возвращён на позицию',pool:'position'},
  returnAssault:{text:'Возвращён в штурма',resume:true},
  arrest:{text:'Арестован',next:'tribunal'},tribunal:{text:'Военный трибунал',choice:'tribunal'},
  tribunalAssault:{text:'Отправлен в штурма',base:'assault',next:'hit'},
  prison:{text:'Посажен на 20 лет',next:'convict'},convict:{text:'Ваш боец з/к, поздравляем!',terminal:'prison'},
  abusedBy:{text:'Вашего бойца изнасиловал сослуживец',resume:true},abused:{text:'Ваш боец изнасилован',resume:true},
  abuseDeath:{text:'Ваш боец изнасилован до смерти',terminal:'death'},
  drugs:{text:'Ваш боец обдолбался',choice:'drugs'},drugDeath:{text:'Ваш боец обдолбался до смерти',terminal:'death'},
  truck:{text:'Вашего бойца задавил камаз',terminal:'death'},died:{text:'Ваш боец умер',terminal:'death'},
  eaten:{text:'Вашего бойца съели сослуживцы',terminal:'death'},cube:{text:'Ваш боец – моби-кубик. Поздравляем!',terminal:'death'}
 };
 function choose(group,random){const table=weights[group];let n=random()*Object.values(table).reduce((a,b)=>a+b,0);for(const [key,w] of Object.entries(table)){n-=w;if(n<0)return key}return Object.keys(table).at(-1)}
 // The captivity cycle is an ordinary edge to `captive`, not a nested one-off story.
 function next(current,context,random=Math.random){const node=nodes[current];if(node.terminal)return null;
  let id=node.next||choose(node.choice||node.pool||(node.resume?context.base:'position'),random);
  if(id==='return')id=context.base==='position'?'returnPosition':'returnAssault';
  if(id==='punish')id=choose('punishment',random);
  if(id==='abuse')id=choose('abuse',random);
  if(id==='hit')id=choose('hitText',random);
  return id;
 }
 function entry(id,context,at,index){const n=nodes[id],base=n.base||context.base;return {id:'story-'+index,node:id,base,at,text:n.text,status:n.terminal==='death'?200:n.terminal==='discharge'?600:n.terminal?700:n.status||100,terminal:n.terminal||null,special:!!n.special,sector:id==='awol'?'Вне зоны':['dispatch','rearDispatch'].includes(id)?'В пути':n.terminal?'Служба завершена':id==='captive'||id==='waiting'?'В плену':n.status===300?'Медпункт':base==='position'?'Сектор А-1':'Штурмы'};}
 function plan(now,random,initial='dispatch',base='position'){
  const result=[];let id=initial,at=now,context={base};
  // Guard malformed custom configurations rather than manufacture a terminal outcome.
  for(let i=0;i<10000;i++){const e=entry(id,context,at,i);result.push(e);context={base:e.base};if(e.terminal)return result;
   const delay=nodes[id].delay||(id==='arrival'||id==='positionIntro'?timing.intro:Math.round(timing.stepMin+random()*(timing.stepMax-timing.stepMin)));
   id=next(id,context,random);at+=delay;
  }throw Error('Сценарий не завершился: проверьте веса переходов.');
 }
 return {weights,timing,nodes,choose,next,entry,plan,magyarUrl,magyarNotice};
});
