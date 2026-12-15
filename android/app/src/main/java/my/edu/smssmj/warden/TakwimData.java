package my.edu.smssmj.warden;
import org.json.*;
import java.util.*;
import java.text.*;
final class TakwimData {
 static final String EMPTY="{\"zone\":\"KDH02\",\"prayerTime\":[]}";
 static final String[] KEYS={"fajr","syuruk","dhuhr","asr","maghrib","isha"};
 static JSONObject parse(String raw,boolean allowEmpty)throws Exception{
  if(raw==null||raw.length()>1800000)throw new IllegalArgumentException();
  JSONObject d=new JSONObject(raw);if(!"KDH02".equals(d.getString("zone")))throw new IllegalArgumentException();
  JSONArray a=d.getJSONArray("prayerTime");if(a.length()>3660||(!allowEmpty&&a.length()==0))throw new IllegalArgumentException();
  TreeMap<String,JSONObject> rows=new TreeMap<>();SimpleDateFormat f=new SimpleDateFormat("yyyy-MM-dd",Locale.ROOT);f.setLenient(false);f.setTimeZone(TimeZone.getTimeZone("UTC"));
  for(int i=0;i<a.length();i++){
   JSONObject x=a.getJSONObject(i),o=new JSONObject();String day=x.getString("date"),h=x.getString("hijri");
   if(!day.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")||Integer.parseInt(day.substring(0,4))<1900||Integer.parseInt(day.substring(0,4))>2199||!f.format(f.parse(day)).equals(day)||rows.containsKey(day))throw new IllegalArgumentException();
   if(!h.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}"))throw new IllegalArgumentException();
   int y=Integer.parseInt(h.substring(0,4)),m=Integer.parseInt(h.substring(5,7)),n=Integer.parseInt(h.substring(8,10));if(y<1200||y>1600||m<1||m>12||n<1||n>30)throw new IllegalArgumentException();
   o.put("date",day).put("hijri",h);String prev="";
   for(String key:KEYS){Object value=x.get(key);if(!(value instanceof String))throw new IllegalArgumentException();String v=(String)value;if(!v.matches("(?:[01][0-9]|2[0-3]):[0-5][0-9](?::[0-5][0-9])?"))throw new IllegalArgumentException();v=v.substring(0,5);if(!prev.isEmpty()&&v.compareTo(prev)<=0)throw new IllegalArgumentException();o.put(key,v);prev=v;}
   rows.put(day,o);
  }
  return pack(rows);
 }
 private static JSONObject pack(TreeMap<String,JSONObject> rows)throws JSONException{JSONArray a=new JSONArray();for(JSONObject row:rows.values())a.put(row);return new JSONObject().put("zone","KDH02").put("prayerTime",a);}
 static String merge(String old,String incoming)throws Exception{TreeMap<String,JSONObject> rows=new TreeMap<>();for(JSONArray a:new JSONArray[]{parse(old,true).getJSONArray("prayerTime"),parse(incoming,false).getJSONArray("prayerTime")})for(int i=0;i<a.length();i++){JSONObject row=a.getJSONObject(i);rows.put(row.getString("date"),row);}if(rows.size()>3660)throw new IllegalArgumentException();return pack(rows).toString();}
 static boolean valid(String raw){try{parse(raw,false);return true;}catch(Exception e){return false;}}
 static String day(String raw,String date){try{JSONArray a=new JSONObject(raw).getJSONArray("prayerTime");for(int i=0;i<a.length();i++){JSONObject row=a.getJSONObject(i);if(date.equals(row.optString("date")))return row.toString();}}catch(Exception ignored){}return "null";}
}
