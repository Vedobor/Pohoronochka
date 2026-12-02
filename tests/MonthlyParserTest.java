import art.pohoronochka.app.MonthlyParser;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
public class MonthlyParserTest {
 static MonthlyParser.Result parse(String csv,String date){return MonthlyParser.parse(csv,"deepstate-monthly-change","square kilometres (km²)","deepstate",date,LocalDate.of(2026,11,24));}
 static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
 public static void main(String[] args)throws Exception{
  String csv=new String(Files.readAllBytes(Paths.get("tests/fixtures/monthly-territory.csv")),StandardCharsets.UTF_8);MonthlyParser.Result v=parse(csv,"2026-10-31");check(v.netM2==62700000&&v.month.equals("2026-10"),"Source month and conversion");
  v=parse("month,monthly_change_km2\n2026-11,500\n2026-10,-27.29\n2026-09,30","2026-10-31");check(v.netM2==-27290000,"Loss, unordered rows, incomplete month excluded");
  check(parse("month,monthly_change_km2\n2026-10,0","2026-10-31").netM2==0,"Zero is data");
  boolean failed=false;try{parse(csv,"2026-09-30");}catch(IllegalArgumentException e){failed=true;}check(failed,"Unsynchronised metadata rejected");
  failed=false;try{parse("month,monthly_change_km2\n2026-10,2\n2026-10,3","2026-10-31");}catch(IllegalArgumentException e){failed=true;}check(failed,"Duplicate month rejected");
  System.out.println("Monthly parser: 5 checks passed");
 }
}
