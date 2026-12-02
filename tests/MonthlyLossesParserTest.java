import art.pohoronochka.app.MonthlyLossesParser;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
public class MonthlyLossesParserTest {
 static void check(boolean b,String message){if(!b)throw new AssertionError(message);}
 static String fixture(String month,int days){String s="";for(int i=1;i<=days;i++)s+="<li class='gold'><span>"+String.format("%02d",i)+"."+month.substring(5)+"."+month.substring(0,4)+"</span><ul><li>Личный состав — около 1500000 человек (+100)</li></ul></li>";return s;}
 public static void main(String[] args)throws Exception{String oct=new String(Files.readAllBytes(Paths.get("tests/fixtures/monthly-personnel-oct2026.html")),StandardCharsets.UTF_8);LocalDate now=LocalDate.parse("2026-11-30");MonthlyLossesParser.Result r=MonthlyLossesParser.parse(oct,YearMonth.of(2026,10),now);check(r.value==54200&&r.days==31,"Live October total");for(String bad:new String[]{oct+oct,oct.replace("(+1670)","")}){boolean fail=false;try{MonthlyLossesParser.parse(bad,YearMonth.of(2026,10),now);}catch(IllegalArgumentException e){fail=true;}check(fail,"Malformed month rejected");}r=MonthlyLossesParser.latest(u->u.contains("2026-11")?fixture("2026-11",29):oct,LocalDate.parse("2026-12-01"));check(r.month.equals("2026-10")&&!r.warning.isEmpty(),"Incomplete November retains October");r=MonthlyLossesParser.latest(u->fixture("2026-11",30),LocalDate.parse("2026-12-01"));check(r.month.equals("2026-11")&&r.value==3000,"Complete November replaces October");check(MonthlyLossesParser.parse(fixture("2024-02",29),YearMonth.of(2024,2),LocalDate.parse("2024-03-01")).days==29,"Leap month");System.out.println("Monthly personnel parser: 6 checks passed");}
}
