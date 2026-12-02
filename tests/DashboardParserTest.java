import art.pohoronochka.app.SourceParser;
import art.pohoronochka.app.RatesParser;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
public class DashboardParserTest {
 static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
 static String read(String p)throws Exception{return new String(Files.readAllBytes(Paths.get(p)),StandardCharsets.UTF_8);}
 public static void main(String[] args)throws Exception{
  String csis=read("tests/fixtures/csis.html")+"<p>Within that area, roughly 75,000 square kilometers (about 12 percent of Ukraine) has been taken since the February 2022 invasion.</p>";
  SourceParser.Record r=SourceParser.csis(csis);check(r.territoryKm2==75000&&r.territoryPercent==12,"Matched same-period extent");
  check(SourceParser.csis(read("tests/fixtures/csis.html")).territoryKm2==0,"Missing area is not invented");
  check(SourceParser.minfin("<li class='gold'>20.11.2026 Личный состав 1 633 130 человек (+0)</li>").delta==0,"Zero delta");
  check(SourceParser.minfin("<li class='gold'>20.11.2026 Личный состав 1 633 130 человек</li>").delta==-1,"Absent delta");
  RatesParser.Result rates=RatesParser.parse(read("tests/fixtures/rates.csv"));check(rates.rows.size()==24&&rates.date.equals("2026-09-30"),"Latest month / number of rows");check(rates.rows.get(0).amount==3600000&&rates.rows.get(0).name.equals("Магаданская обл."),"Top pair");
  boolean rejected=false;try{RatesParser.parse("<html>403</html>");}catch(IllegalArgumentException e){rejected=true;}check(rejected,"Blocked page rejected");
  System.out.println("Dashboard parsers: 7 checks passed");
 }
}
