import art.pohoronochka.app.SourceParser;
import art.pohoronochka.app.ReportDiscovery;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
public class SourceUpdateTest {
 static void check(boolean b,String message){if(!b)throw new AssertionError(message);}
 static String report(String month,String value){return "Published November 1, 2026. Russian forces suffered approximately "+value+" million battlefield casualties between February 2022 and "+month+" 2026. As many as 450,000 deaths. Within that area, roughly 75,000 square kilometers (about 12 percent of Ukraine) has been taken since the February 2022 invasion.";}
 public static void main(String[] args)throws Exception{
  String html=new String(Files.readAllBytes(Paths.get("tests/fixtures/rosstat-excerpt.html")),StandardCharsets.UTF_8);
  SourceParser.Record r=SourceParser.rosstat(html);check(r.value==720000&&r.registeredDeaths==490334&&r.date.equals("2026-09-30"),"Separate Rosstat categories");
  SourceParser.Record c=SourceParser.csis(report("October","1.6"));check(c.date.equals("2026-10-31")&&c.territoryDate.equals(c.date),"Dynamic same-period data");
  String old="https://www.csis.org/analysis/russias-old-war",fresh="https://www.csis.org/analysis/russian-war-casualties-update";
  ReportDiscovery.Result d=ReportDiscovery.latest(u->{if(u.equals(old))return report("June","1.4");if(u.equals(fresh))return report("October","1.6");if(u.endsWith("/sitemap.xml"))return "<loc>https://www.csis.org/sitemap.xml?page=22</loc>";return "<loc>"+fresh+"</loc>";},old);
  check(d.url.equals(fresh)&&d.record.value==1600000&&d.catalogCheckedAt>0,"New report selected from catalog");
  d=ReportDiscovery.latest(u->{if(u.equals(old))return report("June","1.4");throw new java.io.IOException("offline");},old);check(d.record.value==1400000&&!d.warning.isEmpty(),"Failed catalog retains known report and warning");
  boolean failed=false;try{SourceParser.csis(report("October","1.6").replace("between February 2022 and October 2026","unknown period"));}catch(IllegalArgumentException e){failed=true;}check(failed,"Unknown period rejected");
  System.out.println("Source update parsers and discovery: 5 checks passed");
 }
}
