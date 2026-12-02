package art.pohoronochka.app;

import android.app.*;
import android.content.*;
import org.json.*;
import java.util.*;

/** A persisted notification schedule; game state is replayed by the same saved web timeline. */
public class GameAlarm extends BroadcastReceiver {
 private static final String PREFS="game_schedule";
 private static PendingIntent pending(Context c){return PendingIntent.getBroadcast(c,2002,new Intent(c,GameAlarm.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
 public static synchronized void update(Context c,String json){try{
  JSONObject input=new JSONObject(json);JSONArray events=input.getJSONArray("events");if(events.length()>2500)return;
  long now=System.currentTimeMillis();for(int i=0;i<events.length();i++){JSONObject e=events.getJSONObject(i);if(e.getString("id").length()>120||e.getString("title").length()>200||e.getString("body").length()>1000||e.getLong("at")<0||e.getLong("at")>now+400L*86400000)return;}
  c.getSharedPreferences(PREFS,0).edit().putString("events",events.toString()).putBoolean("enabled",input.optBoolean("enabled",false)).commit();pump(c);
 }catch(Exception ignored){}}
 public static synchronized void clear(Context c){c.getSharedPreferences(PREFS,0).edit().clear().commit();c.getSystemService(AlarmManager.class).cancel(pending(c));c.getSystemService(NotificationManager.class).cancel("zpg",2002);}
 public static synchronized void pump(Context c){try{
  SharedPreferences prefs=c.getSharedPreferences(PREFS,0);JSONArray all=new JSONArray(prefs.getString("events","[]"));Set<String> sent=new HashSet<>(prefs.getStringSet("sent",Collections.emptySet())),retained=new HashSet<>();long now=System.currentTimeMillis(),next=Long.MAX_VALUE;List<JSONObject> due=new ArrayList<>();
  for(int i=0;i<all.length();i++){JSONObject e=all.getJSONObject(i);String id=e.getString("id");retained.add(id);if(sent.contains(id))continue;long at=e.getLong("at");if(at<=now){sent.add(id);if(now-at<86400000L)due.add(e);}else next=Math.min(next,at);}
  sent.retainAll(retained);prefs.edit().putStringSet("sent",sent).commit();NotificationManager manager=c.getSystemService(NotificationManager.class);if(!retained.contains(prefs.getString("lastNotification", "")))manager.cancel("zpg",2002);
  if(prefs.getBoolean("enabled",false)&&manager.areNotificationsEnabled()&&!due.isEmpty()){
   due.sort((a,b)->Long.compare(a.optLong("at"),b.optLong("at")));JSONObject last=due.get(due.size()-1);String body=last.getString("body");if(due.size()>1)body+=" Ещё событий: "+(due.size()-1)+". История доступна в кабинете.";
   manager.createNotificationChannel(new NotificationChannel("scenario","События вашего кабинета",NotificationManager.IMPORTANCE_DEFAULT));Intent open=new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP|Intent.FLAG_ACTIVITY_CLEAR_TOP);PendingIntent pi=PendingIntent.getActivity(c,2002,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
   Notification.Builder builder=new Notification.Builder(c,"scenario").setSmallIcon(R.drawable.ic_notification).setContentTitle(last.getString("title")).setContentText(body).setStyle(new Notification.BigTextStyle().bigText(body)).setContentIntent(pi).setAutoCancel(true).setVisibility(Notification.VISIBILITY_PRIVATE);
   if("https://t.me/robert_magyar".equals(last.optString("url"))){
    Intent view=new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP|Intent.FLAG_ACTIVITY_CLEAR_TOP).putExtra("storyExternalUrl",last.getString("url"));
    PendingIntent action=PendingIntent.getActivity(c,2003,view,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    builder.addAction(new Notification.Action.Builder(null,"Посмотреть",action).build());
   }
   Notification n=builder.build();try{manager.notify("zpg",2002,n);prefs.edit().putString("lastNotification",last.getString("id")).commit();}catch(SecurityException ignored){}
  }
  AlarmManager alarms=c.getSystemService(AlarmManager.class);alarms.cancel(pending(c));if(next!=Long.MAX_VALUE)alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next,pending(c));
 }catch(Exception ignored){}}
 @Override public void onReceive(Context c,Intent intent){pump(c);}
}
