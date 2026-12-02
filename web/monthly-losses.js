(function(root,factory){if(typeof module==='object')module.exports=factory();else root.MonthlyLosses=factory()})(this,()=>{
 'use strict';
 const base='https://index.minfin.com.ua/russian-invading/casualties/';
 function monthAt(today,offset=1){const [y,m]=today.slice(0,7).split('-').map(Number);return new Date(Date.UTC(y,m-1-offset,1)).toISOString().slice(0,7)}
 function end(month){if(!/^20\d{2}-(0[1-9]|1[0-2])$/.test(month))throw Error('Некорректный месяц');const [y,m]=month.split('-').map(Number);return new Date(Date.UTC(y,m,0)).toISOString().slice(0,10)}
 function url(month){end(month);return base+month+'/'}
 function parse(html,month,today=new Date().toISOString().slice(0,10)){
  const date=end(month),days=Number(date.slice(-2));if(month>=today.slice(0,7)||month<'2022-03')throw Error('Месяц ещё не завершён');const daily=new Map();
  for(const block of html.matchAll(/<li[^>]*class=['"]gold['"][^>]*>[\s\S]*?Личный состав[\s\S]*?<\/li>/gi)){
   const text=block[0].replace(/<[^>]*>/g,' ').replace(/&nbsp;|&#160;|\u00a0|\u202f/g,' ').replace(/\s+/g,' '),d=text.match(/(\d{2})\.(\d{2})\.(20\d{2})/);if(!d||d[3]+'-'+d[2]!==month)continue;
   const day=Number(d[1]),delta=text.match(/Личный состав[\s\S]*?\(\+([0-9 ]+)\)/);if(!delta)throw Error('Нет суточного значения личного состава');const value=Number(delta[1].replaceAll(' ',''));if(day<1||day>days||daily.has(day)||!Number.isSafeInteger(value)||value<0||value>100000)throw Error('Некорректная ежедневная сводка');daily.set(day,value);
  }
  if(daily.size!==days)throw Error('Месячный ряд ещё неполный');const value=[...daily.values()].reduce((a,b)=>a+b,0);
  return {month,date,value,days,url:url(month),label:'Генштаб ВСУ / Минфин',kind:'Потери личного состава за месяц',method:'sum-daily-reported-personnel'};
 }
 function validate(v,today=new Date().toISOString().slice(0,10)){try{return !!v&&v.date===end(v.month)&&v.month<today.slice(0,7)&&v.month>='2022-03'&&v.days===Number(v.date.slice(-2))&&v.url===url(v.month)&&v.method==='sum-daily-reported-personnel'&&Number.isSafeInteger(v.value)&&v.value>=0&&v.value<=v.days*100000}catch{return false}}
 async function latest(fetcher,today=new Date().toISOString().slice(0,10)){let error;for(let i=1;i<=3;i++){const month=monthAt(today,i);try{return {...parse(await fetcher(url(month)),month,today),warning:i===1?'':'Полный ряд за '+monthAt(today)+' пока недоступен'}}catch(e){error=e}}throw error||Error('Месячные сводки недоступны')}
 return {base,monthAt,end,url,parse,validate,latest};
});
