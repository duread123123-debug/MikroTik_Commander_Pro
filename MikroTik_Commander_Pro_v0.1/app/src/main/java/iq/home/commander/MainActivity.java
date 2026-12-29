package iq.home.commander;
import android.app.*;import android.os.*;import android.content.*;import android.view.*;import android.widget.*;import android.graphics.drawable.GradientDrawable;import org.json.*;import java.net.*;import java.io.*;import java.util.*;

public class MainActivity extends Activity {
 LinearLayout body; String host="",user="",pass=""; boolean home=true; int gen=0;
 static final int BG=0xff0b1220,CARD=0xff18243a,CYAN=0xff48d5df,BTN=0xff146c81,GRAY=0xff9aacc3,WARN=0xffffc857;
 // العنوان، المسار، الشرح، نصيحة المهندس
 static final String[][] PAGES={
 {"📊 حالة الراوتر","system/resource","المعالج والذاكرة ومدة التشغيل.","إذا المعالج فوق 80% باستمرار، راجع تحديد السرعة وقواعد Firewall."},
 {"📱 الأجهزة المتصلة","ip/dhcp-server/lease","كل جهاز أخذ عنواناً من الراوتر. اضغط على الجهاز للتحكم.","جهاز ما تعرفه؟ احجبه وغيّر رمز الواي فاي."},
 {"📶 الواي فاي","interface/wifi","واجهات البث لكل تردد.","5GHz أسرع، و2.4GHz أبعد مدى. استعمل WPA2/WPA3."},
 {"🔌 المنافذ","interface","المنافذ الفعلية والافتراضية. running يعني متصل.","لا تعطّل المنفذ أو الواجهة المتصل من خلالها."},
 {"🌍 عناوين IP","ip/address","عنوان الراوتر على كل شبكة.","عنوان LAN عادة 192.168.88.1."},
 {"🧭 DNS","ip/dns","يحول أسماء المواقع إلى عناوين.","1.1.1.1 و 8.8.8.8 خيار جيد."},
 {"🔥 Firewall","ip/firewall/filter","input يحمي الراوتر، و forward يتحكم بمرور الأجهزة. الترتيب مهم.","لا تحذف قاعدة ما تفهمها، فقد تكشف الراوتر للإنترنت."},
 {"🔁 NAT","ip/firewall/nat","masquerade يعطي أجهزتك الإنترنت، و dstnat يفتح منفذاً من الخارج.","كل منفذ مفتوح خطر. افتحه للضرورة فقط."},
 {"🔐 الخدمات","ip/service","طرق الدخول لإدارة الراوتر.","عطّل telnet و ftp. لا تعطّل www لأن التطبيق يعتمد عليها."},
 {"🐢 حدود السرعة","queue/simple","تحديد سرعة لكل جهاز.","الحد قد لا يعمل مع FastTrack."},
 {"💾 الملفات والنسخ","file","ملفات الراوتر ومنها النسخ الاحتياطية.","انسخ النسخة الاحتياطية خارج الراوتر أيضاً."},
 {"📜 السجل","log","أحداث الراوتر.","تكرار login failure يعني أحداً يحاول الدخول."}};
 // الزر، الأمر، الحقول، الشرح
 static final String[][] TASKS={
 {"تغيير اسم ورمز الواي فاي","/interface wifi set [find where !master-interface] configuration.ssid=\"%1$s\" security.passphrase=\"%2$s\"","اسم الشبكة,الرمز (8 أحرف أو أكثر)","ستنفصل أجهزتك وتعيد الاتصال بالرمز الجديد."},
 {"DNS سريع","/ip dns set servers=1.1.1.1,8.8.8.8 allow-remote-requests=yes","","يضبط الراوتر على Cloudflare و Google."},
 {"حجب موقع","/ip dns static add name=\"%1$s\" type=NXDOMAIN match-subdomain=yes","الموقع مثل example.com","لا يمنع من يستعمل VPN أو DNS خاص."},
 {"تحديد سرعة جهاز","/queue simple add name=\"limit-%1$s\" target=%1$s/32 max-limit=%2$s/%3$s","IP الجهاز,الرفع مثل 5M,التنزيل مثل 20M","ثبّت عنوان الجهاز أولاً."},
 {"تشغيل NAS (Wake-on-LAN)","/tool wol mac=%1$s interface=bridge","MAC الجهاز","يجب تفعيل WOL على الـ NAS."},
 {"نسخة احتياطية","/system backup save name=manual","","تُحفظ داخل الراوتر."},
 {"إعادة تشغيل","/system reboot","","ينقطع الإنترنت دقيقة أو دقيقتين."}};
 static final String[][] LESSONS={{"الشبكة ببساطة","الإنترنت يدخل من منفذ WAN، والراوتر يوزعه على أجهزتك (LAN)."},{"DHCP","يعطي كل جهاز عنواناً تلقائياً."},{"DNS","دفتر أسماء: يحول google.com إلى عنوان رقمي."},{"NAT","كل أجهزتك تطلع للإنترنت بعنوان واحد."},{"Firewall","حارس الشبكة. القواعد تُقرأ من الأعلى للأسفل."},{"CGNAT","المزود يشارك العنوان العام، فلا يعمل فتح المنافذ."},{"VPN (WireGuard)","نفق مشفر للوصول إلى بيتك من الخارج."}};
 static final String[][] NAMES={{"host-name","الجهاز"},{"address","العنوان"},{"mac-address","MAC"},{"status","الحالة"},{"type","النوع"},{"running","متصل"},{"disabled","معطّل"},{"chain","السلسلة"},{"action","الإجراء"},{"protocol","البروتوكول"},{"dst-port","المنفذ"},{"src-mac-address","MAC المصدر"},{"port","المنفذ"},{"configuration.ssid","اسم الشبكة"},{"interface","الواجهة"},{"servers","الخوادم"},{"cpu-load","المعالج %"},{"free-memory","الذاكرة الفارغة (بايت)"},{"total-memory","كل الذاكرة (بايت)"},{"uptime","مدة التشغيل"},{"version","الإصدار"},{"board-name","الطراز"},{"target","الهدف"},{"max-limit","الحد"},{"size","الحجم"},{"time","الوقت"},{"message","الحدث"},{"comment","ملاحظة"}};

