package my.edu.smssmj.warden;
import android.content.Context;
import android.graphics.BitmapFactory;
import android.media.MediaMetadataRetriever;
import android.util.Base64;
import org.json.*;
import java.io.*;
import java.util.*;
final class MediaLibrary {
 interface Storage {String get();void put(String raw);}
 static final int MAX=20,IMAGE=15*1024*1024,VIDEO=25*1024*1024;
 static final String EMPTY="{\"enabled\":true,\"seconds\":5,\"items\":[]}";
 private final File dir;
 private final Storage storage;
 private final String legacy;
 MediaLibrary(Context c,Storage s,String old){dir=new File(c.getFilesDir(),"media-v1");storage=s;legacy=old;}
 static boolean typeOk(String type){return Arrays.asList("image/jpeg","image/png","image/webp","video/mp4","video/webm").contains(type);}
 static int limit(String type){return type.startsWith("video/")?VIDEO:IMAGE;}
 private static String ext(String t){switch(t){case "image/jpeg":return ".jpg";case "image/png":return ".png";case "image/webp":return ".webp";case "video/mp4":return ".mp4";case "video/webm":return ".webm";default:throw new IllegalArgumentException();}}
 private File path(String id,String t){if(!id.matches("[a-f0-9]{32}")||!typeOk(t))throw new IllegalArgumentException();return new File(dir,id+ext(t));}
 private static String id(){return UUID.randomUUID().toString().replace("-","");}
 private void ensureDir()throws IOException{if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("Storan media tidak tersedia.");}
 private static JSONObject item(String id,String name,String type,long bytes,boolean enabled)throws JSONException{return new JSONObject().put("id",id).put("name",name).put("type",type).put("bytes",bytes).put("enabled",enabled);}
 private static String name(String n){n=n==null?"Media":n.trim();if(n.isEmpty())n="Media";return n.substring(0,Math.min(100,n.length()));}
 private static JSONObject parse(String raw)throws Exception{if(raw==null||raw.length()>30000)throw new IOException("Tetapan media tidak sah.");JSONObject d=new JSONObject(raw);if(!(d.get("enabled") instanceof Boolean)||!(d.get("seconds") instanceof Number))throw new IOException("Tetapan media tidak sah.");int secs=d.getInt("seconds");if(secs<3||secs>60||d.getDouble("seconds")!=secs)throw new IOException("Tempoh gambar tidak sah.");JSONArray a=d.getJSONArray("items");if(a.length()>MAX)throw new IOException("Maksimum 20 media.");Set<String> ids=new HashSet<>();for(int i=0;i<a.length();i++){JSONObject x=a.getJSONObject(i);if(!(x.get("id") instanceof String)||!(x.get("name") instanceof String)||!(x.get("type") instanceof String)||!(x.get("enabled") instanceof Boolean)||!(x.get("bytes") instanceof Number))throw new IOException("Media tidak sah.");String id=x.getString("id"),type=x.getString("type"),name=x.getString("name");long bytes=x.getLong("bytes");if(!id.matches("[a-f0-9]{32}")||!ids.add(id)||!typeOk(type)||name.trim().isEmpty()||name.length()>100||bytes<1||bytes>limit(type)||x.getDouble("bytes")!=bytes)throw new IOException("Media tidak sah.");}return d;}
 private void initialize()throws Exception{
  if(!storage.get().isEmpty())return;ensureDir();JSONObject old=new JSONObject(legacy),d=new JSONObject(EMPTY);d.put("enabled",old.getBoolean("enabled")).put("seconds",old.getInt("seconds"));JSONArray a=old.getJSONArray("items"),items=d.getJSONArray("items");ArrayList<File> created=new ArrayList<>();
  try{for(int i=0;i<a.length();i++){JSONObject x=a.getJSONObject(i);byte[] bytes=Base64.decode(x.getString("src").substring(23),Base64.DEFAULT);String id=id();File f=path(id,"image/jpeg");created.add(f);try(FileOutputStream out=new FileOutputStream(f)){out.write(bytes);out.getFD().sync();}items.put(item(id,name(x.getString("name")),"image/jpeg",bytes.length,x.getBoolean("enabled")));}parse(d.toString());storage.put(d.toString());}catch(Exception e){for(File f:created)f.delete();throw e;}
 }
 synchronized String read(){try{initialize();return storage.get();}catch(Exception e){throw new IllegalStateException("Media tidak dapat dibaca.",e);}}
 synchronized boolean save(String expected,String raw,boolean hashed){try{String current=read();if(!(hashed?LanServer.revision(current):current).equals(expected))return false;JSONObject before=parse(current),after=parse(raw);Map<String,JSONObject> old=new HashMap<>();JSONArray a=before.getJSONArray("items"),b=after.getJSONArray("items"),out=new JSONArray();for(int i=0;i<a.length();i++){JSONObject x=a.getJSONObject(i);old.put(x.getString("id"),x);}for(int i=0;i<b.length();i++){JSONObject x=b.getJSONObject(i),o=old.remove(x.getString("id"));if(o==null)return false;o.put("enabled",x.getBoolean("enabled"));out.put(o);}after.put("items",out);storage.put(after.toString());for(JSONObject x:old.values())path(x.getString("id"),x.getString("type")).delete();return true;}catch(Exception e){return false;}}
 static String detect(File file)throws IOException{byte[] h=new byte[16];int n;try(InputStream in=new FileInputStream(file)){n=in.read(h);}if(n<12)throw new IOException("Fail media rosak.");if((h[0]&255)==255&&(h[1]&255)==216)return "image/jpeg";if((h[0]&255)==137&&h[1]=='P'&&h[2]=='N'&&h[3]=='G')return "image/png";if(h[0]=='R'&&h[1]=='I'&&h[2]=='F'&&h[3]=='F'&&h[8]=='W'&&h[9]=='E'&&h[10]=='B'&&h[11]=='P')return "image/webp";if(h[4]=='f'&&h[5]=='t'&&h[6]=='y'&&h[7]=='p')return "video/mp4";if((h[0]&255)==0x1a&&(h[1]&255)==0x45&&(h[2]&255)==0xdf&&(h[3]&255)==0xa3)return "video/webm";throw new IOException("Format media tidak disokong.");}
 private static void check(File f,String type)throws Exception{if(type.startsWith("image/")){BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;BitmapFactory.decodeFile(f.getAbsolutePath(),o);if(o.outWidth<1||o.outHeight<1||(long)o.outWidth*o.outHeight>40000000||!type.equals(o.outMimeType))throw new IOException("Gambar rosak atau resolusi terlalu besar.");}else{MediaMetadataRetriever m=new MediaMetadataRetriever();try{m.setDataSource(f.getAbsolutePath());String has=m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO),duration=m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);if(!"yes".equals(has)||duration==null||Long.parseLong(duration)<1)throw new IOException("Video tidak sah.");}finally{try{m.release();}catch(Exception ignored){}}}}
 synchronized void add(InputStream in,String filename,String declared)throws Exception{
  JSONObject d=parse(read());JSONArray items=d.getJSONArray("items");if(items.length()>=MAX)throw new IOException("Maksimum 20 media.");ensureDir();if(dir.getUsableSpace()<VIDEO+64L*1024*1024)throw new IOException("Storan TV hampir penuh.");File temp=File.createTempFile("upload-",".tmp",dir);File target=null;boolean saved=false;
  try{long total=0;try(FileOutputStream out=new FileOutputStream(temp)){byte[] buf=new byte[65536];int n;while((n=in.read(buf))!=-1){if(n==0)continue;total+=n;if(total>VIDEO)throw new IOException("Fail melebihi 25 MB.");out.write(buf,0,n);}out.getFD().sync();}String type=detect(temp);if(declared!=null&&!declared.isEmpty()&&!type.equals(declared))throw new IOException("Jenis fail tidak sepadan.");if(total<1||total>limit(type))throw new IOException("Fail melebihi had media.");check(temp,type);String id=id();target=path(id,type);if(!temp.renameTo(target))throw new IOException("Gagal menyimpan fail.");items.put(item(id,name(filename),type,total,true));storage.put(d.toString());saved=true;}finally{temp.delete();if(!saved&&target!=null)target.delete();}
 }
 synchronized JSONObject find(String id){try{JSONArray a=parse(read()).getJSONArray("items");for(int i=0;i<a.length();i++){JSONObject x=a.getJSONObject(i);if(id.equals(x.getString("id")))return x;}}catch(Exception ignored){}return null;}
 synchronized File file(String id){JSONObject x=find(id);if(x==null)return null;File f=path(id,x.optString("type"));return f.isFile()?f:null;}
}
