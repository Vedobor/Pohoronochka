import {brotliDecompressSync} from 'node:zlib';
import {createRequire} from 'node:module';
const require=createRequire(import.meta.url),Dashboard=require('../web/dashboard-core.js'),Core=require('../web/core.js'),Monthly=require('../web/monthly-core.js'),MonthlyLosses=require('../web/monthly-losses.js');
export const urls={zona:'https://zona.media/casualties',minfin:'https://index.minfin.com.ua/russian-invading/casualties/',csis:'https://www.csis.org/analysis/russian-blood-and-treasure-ballooning-costs-putins-war',rosstat:'https://meduza.io/feature/2026/11/23/700-tysyach-pogibshih-voennyh-eto-nasha-novaya-otsenka-rossiyskih-poter-vo-vremya-voyny'};
const hosts=new Set(['zona.media','s3.zona.media','index.minfin.com.ua','www.csis.org','meduza.io','datawrapper.dwcdn.net','visua.no']);
export async function get(address){
 for(let n=0;n<4;n++){
  const u=new URL(address);if(u.protocol!=='https:'||!hosts.has(u.hostname)||u.port)throw Error('Адрес вне списка источников');
  const r=await fetch(u,{redirect:'manual',signal:AbortSignal.timeout(18000),headers:{'User-Agent':'Pohoronochka/1.6 (public aggregate statistics; no user data)','Accept-Encoding':'identity'}});
  if(r.status>=300&&r.status<400){await r.body?.cancel();address=new URL(r.headers.get('location'),u).href;continue}
  if(!r.ok){await r.body?.cancel();if(n===0&&[403,429,502,503,504].includes(r.status))continue;throw Error('HTTP '+r.status)}
  const chunks=[];let size=0;for await(const chunk of r.body){size+=chunk.length;if(size>6500000)throw Error('Ответ слишком большой');chunks.push(chunk)}
  let b=Buffer.concat(chunks);if(u.pathname.endsWith('.br')){try{b=brotliDecompressSync(b,{maxOutputLength:6500000})}catch(e){if(b[0]!==123&&b[0]!==40&&!b.toString().includes('current_total'))throw e}}return b.toString();
 }throw Error('Слишком много перенаправлений');
}
export const plain=s=>s.replace(/<(script|style)\b[^>]*>[\s\S]*?<\/\1>/gi,' ').replace(/<[^>]*>/g,' ').replace(/&nbsp;|&#160;|\u00a0|\u202f/g,' ').replace(/&mdash;/g,'—').replace(/&ndash;/g,'–').replace(/\s+/g,' ');
const match=(s,re)=>{const m=s.match(re);if(!m)throw Error('Формат источника изменился');return m[1]};
const iso=d=>d.split('.').reverse().map((x,i)=>i?x.padStart(2,'0'):x).join('-');
const months='January February March April May June July August September October November December'.split(' ');
export function csis(html){
 const s=plain(html),p=s.match(/Published\s+(\w+)\s+(\d{1,2}),\s+(20\d{2})/i),period=s.match(/between February 2022 and (\w+) (20\d{2})/i);
 if(!p||!period||!months.includes(period[1])||!months.includes(p[1]))throw Error('Период отчёта не распознан');
 const value=Math.round(Number(match(s,/Russian forces suffered\s+(?:approximately\s+)?([\d.]+)\s+million\s+battlefield\s+casualties/i))*1e6);
 const date=new Date(Date.UTC(+period[2],months.indexOf(period[1])+1,0)).toISOString().slice(0,10),published=`${p[3]}-${String(months.indexOf(p[1])+1).padStart(2,'0')}-${p[2].padStart(2,'0')}`;
 const out={value,date,published,deaths:Number(match(s,/as many as\s+([\d,]+)\s+deaths/i).replaceAll(',',''))};
 const t=s.match(/Within that area, roughly ([\d,]+) square kilometers \(about ([\d.]+) percent of Ukraine\) has been taken since the February 2022 invasion/i);
 if(t){out.territoryKm2=Number(t[1].replaceAll(',',''));out.territoryPercent=Number(t[2]);out.territoryDate=date}
 return out;
}
export function rosstat(html){
 const s=plain(html);if(!s.includes('К концу сентября 2026 года')||!s.includes('23 ноября 2026'))throw Error('Период исследования не распознан');
 return {value:Number(match(s,/до отметки ([\d ]+) тысяч человек/))*1000,registeredDeaths:Number(match(s,/Из суммарной оценки в ([\d ]+) человека/).replaceAll(' ','')),date:'2026-09-30',published:'2026-11-23'};
}
export function candidates(xml){return [...xml.matchAll(/<loc>(https:\/\/www\.csis\.org\/analysis\/[^<]+)<\/loc>/g)].map(m=>m[1]).filter(u=>/russia|ukrain|putin/.test(u)&&/war|blood|casualt|battlefield|losses|grinding/.test(u)).reverse().slice(0,8)}
export async function latestCsis(fetcher=get,currentUrl=urls.csis){
 let best=null,warning='',catalogCheckedAt=0;const rejected=[];
 try{best={...csis(await fetcher(currentUrl)),url:currentUrl}}catch{warning='Сохранённый отчёт недоступен'}
 try{
  const index=await fetcher('https://www.csis.org/sitemap.xml');
  const maps=[...index.matchAll(/<loc>(https:\/\/www\.csis\.org\/sitemap\.xml\?page=\d+)<\/loc>/g)].map(m=>m[1]);if(!maps.length)throw Error('Каталог не распознан');
  const pages=await Promise.all(maps.slice(-2).reverse().map(fetcher));const links=[...new Set(pages.flatMap(candidates))].filter(u=>u!==currentUrl).slice(0,8);
  const results=await Promise.all(links.map(async url=>{let html;try{html=await fetcher(url)}catch{rejected.push(url);return}try{return {...csis(html),url}}catch{if(/million\s+battlefield\s+casualties/i.test(plain(html)))rejected.push(url)}}));
  for(const v of results)if(v&&(!best||v.date>best.date||(v.date===best.date&&v.published>best.published)))best=v;
  catalogCheckedAt=Date.now();warning=rejected.length?'Часть найденных докладов недоступна или имеет новый формат':'';
 }catch{warning='Не удалось проверить каталог новых докладов'}
 if(!best)throw Error(warning||'Доклад недоступен');return {...best,catalogCheckedAt,warning};
}
export async function source(k,current){
 if(k==='monthlyLosses')return {...await MonthlyLosses.latest(get),fetchedAt:Date.now()};
 if(k==='monthly'){const [csv,meta]=await Promise.all([get(Monthly.csvUrl),get(Monthly.metaUrl)]);return {...Monthly.parse(csv,meta),fetchedAt:Date.now()};}
 if(k==='rates')return {...Dashboard.parseRates(await get(Dashboard.ratesUrl)),fetchedAt:Date.now()};
 let out,label,kind;
 if(k==='csis'){out=await latestCsis(get,current?.url);label='CSIS';kind='Оценка убитых, раненых и пропавших'}
 else {let s=await get(urls[k]);
  if(k==='zona'){s=await get(match(s,/(https:\/\/s3\.zona\.media\/infographics\/bodycount\/main\.[\w-]+\.js(?:\.br)?)/));out={value:+match(match(s,/(\{"w":"current_total"[^}]*\})/),/"real"\s*:\s*(\d+)/),date:iso(match(match(s,/(\{"w":"current_date"[^}]*\})/),/"real"\s*:\s*"([\d.]+)"/))};label='Медиазона · BBC';kind='Поимённо подтверждённые погибшие'}
  else if(k==='minfin'){s=plain(match(s,/(<li[^>]*class=['"]gold['"][^>]*>[\s\S]*?Личный состав[\s\S]*?<\/li>)/));out={value:+match(s,/Личный состав[^0-9]{0,35}([0-9][0-9 ]{3,12})\s*человек/).replaceAll(' ',''),date:iso(match(s,/(\d{2}\.\d{2}\.\d{4})/))};const m=s.match(/Личный состав.*?\(\+([0-9 ]+)\)/);if(m)out.delta=+m[1].replaceAll(' ','');label='Генштаб ВСУ / Минфин';kind='Заявленные потери личного состава'}
  else{out=rosstat(s);label='Медуза · Медиазона';kind='Оценка погибших с учётом пропавших без вести'}
 }
 const record={url:urls[k],label,kind,...out,fetchedAt:Date.now()};if(!Core.validRecord(k,record))throw Error('Данные не прошли проверку');return record;
}
export async function sync(current={}){const out={checkedAt:Date.now(),errors:{}};await Promise.all([...Object.keys(urls),'rates','monthly','monthlyLosses'].map(async k=>{try{out[k]=await source(k,current[k])}catch(e){out.errors[k]=e.message}}));return out}