 public void onCreate(Bundle b){super.onCreate(b);SharedPreferences p=getPreferences(0);host=p.getString("h","192.168.88.1");user=p.getString("u","");home();}
 public void onBackPressed(){if(home)super.onBackPressed();else home();}
 void screen(String title){gen++;home=false;ScrollView s=new ScrollView(this);s.setBackgroundColor(BG);body=new LinearLayout(this);body.setOrientation(1);body.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);body.setPadding(30,40,30,60);s.addView(body);setContentView(s);text(title,23,CYAN);}
 TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setPadding(12,10,12,10);body.addView(t);return t;}
 TextView card(String s,int color){TextView t=text(s,15,color);GradientDrawable d=new GradientDrawable();d.setColor(CARD);d.setCornerRadius(28);t.setBackground(d);t.setPadding(30,24,30,24);((LinearLayout.LayoutParams)t.getLayoutParams()).setMargins(0,10,0,10);return t;}
 void button(String s,Runnable r){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextColor(-1);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(BTN));b.setOnClickListener(v->r.run());body.addView(b);}
 EditText input(String hint,String value){EditText e=new EditText(this);e.setSingleLine(true);e.setHint(hint);e.setText(value);e.setTextColor(-1);e.setHintTextColor(GRAY);body.addView(e);return e;}
 boolean ready(){if(!user.isEmpty()&&!pass.isEmpty())return true;Toast.makeText(this,"سجّل الدخول أولاً",0).show();return false;}

 void home(){ button("📋 أدوات الراوتر (24 أداة)", () -> ToolsHelper.openDrawer(this, new ToolsHelper.QueryCallback() { public void runQuery(String p, String l) { query(p, l); } public void showMessage(String m) { show(m); } }));screen("◈ MikroTik Commander Pro");home=true;
  EditText h=input("IP الراوتر",host),u=input("اسم المستخدم",user),p=input("كلمة المرور",pass);p.setInputType(129);
  button("دخول وفحص الاتصال",()->{host=h.getText().toString().trim();user=u.getText().toString().trim();pass=p.getText().toString();getPreferences(0).edit().putString("h",host).putString("u",user).apply();if(ready())request("GET","system/resource",null,r->message("✅ متصل",new JSONObject(r).optString("board-name")));});
  button("👷 المهندس: افحص شبكتي",()->{if(ready())engineer();});
  text("المراقبة والإعدادات",19,CYAN);for(String[] g:PAGES)button(g[0],()->{if(ready())page(g);});
  text("التحكم",19,CYAN);button("⚙️ مهام جاهزة",this::tasks);button("⌨️ الطرفية: كل أوامر RouterOS",this::terminal);
  button("🎓 تعلّم",()->{screen("🎓 تعلّم");for(String[] l:LESSONS)card(l[0]+"\n"+l[1],-1);});}

 interface Done{void run(String r)throws Exception;}
 String call(String method,String path,String json)throws Exception{HttpURLConnection c=(HttpURLConnection)new URL("http://"+host+"/rest/"+path).openConnection();c.setConnectTimeout(5000);c.setReadTimeout(20000);c.setRequestMethod(method);c.setRequestProperty("Authorization","Basic "+android.util.Base64.encodeToString((user+":"+pass).getBytes("UTF-8"),2));
  if(json!=null){c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json");try(OutputStream o=c.getOutputStream()){o.write(json.getBytes("UTF-8"));}}
  try{int code=c.getResponseCode();InputStream in=code<300?c.getInputStream():c.getErrorStream();String r="";if(in!=null)try(Scanner s=new Scanner(in,"UTF-8").useDelimiter("\\A")){if(s.hasNext())r=s.next();}if(code>=300)throw new IOException("HTTP "+code+" "+r);return r;}finally{c.disconnect();}}
 void request(String method,String path,String json,Done done){int g=gen;Toast.makeText(this,"جارٍ التنفيذ...",0).show();new Thread(()->{try{String r=call(method,path,json);runOnUiThread(()->{if(g!=gen)return;try{done.run(r);}catch(Exception e){message("خطأ",e.getMessage());}});}catch(Exception e){runOnUiThread(()->message("تعذر التنفيذ",e.getMessage()+"\n\n401: الاسم أو الرمز خطأ.\nلا استجابة: تأكد أنك على واي فاي الراوتر وأن خدمة www مفعّلة."));}}).start();}
 void message(String t,String m){if(!isFinishing())new AlertDialog.Builder(this).setTitle(t).setMessage(m).setPositiveButton("تم",null).show();}
 // كل تغيير: تأكيد ثم نسخة احتياطية ثم تنفيذ
 void change(String what,String method,String path,String json,Done done){new AlertDialog.Builder(this).setTitle("تأكيد التغيير").setMessage(what+"\n\nتُحفظ نسخة احتياطية (app-auto) أولاً.").setNegativeButton("إلغاء",null).setPositiveButton("نفّذ",(d,w)->request("POST","system/backup/save","{\"name\":\"app-auto\"}",x->request(method,path,json,done))).show();}
 void command(String cmd){try{change(cmd,"POST","execute",new JSONObject().put("script",cmd).put("as-string","true").toString(),r->{String out=r.startsWith("{")?new JSONObject(r).optString("ret"):r;message("النتيجة",out.isEmpty()?"تم ✅":out);});}catch(JSONException e){message("خطأ",e.getMessage());}}

 void page(String[] g){screen(g[0]);card("💡 "+g[2],-1);card("👷 "+g[3],WARN);button("🔄 تحديث",()->page(g));
  request("GET",g[1],null,r->{JSONArray a=r.startsWith("[")?new JSONArray(r):new JSONArray().put(new JSONObject(r));if(a.length()==0)card("لا توجد عناصر",GRAY);boolean log=g[1].equals("log");
   for(int i=0;i<Math.min(a.length(),100);i++){JSONObject o=a.getJSONObject(log?a.length()-1-i:i);StringBuilder s=new StringBuilder("▪ "+o.optString("name",o.optString("host-name",g[0])));
    for(String[] n:NAMES)if(o.has(n[0])){String v=o.optString(n[0]);s.append("\n").append(n[1]).append(": ").append(v.equals("true")?"نعم":v.equals("false")?"لا":v);}
    TextView t=card(s.toString(),o.optString("disabled").equals("true")?GRAY:-1);if(o.has(".id"))t.setOnClickListener(v->item(g,o));}});}
 void item(String[] g,JSONObject o){String path=g[1],id=o.optString(".id"),mac=o.optString("mac-address");List<String> l=new ArrayList<>();
  if(o.has("disabled")&&!path.equals("ip/dhcp-server/lease"))l.add(o.optString("disabled").equals("true")?"تفعيل":"تعطيل");
  if(path.equals("ip/dhcp-server/lease")){l.add("حجب الإنترنت");l.add("رفع الحجب");l.add("تثبيت العنوان");}
  if(l.isEmpty())return;
  new AlertDialog.Builder(this).setItems(l.toArray(new String[0]),(d,w)->{String a=l.get(w);Done ok=r->{message("تم ✅",a);page(g);};
   if(a.equals("تفعيل")||a.equals("تعطيل"))change(a+" هذا العنصر","PATCH",path+"/"+id,"{\"disabled\":\""+a.equals("تعطيل")+"\"}",ok);
   else if(a.equals("تثبيت العنوان"))change(a,"POST",path+"/make-static","{\".id\":\""+id+"\"}",ok);
   else if(a.equals("حجب الإنترنت"))command("/ip firewall filter add chain=forward src-mac-address="+mac+" action=drop comment=\"app-"+mac+"\"; /ip firewall filter move [find comment=\"app-"+mac+"\"] 0");
   else command("/ip firewall filter remove [find comment=\"app-"+mac+"\"]");}).show();}

 void tasks(){screen("⚙️ مهام جاهزة");for(String[] t:TASKS)button(t[0],()->{screen(t[0]);card("👷 "+t[3],WARN);List<EditText> f=new ArrayList<>();if(!t[2].isEmpty())for(String n:t[2].split(","))f.add(input(n,""));
   button("تنفيذ",()->{if(!ready())return;Object[] v=new Object[f.size()];for(int i=0;i<v.length;i++){String x=f.get(i).getText().toString().trim();if(x.isEmpty()||x.matches("(?s).*[\"\\\\$\\[\\];{}].*")){message("خطأ","املأ كل الحقول بدون الرموز \" \\ $ [ ] ; { }");return;}v[i]=x;}command(String.format(Locale.US,t[1],v));});});}
 void terminal(){screen("⌨️ الطرفية");card("👷 أي ميزة غير موجودة بالأزرار تنفذها من هنا. لا تلصق أمراً ما تفهمه.",WARN);EditText c=input("/ip address print","");c.setTextDirection(View.TEXT_DIRECTION_LTR);button("تنفيذ",()->{String s=c.getText().toString().trim();if(ready()&&!s.isEmpty())command(s);});}

 void engineer(){screen("👷 تقرير المهندس");TextView wait=card("جارٍ الفحص...",GRAY);
  request("GET","system/resource",null,a->request("GET","ip/service",null,b->request("GET","file",null,c->{body.removeView(wait);JSONObject s=new JSONObject(a);
   int cpu=s.optInt("cpu-load");card(cpu<80?"✅ المعالج مرتاح: "+cpu+"%":"⚠️ المعالج مضغوط: "+cpu+"%",-1);
   JSONArray v=new JSONArray(b);for(int i=0;i<v.length();i++){JSONObject o=v.getJSONObject(i);String n=o.optString("name");if((n.equals("telnet")||n.equals("ftp"))&&!o.optString("disabled").equals("true")){card("⚠️ خدمة "+n+" شغالة وغير مشفرة. اضغط الزر لإطفائها.",WARN);button("إطفاء "+n,()->command("/ip service disable "+n));}}
   if(!c.contains(".backup")){card("⚠️ ماكو نسخة احتياطية.",WARN);button("إنشاء نسخة",()->command("/system backup save name=manual"));}else card("✅ توجد نسخة احتياطية",-1);
   card("هذا فحص أساسي، وليس تدقيقاً أمنياً كاملاً.",GRAY);})));}
}
