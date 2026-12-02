(function(root,factory){if(typeof module==='object')module.exports=factory();else root.Monthly=factory()})(this,()=>{
 'use strict';
 const url='https://visua.no/en/charts/deepstate-monthly-change/';
 const csvUrl='https://visua.no/data/deepstate-monthly-change.csv',metaUrl='https://visua.no/data/deepstate-monthly-change.meta.json';
 function validDay(s){return typeof s==='string'&&/^\d{4}-\d{2}-\d{2}$/.test(s)&&Number.isFinite(Date.parse(s))&&new Date(s).toISOString().slice(0,10)===s}
 function endOfMonth(month){if(!/^20\d{2}-(0[1-9]|1[0-2])$/.test(month))throw Error('Месяц не распознан');const [y,m]=month.split('-').map(Number);return new Date(Date.UTC(y,m,0)).toISOString().slice(0,10)}
 function parse(csv,meta,today=new Date().toISOString().slice(0,10)){
  if(typeof meta==='string')meta=JSON.parse(meta);
  if(meta?.id!=='deepstate-monthly-change'||meta.unit!=='square kilometres (km²)'||meta.source?.key!=='deepstate'||!validDay(meta.last_updated)||meta.last_updated>today)throw Error('Метаданные месячного ряда не прошли проверку');
  const rows=csv.replace(/^\uFEFF/,'').trim().split(/\r?\n/);if(rows.shift()?.trim()!=='month,monthly_change_km2')throw Error('Формат месячной таблицы изменился');
  let latest;const seen=new Set();for(const line of rows){if(!line.trim())continue;const m=line.trim().match(/^(20\d{2}-(?:0[1-9]|1[0-2])),(-?\d+(?:\.\d{1,2})?)$/);if(!m)throw Error('Строка месячной таблицы не распознана');
   const month=m[1],date=endOfMonth(month),netKm2=Number(m[2]);if(seen.has(month)||Math.abs(netKm2)>603628||month<'2022-02')throw Error('Некорректная месячная сводка');seen.add(month);
   if(month>=today.slice(0,7))continue;
   if(!latest||date>latest.date)latest={month,date,netKm2,netM2:Math.round(netKm2*1e6)};
  }
  if(!latest||latest.date>meta.last_updated)throw Error('Нет согласованного итога завершённого месяца');
  return {...latest,url,csvUrl,metaUrl,sourceUpdated:meta.last_updated,label:'DeepState · Visua.no',kind:'Изменение территории под контролем РФ за месяц',scope:'ukraine-net-control',license:'CC-BY-4.0'};
 }
 function validate(v,today=new Date().toISOString().slice(0,10)){
  try{return !!v&&v.url===url&&v.csvUrl===csvUrl&&v.metaUrl===metaUrl&&v.scope==='ukraine-net-control'&&v.date===endOfMonth(v.month)&&v.month<today.slice(0,7)&&validDay(v.sourceUpdated)&&v.sourceUpdated>=v.date&&v.sourceUpdated<=today&&Number.isFinite(v.netKm2)&&Math.abs(v.netKm2)<=603628&&Number.isSafeInteger(v.netM2)&&v.netM2===Math.round(v.netKm2*1e6)}catch{return false}
 }
 function overdue(v,today=new Date().toISOString().slice(0,10)){const [y,m]=today.slice(0,7).split('-').map(Number);return v.date<new Date(Date.UTC(y,m-1,0)).toISOString().slice(0,10)}
 return {url,csvUrl,metaUrl,parse,validate,overdue,endOfMonth};
});
