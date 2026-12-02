package art.pohoronochka.app;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import java.util.regex.*;

/** Parses the paired region/value columns in the publisher's downloadable CSV. */
public final class RatesParser {
 public static final class Entry {public final String name;public final long amount;Entry(String n,long a){name=n;amount=a;}}
 public static final class Result {public final String date,period;public final List<Entry> rows;Result(String d,String p,List<Entry> r){date=d;period=p;rows=r;}}
 static List<List<String>> csv(String text){List<List<String>> rows=new ArrayList<>();List<String> row=new ArrayList<>();StringBuilder field=new StringBuilder();boolean quoted=false;for(int i=0;i<text.length();i++){char ch=text.charAt(i);if(ch=='"'){if(quoted&&i+1<text.length()&&text.charAt(i+1)=='"'){field.append('"');i++;}else quoted=!quoted;}else if(!quoted&&(ch==','||ch=='\n')){row.add(field.toString().replaceAll("\\r$",""));field.setLength(0);if(ch=='\n'){rows.add(row);row=new ArrayList<>();}}else field.append(ch);}if(quoted)throw new IllegalArgumentException("CSV не закрыт");if(field.length()>0||!row.isEmpty()){row.add(field.toString().replaceAll("\\r$",""));rows.add(row);}return rows;}
 public static Result parse(String text){List<List<String>> rows=csv(text);if(rows.size()<3)throw new IllegalArgumentException("Пустая таблица");List<String> months=Arrays.asList("Январь","Февраль","Март","Апрель","Май","Июнь","Июль","Август","Сентябрь","Октябрь","Ноябрь","Декабрь");int col=-1;String date=null,period=null;List<String> header=rows.get(0);for(int i=0;i<header.size();i++){String value=header.get(i).trim();Matcher m=Pattern.compile("^(\\S+) (20\\d\\d)$").matcher(value);if(!m.matches())continue;int month=months.indexOf(m.group(1));if(month<0)continue;String d=YearMonth.of(Integer.parseInt(m.group(2)),month+1).atEndOfMonth().toString();if(date==null||d.compareTo(date)>0){date=d;period=value;col=i;}}
  if(col<1||LocalDate.parse(date).isAfter(LocalDate.now().plusDays(32)))throw new IllegalArgumentException("Период ставок не распознан");List<Entry> result=new ArrayList<>();for(int i=2;i<rows.size();i++){List<String> row=rows.get(i);if(row.size()<=col)continue;String name=row.get(col-1).trim();try{double raw=Double.parseDouble(row.get(col));if(!Double.isFinite(raw))continue;long amount=Math.round(raw*1000000);if(!name.isEmpty()&&name.length()<100&&amount>=100000&&amount<=20000000)result.add(new Entry(name,amount));}catch(NumberFormatException ignored){}}
  if(result.size()<5)throw new IllegalArgumentException("Недостаточно ставок");result.sort((a,b)->Long.compare(b.amount,a.amount));return new Result(date,period,result);
 }
}
