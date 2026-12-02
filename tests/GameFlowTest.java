package art.pohoronochka.tests;
import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.webkit.*;
import org.json.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import java.io.InputStream;
import art.pohoronochka.app.ShareImageProvider;

/** Exercises the shipped local UI in Android WebView, with a private test clock. */
public class GameFlowTest extends Instrumentation {
 private Activity activity;private WebView web;
 @Override public void onCreate(Bundle b){super.onCreate(b);start();}
 private WebView find(View v){if(v instanceof WebView)return (WebView)v;if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){WebView w=find(g.getChildAt(i));if(w!=null)return w;}}return null;}
 private String js(String code)throws Exception{CountDownLatch latch=new CountDownLatch(1);String[] out={null};runOnMainSync(()->web.evaluateJavascript(code,v->{out[0]=v;latch.countDown();}));if(!latch.await(15,TimeUnit.SECONDS))throw new Exception("WebView timeout at: "+code.substring(0,Math.min(140,code.length())));Object value=new JSONTokener(out[0]).nextValue();return value instanceof String?(String)value:String.valueOf(value);}
 private void check(String code,String label)throws Exception{if(!"true".equals(js(code)))throw new Exception(label);}
 @Override public void onStart(){Bundle result=new Bundle();String original=null;int status=Activity.RESULT_CANCELED;
  try{Intent i=new Intent().setClassName("art.pohoronochka.app","art.pohoronochka.app.MainActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);activity=startActivitySync(i);runOnMainSync(()->web=find(activity.getWindow().getDecorView()));if(web==null)throw new Exception("No WebView");boolean ready=false;for(int n=0;n<30;n++){if("true".equals(js("typeof ZPG!=='undefined'&&typeof state!=='undefined'&&!!document.querySelector('#main')"))){ready=true;break;}SystemClock.sleep(300);}if(!ready)throw new Exception("UI failed to load");
   original=js("JSON.stringify(state)");
   try(InputStream image=getTargetContext().getContentResolver().openInputStream(ShareImageProvider.URI)){if(image.read()!=255||image.read()!=216)throw new Exception("Share asset is not JPEG");}
   final AtomicReference<Intent> shared=new AtomicReference<>();
   ActivityMonitor shareMonitor=new ActivityMonitor(){@Override public ActivityResult onStartActivity(Intent intent){if(Intent.ACTION_CHOOSER.equals(intent.getAction())){shared.set(intent.getParcelableExtra(Intent.EXTRA_INTENT));return new ActivityResult(Activity.RESULT_CANCELED,null);}return null;}};
   addMonitor(shareMonitor);js("Android.share('Похороночка · проверка изображения и описания приза')");
   for(int n=0;n<30&&shared.get()==null;n++)SystemClock.sleep(100);removeMonitor(shareMonitor);
   Intent share=shared.get();if(share==null||!"image/jpeg".equals(share.getType())||!ShareImageProvider.URI.equals(share.getParcelableExtra(Intent.EXTRA_STREAM))||share.getStringExtra(Intent.EXTRA_TEXT)==null||(share.getFlags()&Intent.FLAG_GRANT_READ_URI_PERMISSION)==0)throw new Exception("Native share payload failed");
   js("window.__realNow=Date.now;window.__gameNow=Date.now();Date.now=()=>window.__gameNow;document.querySelector('#modal').close();state=Core.blank();state.onboarded=true;state.settings.autoRefresh=false;state.account={profile:{username:'Тест',postalCode:'123456',address:'Тестовый адрес 12'}};window.__f=Core.addFighter(state,{name:'Android ZPG',type:'contract',personalNumber:'0007',contractRegion:'Тула'});ZPG.initialize(__f,__gameNow,4);save();nav('fighter');");
   check("accountReady()&&!accountPage().includes('name=\"pin\"')&&profileFrom(new Map([['username','Тест'],['postalCode','0000000000000000007'],['address','Тестовый адрес 12']])).postalCode==='0000000000000000007'","Profile without PIN or arbitrary postcode failed");
   check("typeof MonthlyLosses!=='undefined'&&monthlyLossesCard().includes('Потери ВС РФ за последний месяц')&&data().monthlyLosses.value===54200","Monthly losses asset/baseline missing");
   check("!document.querySelector('#status-form')&&!document.querySelector('[data-action=route]')&&!!document.querySelector('.status-emblem.green')","Manual status controls remain");
   js("window.__gameNow=__f.zpg.plan.find(e=>e.node==='wounded').at;updateTimer()");check("__f.status===300&&document.querySelector('.service-status').textContent.includes('Ранен')","Injury journal mismatch");
   js("window.__gameNow=__f.zpg.deathAt;updateTimer()");check("__f.status===200&&document.querySelector('#modal').textContent.includes('Поздравляем! Ваш боец 200!')&&state.tickets.length===0&&state.payments.length===0","Death flow failed");
   js("openElectronicNotice(__f.id)");check("document.querySelector('.electronic-notice').textContent.includes('0007')","Electronic notice missing");js("document.querySelector('[data-action=notice-ack]').click()");check("__f.zpg.notice.acknowledgedAt!==null&&!document.querySelector('[data-action=zpg-ticket]').disabled","Acknowledgment failed");
   js("document.querySelector('[data-action=zpg-ticket]').click();nav('fighter');document.querySelector('[data-action=zpg-payment]').click();nav('fighter')");check("state.tickets.length===1&&state.payments.length===1&&state.payments[0].amount===5000000","Claims failed");
   js("window.__gameNow=Math.max(__f.zpg.paper.eta,__f.zpg.cargo.eta)+60001;updateTimer()");check("__f.zpg.paper.stage===6&&__f.zpg.cargo.stage===6&&__f.history.some(h=>h.text==='Поздравляем, груз 200 прибыл!')","Delivery completion failed");
   check("JSON.parse(localStorage.getItem('pohoronochka-v1')).fighters[0].zpg.paper.stage===6","Progress not persisted");js("document.querySelector('[data-action=zpg-delete]').click();document.querySelector('[data-action=zpg-delete-confirm]').click()");check("state.fighters.length===0&&state.payments.length===0&&state.tickets.length===0","Deletion incomplete");
   js("Features.saveCV(state,{age:30,fitness:'Хорошая',criminal:'Нет',weapons:'Нет'});window.__application=Features.apply(state,'rear',{name:'Тыловой Android'});save();nav('fighter')");
   check("active().role==='support'&&active().zpg.current==='rearDispatch'","Rear application missing");
   js("window.__gameNow=active().zpg.plan.find(e=>e.node==='rearAssault').at;updateTimer()");
   check("active().role==='assault'&&__application.stage===1&&document.querySelector('.service-journal').textContent.includes('переведён в штурмовики')","Rear assignment did not advance");
   js("nav('leaders')");check("document.querySelectorAll('.leader-card').length===10&&!document.querySelector('.profile-art text,.leader-rank')&&document.querySelector('.leader-card h2').textContent==='Погост Мария Сергеевна'","Winner profiles mismatch");
   check("Core.prizes[4].name==='Водка «Путинка»'&&Core.prizes[5].name==='Ящик водки «Путинка»'","Putinka prize mismatch");
   // Feed an actual non-square file through Android's picker callback and decoder.
   java.io.File photoFile=new java.io.File(getTargetContext().getCacheDir(),"alpha-photo-test.jpg");
   android.graphics.Bitmap bitmap=android.graphics.Bitmap.createBitmap(1000,500,android.graphics.Bitmap.Config.ARGB_8888);
   android.graphics.Canvas canvas=new android.graphics.Canvas(bitmap);canvas.drawColor(android.graphics.Color.RED);android.graphics.Paint blue=new android.graphics.Paint();blue.setColor(android.graphics.Color.BLUE);canvas.drawRect(500,0,1000,500,blue);
   try(java.io.FileOutputStream out=new java.io.FileOutputStream(photoFile)){bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG,95,out);}bitmap.recycle();
   ActivityMonitor photoMonitor=new ActivityMonitor(){@Override public ActivityResult onStartActivity(Intent intent){if(Intent.ACTION_OPEN_DOCUMENT.equals(intent.getAction()))return new ActivityResult(Activity.RESULT_OK,new Intent().setData(android.net.Uri.fromFile(photoFile)));return null;}};
   addMonitor(photoMonitor);js("document.querySelector('#modal').close();nav('fighter');fighterForm(true);document.querySelector('[data-action=fighter-photo]').click()");
   boolean cropReady=false;for(int n=0;n<60;n++){if("true".equals(js("!!document.querySelector('#photo-crop')"))){cropReady=true;break;}SystemClock.sleep(100);}removeMonitor(photoMonitor);if(!cropReady)throw new Exception("Native picker did not open crop editor: "+js("document.querySelector('#fighter-form .form-error').textContent"));
   js("document.querySelector('#photo-x').value='1';document.querySelector('#photo-x').dispatchEvent(new Event('input'))");
   check("(()=>{const p=document.querySelector('#photo-crop').getContext('2d').getImageData(10,256,1,1).data;return p[2]>230&&p[0]<20})()","Native decoder lost full image before crop");
   js("document.querySelector('#photo-apply').click();document.querySelector('#fighter-form').requestSubmit()");
   check("active().photo.startsWith('data:image/jpeg;base64,')&&JSON.parse(localStorage.getItem('pohoronochka-v1')).fighters.find(f=>f.id===state.active).photo===active().photo","Native cropped photo not saved");
   js("document.querySelector('.fighter-summary [data-action=fighter-photo-view]').click()");check("!!document.querySelector('#photo-dialog .photo-enlarged')","Native photo enlargement missing");js("onNativeBack()");check("!document.querySelector('#photo-dialog')?.open","Native back did not close photo");photoFile.delete();
   result.putString("stream","PASS Android WebView: profile, share, automatic journal/injury/death, notice and claims, deliveries, persistence, rear vacancy, winners, prizes, native photo picker and full-frame decode, selected crop, photo persistence, enlargement and Android back\n");status=Activity.RESULT_OK;
  }catch(Throwable e){result.putString("stream","FAIL "+e.toString()+"\n");}
  finally{try{if(web!=null&&original!=null){js("if(window.__realNow)Date.now=window.__realNow;state=JSON.parse("+JSONObject.quote(original)+");document.querySelector('#modal').close();save();nav('fighter')");SystemClock.sleep(500);}}catch(Exception ignored){}finish(status,result);}
 }
}


