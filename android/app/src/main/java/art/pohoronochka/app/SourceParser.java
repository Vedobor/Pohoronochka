package art.pohoronochka.app;

import java.time.LocalDate;
import java.util.regex.*;

/** Strict parsers for public aggregate statistics. No remote JavaScript is executed. */
public final class SourceParser {
 public static final class Record {
  public final long value; public final String date; public long deaths,registeredDeaths,delta=-1; public String published,territoryDate; public double territoryKm2,territoryPercent;
  public Record(long v,String d){if(v<1000||v>10000000)throw new IllegalArgumentException("Значение вне диапазона"); LocalDate.parse(d);if(LocalDate.parse(d).isAfter(LocalDate.now().plusDays(1)))throw new IllegalArgumentException("Дата из будущего");value=v;date=d;}
 }
 static String match(String pattern,String s){Matcher m=Pattern.compile(pattern,Pattern.CASE_INSENSITIVE|Pattern.DOTALL).matcher(s);if(!m.find())throw new IllegalArgumentException("Формат источника изменился");return m.group(1);}
 static String plain(String s){return s.replaceAll("(?is)<script\\b[^>]*>.*?</script>"," ").replaceAll("(?is)<style\\b[^>]*>.*?</style>"," ").replaceAll("<[^>]+>"," ").replace("&nbsp;"," ").replace("&#160;"," ").replace('\u00a0',' ').replace('\u202f',' ').replace("&mdash;","—").replace("&ndash;","–").replaceAll("\\s+"," ");}
 static String iso(String d){String[] p=d.split("\\.");return String.format(java.util.Locale.ROOT,"%04d-%02d-%02d",Integer.parseInt(p[2]),Integer.parseInt(p[1]),Integer.parseInt(p[0]));}
 public static Record zona(String script){String object=match("(\\{\\\"w\\\":\\\"current_total\\\"[^}]*\\})",script);long value=Long.parseLong(match("\\\"real\\\"\\s*:\\s*(\\d+)",object));String dates=match("(\\{\\\"w\\\":\\\"current_date\\\"[^}]*\\})",script);String date=match("\\\"real\\\"\\s*:\\s*\\\"(\\d{1,2}\\.\\d{1,2}\\.\\d{4})\\\"",dates);return new Record(value,iso(date));}
 public static Record minfin(String html){String block=match("(<li[^>]*class=['\"]gold['\"][^>]*>.*?Личный состав.*?</li>)",html);String text=plain(block);String date=match("(\\d{2}\\.\\d{2}\\.\\d{4})",text);long value=Long.parseLong(match("Личный состав[^0-9]{0,35}([0-9][0-9 ]{3,12})\\s*человек",text).replace(" ",""));Record r=new Record(value,iso(date));try{r.delta=Long.parseLong(match("Личный состав.*?\\(\\+([0-9 ]+)\\)",text).replace(" ",""));}catch(Exception ignored){}return r;}

 static int month(String name){String[] months={"January","February","March","April","May","June","July","August","September","October","November","December"};for(int i=0;i<months.length;i++)if(months[i].equalsIgnoreCase(name))return i+1;throw new IllegalArgumentException("Месяц не распознан");}
 public static Record csis(String html){
  String s=plain(html);Matcher p=Pattern.compile("Published\\s+(\\w+)\\s+(\\d{1,2}),\\s+(20\\d{2})",Pattern.CASE_INSENSITIVE).matcher(s),period=Pattern.compile("between February 2022 and (\\w+) (20\\d{2})",Pattern.CASE_INSENSITIVE).matcher(s);
  if(!p.find()||!period.find())throw new IllegalArgumentException("Период отчёта не распознан");
  String date=java.time.YearMonth.of(Integer.parseInt(period.group(2)),month(period.group(1))).atEndOfMonth().toString();
  Record r=new Record(Math.round(Double.parseDouble(match("Russian forces suffered\\s+(?:approximately\\s+)?([0-9.]+)\\s+million\\s+battlefield\\s+casualties",s))*1000000),date);
  r.published=LocalDate.of(Integer.parseInt(p.group(3)),month(p.group(1)),Integer.parseInt(p.group(2))).toString();
  if(LocalDate.parse(r.published).isAfter(LocalDate.now().plusDays(1)))throw new IllegalArgumentException("Дата публикации из будущего");
  r.deaths=Long.parseLong(match("as many as\\s+([0-9,]+)\\s+deaths",s).replace(",",""));
  if(r.deaths>r.value||r.deaths<1000)throw new IllegalArgumentException("Число смертей вне диапазона");
  Matcher t=Pattern.compile("Within that area, roughly ([0-9,]+) square kilometers \\(about ([0-9.]+) percent of Ukraine\\) has been taken since the February 2022 invasion",Pattern.CASE_INSENSITIVE).matcher(s);
  if(t.find()){r.territoryKm2=Double.parseDouble(t.group(1).replace(",",""));r.territoryPercent=Double.parseDouble(t.group(2));r.territoryDate=date;if(r.territoryKm2<=0||r.territoryKm2>603628||r.territoryPercent<=0||r.territoryPercent>100)throw new IllegalArgumentException("Площадь вне диапазона");}return r;
 }
 public static Record rosstat(String html){
  String s=plain(html);if(!s.contains("К концу сентября 2026 года")||!s.contains("23 ноября 2026"))throw new IllegalArgumentException("Период исследования не распознан");
  Record r=new Record(Long.parseLong(match("до отметки ([0-9 ]+) тысяч человек",s).replace(" ",""))*1000,"2026-09-30");r.registeredDeaths=Long.parseLong(match("Из суммарной оценки в ([0-9 ]+) человека",s).replace(" ",""));r.published="2026-11-23";
  if(r.registeredDeaths<1000||r.registeredDeaths>r.value)throw new IllegalArgumentException("Категории исследования не согласованы");return r;
 }
}
