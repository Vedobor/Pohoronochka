package art.pohoronochka.app;

import android.Manifest;
import android.app.*;
import android.app.job.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.webkit.*;
import android.widget.FrameLayout;
import org.json.JSONObject;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

public class MainActivity extends Activity {
 private static final String ORIGIN="https://app.pohoronochka.local/";
 private WebView web;private final ExecutorService io=Executors.newSingleThreadExecutor();private final AtomicBoolean fetching=new AtomicBoolean(false);
 private String photoRequest;private String exportContent;private boolean ready=false;
 @Override public void onCreate(Bundle saved){super.onCreate(saved);getWindow().setStatusBarColor(Color.rgb(245,244,239));getWindow().setNavigationBarColor(Color.WHITE);getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
  web=new WebView(this);web.setBackgroundColor(Color.rgb(245,244,239));FrameLayout container=new FrameLayout(this);container.addView(web,new FrameLayout.LayoutParams(-1,-1));setContentView(container);
  if(Build.VERSION.SDK_INT>=35)container.setOnApplyWindowInsetsListener((v,insets)->{android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());v.setPadding(bars.left,bars.top,bars.right,bars.bottom);return WindowInsets.CONSUMED;});
  WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setAllowFileAccessFromFileURLs(false);s.setAllowUniversalAccessFromFileURLs(false);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);s.setGeolocationEnabled(false);s.setMediaPlaybackRequiresUserGesture(true);s.setSupportMultipleWindows(false);s.setSafeBrowsingEnabled(true);WebView.setWebContentsDebuggingEnabled(false);CookieManager.getInstance().setAcceptCookie(false);CookieManager.getInstance().setAcceptThirdPartyCookies(web,false);
  web.addJavascriptInterface(new Bridge(),"Android");web.setWebChromeClient(new WebChromeClient());
  web.setWebViewClient(new WebViewClient(){
   @Override public WebResourceResponse shouldInterceptRequest(WebView view,WebResourceRequest req){Uri u=req.getUrl();if(!"https".equals(u.getScheme())||!"app.pohoronochka.local".equals(u.getHost()))return blocked();String path=u.getPath();if(path==null||path.contains(".."))return blocked();if(path.equals("/"))path="/index.html";String mime=path.endsWith(".js")?"application/javascript":path.endsWith(".css")?"text/css":path.endsWith(".svg")?"image/svg+xml":path.endsWith(".jpg")?"image/jpeg":"text/html";try{return new WebResourceResponse(mime,"UTF-8",getAssets().open("web"+path));}catch(IOException e){return blocked();}}
   @Override public boolean shouldOverrideUrlLoading(WebView view,WebResourceRequest req){if(req.getUrl().toString().startsWith(ORIGIN)&&req.getUrl().getPath().equals("/index.html"))return false;openExternal(req.getUrl().toString());return true;}
   @Override public void onPageFinished(WebView v,String url){if(ready)return;ready=true;String cached=getSharedPreferences("sources",0).getString("latest",null);if(cached!=null){try{JSONObject o=new JSONObject(cached);call("window.onNativeData&&window.onNativeData("+o+")");}catch(Exception ignored){}}}
  });
  NotificationChannel channel=new NotificationChannel("scenario","События вашего кабинета",NotificationManager.IMPORTANCE_DEFAULT);channel.setDescription("Статусы, начисления и программа ВетерRUN");getSystemService(NotificationManager.class).createNotificationChannel(channel);
  web.loadUrl(ORIGIN+"index.html");
  openStoryLink(getIntent());
 }
 @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);openStoryLink(intent);}
 private void openStoryLink(Intent intent){String url=intent.getStringExtra("storyExternalUrl");intent.removeExtra("storyExternalUrl");if("https://t.me/robert_magyar".equals(url)){getSystemService(NotificationManager.class).cancel("zpg",2002);openExternal(url);}}
 @Override protected void onResume(){super.onResume();if(web!=null&&ready)call("window.onGameResume&&window.onGameResume()");}
 private static WebResourceResponse blocked(){return new WebResourceResponse("text/plain","UTF-8",403,"Forbidden",java.util.Collections.emptyMap(),new ByteArrayInputStream(new byte[0]));}
 private void call(String js){runOnUiThread(()->{if(web!=null&&!isFinishing())web.evaluateJavascript(js,null);});}
 private void openExternal(String value){try{Uri uri=Uri.parse(value);if((!"https".equals(uri.getScheme())&&!"http".equals(uri.getScheme()))||uri.getHost()==null)return;startActivity(new Intent(Intent.ACTION_VIEW,uri).addCategory(Intent.CATEGORY_BROWSABLE));}catch(Exception e){call("window.onNativeError&&window.onNativeError()");}}
 private void schedule(boolean on){JobScheduler scheduler=getSystemService(JobScheduler.class);if(!on){scheduler.cancel(2001);return;}scheduler.schedule(new JobInfo.Builder(2001,new ComponentName(this,SyncJob.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(6*60*60*1000L).setPersisted(true).setRequiresBatteryNotLow(true).build());}
 private void photoResult(String request,String photo,String error){call("window.onFighterPhoto&&window.onFighterPhoto("+JSONObject.quote(request)+","+(photo==null?"null":JSONObject.quote(photo))+","+JSONObject.quote(error)+")");}
 public class Bridge {
  @JavascriptInterface public void syncGameSchedule(String json){if(json==null||json.length()>1500000)return;io.execute(()->GameAlarm.update(MainActivity.this,json));}
  @JavascriptInterface public void chooseFighterPhoto(String request){if(request==null||!request.matches("[0-9]{1,15}"))return;runOnUiThread(()->{if(photoRequest!=null){photoResult(request,null,"Выбор фото уже открыт.");return;}photoRequest=request;try{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("image/*");i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"image/jpeg","image/png","image/webp"});startActivityForResult(i,72);}catch(Exception e){photoRequest=null;photoResult(request,null,"Не удалось открыть выбор фото.");}});}
  @JavascriptInterface public void refresh(){if(!fetching.compareAndSet(false,true))return;io.execute(()->{try{JSONObject result=SourceRepository.refresh(MainActivity.this);call("window.onNativeData("+result+")");}catch(Exception e){call("window.onNativeError()");}finally{fetching.set(false);}});}
  @JavascriptInterface public void setBackground(boolean enabled){runOnUiThread(()->schedule(enabled));}
  @JavascriptInterface public void clearData(){runOnUiThread(()->{schedule(false);GameAlarm.clear(MainActivity.this);getSystemService(NotificationManager.class).cancelAll();getSharedPreferences("sources",0).edit().clear().apply();web.clearCache(true);});}
  @JavascriptInterface public void openLink(String url){runOnUiThread(()->openExternal(url));}
  @JavascriptInterface public void share(String text){if(text==null||text.length()>12000)return;runOnUiThread(()->{try{Intent i=new Intent(Intent.ACTION_SEND);i.setType("image/jpeg");i.putExtra(Intent.EXTRA_TEXT,text);i.putExtra(Intent.EXTRA_TITLE,"Похороночка");i.putExtra(Intent.EXTRA_STREAM,ShareImageProvider.URI);i.setClipData(ClipData.newUri(getContentResolver(),"Похороночка",ShareImageProvider.URI));i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(Intent.createChooser(i,"Поделиться"));}catch(Exception ignored){}});}
  @JavascriptInterface public void exportFile(String name,String content,String mime){if(content==null||content.length()>4000000||!("application/json".equals(mime)||"text/plain".equals(mime)||"text/html".equals(mime)))return;runOnUiThread(()->{exportContent=content;try{Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType(mime);i.putExtra(Intent.EXTRA_TITLE,name.replaceAll("[^a-zA-Z0-9._-]","_"));startActivityForResult(i,70);}catch(Exception e){exportContent=null;call("window.onExportResult(false)");}});}
  @JavascriptInterface public void requestNotifications(){runOnUiThread(()->{if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},71);}else{call("window.onNotificationPermission("+getSystemService(NotificationManager.class).areNotificationsEnabled()+")");}});}
  @JavascriptInterface public void notify(String title,String text){if(title==null||text==null||title.length()>200||text.length()>1000)return;runOnUiThread(()->{NotificationManager manager=getSystemService(NotificationManager.class);if(!manager.areNotificationsEnabled())return;Intent open=new Intent(MainActivity.this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP|Intent.FLAG_ACTIVITY_CLEAR_TOP);PendingIntent pi=PendingIntent.getActivity(MainActivity.this,0,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);Notification n=new Notification.Builder(MainActivity.this,"scenario").setSmallIcon(R.drawable.ic_notification).setContentTitle(title).setContentText(text).setStyle(new Notification.BigTextStyle().bigText(text)).setContentIntent(pi).setAutoCancel(true).setVisibility(Notification.VISIBILITY_PRIVATE).build();try{manager.notify((int)(System.currentTimeMillis()%100000),n);}catch(SecurityException ignored){}});}
 }
 @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){super.onRequestPermissionsResult(request,permissions,results);if(request==71)call("window.onNotificationPermission("+(results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED)+")");}
 @Override protected void onActivityResult(int request,int result,Intent intent){super.onActivityResult(request,result,intent);if(request==72){String token=photoRequest;photoRequest=null;if(token==null)return;if(result!=RESULT_OK||intent==null||intent.getData()==null){photoResult(token,null,"");return;}Uri uri=intent.getData();io.execute(()->{try{photoResult(token,FighterPhoto.read(getContentResolver(),uri),"");}catch(Exception e){photoResult(token,null,"Не удалось открыть фото. Выберите JPEG, PNG или WebP до 20 МБ.");}});return;}if(request==70){String content=exportContent;exportContent=null;if(result!=RESULT_OK||intent==null||intent.getData()==null||content==null){call("window.onExportResult(false)");return;}Uri uri=intent.getData();io.execute(()->{try(OutputStream out=getContentResolver().openOutputStream(uri)){if(out==null)throw new IOException();out.write(content.getBytes(StandardCharsets.UTF_8));call("window.onExportResult(true)");}catch(Exception e){call("window.onExportResult(false)");}});}}
 @Override public void onBackPressed(){web.evaluateJavascript("window.onNativeBack?window.onNativeBack():false",result->{if(!"true".equals(result))super.onBackPressed();});}
 @Override protected void onDestroy(){if(web!=null){web.removeJavascriptInterface("Android");web.destroy();web=null;}io.shutdownNow();super.onDestroy();}
}
