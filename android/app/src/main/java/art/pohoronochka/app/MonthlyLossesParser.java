package art.pohoronochka.app;
import java.time.*;
import java.util.*;
import java.util.regex.*;

/** Sum published personnel increments for every report date in a completed month. */
public final class MonthlyLossesParser {
 public static final String BASE="https://index.minfin.com.ua/russian-invading/casualties/";
 public interface Fetcher {String get(String url)throws Exception;}
 public static final class Result {public final String month,date,url;public final long value;public final int days;public String warning="";Result(YearMonth m,long v){month=m.toString();date=m.atEndOfMonth().toString();url=BASE+month+"/";days=m.lengthOfMonth();value=v;}}
 public static Result parse(String html,YearMonth month,LocalDate today){
  if(!month.isBefore(YearMonth.from(today))||month.isBefore(YearMonth.of(2022,3)))throw new IllegalArgumentException("Месяц ещё не завершён");
  Map<Integer,Long> days=new HashMap<>();Matcher blocks=Pattern.compile("(?is)<li[^>]*class=['\"]gold['\"][^>]*>.*?Личный состав.*?</li>").matcher(html);
  while(blocks.find()){String text=SourceParser.plain(blocks.group());Matcher date=Pattern.compile("(\\d{2})\\.(\\d{2})\\.(20\\d{2})").matcher(text);if(!date.find()||!month.toString().equals(date.group(3)+"-"+date.group(2)))continue;int day=Integer.parseInt(date.group(1));Matcher delta=Pattern.compile("Личный состав.*?\\(\\+([0-9 ]+)\\)").matcher(text);if(!delta.find())throw new IllegalArgumentException("Нет суточного значения личного состава");long value=Long.parseLong(delta.group(1).replace(" ",""));if(day<1||day>month.lengthOfMonth()||days.containsKey(day)||value<0||value>100000)throw new IllegalArgumentException("Некорректная ежедневная сводка");days.put(day,value);}
  if(days.size()!=month.lengthOfMonth())throw new IllegalArgumentException("Месячный ряд ещё неполный");long total=0;for(long n:days.values())total+=n;return new Result(month,total);
 }
 public static Result latest(Fetcher fetch,LocalDate today)throws Exception{Exception error=null;for(int i=1;i<=3;i++){YearMonth month=YearMonth.from(today).minusMonths(i);try{Result r=parse(fetch.get(BASE+month+"/"),month,today);if(i>1)r.warning="Полный ряд за "+YearMonth.from(today).minusMonths(1)+" пока недоступен";return r;}catch(Exception e){error=e;}}throw error==null?new IllegalArgumentException("Месячные сводки недоступны"):error;}
}
