package art.pohoronochka.app;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.regex.*;

/** The published, completed-calendar-month DeepState/Visua series. */
public final class MonthlyParser {
 public static final String PAGE="https://visua.no/en/charts/deepstate-monthly-change/";
 public static final String CSV="https://visua.no/data/deepstate-monthly-change.csv";
 public static final String META="https://visua.no/data/deepstate-monthly-change.meta.json";
 public static final class Result {
  public String month,date,sourceUpdated;
  public double netKm2;
  public long netM2;
 }
 public static Result parse(String csv,String id,String unit,String sourceKey,String updated,LocalDate today){
  LocalDate lastUpdated=LocalDate.parse(updated);
  if(!id.equals("deepstate-monthly-change")||!unit.equals("square kilometres (km²)")||!sourceKey.equals("deepstate")||lastUpdated.isAfter(today))throw new IllegalArgumentException("Метаданные месячного ряда не прошли проверку");
  String[] lines=csv.replace("\uFEFF","").trim().split("\\r?\\n");
  if(lines.length<2||!lines[0].trim().equals("month,monthly_change_km2"))throw new IllegalArgumentException("Формат месячной таблицы изменился");
  Pattern row=Pattern.compile("^(20\\d{2}-(?:0[1-9]|1[0-2])),(-?\\d+(?:\\.\\d{1,2})?)$");Set<String> seen=new HashSet<>();Result best=null;
  for(int i=1;i<lines.length;i++){
   String line=lines[i].trim();if(line.isEmpty())continue;Matcher m=row.matcher(line);if(!m.matches())throw new IllegalArgumentException("Строка месячной таблицы не распознана");
   YearMonth month=YearMonth.parse(m.group(1));BigDecimal area=new BigDecimal(m.group(2));
   if(!seen.add(month.toString())||area.abs().compareTo(new BigDecimal("603628"))>0||month.isBefore(YearMonth.of(2022,2)))throw new IllegalArgumentException("Некорректная месячная сводка");
   if(!month.isBefore(YearMonth.from(today)))continue;
   String date=month.atEndOfMonth().toString();if(best==null||date.compareTo(best.date)>0){best=new Result();best.month=month.toString();best.date=date;best.netKm2=area.doubleValue();best.netM2=area.movePointRight(6).longValueExact();best.sourceUpdated=updated;}
  }
  if(best==null||LocalDate.parse(best.date).isAfter(lastUpdated))throw new IllegalArgumentException("Нет согласованного итога завершённого месяца");return best;
 }
}
