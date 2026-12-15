package my.edu.smssmj.warden;
import org.json.*;
import java.util.*;
import android.graphics.*;
import android.content.ContentResolver;
import android.net.Uri;
import android.util.Base64;
import java.io.*;
final class SlideData {
 static final String EMPTY="{\"enabled\":true,\"seconds\":5,\"items\":[]}";
 static boolean valid(String raw){
  if(raw==null||raw.length()>710000)return false;
  try{JSONObject d=new JSONObject(raw);if(!(d.get("enabled") instanceof Boolean)||!(d.get("seconds") instanceof Number))return false;int seconds=d.getInt("seconds");if(seconds<3||seconds>60||d.getDouble("seconds")!=seconds)return false;JSONArray a=d.getJSONArray("items");if(a.length()>6)return false;Set<String> ids=new HashSet<>();for(int i=0;i<a.length();i++){JSONObject x=a.getJSONObject(i);if(!(x.get("id") instanceof String)||!(x.get("name") instanceof String)||!(x.get("src") instanceof String)||!(x.get("enabled") instanceof Boolean))return false;String id=x.getString("id"),name=x.getString("name"),src=x.getString("src");if(!id.matches("[A-Za-z0-9_-]{1,64}")||!ids.add(id)||name.length()>100||src.length()>115000||!src.startsWith("data:image/jpeg;base64,"))return false;String b=src.substring(23);if(!b.matches("[A-Za-z0-9+/]+={0,2}"))return false;byte[] bytes=Base64.decode(b,Base64.NO_WRAP);if(bytes.length<4||(bytes[0]&255)!=255||(bytes[1]&255)!=216)return false;BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(bytes,0,bytes.length,o);if(o.outWidth<1||o.outHeight<1||o.outWidth>720||o.outHeight>720||!"image/jpeg".equals(o.outMimeType))return false;}return true;}catch(Exception e){return false;}
 }
 static String compress(ContentResolver resolver,Uri uri)throws IOException{
  BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;
  try(InputStream in=resolver.openInputStream(uri)){if(in==null)throw new IOException();BitmapFactory.decodeStream(in,null,bounds);}
  if(bounds.outWidth<1||bounds.outHeight<1||bounds.outWidth>20000||bounds.outHeight>20000||!Arrays.asList("image/jpeg","image/png","image/webp").contains(bounds.outMimeType))throw new IOException("Format gambar tidak sah.");
  BitmapFactory.Options opt=new BitmapFactory.Options();opt.inSampleSize=1;while(Math.max(bounds.outWidth,bounds.outHeight)/opt.inSampleSize>1440)opt.inSampleSize*=2;
  Bitmap original;try(InputStream in=resolver.openInputStream(uri)){if(in==null)throw new IOException();original=BitmapFactory.decodeStream(in,null,opt);}if(original==null)throw new IOException("Gambar tidak dapat dibuka.");
  try{int size=720;for(int n=0;n<8;n++){float scale=Math.min(1f,size/(float)Math.max(original.getWidth(),original.getHeight()));int w=Math.max(1,Math.round(original.getWidth()*scale)),h=Math.max(1,Math.round(original.getHeight()*scale));Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);c.drawColor(Color.WHITE);c.drawBitmap(original,null,new Rect(0,0,w,h),new Paint(Paint.FILTER_BITMAP_FLAG));try{for(int q:new int[]{82,65,48}){ByteArrayOutputStream out=new ByteArrayOutputStream();b.compress(Bitmap.CompressFormat.JPEG,q,out);if(out.size()<=85000)return "data:image/jpeg;base64,"+Base64.encodeToString(out.toByteArray(),Base64.NO_WRAP);}}finally{b.recycle();}size=Math.max(120,(int)(size*.75));}}finally{original.recycle();}throw new IOException("Gambar terlalu besar.");
 }
}
