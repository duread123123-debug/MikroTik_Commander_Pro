package iq.home.commander;

import com.jcraft.jsch.ChannelShell;
import com.jcraft.jsch.HostKey;
import com.jcraft.jsch.HostKeyRepository;
import com.jcraft.jsch.JSch;
import com.jcraft.jsch.Session;
import com.jcraft.jsch.UserInfo;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.MessageDigest;

/** الوضع الآمن يحتاج جلسة مفتوحة، لذلك نستعمل SSH ونرسل Ctrl+X. */
final class SafeMode {
    private static Session session;
    private static ChannelShell channel;
    private static InputStream in;
    private static OutputStream out;
    private static String host = "";
    private volatile String seen;
    private final MainActivity a;
    SafeMode(MainActivity a) { this.a = a; }

    static boolean active() { return channel != null && channel.isConnected() && session.isConnected(); }

    void screen() {
        a.screen("🛟 الوضع الآمن", "إذا انقطع اتصالك قبل الحفظ، الراوتر يرجع التغييرات تلقائياً");
        if (active()) {
            a.card("✅ الوضع الآمن مفعل على " + host, MainActivity.OK, null);
            a.button("💾 خروج وحفظ التغييرات", a.color(2), () -> confirm("تصبح كل التغييرات دائمة.", () -> leave(true)));
            a.button("↩️ خروج والتراجع عن التغييرات", MainActivity.DANGER, () -> confirm("تُلغى كل التغييرات التي تمت منذ دخول الوضع الآمن.", () -> leave(false)));
        } else {
            a.button("🛟 دخول الوضع الآمن", a.color(2), () -> confirm("يفتح جلسة SSH. أي تغيير بعدها يُلغى إذا انقطع الاتصال قبل الحفظ.", this::enter));
        }
        a.card("1. ادخل الوضع الآمن.\n2. نفذ تغييراتك على خطوات صغيرة (الراوتر يتذكر 100 تغيير).\n3. تأكد أن كل شيء يعمل ثم اضغط حفظ.\n\nيحتاج خدمة SSH مفعلة على المنفذ 22 ومستخدماً له صلاحية ssh. إغلاق التطبيق أو انقطاع الشبكة يعني التراجع.", a.color(3), null);
    }

    private void confirm(String why, Runnable yes) {
        new android.app.AlertDialog.Builder(a).setTitle("تحذير").setMessage(why)
            .setNegativeButton("إلغاء", null).setPositiveButton("متابعة", (d, w) -> yes.run()).show();
    }

    private void enter() {
        String ip = a.api.host.split(":")[0];
        String pin = a.prefs.getString("rkey:" + ip, "");
        seen = null;
        a.task(() -> {
            open(ip, pin);
            return "";
        }, r -> { a.message("الوضع الآمن", "تم الدخول ✅\nلا تنس الحفظ بعد التأكد."); a.refresh(); }, error -> {
            close();
            if (seen == null) { a.message("تعذر الدخول", "تأكد أن SSH مفعل وأن المستخدم له صلاحية ssh.\n\n" + error); return; }
            String fp = seen;
            new android.app.AlertDialog.Builder(a).setTitle("مفتاح SSH للراوتر")
                .setMessage((pin.isEmpty() ? "أول اتصال. تأكد أنك على شبكتك." : "⚠️ المفتاح تغير! لا توافق إلا إذا كنت أنت من غيره.") + "\n\n" + fp)
                .setNegativeButton("رفض", null)
                .setPositiveButton("أثق به", (d, w) -> { a.prefs.edit().putString("rkey:" + ip, fp).apply(); enter(); }).show();
        });
    }

    private void open(String ip, String pin) throws Exception {
        close();
        JSch jsch = new JSch();
        jsch.setHostKeyRepository(new HostKeyRepository() {
            public int check(String h, byte[] key) {
                try {
                    StringBuilder f = new StringBuilder();
                    for (byte b : MessageDigest.getInstance("SHA-256").digest(key)) f.append(String.format("%02X", b));
                    if (f.toString().equals(pin)) return OK;
                    seen = f.toString();
                } catch (java.security.NoSuchAlgorithmException e) { seen = null; }
                return NOT_INCLUDED;
            }
            public void add(HostKey k, UserInfo u) { }
            public void remove(String h, String type) { }
            public void remove(String h, String type, byte[] key) { }
            public String getKnownHostsRepositoryID() { return "app"; }
            public HostKey[] getHostKey() { return new HostKey[0]; }
            public HostKey[] getHostKey(String h, String type) { return new HostKey[0]; }
        });
        // +ct تلغي الألوان وفحص نوع الطرفية
        session = jsch.getSession(a.api.user + "+ct", ip, 22);
        session.setPassword(a.api.pass);
        session.setConfig("StrictHostKeyChecking", "yes");
        session.setConfig("PreferredAuthentications", "password,keyboard-interactive");
        session.setServerAliveInterval(15000);
        session.connect(8000);
        channel = (ChannelShell) session.openChannel("shell");
        channel.setPtyType("vt100", 200, 50, 0, 0);
        in = channel.getInputStream();
        out = channel.getOutputStream();
        channel.connect(8000);
        read("] >");
        send(24);
        String r = read("<SAFE>", "[u/r");
        if (r.contains("[u/r")) throw new Exception("الوضع الآمن مستعمل من جلسة أخرى. أغلقها أولاً.");
        host = ip;
    }

    private static void send(int key) throws Exception { out.write(key); out.flush(); }

    private static String read(String... wanted) throws Exception {
        StringBuilder s = new StringBuilder();
        byte[] buf = new byte[1024];
        long end = System.currentTimeMillis() + 8000;
        while (System.currentTimeMillis() < end) {
            while (in.available() > 0) {
                int n = in.read(buf);
                if (n > 0) s.append(new String(buf, 0, n, "UTF-8"));
            }
            String clean = s.toString().replaceAll("\\u001B\\[[0-9;?]*[A-Za-z]", "");
            for (String w : wanted) if (clean.contains(w)) return clean;
            Thread.sleep(100);
        }
        throw new Exception("لم يرد الراوتر بالمتوقع");
    }

    private void leave(boolean keep) {
        a.task(() -> {
            if (!active()) return "انقطعت الجلسة، فالراوتر تراجع عن التغييرات.";
            try {
                if (keep) {
                    send(24);
                    read("Releasing");
                    return "تم حفظ التغييرات ✅";
                }
                send(4);
                Thread.sleep(1500);
                return "تم الخروج والتراجع عن التغييرات ↩️";
            } finally {
                close();
            }
        }, r -> { a.message("الوضع الآمن", r); a.refresh(); });
    }

    private static void close() {
        if (channel != null) channel.disconnect();
        if (session != null) session.disconnect();
        channel = null;
        session = null;
    }
}
