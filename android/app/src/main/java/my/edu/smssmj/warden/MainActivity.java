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
 private MediaLibrary media;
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
  synchronized String announcement(){String v=get("announcement");return v.isEmpty()?AnnouncementData.EMPTY:v;}
  synchronized boolean saveAnnouncement(String expected,String raw,boolean revision){String current=announcement();if(!AnnouncementData.valid(raw)||!(revision?LanServer.revision(current):current).equals(expected))return false;put("announcement",raw);return true;}
  synchronized void put(String k,String v){ContentValues x=new ContentValues();x.put("k",k);x.put("v",v);if(getWritableDatabase().insertWithOnConflict("kv",null,x,SQLiteDatabase.CONFLICT_REPLACE)==-1)throw new IllegalStateException("Database write failed");}
 }
 @Override public void onCreate(Bundle b){super.onCreate(b);db=new Db(this);media=new MediaLibrary(this,new MediaLibrary.Storage(){public String get(){return db.get("media-v1");}public void put(String raw){db.put("media-v1",raw);}},db.slides());getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);full();web=new WebView(this);setContentView(web);web.setBackgroundColor(0xff10251e);WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(true);s.setMediaPlaybackRequiresUserGesture(false);s.setAllowContentAccess(false);s.setAllowFileAccessFromFileURLs(false);s.setAllowUniversalAccessFromFileURLs(false);s.setBlockNetworkLoads(true);web.setWebChromeClient(new WebChromeClient());web.addJavascriptInterface(new Bridge(),"WardenNative");web.setWebViewClient(new WebViewClient(){
  @Override public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest req){Uri u=req.getUrl();if("file".equals(u.getScheme())){String p=u.getPath();if(p!=null&&p.startsWith("/android_asset/"))return null;File root=new File(getFilesDir(),"media-v1");if(p!=null&&p.startsWith(root.getAbsolutePath()+"/")){String n=new File(p).getName();if(n.matches("[a-f0-9]{32}\\.(jpg|png|webp|mp4|webm)")&&new File(p).getParentFile().equals(root)&&media.file(n.substring(0,32))!=null)return null;}}if("data".equals(u.getScheme())||"blob".equals(u.getScheme()))return null;return new WebResourceResponse("text/plain","UTF-8",403,"Forbidden",Collections.emptyMap(),new ByteArrayInputStream(new byte[0]));}
  @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return !allowed(r.getUrl().toString());}
  @Override public boolean shouldOverrideUrlLoading(WebView v,String u){return !allowed(u);}
  @Override public void onPageStarted(WebView v,String u,android.graphics.Bitmap icon){if(u.endsWith("index.html"))unlocked=false;}
 });web.loadUrl(ROOT+"index.html");mainHandler.postDelayed(networkCheck,10000);}
 private AlertDialog settingsDialog;
 private int dp(float value){return Math.round(value*getResources().getDisplayMetrics().density);}
 private void showSettings(){
  if(isFinishing()||(settingsDialog!=null&&settingsDialog.isShowing()))return;
  boolean setup=db.get("pin").isEmpty();
  android.widget.LinearLayout box=new android.widget.LinearLayout(this);
  box.setOrientation(android.widget.LinearLayout.VERTICAL);box.setPadding(dp(24),dp(10),dp(24),dp(8));
  android.widget.TextView hint=new android.widget.TextView(this);
  hint.setText(setup?"Cipta PIN pentadbir 4–12 digit. Selepas itu imbas QR dengan telefon pada Wi-Fi yang sama.":"Masukkan PIN pentadbir untuk membuka QR sambungan LAN. Gunakan Wi-Fi sekolah yang dipercayai.");
  hint.setTextSize(15);box.addView(hint);
  android.widget.EditText pin=new android.widget.EditText(this);
  pin.setHint("PIN pentadbir");pin.setSingleLine(true);pin.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD);pin.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(12)});box.addView(pin);
  AlertDialog d=new AlertDialog.Builder(this).setTitle("Tetapan pentadbir").setView(box)
   .setNegativeButton("Batal",null).setNeutralButton("Admin pada TV",(dialog,which)->web.loadUrl(ROOT+"admin.html"))
   .setPositiveButton(setup?"Cipta PIN & QR":"Papar QR",null).create();
  settingsDialog=d;
  d.setOnShowListener(dialog->{d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
   String value=pin.getText().toString();
   if(!new Bridge().unlock(value)){pin.setError("PIN tidak sah, salah atau disekat sementara.");return;}
   unlocked=false;pin.setText("");d.dismiss();showLanQr();
  });pin.requestFocus();});
  d.show();
 }
 private void showLanQr(){
  String address=startLan();LanServer s=lan;
  if(s==null||!address.equals(s.url())){new AlertDialog.Builder(this).setTitle("Sambungan LAN").setMessage(address).setPositiveButton("OK",null).setNeutralButton("Admin pada TV",(d,w)->web.loadUrl(ROOT+"admin.html")).show();return;}
  String code=s.pair(),url=address+"/admin.html#pair="+code;
  try{
   java.util.Map<com.google.zxing.EncodeHintType,Object> hints=new java.util.EnumMap<>(com.google.zxing.EncodeHintType.class);
   hints.put(com.google.zxing.EncodeHintType.MARGIN,4);
   hints.put(com.google.zxing.EncodeHintType.ERROR_CORRECTION,com.google.zxing.qrcode.decoder.ErrorCorrectionLevel.M);
   int size=420;com.google.zxing.common.BitMatrix matrix=new com.google.zxing.qrcode.QRCodeWriter().encode(url,com.google.zxing.BarcodeFormat.QR_CODE,size,size,hints);
   int[] pixels=new int[size*size];for(int y=0;y<size;y++)for(int x=0;x<size;x++)pixels[y*size+x]=matrix.get(x,y)?0xff000000:0xffffffff;
   android.graphics.Bitmap bitmap=android.graphics.Bitmap.createBitmap(pixels,size,size,android.graphics.Bitmap.Config.ARGB_8888);
   android.widget.LinearLayout box=new android.widget.LinearLayout(this);box.setOrientation(android.widget.LinearLayout.VERTICAL);box.setGravity(Gravity.CENTER_HORIZONTAL);box.setPadding(dp(20),dp(4),dp(20),dp(4));
   android.widget.TextView text=new android.widget.TextView(this);text.setText("Imbas QR menggunakan kamera telefon pada Wi-Fi yang sama. Buka pautan yang muncul untuk terus masuk ke Admin Panel.");text.setTextSize(15);text.setGravity(Gravity.CENTER);box.addView(text);
   android.widget.ImageView image=new android.widget.ImageView(this);image.setImageBitmap(bitmap);image.setContentDescription("Kod QR sambungan pentadbir LAN");image.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
   int side=Math.min(dp(250),Math.max(dp(130),getResources().getDisplayMetrics().heightPixels/2));box.addView(image,new android.widget.LinearLayout.LayoutParams(side,side));
   android.widget.TextView details=new android.widget.TextView(this);details.setGravity(Gravity.CENTER);details.setText(address+"/admin.html\nKod manual: "+code+"\nSekali guna • sah 10 minit • HTTP LAN");details.setTextSize(14);box.addView(details);
   android.widget.ScrollView scroll=new android.widget.ScrollView(this);scroll.addView(box);
   AlertDialog d=new AlertDialog.Builder(this).setTitle("Admin melalui telefon / laptop").setView(scroll).setPositiveButton("Tutup",null).setNeutralButton("Jana QR baharu",(a,b)->showLanQr()).setNegativeButton("Matikan LAN",(a,b)->{stopLan();toast("Server LAN dimatikan.");}).create();
   settingsDialog=d;d.show();d.getButton(AlertDialog.BUTTON_POSITIVE).requestFocus();
  }catch(Exception e){s.revoke();new AlertDialog.Builder(this).setTitle("QR tidak dapat dijana").setMessage("Buka Admin pada TV untuk menggunakan sambungan manual.").setPositiveButton("OK",null).show();}
 }
 private synchronized String startLan(){
  String ip=LanServer.localIp(this);if(ip.isEmpty())return "Tiada Wi-Fi/Ethernet dengan IP IPv4 persendirian.";
  if(lan!=null&&lan.url().equals("http://"+ip+":"+LanServer.PORT))return lan.url();
  stopLan();try{LanServer s=new LanServer(this,ip,new LanServer.Backend(){
   public String data(){return db.data();}
   public boolean save(String revision,String raw){boolean ok=db.save(revision,raw,true);if(ok)refresh();return ok;}
   public String announcement(){return db.announcement();}
   public boolean saveAnnouncement(String revision,String raw){return db.saveAnnouncement(revision,raw,true);}
   public String media(){return media.read();}
   public boolean saveMedia(String revision,String raw){return media.save(revision,raw,true);}
   public void uploadMedia(InputStream in,String name,String type)throws Exception{media.add(in,name,type);}
   public File mediaFile(String id){return media.file(id);}
   public String mediaType(String id){JSONObject x=media.find(id);return x==null?"":x.optString("type");}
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
  @JavascriptInterface public String readAnnouncement(){return db.announcement();}
  @JavascriptInterface public boolean writeAnnouncement(String raw,String expected){return unlocked&&db.saveAnnouncement(expected,raw,false);}
  @JavascriptInterface public String readMedia(){return media.read();}
  @JavascriptInterface public boolean writeMedia(String raw,String expected){return unlocked&&media.save(expected,raw,false);}
  @JavascriptInterface public String mediaUrl(String id){File f=media.file(id);return f==null?"":Uri.fromFile(f).toString();}
  @JavascriptInterface public void pickMedia(){if(!unlocked)return;runOnUiThread(()->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"image/jpeg","image/png","image/webp","video/mp4","video/webm"});i.addCategory(Intent.CATEGORY_OPENABLE);try{startActivityForResult(i,96);}catch(ActivityNotFoundException e){toast("Gunakan admin LAN untuk muat naik media.");}});}
  @JavascriptInterface public String readSlides(){return db.slides();}
  @JavascriptInterface public boolean writeSlides(String raw,String expected){return unlocked&&db.saveSlides(expected,raw,false);}
  @JavascriptInterface public void pickSlide(){if(!unlocked)return;runOnUiThread(()->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("image/*");i.addCategory(Intent.CATEGORY_OPENABLE);try{startActivityForResult(i,93);}catch(ActivityNotFoundException e){toast("Gunakan admin LAN untuk muat naik gambar.");}});}
  @JavascriptInterface public void showSettings(){runOnUiThread(()->{if((ROOT+"index.html").equals(web.getUrl()))MainActivity.this.showSettings();});}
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
 @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(result!=RESULT_OK||data==null||data.getData()==null||!unlocked)return;Uri uri=data.getData();if(request==96){worker.execute(()->{try{String name="Media TV";try(Cursor c=getContentResolver().query(uri,new String[]{android.provider.OpenableColumns.DISPLAY_NAME},null,null,null)){if(c!=null&&c.moveToFirst())name=c.getString(0);}try(InputStream in=getContentResolver().openInputStream(uri)){if(in==null)throw new IOException("Fail tidak boleh dibaca.");if(!unlocked)return;media.add(in,name,null);}runOnUiThread(()->{if(unlocked&&web.getUrl()!=null&&web.getUrl().endsWith("admin.html"))web.evaluateJavascript("window.mediaPicked()",null);});}catch(Exception e){String msg=e.getMessage()==null?"Media gagal dimuat naik.":e.getMessage();runOnUiThread(()->{if(unlocked)web.evaluateJavascript("window.mediaPickError("+JSONObject.quote(msg)+")",null);});}});return;}if(request==94){try(InputStream in=getContentResolver().openInputStream(uri)){if(in==null)throw new IOException();String raw=read(in,1800000);web.evaluateJavascript("window.receiveTakwim("+JSONObject.quote(raw)+")",null);}catch(Exception e){toast("Fail takwim tidak dapat dibaca.");}return;}if(request==95){try(OutputStream out=getContentResolver().openOutputStream(uri)){if(out==null)throw new IOException();out.write(db.takwim().getBytes(StandardCharsets.UTF_8));toast("Takwim dieksport.");}catch(Exception e){toast("Eksport takwim gagal.");}return;}if(request==93){worker.execute(()->{try{String src=SlideData.compress(getContentResolver(),uri);runOnUiThread(()->{if(unlocked&&web.getUrl()!=null&&web.getUrl().endsWith("admin.html"))web.evaluateJavascript("window.receiveSlide("+JSONObject.quote(src)+",\"Gambar TV\")",null);});}catch(Exception e){runOnUiThread(()->{if(unlocked)web.evaluateJavascript("window.slidePickError("+JSONObject.quote("Gambar tidak dapat dibuka. Gunakan admin LAN.")+")",null);});}});return;}try{if(request==91){try(OutputStream out=getContentResolver().openOutputStream(uri)){if(out==null)throw new IOException();out.write(new Bridge().readData().getBytes(StandardCharsets.UTF_8));}toast("Data dieksport.");}else if(request==92){String raw;try(InputStream in=getContentResolver().openInputStream(uri)){if(in==null)throw new IOException();raw=read(in,2000000);}web.evaluateJavascript("window.receiveImport("+JSONObject.quote(raw)+")",null);}}catch(Exception e){toast("Operasi fail gagal.");}}
 @Override public void onBackPressed(){String url=web.getUrl();if(url!=null&&url.endsWith("admin.html"))web.loadUrl(ROOT+"index.html");else showSettings();}
 @Override public void onWindowFocusChanged(boolean f){super.onWindowFocusChanged(f);if(f)full();}
 @Override protected void onDestroy(){mainHandler.removeCallbacks(networkCheck);stopLan();worker.shutdownNow();web.destroy();super.onDestroy();}
}
