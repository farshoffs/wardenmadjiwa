package my.edu.smssmj.warden;
import android.app.*;
import android.os.*;
import android.net.Uri;
import android.view.*;
import android.webkit.*;
import android.widget.*;
public class MainActivity extends Activity {
 private WebView web; private String url="";
 private void full(){getWindow().getDecorView().setSystemUiVisibility(5894);}
 @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);full();web=new WebView(this);setContentView(web);web.setBackgroundColor(0xff10251e);web.getSettings().setJavaScriptEnabled(true);web.getSettings().setDomStorageEnabled(true);web.getSettings().setAllowFileAccess(false);web.getSettings().setAllowContentAccess(false);web.getSettings().setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);web.setWebViewClient(new WebViewClient(){@Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return !sameOrigin(r.getUrl());}});url=getPreferences(0).getString("url","");if(url.isEmpty())configure();else web.loadUrl(url);}
 private boolean sameOrigin(Uri u){Uri base=Uri.parse(url);return "https".equalsIgnoreCase(u.getScheme())&&base.getHost()!=null&&base.getHost().equalsIgnoreCase(u.getHost())&&base.getPort()==u.getPort();}
 private void configure(){EditText input=new EditText(this);input.setSingleLine(true);input.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);input.setText(url);AlertDialog d=new AlertDialog.Builder(this).setTitle("URL Dashboard TV").setMessage("Masukkan alamat HTTPS dashboard sekolah. Tekan BACK pada remote untuk menukar URL.").setView(input).setPositiveButton("Simpan",null).setNegativeButton("Batal",(a,b)->{if(url.isEmpty())finish();else full();}).create();d.setOnShowListener(v->{d.getButton(-1).setOnClickListener(w->{String s=input.getText().toString().trim();Uri u=Uri.parse(s);if(!"https".equalsIgnoreCase(u.getScheme())||u.getHost()==null||u.getUserInfo()!=null){input.setError("Gunakan URL HTTPS yang sah");return;}url=s;getPreferences(0).edit().putString("url",s).apply();d.dismiss();web.loadUrl(url);full();});});d.show();input.requestFocus();}
 @Override public void onBackPressed(){configure();}
 @Override public void onWindowFocusChanged(boolean f){super.onWindowFocusChanged(f);if(f)full();}
 @Override protected void onDestroy(){web.destroy();super.onDestroy();}
}
