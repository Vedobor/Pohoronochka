import art.pohoronochka.app.SourceParser;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
public class SourceParserTest {
 static String read(String p)throws Exception{return new String(Files.readAllBytes(Paths.get(p)),StandardCharsets.UTF_8);}
 static void check(boolean b,String msg){if(!b)throw new AssertionError(msg);}
 public static void main(String[] args)throws Exception{
  SourceParser.Record z=SourceParser.zona(read("tests/fixtures/zona.js.txt"));check(z.value==285881&&z.date.equals("2026-11-06"),"Zona count/date");
  SourceParser.Record m=SourceParser.minfin(read("tests/fixtures/minfin.html"));check(m.value==1618920&&m.date.equals("2026-11-13"),"Minfin count/date");
  SourceParser.Record c=SourceParser.csis(read("tests/fixtures/csis.html"));check(c.value==1400000&&c.deaths==450000&&c.date.equals("2026-06-30"),"CSIS definition/date");
  boolean rejected=false;try{SourceParser.zona("<html>Error 403</html>");}catch(IllegalArgumentException e){rejected=true;}check(rejected,"Must reject blocked source");
  rejected=false;try{SourceParser.minfin("<li>Личный состав — около 9 человек</li>");}catch(IllegalArgumentException e){rejected=true;}check(rejected,"Must reject invalid data");
  System.out.println("Source parsers: 5 checks passed. Zona="+z.value+", Minfin="+m.value+", CSIS="+c.value);
 }
}
