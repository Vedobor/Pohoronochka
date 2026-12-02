import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import Core from '../web/core.js';
import Dashboard from '../web/dashboard-core.js';
import {csis,rosstat,latestCsis,urls} from '../tools/source-sync.mjs';
const report=(month='June',value='1.4',area=true)=>`Published July 1, 2026. Russian forces suffered approximately ${value} million battlefield casualties—including killed, wounded, and missing soldiers—between February 2022 and ${month} 2026. As many as 450,000 deaths.${area?' Within that area, roughly 75,000 square kilometers (about 12 percent of Ukraine) has been taken since the February 2022 invasion.':''}`;
test('CSIS periods come from the report and new totals recalculate the ratio',()=>{
 const old=csis(report()),next=csis(report('October','1.6'));
 assert.equal(next.date,'2026-10-31');assert.equal(Dashboard.territory(next).perKm2,1600000/75000);
 const merged=Core.mergeData({csis:old},{csis:csis(report('October','1.6',false))});assert.equal(Dashboard.territory(merged.csis),null);
 assert.throws(()=>csis(report().replace('between February 2022 and June 2026','since 2022')));
});
test('discovery reads newest sitemap first and adopts the newer report',async()=>{
 const newUrl='https://www.csis.org/analysis/russian-war-casualties-update',olderUrl='https://www.csis.org/analysis/russias-old-war';
 const fetch=async u=>u===urls.csis?report():u.endsWith('/sitemap.xml')?'<loc>https://www.csis.org/sitemap.xml?page=21</loc><loc>https://www.csis.org/sitemap.xml?page=22</loc>':u.endsWith('page=22')?`<loc>${newUrl}</loc>`:u.endsWith('page=21')?`<loc>${olderUrl}</loc>`:u===newUrl?report('October','1.6'):report('May','1.3');
 const v=await latestCsis(fetch);assert.equal(v.url,newUrl);assert.equal(v.date,'2026-10-31');assert.ok(v.catalogCheckedAt);assert.equal(v.warning,'');
 const failed=await latestCsis(async u=>{if(u===urls.csis)return report();throw Error('offline')});assert.equal(failed.value,1400000);assert.match(failed.warning,/каталог/);
});
test('Rosstat categories remain separate and malformed publication is rejected',()=>{
 const html=fs.readFileSync('tests/fixtures/rosstat-excerpt.html','utf8'),v=rosstat(html);
 assert.equal(v.value,720000);assert.equal(v.registeredDeaths,490334);assert.equal(v.date,'2026-09-30');assert.equal(v.published,'2026-11-23');
 assert.throws(()=>rosstat('<h1>700 тысяч</h1>'));assert.throws(()=>rosstat(html.replace('К концу сентября 2026 года','В октябре 2026 года')));
});
test('invalid, future and regressed data retain last good values; valid corrections can decrease',()=>{
 const good={...csis(report()),url:urls.csis},old={csis:good,rosstat:rosstat(fs.readFileSync('tests/fixtures/rosstat-excerpt.html','utf8'))};
 for(const next of [{...good,date:'2026-02-30'},{...good,date:'2099-01-01'},{...good,territoryPercent:120},{...good,territoryDate:'2025-12-31'},{...good,url:'https://example.com/x'},{...good,value:NaN}])assert.equal(Core.mergeData(old,{csis:next}).csis,good);
 assert.equal(Core.mergeData(old,{csis:csis(report('May'))}).csis,good);
 assert.equal(Core.mergeData(old,{errors:{csis:'HTTP 403'}}).csis,good);
 assert.equal(Core.mergeData(old,{csis:{...good,value:1300000}}).csis.value,1300000);
 assert.equal(Core.mergeData(old,{rosstat:{...old.rosstat,registeredDeaths:900000}}).rosstat,old.rosstat);
});
