package iq.home.commander;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.text.InputType;
import android.util.Base64;
import android.widget.EditText;
import android.widget.LinearLayout;
import java.security.KeyStore;
import java.util.HashSet;
import java.util.Set;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import org.json.JSONArray;
import org.json.JSONObject;

/** فحص الراوتر كل ربع ساعة تقريباً بمستخدم للقراءة فقط. */
public class RouterWatch extends JobService {
    private static final int ID = 8;

    static boolean enabled(Context c) { return c.getSystemService(JobScheduler.class).getPendingJob(ID) != null; }

    /** مفتاح بدون بصمة، لأن الفحص يعمل والتطبيق مغلق. */
    private static SecretKey key() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        if (ks.containsAlias("bg")) return (SecretKey) ks.getKey("bg", null);
        KeyGenerator g = KeyGenerator.getInstance("AES", "AndroidKeyStore");
        g.init(new KeyGenParameterSpec.Builder("bg", KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
        return g.generateKey();
    }

    static void setup(MainActivity a) {
        if (enabled(a)) {
            new Sheet(a).setTitle("تنبيهات الراوتر").setMessage("التنبيهات مفعّلة. تريد إيقافها؟")
                .setNegativeButton("إلغاء", null).setPositiveButton("أوقفها", (d, w) -> {
                    a.getSystemService(JobScheduler.class).cancel(ID);
                    a.prefs.edit().remove("v:bg").remove("bg-line").apply();
                    RouterWidget.draw(a);
                }).show();
            return;
        }
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        EditText u = new EditText(a), p = new EditText(a);
        u.setHint("مستخدم للقراءة فقط");
        p.setHint("كلمة المرور");
        p.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        Eye.add(p);
        box.addView(u);
        box.addView(p);
        new Sheet(a).setTitle("تنبيهات الراوتر").setView(box)
            .setMessage("اعمل بالراوتر مستخدماً بمجموعة read. كلمته تُحفظ مشفرة بدون بصمة.")
            .setNegativeButton("إلغاء", null).setPositiveButton("فعّل", (d, w) -> {
                String user = u.getText().toString().trim(), pass = p.getText().toString();
                a.task(() -> {
                    Api api = new Api();
                    api.host = a.api.host; api.https = a.api.https; api.pin = a.api.pin;
                    api.user = user; api.pass = pass;
                    api.call("GET", "system/resource", null);
                    Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
                    c.init(Cipher.ENCRYPT_MODE, key());
                    a.prefs.edit().putString("bg-user", user).putString("v:bg", Base64.encodeToString(c.getIV(), 2)
                        + ":" + Base64.encodeToString(c.doFinal(pass.getBytes("UTF-8")), 2)).apply();
                    a.getSystemService(JobScheduler.class).schedule(new JobInfo.Builder(ID,
                        new ComponentName(a, RouterWatch.class)).setPeriodic(15 * 60 * 1000).setPersisted(true).build());
                    channel(a);
                    check(a.getApplicationContext());
                    return "";
                }, r -> a.message("التنبيهات", "تم التفعيل ✅"));
            }).show();
    }

    private static void channel(Context c) {
        c.getSystemService(NotificationManager.class).createNotificationChannel(
            new NotificationChannel("router", "تنبيهات الراوتر", NotificationManager.IMPORTANCE_HIGH));
    }

    private static void tell(Context c, int id, String title, String text) {
        channel(c);
        c.getSystemService(NotificationManager.class).notify(id, new Notification.Builder(c, "router")
            .setSmallIcon(R.drawable.ic_launcher).setContentTitle(title).setContentText(text)
            .setStyle(new Notification.BigTextStyle().bigText(text)).build());
    }

    private static synchronized void check(Context c) {
        SharedPreferences p = c.getSharedPreferences("MainActivity", 0);
        ConnectivityManager cm = c.getSystemService(ConnectivityManager.class);
        String time = new java.text.SimpleDateFormat("HH:mm", java.util.Locale.US).format(new java.util.Date());
        try {
            // إذا الإنترنت مقطوع قد يحول أندرويد إلى بيانات الموبايل، فنربط الاتصال بالواي فاي
            for (Network n : cm.getAllNetworks()) {
                NetworkCapabilities nc = cm.getNetworkCapabilities(n);
                if (nc != null && nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) cm.bindProcessToNetwork(n);
            }
            Api api = new Api();
            api.host = p.getString("h", "192.168.88.1");
            api.https = p.getString("s", "1").equals("1");
            api.pin = p.getString("pin:" + api.host, "");
            api.user = p.getString("bg-user", "");
            String[] s = p.getString("v:bg", "").split(":");
            Cipher d = Cipher.getInstance("AES/GCM/NoPadding");
            d.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(128, Base64.decode(s[0], 2)));
            api.pass = new String(d.doFinal(Base64.decode(s[1], 2)), "UTF-8");

            // الأجهزة الجديدة
            JSONArray leases = new JSONArray(api.call("GET", "ip/dhcp-server/lease", null));
            Set<String> old = p.getStringSet("bg-known", null), known = new HashSet<>();
            if (old != null) known.addAll(old);
            int online = 0;
            StringBuilder fresh = new StringBuilder();
            for (int i = 0; i < leases.length(); i++) {
                JSONObject o = leases.getJSONObject(i);
                if (o.optString("status").equals("bound")) online++;
                String mac = o.optString("mac-address");
                if (!mac.isEmpty() && known.add(mac)) fresh.append(o.optString("host-name", "جهاز غير معروف")).append("  ").append(mac).append('\n');
            }
            p.edit().putStringSet("bg-known", known).apply();
            if (old != null && fresh.length() > 0) tell(c, 20, "🆕 جهاز جديد على الشبكة", fresh.toString().trim());

            // الإنترنت
            boolean up = false;
            JSONArray ping = new JSONArray(api.call("POST", "ping", "{\"address\":\"1.1.1.1\",\"count\":\"3\"}"));
            for (int i = 0; i < ping.length(); i++) up |= ping.getJSONObject(i).has("time");
            if (up != p.getBoolean("bg-up", true)) tell(c, 21, up ? "✅ الإنترنت رجع" : "⚠️ الإنترنت مقطوع", time);
            p.edit().putBoolean("bg-up", up).apply();

            // الحرارة والتحديث: فشل أحدهما لا يوقف الباقي
            try {
                JSONArray health = new JSONArray(api.call("GET", "system/health", null));
                for (int i = 0; i < health.length(); i++) {
                    JSONObject h = health.getJSONObject(i);
                    if (!h.optString("name").contains("temperature")) continue;
                    boolean hot = h.optDouble("value", 0) >= 70;
                    if (hot && !p.getBoolean("bg-hot", false)) tell(c, 22, "🌡 حرارة الراوتر عالية", h.optString("value") + "°C");
                    p.edit().putBoolean("bg-hot", hot).apply();
                    break;
                }
            } catch (Exception ignored) { }
            try {
                try { api.call("POST", "system/package/update/check-for-updates", "{\"once\":\"\"}"); } catch (Exception ignored) { }
                String r = api.call("GET", "system/package/update", null);
                JSONObject o = r.startsWith("[") ? new JSONArray(r).getJSONObject(0) : new JSONObject(r);
                String now = o.optString("installed-version"), last = o.optString("latest-version");
                if (!last.isEmpty() && !last.equals(now) && !last.equals(p.getString("bg-ver", ""))) {
                    tell(c, 23, "⬆️ إصدار RouterOS: " + last, "ثبّته من التطبيق: يأخذ نسخة احتياطية قبل التنفيذ.");
                    p.edit().putString("bg-ver", last).apply();
                }
            } catch (Exception ignored) { }
            p.edit().putString("bg-line", (up ? "🟢 الإنترنت شغال" : "🔴 الإنترنت مقطوع") + "\n👥 " + online + " متصل • " + time).apply();
        } catch (Exception e) {
            p.edit().putString("bg-line", "⚪ تعذر الوصول للراوتر • " + time).apply();
        } finally {
            cm.bindProcessToNetwork(null);
            RouterWidget.draw(c);
        }
    }

    @Override
    public boolean onStartJob(JobParameters job) {
        new Thread(() -> { check(this); jobFinished(job, false); }).start();
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters job) { return true; }
}
