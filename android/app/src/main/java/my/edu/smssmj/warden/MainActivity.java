package my.edu.smssmj.warden;
import android.app.*;
import android.os.*;
import android.content.*;
import android.database.Cursor;
import android.database.sqlite.*;
import android.net.Uri;
import android.view.*;
import android.webkit.*;
import android.widget.Toast;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import java.util.concurrent.*;
public class MainActivity extends Activity {
 private WebView web;
 private Db db;
 private volatile LanServer lan;
 private final Handler mainHandler=new Handler(Looper.getMainLooper());
 private final Runnable networkCheck=new Runnable(){public void run(){LanServer s=lan;if(s!=null&&!s.url().equals("http://"+LanServer.localIp(MainActivity.this)+":"+LanServer.PORT))stopLan();mainHandler.postDelayed(this,10000);}};
 private final ExecutorService worker=Executors.newSingleThreadExecutor();
 private volatile boolean unlocked=false;
 private int failures=0; private long blockedUntil=0;
 private static final String ROOT="file:///android_asset/";
 private void full(){getWindow().getDecorView().setSystemUiVisibility(5894);}
 private static class Db extends SQLiteOpenHelper{
  Db(Context c){super(c,"warden.db",null,1);}
  @Override public void onCreate(SQLiteDatabase d){d.execSQL("CREATE TABLE kv (k TEXT PRIMARY KEY,v TEXT NOT NULL)");}
  @Override public void onUpgrade(SQLiteDatabase d,int oldVersion,int newVersion){}
  synchronized String get(String k){try(Cursor c=getReadableDatabase().rawQuery("SELECT v FROM kv WHERE k=?",new String[]{k})){return c.moveToFirst()?c.getString(0):"";}}
  synchronized String data(){String v=get("data");return v.isEmpty()?"{\"wardens\":[],\"duty\":{}}":v;}
  synchronized boolean save(String expected,String raw,boolean revision){String current=data();if(!LanServer.validData(raw)||!(revision?LanServer.revision(current):current).equals(expected))return false;put("data",raw);return true;}
  synchronized String slides(){String v=get("slides");return v.isEmpty()?SlideData.EMPTY:v;}
  synchronized boolean saveSlides(String expected,String raw,boolean revision){String current=slides();if(!SlideData.valid(raw)||!(revision?LanServer.revision(current):current).equals(expected))return false;put("slides",raw);return true;}
  synchronized String takwim(){String v=get("takwim-offline");return v.isEmpty()?TakwimData.EMPTY:v;}
  synchronized boolean importTakwim(String raw){try{put("takwim-offline",TakwimData.merge(takwim(),raw));return true;}catch(Exception e){return false;}}
  synchronized void put(String k,String v){ContentValues x=new ContentValues();x.put("k",k);x.put("v",v);getWritableDatabase().insertWithOnConflict("kv",null,x,SQLiteDatabase.CONFLICT_REPLACE);}
 }
 @Override public void onCreate(Bundle b){super.onCreate(b);db=new Db(this);getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);full();web=new WebView(this);setContentView(web);web.setBackgroundColor(0xff10251e);WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setAllowFileAccessFromFileURLs(false);s.setAllowUniversalAccessFromFileURLs(false);s.setBlockNetworkLoads(true);web.setWebChromeClient(new WebChromeClient());web.addJavascriptInterface(new Bridge(),"WardenNative");web.setWebViewClient(new WebViewClient(){
  @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return !allowed(r.getUrl().toString());}
  @Override public boolean shouldOverrideUrlLoading(WebView v,String u){return !allowed(u);}
  @Override public void onPageStarted(WebView v,String u,android.graphics.Bitmap icon){if(u.endsWith("index.html"))unlocked=false;}
 });web.loadUrl(ROOT+"index.html");mainHandler.postDelayed(networkCheck,10000);}
 private synchronized String startLan(){
  String ip=LanServer.localIp(this);if(ip.isEmpty())return "Tiada Wi-Fi/Ethernet dengan IP IPv4 persendirian.";
  if(lan!=null&&lan.url().equals("http://"+ip+":"+LanServer.PORT))return lan.url();
  stopLan();try{LanServer s=new LanServer(this,ip,new LanServer.Backend(){
   public String data(){return db.data();}
   public boolean save(String revision,String raw){boolean ok=db.save(revision,raw,true);if(ok)refresh();return ok;}
   public String slides(){return db.slides();}
   public boolean saveSlides(String revision,String raw){return db.saveSlides(revision,raw,true);}
   public String takwim(){return db.takwim();}
   public boolean importTakwim(String raw){boolean ok=db.importTakwim(raw);if(ok)refresh();return ok;}
   public void refresh(){runOnUiThread(()->{String u=web.getUrl();if(u!=null&&u.equals(ROOT+"index.html"))web.evaluateJavascript("sync()",null);});}
  });s.start(5000,false);lan=s;return s.url();}catch(IOException e){return "Server gagal: "+e.getMessage();}
 }
 private synchronized void stopLan(){if(lan!=null){lan.revoke();lan.stop();lan=null;}}
 private boolean allowed(String u){return u.equals(ROOT+"index.html")||u.equals(ROOT+"admin.html");}
 private static String digest(String salt,String pin){try{return android.util.Base64.encodeToString(MessageDigest.getInstance("SHA-256").digest((salt+":"+pin).getBytes(StandardCharsets.UTF_8)),android.util.Base64.NO_WRAP);}catch(Exception e){throw new IllegalStateException(e);}}
 private class Bridge{
  @JavascriptInterface public String readData(){return db.data();}
  @JavascriptInterface public synchronized boolean hasPin(){return !db.get("pin").isEmpty();}
  @JavascriptInterface public synchronized boolean unlock(String pin){if(pin==null||!pin.matches("[0-9]{4,12}")||System.currentTimeMillis()<blockedUntil)return false;String saved=db.get("pin");if(saved.isEmpty()){byte[] random=new byte[24];new SecureRandom().nextBytes(random);String salt=android.util.Base64.encodeToString(random,android.util.Base64.NO_WRAP);db.put("pin",salt+":"+digest(salt,pin));unlocked=true;return true;}String[] p=saved.split(":",2);boolean ok=p.length==2&&MessageDigest.isEqual(p[1].getBytes(StandardCharsets.UTF_8),digest(p[0],pin).getBytes(StandardCharsets.UTF_8));if(ok){failures=0;unlocked=true;}else{unlocked=false;if(++failures>=5){blockedUntil=System.currentTimeMillis()+300000;failures=0;}}return ok;}
  @JavascriptInterface public void lock(){unlocked=false;}
  @JavascriptInterface public boolean writeDataIfCurrent(String raw,String expected){return unlocked&&db.save(expected,raw,false);}
  @JavascriptInterface public String readSlides(){return db.slides();}
  @JavascriptInterface public boolean writeSlides(String raw,String expected){return unlocked&&db.saveSlides(expected,raw,false);}
  @JavascriptInterface public void pickSlide(){if(!unlocked)return;runOnUiThread(()->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("image/*");i.addCategory(Intent.CATEGORY_OPENABLE);try{startActivityForResult(i,93);}catch(ActivityNotFoundException e){toast("Gunakan admin LAN untuk muat naik gambar.");}});}
  @JavascriptInterface public String lanAddress(){LanServer s=lan;return s==null?"":s.url();}
  @JavascriptInterface public String lanStart(){return unlocked?startLan():"Log masuk dahulu.";}
  @JavascriptInterface public String lanPair(){LanServer s=lan;return unlocked&&s!=null?s.pair():"";}
  @JavascriptInterface public void lanStop(){if(unlocked)stopLan();}
  @JavascriptInterface public String prayerDay(String date){if(date==null||!date.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}"))return "null";return TakwimData.day(db.takwim(),date);}
  @JavascriptInterface public String readTakwim(){return unlocked?db.takwim():TakwimData.EMPTY;}
  @JavascriptInterface public boolean importTakwim(String raw){return unlocked&&db.importTakwim(raw);}
  @JavascriptInterface public void pickTakwim(){if(!unlocked)return;runOnUiThread(()->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);try{startActivityForResult(i,94);}catch(ActivityNotFoundException e){toast("Gunakan admin LAN untuk import takwim.");}});}
  @JavascriptInterface public void exportTakwim(){if(!unlocked)return;runOnUiThread(()->{Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.setType("application/json");i.addCategory(Intent.CATEGORY_OPENABLE);i.putExtra(Intent.EXTRA_TITLE,"takwim-KDH02.json");try{startActivityForResult(i,95);}catch(ActivityNotFoundException e){toast("Gunakan admin LAN untuk eksport takwim.");}});}
  @JavascriptInterface public void exportData(){if(!unlocked)return;runOnUiThread(()->{Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.setType("application/json");i.addCategory(Intent.CATEGORY_OPENABLE);i.putExtra(Intent.EXTRA_TITLE,"warden-madjiwa.json");try{startActivityForResult(i,91);}catch(ActivityNotFoundException e){toast("Pemilih fail tidak tersedia pada TV ini.");}});}
  @JavascriptInterface public void importData(){if(!unlocked)return;runOnUiThread(()->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);try{startActivityForResult(i,92);}catch(ActivityNotFoundException e){toast("Pemilih fail tidak tersedia pada TV ini.");}});}
 }
 private static String read(InputStream in,int max)throws IOException{ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1){if(out.size()+n>max)throw new IOException("too large");out.write(buf,0,n);}return new String(out.toByteArray(),StandardCharsets.UTF_8);}
 private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(result!=RESULT_OK||data==null||data.getData()==null||!unlocked)return;Uri uri=data.getData();if(request==94){try(InputStream in=getContentResolver().openInputStream(uri)){if(in==null)throw new IOException();String raw=read(in,1800000);web.evaluateJavascript("window.receiveTakwim("+JSONObject.quote(raw)+")",null);}catch(Exception e){toast("Fail takwim tidak dapat dibaca.");}return;}if(request==95){try(OutputStream out=getContentResolver().openOutputStream(uri)){if(out==null)throw new IOException();out.write(db.takwim().getBytes(StandardCharsets.UTF_8));toast("Takwim dieksport.");}catch(Exception e){toast("Eksport takwim gagal.");}return;}if(request==93){worker.execute(()->{try{String src=SlideData.compress(getContentResolver(),uri);runOnUiThread(()->{if(unlocked&&web.getUrl()!=null&&web.getUrl().endsWith("admin.html"))web.evaluateJavascript("window.receiveSlide("+JSONObject.quote(src)+",\"Gambar TV\")",null);});}catch(Exception e){runOnUiThread(()->{if(unlocked)web.evaluateJavascript("window.slidePickError("+JSONObject.quote("Gambar tidak dapat dibuka. Gunakan admin LAN.")+")",null);});}});return;}try{if(request==91){try(OutputStream out=getContentResolver().openOutputStream(uri)){if(out==null)throw new IOException();out.write(new Bridge().readData().getBytes(StandardCharsets.UTF_8));}toast("Data dieksport.");}else if(request==92){String raw;try(InputStream in=getContentResolver().openInputStream(uri)){if(in==null)throw new IOException();raw=read(in,2000000);}web.evaluateJavascript("window.receiveImport("+JSONObject.quote(raw)+")",null);}}catch(Exception e){toast("Operasi fail gagal.");}}
 @Override public void onBackPressed(){String url=web.getUrl();if(url!=null&&url.endsWith("admin.html"))web.loadUrl(ROOT+"index.html");else web.loadUrl(ROOT+"admin.html");}
 @Override public void onWindowFocusChanged(boolean f){super.onWindowFocusChanged(f);if(f)full();}
 @Override protected void onDestroy(){mainHandler.removeCallbacks(networkCheck);stopLan();worker.shutdownNow();web.destroy();super.onDestroy();}
}
