package art.pohoronochka.tests;
import android.app.*;
import android.content.*;
import android.os.*;
import android.service.notification.StatusBarNotification;
import art.pohoronochka.app.GameAlarm;
import org.json.*;
import java.util.*;
import java.io.*;

/** Instrumentation only; not shipped in the application APK. */
public class GameAlarmTest extends Instrumentation {
 @Override public void onCreate(Bundle args){super.onCreate(args);start();}
 private static JSONObject event(String id,long at,String body)throws Exception{return new JSONObject().put("id",id).put("at",at).put("title","Тест ZPG").put("body",body);}
 private static String payload(boolean enabled,JSONObject... events)throws Exception{JSONArray a=new JSONArray();for(JSONObject e:events)a.put(e);return new JSONObject().put("enabled",enabled).put("events",a).toString();}
 private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
 private String shell(String command)throws Exception{try(ParcelFileDescriptor fd=getUiAutomation().executeShellCommand(command);InputStream in=new FileInputStream(fd.getFileDescriptor());ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);return out.toString("UTF-8");}}
 @Override public void onStart(){Bundle report=new Bundle();Context c=getTargetContext();SharedPreferences prefs=c.getSharedPreferences("game_schedule",0);Map<String,?> backup=new HashMap<>(prefs.getAll());int result=Activity.RESULT_CANCELED;
  try{NotificationManager nm=c.getSystemService(NotificationManager.class);GameAlarm.clear(c);long now=System.currentTimeMillis();JSONObject future=event("future",now+3600000,"Будущий этап");GameAlarm.update(c,payload(true,future));check(prefs.getString("events","").contains("future"),"Schedule not persisted");check(shell("dumpsys alarm").contains("GameAlarm"),"No registered Android alarm");
   String message="Поздравляем, груз 200 прибыл!";JSONObject due=event("arrival",now-1000,message);GameAlarm.update(c,payload(true,due,future));SystemClock.sleep(400);StatusBarNotification found=null;for(StatusBarNotification n:nm.getActiveNotifications())if("zpg".equals(n.getTag()))found=n;check(found!=null,"Notification missing");check(message.equals(found.getNotification().extras.getString(Notification.EXTRA_TEXT)),"Wrong notification text");long posted=found.getPostTime();GameAlarm.update(c,payload(true,due,future));SystemClock.sleep(300);for(StatusBarNotification n:nm.getActiveNotifications())if("zpg".equals(n.getTag()))check(n.getPostTime()==posted,"Notification repeated");check(prefs.getStringSet("sent",Collections.emptySet()).contains("arrival"),"Receipt missing");
   GameAlarm.update(c,payload(true,future));for(int wait=0;wait<30;wait++){boolean remains=false;for(StatusBarNotification n:nm.getActiveNotifications())if("zpg".equals(n.getTag()))remains=true;if(!remains)break;SystemClock.sleep(100);}for(StatusBarNotification n:nm.getActiveNotifications())check(!"zpg".equals(n.getTag()),"Deleted dossier notification retained");GameAlarm.update(c,payload(false,event("disabled",now-500,"Выключено"),future));for(StatusBarNotification n:nm.getActiveNotifications())check(!"zpg".equals(n.getTag()),"Notification shown while disabled");check(prefs.getStringSet("sent",Collections.emptySet()).contains("disabled"),"Disabled event not consumed");
   JSONObject special=event("magyar",now-100,"Тест").put("title","Ваш боец - йоблик дня. Поздравляем!").put("url","https://t.me/robert_magyar");GameAlarm.update(c,payload(true,special,future));SystemClock.sleep(300);
   found=null;for(StatusBarNotification n:nm.getActiveNotifications())if("zpg".equals(n.getTag()))found=n;
   check(found!=null&&found.getNotification().actions!=null&&found.getNotification().actions.length==1,"Special notification action missing");
   check("Посмотреть".contentEquals(found.getNotification().actions[0].title),"Special action label differs");
   check("art.pohoronochka.app".equals(found.getNotification().actions[0].actionIntent.getCreatorPackage()),"Action must route through app");
   JSONObject death=event("death",now,"Поздравляем! Ваш боец 200! Ожидайте доставки груза!").put("title","Ваш боец 200");GameAlarm.update(c,payload(true,special,death,future));SystemClock.sleep(300);
   for(StatusBarNotification n:nm.getActiveNotifications())if("zpg".equals(n.getTag()))check("Ваш боец 200".equals(n.getNotification().extras.getString(Notification.EXTRA_TITLE)),"Final notification missing after special");
   GameAlarm.clear(c);check(prefs.getAll().isEmpty(),"Schedule survived reset");report.putString("stream","PASS Android alarm persisted/registered, exact arrival notification, deduplication, special action, subsequent 200, disable, deletion and reset\n");result=Activity.RESULT_OK;
  }catch(Throwable e){report.putString("stream","FAIL "+e.toString()+"\n");}
  finally{GameAlarm.clear(c);SharedPreferences.Editor edit=prefs.edit();for(Map.Entry<String,?> e:backup.entrySet()){Object v=e.getValue();if(v instanceof String)edit.putString(e.getKey(),(String)v);else if(v instanceof Boolean)edit.putBoolean(e.getKey(),(Boolean)v);else if(v instanceof Set)edit.putStringSet(e.getKey(),new HashSet<>((Set<String>)v));}edit.commit();GameAlarm.pump(c);finish(result,report);}
 }
}

