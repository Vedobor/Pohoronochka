package art.pohoronochka.app;

import android.content.Context;
import org.json.*;
import org.brotli.dec.BrotliInputStream;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.*;
import java.util.zip.GZIPInputStream;

public final class SourceRepository {
 static final String ZONA="https://zona.media/casualties";
 static final String MINFIN="https://index.minfin.com.ua/russian-invading/casualties/";
 static final String CSIS="https://www.csis.org/analysis/russian-blood-and-treasure-ballooning-costs-putins-war";
 static final String ROSSTAT="https://meduza.io/feature/2026/11/23/700-tysyach-pogibshih-voennyh-eto-nasha-novaya-otsenka-rossiyskih-poter-vo-vremya-voyny";
 static final String RATES="https://datawrapper.dwcdn.net/FwqLw/1/dataset.csv";
 static final Set<String> HOSTS=new HashSet<>(Arrays.asList("zona.media","s3.zona.media","index.minfin.com.ua","www.csis.org","datawrapper.dwcdn.net","meduza.io","visua.no"));
 static String fetch(String address)throws Exception{
  for(int n=0;n<4;n++){
   URL u=new URL(address);if(!"https".equals(u.getProtocol())||!HOSTS.contains(u.getHost())||u.getPort()!=-1)throw new IOException("Адрес вне списка источников");
   HttpURLConnection c=(HttpURLConnection)u.openConnection();c.setConnectTimeout(12000);c.setReadTimeout(18000);c.setInstanceFollowRedirects(false);c.setRequestProperty("User-Agent","Pohoronochka/1.6 (public aggregate statistics; no user data)");c.setRequestProperty("Accept-Encoding","identity");
   try{
    int code=c.getResponseCode();if(code>=300&&code<400){String location=c.getHeaderField("Location");if(location==null)throw new IOException("Пустое перенаправление");address=new URL(u,location).toString();continue;}
    if(code!=200){if(n==0&&(code==403||code==429||code==502||code==503||code==504))continue;throw new IOException("HTTP "+code);}
    try(InputStream in=c.getInputStream()){return ContentDecoder.decode(ContentDecoder.readBounded(in),c.getContentEncoding(),address.endsWith(".br"));}
   }finally{c.disconnect();}
  }throw new IOException("Слишком много перенаправлений");
 }
 static JSONObject source(String key,String currentCsis)throws Exception{
  if(key.equals("monthlyLosses")){MonthlyLossesParser.Result r=MonthlyLossesParser.latest(SourceRepository::fetch,java.time.LocalDate.now(java.time.ZoneOffset.UTC));return new JSONObject().put("month",r.month).put("date",r.date).put("value",r.value).put("days",r.days).put("url",r.url).put("label","Генштаб ВСУ / Минфин").put("kind","Потери личного состава за месяц").put("method","sum-daily-reported-personnel").put("warning",r.warning).put("fetchedAt",System.currentTimeMillis());}
  if(key.equals("monthly")){
   String csv=fetch(MonthlyParser.CSV);JSONObject meta=new JSONObject(fetch(MonthlyParser.META));
   MonthlyParser.Result r=MonthlyParser.parse(csv,meta.getString("id"),meta.getString("unit"),meta.getJSONObject("source").getString("key"),meta.getString("last_updated"),java.time.LocalDate.now(java.time.ZoneOffset.UTC));
   return new JSONObject().put("month",r.month).put("date",r.date).put("netKm2",r.netKm2).put("netM2",r.netM2).put("sourceUpdated",r.sourceUpdated).put("url",MonthlyParser.PAGE).put("csvUrl",MonthlyParser.CSV).put("metaUrl",MonthlyParser.META).put("label","DeepState · Visua.no").put("kind","Изменение территории под контролем РФ за месяц").put("scope","ukraine-net-control").put("license","CC-BY-4.0").put("fetchedAt",System.currentTimeMillis());
  }
  if(key.equals("rates")){RatesParser.Result r=RatesParser.parse(fetch(RATES));JSONArray rows=new JSONArray();for(RatesParser.Entry entry:r.rows)rows.put(new JSONObject().put("name",entry.name).put("amount",entry.amount));return new JSONObject().put("date",r.date).put("period",r.period).put("rows",rows).put("url",RATES).put("source","https://re-russia.net/analytics/0463/").put("fetchedAt",System.currentTimeMillis());}
  SourceParser.Record r;String url,label,kind;ReportDiscovery.Result discovery=null;
  if(key.equals("zona")){
   String html=fetch(ZONA);Matcher m=Pattern.compile("https://s3\\.zona\\.media/infographics/bodycount/main\\.[A-Za-z0-9_-]+\\.js(?:\\.br)?").matcher(html);if(!m.find())throw new IOException("Данные инфографики не найдены");r=SourceParser.zona(fetch(m.group()));url=ZONA;label="Медиазона · BBC";kind="Поимённо подтверждённые погибшие";
  }else if(key.equals("minfin")){r=SourceParser.minfin(fetch(MINFIN));url=MINFIN;label="Генштаб ВСУ / Минфин";kind="Заявленные потери личного состава";
  }else if(key.equals("rosstat")){r=SourceParser.rosstat(fetch(ROSSTAT));url=ROSSTAT;label="Медуза · Медиазона";kind="Оценка погибших с учётом пропавших без вести";
  }else{discovery=ReportDiscovery.latest(SourceRepository::fetch,currentCsis);r=discovery.record;url=discovery.url;label="CSIS";kind="Оценка убитых, раненых и пропавших";}
  JSONObject o=new JSONObject().put("value",r.value).put("date",r.date).put("url",url).put("label",label).put("kind",kind).put("fetchedAt",System.currentTimeMillis());
  if(r.delta>=0)o.put("delta",r.delta);if(r.deaths>0)o.put("deaths",r.deaths);if(r.published!=null)o.put("published",r.published);if(r.registeredDeaths>0)o.put("registeredDeaths",r.registeredDeaths);if(discovery!=null)o.put("warning",discovery.warning).put("catalogCheckedAt",discovery.catalogCheckedAt);if(r.territoryKm2>0)o.put("territoryKm2",r.territoryKm2).put("territoryPercent",r.territoryPercent).put("territoryDate",r.territoryDate);return o;
 }
 static synchronized JSONObject refresh(Context context){
  JSONObject result=new JSONObject(),errors=new JSONObject();ExecutorService pool=Executors.newFixedThreadPool(4);String[] keys={"zona","minfin","csis","rosstat","rates","monthly","monthlyLosses"};Map<String,Future<JSONObject>> tasks=new LinkedHashMap<>();
  JSONObject cached;try{cached=new JSONObject(context.getSharedPreferences("sources",0).getString("latest","{}"));}catch(Exception e){cached=new JSONObject();}final String currentCsis=cached.optJSONObject("csis")==null?CSIS:cached.optJSONObject("csis").optString("url",CSIS);
  try{for(String k:keys)tasks.put(k,pool.submit(()->source(k,currentCsis)));for(String k:keys){try{result.put(k,tasks.get(k).get(85,TimeUnit.SECONDS));}catch(Exception e){tasks.get(k).cancel(true);Throwable cause=e;while(cause.getCause()!=null)cause=cause.getCause();android.util.Log.w("PohoronochkaSources",k+": "+cause.getClass().getSimpleName()+": "+cause.getMessage());String detail=cause instanceof IllegalArgumentException?"Формат публикации изменился":cause instanceof java.net.UnknownHostException?"Не удалось определить адрес сайта":cause instanceof java.net.SocketTimeoutException||cause instanceof TimeoutException?"Источник не ответил вовремя":cause.getMessage()!=null&&cause.getMessage().startsWith("HTTP ")?cause.getMessage():"Сетевое соединение недоступно";errors.put(k,detail);}}result.put("checkedAt",System.currentTimeMillis()).put("errors",errors);for(String k:keys){JSONObject incoming=result.optJSONObject(k),previous=cached.optJSONObject(k);if(incoming!=null&&(previous==null||incoming.optString("date").compareTo(previous.optString("date"))>=0))cached.put(k,incoming);else if(incoming!=null){result.remove(k);errors.put(k,"Источник вернул более старую сводку");}}cached.put("checkedAt",result.getLong("checkedAt")).put("errors",errors);context.getSharedPreferences("sources",0).edit().putString("latest",cached.toString()).apply();}catch(Exception ignored){}finally{pool.shutdownNow();}return result;
 }
}
