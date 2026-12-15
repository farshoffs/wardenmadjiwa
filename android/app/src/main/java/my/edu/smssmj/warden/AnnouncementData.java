package my.edu.smssmj.warden;
import org.json.JSONObject;
final class AnnouncementData {
 static final String EMPTY="{\"enabled\":true,\"text\":\"Selamat datang ke SM Sains Sultan Mohamad Jiwa.\",\"speed\":\"normal\"}";
 static boolean valid(String raw){if(raw==null||raw.length()>16000)return false;try{JSONObject d=new JSONObject(raw);Object enabled=d.get("enabled"),text=d.get("text"),speed=d.get("speed");return enabled instanceof Boolean&&text instanceof String&&((String)text).length()<=2000&&speed instanceof String&&("slow".equals(speed)||"normal".equals(speed)||"fast".equals(speed));}catch(Exception e){return false;}}
}
