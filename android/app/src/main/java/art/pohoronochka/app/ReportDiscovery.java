package art.pohoronochka.app;

import java.util.*;
import java.util.concurrent.*;
import java.util.regex.*;

/** Bounded discovery of recent reports; remote code is never executed. */
public final class ReportDiscovery {
 public interface Fetcher { String get(String url) throws Exception; }
 public static final class Result {
  public SourceParser.Record record; public String url,warning=""; public long catalogCheckedAt;
 }
 public static List<String> candidates(String xml) {
  List<String> found=new ArrayList<>();Matcher m=Pattern.compile("<loc>(https://www\\.csis\\.org/analysis/[^<]+)</loc>").matcher(xml);
  while(m.find()){String u=m.group(1);if(u.matches(".*(?:russia|ukrain|putin).*")&&u.matches(".*(?:war|blood|casualt|battlefield|losses|grinding).*"))found.add(u);}
  Collections.reverse(found);return found.subList(0,Math.min(8,found.size()));
 }
 public static Result latest(Fetcher fetch,String currentUrl) throws Exception {
  Result out=new Result();try{out.record=SourceParser.csis(fetch.get(currentUrl));out.url=currentUrl;}catch(Exception ignored){}
  ExecutorService pool=Executors.newFixedThreadPool(8);
  try{
   String index=fetch.get("https://www.csis.org/sitemap.xml");Matcher m=Pattern.compile("<loc>(https://www\\.csis\\.org/sitemap\\.xml\\?page=\\d+)</loc>").matcher(index);List<String> maps=new ArrayList<>();while(m.find())maps.add(m.group(1));if(maps.isEmpty())throw new IllegalArgumentException("Каталог не распознан");
   List<String> recent=new ArrayList<>(maps.subList(Math.max(0,maps.size()-2),maps.size()));Collections.reverse(recent);List<Future<String>> pages=new ArrayList<>();for(String u:recent)pages.add(pool.submit(()->fetch.get(u)));
   Set<String> links=new LinkedHashSet<>();for(Future<String> p:pages)links.addAll(candidates(p.get(22,TimeUnit.SECONDS)));links.remove(currentUrl);
   List<Future<Result>> results=new ArrayList<>();for(String u:links){if(results.size()==8)break;results.add(pool.submit(()->{Result v=new Result();String html;try{html=fetch.get(u);}catch(Exception e){v.warning="Источник недоступен";return v;}try{v.record=SourceParser.csis(html);v.url=u;}catch(Exception e){if(SourceParser.plain(html).matches("(?is).*million\\s+battlefield\\s+casualties.*"))v.warning="Новый формат доклада";}return v;}));}
   for(Future<Result> task:results){Result v=task.get(22,TimeUnit.SECONDS);if(!v.warning.isEmpty())out.warning="Часть найденных докладов недоступна или имеет новый формат";if(v.record!=null&&(out.record==null||v.record.date.compareTo(out.record.date)>0||(v.record.date.equals(out.record.date)&&v.record.published.compareTo(out.record.published)>0))){out.record=v.record;out.url=v.url;}}
   out.catalogCheckedAt=System.currentTimeMillis();
  }catch(Exception e){out.warning="Не удалось проверить каталог новых докладов";}finally{pool.shutdownNow();}
  if(out.record==null)throw new IllegalArgumentException("Доклады CSIS недоступны или формат изменился");return out;
 }
}
