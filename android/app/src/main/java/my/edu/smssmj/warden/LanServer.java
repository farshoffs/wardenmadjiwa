package my.edu.smssmj.warden;

import android.content.Context;
import android.net.*;
import android.os.SystemClock;
import fi.iki.elonen.NanoHTTPD;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;

final class LanServer extends NanoHTTPD {
 interface Backend {
  String data();
  boolean save(String revision,String raw);
  void refresh();
  String takwim();
  boolean importTakwim(String raw);
  String announcement();
  boolean saveAnnouncement(String revision,String raw);
  String media();
  boolean saveMedia(String revision,String raw);
  void uploadMedia(InputStream in,String name,String type)throws Exception;
  File mediaFile(String id);
  String mediaType(String id);
  String slides();
  boolean saveSlides(String revision,String raw);
 }
 private final Context context;
 private final Backend backend;
 private final String address;
 private final SecureRandom random=new SecureRandom();
 private String code="",token="";
 private long codeUntil,tokenUntil,tokenMax,blockedUntil;
 private int failures;
 static final int PORT=8080;
 private static final int MAX=2_000_000;
 LanServer(Context c,String ip,Backend b){super(ip,PORT);context=c;address=ip;backend=b;}
 static String localIp(Context context){
  ConnectivityManager cm=(ConnectivityManager)context.getSystemService(Context.CONNECTIVITY_SERVICE);
  if(cm==null)return "";
  Network active=cm.getActiveNetwork();
  Network[] nets=cm.getAllNetworks();
  ArrayList<Network> ordered=new ArrayList<>();
  if(active!=null)ordered.add(active);
  for(Network n:nets)if(!ordered.contains(n))ordered.add(n);
  for(Network n:ordered){
   NetworkCapabilities caps=cm.getNetworkCapabilities(n);
   if(caps==null||(!caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)&&!caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)))continue;
   LinkProperties lp=cm.getLinkProperties(n);
   if(lp==null)continue;
   for(LinkAddress link:lp.getLinkAddresses()){
    InetAddress a=link.getAddress();
    if(a instanceof Inet4Address&&a.isSiteLocalAddress()&&!a.isLoopbackAddress())return a.getHostAddress();
   }
  }
  return "";
 }
 String url(){return "http://"+address+":"+PORT;}
 private String hex(int size){byte[] b=new byte[size];random.nextBytes(b);StringBuilder s=new StringBuilder();for(byte x:b)s.append(String.format(Locale.ROOT,"%02X",x&255));return s.toString();}
 synchronized String pair(){code=hex(6);codeUntil=SystemClock.elapsedRealtime()+600000;failures=0;blockedUntil=0;token="";return code;}
 synchronized void revoke(){code="";token="";codeUntil=0;tokenUntil=0;}
 private static boolean equal(String a,String b){return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8),b.getBytes(StandardCharsets.UTF_8));}
 private synchronized String login(String provided){
  long now=SystemClock.elapsedRealtime();
  if(now<blockedUntil||code.isEmpty()||now>codeUntil)return "";
  if(!equal(code,provided.toUpperCase(Locale.ROOT))){if(++failures>=5){blockedUntil=now+300000;failures=0;}return "";}
  code="";token=hex(32);tokenUntil=now+1800000;tokenMax=now+28800000;return token;
 }
 private synchronized boolean authorized(String auth){long now=SystemClock.elapsedRealtime();if(token.isEmpty()||now>tokenUntil||now>tokenMax||auth==null||!equal("Bearer "+token,auth))return false;tokenUntil=Math.min(tokenMax,now+1800000);return true;}
 static String revision(String raw){try{return android.util.Base64.encodeToString(MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8)),android.util.Base64.NO_WRAP);}catch(Exception e){throw new IllegalStateException(e);}}
 private Response secure(Response res){res.addHeader("Cache-Control","no-store");res.addHeader("X-Content-Type-Options","nosniff");res.addHeader("X-Frame-Options","DENY");res.addHeader("Referrer-Policy","no-referrer");res.addHeader("Content-Security-Policy","default-src 'self'; script-src 'self'; style-src 'self'; img-src 'self' data: blob:; media-src 'self' blob:; connect-src 'self'; frame-ancestors 'none'; base-uri 'none'; form-action 'self'");res.closeConnection(true);return res;}
 private Response json(Response.Status status,JSONObject o){return secure(newFixedLengthResponse(status,"application/json; charset=utf-8",o.toString()));}
 private Response error(Response.Status status,String msg){try{return json(status,new JSONObject().put("error",msg));}catch(JSONException e){return secure(newFixedLengthResponse(status,"text/plain",msg));}}
 private JSONObject body(IHTTPSession session)throws Exception{
  String h=session.getHeaders().get("content-length");
  if(h==null||session.getHeaders().containsKey("transfer-encoding"))throw new IOException("Content-Length diperlukan.");
  int len=Integer.parseInt(h);if(len<2||len>MAX+4096)throw new IOException("Saiz data tidak sah.");
  String type=session.getHeaders().get("content-type");if(type==null||!type.toLowerCase(Locale.ROOT).startsWith("application/json"))throw new IOException("JSON diperlukan.");
  Map<String,String> parts=new HashMap<>();session.parseBody(parts);
  return new JSONObject(parts.get("postData"));
 }
 private Response asset(String path,String mime)throws IOException {
  try(InputStream in=context.getAssets().open(path)){ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buffer=new byte[4096];int n;while((n=in.read(buffer))!=-1)out.write(buffer,0,n);byte[] b=out.toByteArray();return secure(newFixedLengthResponse(Response.Status.OK,mime,new ByteArrayInputStream(b),b.length));}
 }
 private Response adminPage()throws IOException {
  String h;
  try(InputStream in=context.getAssets().open("admin.html")){ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1)out.write(b,0,n);h=new String(out.toByteArray(),StandardCharsets.UTF_8);}
  h=h.replace("admin-v9.js","lan-admin-v6.js").replace("Kembali ke dashboard ›","Panel LAN").replace("href=\"index.html\"","href=\"admin.html\"");
  return secure(newFixedLengthResponse(Response.Status.OK,"text/html; charset=utf-8",h));
 }
 @Override public Response serve(IHTTPSession s){
  try{
   String host=s.getHeaders().get("host");
   if(!((address+":"+PORT).equals(host)))return error(Response.Status.FORBIDDEN,"Hos tidak sah.");
   InetAddress remote=InetAddress.getByName(s.getRemoteIpAddress());
   if(!(remote instanceof Inet4Address)||!remote.isSiteLocalAddress())return error(Response.Status.FORBIDDEN,"Akses rangkaian tempatan sahaja.");
   String path=s.getUri();Method m=s.getMethod();
   if(m==Method.GET){
    if(path.equals("/")||path.equals("/index.html")||path.equals("/admin.html"))return adminPage();
    if(path.equals("/admin-v9.css"))return asset("admin-v9.css","text/css; charset=utf-8");
    if(path.equals("/store-v2.js"))return asset("store-v2.js","application/javascript; charset=utf-8");
    if(path.equals("/lan-admin-v6.js"))return asset("lan-admin-v6.js","application/javascript; charset=utf-8");
    if(path.equals("/takwim-v2.js"))return asset("takwim-v2.js","application/javascript; charset=utf-8");
    if(path.equals("/takwim-admin-v1.js"))return asset("takwim-admin-v1.js","application/javascript; charset=utf-8");
    if(path.equals("/media-v1.js"))return asset("media-v1.js","application/javascript; charset=utf-8");
    if(path.equals("/media-admin-v1.js"))return asset("media-admin-v1.js","application/javascript; charset=utf-8");
    if(path.equals("/announcement-v1.js"))return asset("announcement-v1.js","application/javascript; charset=utf-8");
    if(path.equals("/announcement-admin-v1.js"))return asset("announcement-admin-v1.js","application/javascript; charset=utf-8");
    if(path.equals("/logo.webp"))return asset("logo.webp","image/webp");
   }
   if(m==Method.POST&&!url().equals(s.getHeaders().get("origin")))return error(Response.Status.FORBIDDEN,"Origin tidak sah.");
   if(path.equals("/api/pair")&&m==Method.POST){
    String t=login(body(s).optString("code","").trim());
    return t.isEmpty()?error(Response.Status.UNAUTHORIZED,"Kod salah, tamat tempoh atau disekat. Jana kod baharu pada TV."):json(Response.Status.OK,new JSONObject().put("token",t));
   }
   if(!authorized(s.getHeaders().get("authorization")))return error(Response.Status.UNAUTHORIZED,"Sesi tamat. Jana kod pada TV.");
   if(path.equals("/api/data")&&m==Method.GET){String raw=backend.data();return json(Response.Status.OK,new JSONObject().put("revision",revision(raw)).put("data",new JSONObject(raw)));}
   if(path.equals("/api/data")&&m==Method.POST){JSONObject b=body(s);String raw=b.getJSONObject("data").toString();if(!validData(raw))return error(Response.Status.BAD_REQUEST,"Data tidak sah.");if(!backend.save(b.getString("revision"),raw))return error(Response.Status.CONFLICT,"Data telah berubah. Muat semula sebelum menyimpan.");return json(Response.Status.OK,new JSONObject().put("ok",true));}
   if(path.equals("/api/media")&&m==Method.GET){String raw=backend.media();return json(Response.Status.OK,new JSONObject().put("revision",revision(raw)).put("data",new JSONObject(raw)));}
   if(path.equals("/api/media")&&m==Method.POST){JSONObject b=body(s);if(!backend.saveMedia(b.getString("revision"),b.getJSONObject("data").toString()))return error(Response.Status.CONFLICT,"Media berubah atau tidak sah. Muat semula.");return json(Response.Status.OK,new JSONObject().put("ok",true));}
   if(path.equals("/api/media/upload")&&m==Method.POST){
    try{String length=s.getHeaders().get("content-length"),type=s.getHeaders().get("x-media-type"),ct=s.getHeaders().get("content-type");if(length==null||s.getHeaders().containsKey("transfer-encoding")||type==null||!MediaLibrary.typeOk(type)||ct==null||!ct.toLowerCase(Locale.ROOT).startsWith("multipart/form-data"))throw new IOException("Upload tidak sah.");long len=Long.parseLong(length);if(len<1||len>MediaLibrary.limit(type)+65536L)throw new IOException("Fail melebihi had media.");if(context.getCacheDir().getUsableSpace()<len+64L*1024*1024)throw new IOException("Storan TV hampir penuh.");Map<String,String> parts=new HashMap<>();s.parseBody(parts);String temp=parts.get("file");if(temp==null)throw new IOException("Fail tidak diterima.");String name=URLDecoder.decode(s.getHeaders().getOrDefault("x-media-name","Media"),"UTF-8");try(InputStream in=new FileInputStream(temp)){backend.uploadMedia(in,name,type);}return json(Response.Status.OK,new JSONObject().put("ok",true));}catch(Exception e){return error(Response.Status.BAD_REQUEST,e.getMessage()==null?"Upload gagal.":e.getMessage());}
   }
   if(path.startsWith("/api/media/file/")&&m==Method.GET){String id=path.substring("/api/media/file/".length());if(!id.matches("[a-f0-9]{32}"))return error(Response.Status.NOT_FOUND,"Fail tiada.");File f=backend.mediaFile(id);String type=backend.mediaType(id);if(f==null||!MediaLibrary.typeOk(type))return error(Response.Status.NOT_FOUND,"Fail tiada.");return secure(newFixedLengthResponse(Response.Status.OK,type,new FileInputStream(f),f.length()));}
   if(path.equals("/api/slides")&&m==Method.GET){String raw=backend.slides();return json(Response.Status.OK,new JSONObject().put("revision",revision(raw)).put("data",new JSONObject(raw)));}
   if(path.equals("/api/slides")&&m==Method.POST){JSONObject b=body(s);String raw=b.getJSONObject("data").toString();if(!SlideData.valid(raw))return error(Response.Status.BAD_REQUEST,"Tetapan gambar tidak sah.");if(!backend.saveSlides(b.getString("revision"),raw))return error(Response.Status.CONFLICT,"Slideshow berubah. Muat semula.");return json(Response.Status.OK,new JSONObject().put("ok",true));}
   if(path.equals("/api/takwim")&&m==Method.GET)return json(Response.Status.OK,new JSONObject().put("data",new JSONObject(backend.takwim())));
   if(path.equals("/api/takwim")&&m==Method.POST){String raw=body(s).getJSONObject("data").toString();if(!TakwimData.valid(raw)||!backend.importTakwim(raw))return error(Response.Status.BAD_REQUEST,"Takwim tidak sah atau melebihi had.");return json(Response.Status.OK,new JSONObject().put("ok",true));}
   if(path.equals("/api/announcement")&&m==Method.GET){String raw=backend.announcement();return json(Response.Status.OK,new JSONObject().put("data",new JSONObject(raw)).put("revision",revision(raw)));}
   if(path.equals("/api/announcement")&&m==Method.POST){JSONObject b=body(s);String raw=b.getJSONObject("data").toString();if(!AnnouncementData.valid(raw))return error(Response.Status.BAD_REQUEST,"Hebahan tidak sah.");if(!backend.saveAnnouncement(b.getString("revision"),raw))return error(Response.Status.CONFLICT,"Hebahan telah berubah. Muat semula.");return json(Response.Status.OK,new JSONObject().put("ok",true));}
   if(path.equals("/api/refresh")&&m==Method.POST){backend.refresh();return json(Response.Status.OK,new JSONObject().put("ok",true));}
   if(path.equals("/api/logout")&&m==Method.POST){synchronized(this){token="";}return json(Response.Status.OK,new JSONObject().put("ok",true));}
   return error(Response.Status.NOT_FOUND,"Tidak dijumpai.");
  }catch(Exception e){return error(Response.Status.BAD_REQUEST,"Permintaan tidak sah.");}
 }
 static boolean validData(String raw){
  if(raw==null||raw.length()>MAX||raw.getBytes(StandardCharsets.UTF_8).length>MAX)return false;
  try{
   JSONObject d=new JSONObject(raw);JSONArray people=d.getJSONArray("wardens");JSONObject duty=d.getJSONObject("duty");if(people.length()>2000)return false;
   Set<String> ids=new HashSet<>(),names=new HashSet<>();
   for(int i=0;i<people.length();i++){JSONObject w=people.getJSONObject(i);Object id=w.get("id"),name=w.get("name");if(!(id instanceof String)||!(name instanceof String))return false;String a=(String)id,b=(String)name;if(a.isEmpty()||a.length()>150||b.trim().isEmpty()||b.length()>150||!ids.add(a)||!names.add(b.trim().toLowerCase(Locale.ROOT)))return false;}
   java.text.SimpleDateFormat f=new java.text.SimpleDateFormat("yyyy-MM-dd",Locale.ROOT);f.setLenient(false);
   Iterator<String> it=duty.keys();while(it.hasNext()){String day=it.next();if(!day.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")||!f.format(f.parse(day)).equals(day))return false;JSONArray a=duty.getJSONArray(day);if(a.length()>30)return false;Set<String> seen=new HashSet<>();for(int i=0;i<a.length();i++){Object id=a.get(i);if(!(id instanceof String)||!ids.contains(id)||!seen.add((String)id))return false;}}
   return true;
  }catch(Exception e){return false;}
 }
}
