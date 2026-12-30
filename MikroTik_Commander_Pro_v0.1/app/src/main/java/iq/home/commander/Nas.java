package iq.home.commander;

import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import com.jcraft.jsch.ChannelExec;
import com.jcraft.jsch.HostKey;
import com.jcraft.jsch.HostKeyRepository;
import com.jcraft.jsch.JSch;
import com.jcraft.jsch.Session;
import com.jcraft.jsch.UserInfo;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.security.KeyStore;
import java.security.MessageDigest;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** أدوات NAS من نوع ASUSTOR (مثل AS5404T): إيقاظ، فحص خدمات، وأوامر عبر SSH. */
final class Nas {
    private final MainActivity a;
    private String password = "";
    private volatile String unknownKey;

    Nas(MainActivity a) { this.a = a; }

    private String pref(String k, String d) { return a.prefs.getString("nas-" + k, d); }
    private void save(String k, String v) { a.prefs.edit().putString("nas-" + k, v).apply(); }

    /** كلمة مرور SSH: المكتوبة الآن، وإلا المحفوظة المشفرة. */
    private String pw() {
        if (!password.isEmpty()) return password;
        String[] p = pref("secret", "").split(":");
        if (p.length != 2) return "";
        try {
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, secretKey(), new GCMParameterSpec(128, Base64.decode(p[0], Base64.NO_WRAP)));
            password = new String(c.doFinal(Base64.decode(p[1], Base64.NO_WRAP)), "UTF-8");
        } catch (Exception e) {
            a.prefs.edit().remove("nas-secret").apply();
        }
        return password;
    }

    /** تُحفظ مشفرة بمفتاح داخل Android Keystore. النص الفارغ يمسحها. */
    private void store(String secret) {
        if (secret.isEmpty()) { a.prefs.edit().remove("nas-secret").apply(); return; }
        try {
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.ENCRYPT_MODE, secretKey());
            save("secret", Base64.encodeToString(c.getIV(), Base64.NO_WRAP) + ":"
                + Base64.encodeToString(c.doFinal(secret.getBytes("UTF-8")), Base64.NO_WRAP));
        } catch (Exception e) {
            a.message("تعذر حفظ كلمة المرور", String.valueOf(e.getMessage()));
        }
    }

    private SecretKey secretKey() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        if (ks.containsAlias("nas-auto")) return (SecretKey) ks.getKey("nas-auto", null);
        KeyGenerator g = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        g.init(new KeyGenParameterSpec.Builder("nas-auto", KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
        return g.generateKey();
    }

    // الاسم، المنفذ
    private static final String[][] SERVICES = {{"واجهة ADM", "8443"}, {"مشاركة الملفات SMB", "445"}, {"SSH", "22"}, {"FTP", "21"}, {"NFS", "2049"}, {"Rsync", "873"}, {"WebDAV", "9800"}, {"خادم الويب", "80"}, {"iSCSI", "3260"}, {"Plex", "32400"}, {"Jellyfin", "8096"}};

    // العنوان، الأمر، الشرح
    private static final String[][] CHECKS = {
        {"📋 نظرة عامة", "uname -a; echo; uptime; echo; free", "إصدار النظام ومدة التشغيل والحمل والذاكرة."},
        {"💽 المساحة", "df -h", "المساحة المستعملة والفارغة. مجلداتك عادة في /volume1."},
        {"🧱 حالة RAID", "cat /proc/mdstat", "[UU] يعني الأقراص سليمة. وجود _ يعني قرصاً ناقصاً."},
        {"🌡 الحرارة", "for f in /sys/class/hwmon/hwmon*/temp*_input; do [ -r \"$f\" ] && echo \"$(cat ${f%/*}/name 2>/dev/null) $(($(cat $f)/1000)) C\"; done", "حرارة المعالج والحساسات المتوفرة."},
        {"🩺 صحة الأقراص SMART", "for d in /dev/sd? /dev/nvme?n1; do [ -e $d ] && { echo \"== $d\"; smartctl -H $d; }; done", "PASSED جيد. غير ذلك انسخ بياناتك وبدّل القرص."},
        {"📁 حجم المجلدات (بطيء)", "du -sh /volume1/* 2>/dev/null", "أي مجلد يأخذ أكبر مساحة."},
        {"📈 العمليات", "top -b -n 1 | head -n 25", "ما الذي يستهلك المعالج والذاكرة."},
        {"🐳 حاويات Docker", "docker ps -a", "الحاويات وحالتها. يحتاج تنصيب Docker من App Central."},
        {"🌐 المنافذ المفتوحة", "netstat -tln", "الخدمات التي تستقبل اتصالات."},
        {"📜 رسائل النظام", "dmesg | tail -n 40", "أخطاء الأقراص والعتاد تظهر هنا."}};

    /** هل حقول الاتصال مفتوحة للتعديل. */
    private boolean editing;

    void screen() {
        a.screen("🗄 NAS ASUSTOR", "إدارة AS5404T من الموبايل");
        boolean ready = !editing && !pref("ip", "").isEmpty() && !pw().isEmpty();
        Runnable keep = ready ? () -> { } : connection();
        if (ready)
            a.card("⚙ إعدادات الاتصال\n" + pref("user", "root") + " @ " + pref("ip", "") + " — اضغط للتعديل", a.color(3),
                () -> { editing = true; a.refresh(); });

        section("الطاقة");
        a.tiles("⚡ إيقاظ", () -> { keep.run(); wakeChoice(); },
            "🔁 إعادة تشغيل", () -> { keep.run(); power("إعادة تشغيل", "reboot"); });
        a.button("إطفاء NAS", MainActivity.DANGER, () -> { keep.run(); power("إطفاء", "poweroff"); });

        section("المراقبة");
        java.util.List<String> names = new java.util.ArrayList<>();
        java.util.List<Runnable> runs = new java.util.ArrayList<>();
        names.add("📊 لوحة حية");
        runs.add(() -> { keep.run(); a.open(this::dashboard); });
        for (String[] c : CHECKS) {
            // حاويات Docker لها شاشتها بقسم الأدوات
            if (c[1].startsWith("docker")) continue;
            names.add(c[0]);
            runs.add(() -> { keep.run(); run(c[1], c[0], r -> a.message(c[0], c[2] + "\n\n" + r)); });
        }
        for (int i = 0; i + 1 < names.size(); i += 2) a.tiles(names.get(i), runs.get(i), names.get(i + 1), runs.get(i + 1));

        section("الأدوات");
        a.tiles("📁 الملفات", () -> { keep.run(); a.open(a.files::screen); }, "🐳 Docker", () -> { keep.run(); a.open(this::docker); });
        a.tiles("📡 فحص الخدمات", () -> { keep.run(); scan(pref("ip", "")); }, "🖥 فتح ADM", () -> { keep.run(); adm(); });
        a.button(Watch.enabled(a) ? "🔔 تنبيه توقف NAS: مفعّل" : "🔕 تنبيه توقف NAS: مطفأ", a.color(4), () -> {
            keep.run();
            if (!validIp(pref("ip", ""))) return;
            Watch.toggle(a);
            a.refresh();
        });

        section("أمر خاص");
        EditText cmd = a.field("مثال: ls /volume1", "");
        cmd.setTextDirection(View.TEXT_DIRECTION_LTR);
        noAutofill(cmd);
        a.button("تنفيذ الأمر", a.color(2), () -> {
            keep.run();
            String s = text(cmd);
            if (!s.isEmpty()) confirm("تنفيذ على NAS:\n" + s, () -> ssh(s, "النتيجة"));
        });
    }

    /** حقول الاتصال، كل حقل بعنوانه. ترجع دالة تحفظ المكتوب. */
    private Runnable connection() {
        section("الاتصال");
        EditText ip = input("عنوان NAS (IP)", "192.168.0.81", pref("ip", "192.168.0.81"));
        EditText user = input("اسم المستخدم", "admin أو root", pref("user", "root"));
        EditText pass = input("كلمة المرور (نفس كلمة مرور ADM)", "اكتب كلمة المرور", pw());
        pass.setInputType(129);
        Eye.add(pass);
        EditText port = input("منفذ SSH", "22", pref("port", "22").matches("\\d+") ? pref("port", "22") : "22");
        port.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        EditText mac = input("عنوان MAC (للإيقاظ فقط)", "AA:BB:CC:DD:EE:FF", pref("mac", ""));

        android.widget.CheckBox remember = new android.widget.CheckBox(a);
        remember.setText("تذكر كلمة المرور على هذا الموبايل");
        remember.setTextColor(a.color(3));
        remember.setChecked(!"0".equals(pref("remember", "1")));
        a.body.addView(remember);
        Runnable keep = () -> {
            save("ip", text(ip)); save("mac", text(mac)); save("user", text(user)); save("port", text(port));
            password = pass.getText().toString();
            save("remember", remember.isChecked() ? "1" : "0");
            store(remember.isChecked() ? password : "");
        };
        // إلغاء العلامة يمسح المحفوظة فوراً
        remember.setOnClickListener(v -> keep.run());

        a.button("حفظ واختبار الاتصال", a.color(2), () -> {
            keep.run();
            run("uptime", "اختبار الاتصال", r -> {
                editing = false;
                a.refresh();
                a.message("✅ الاتصال ناجح", r);
            });
        });
        if (a.logged) {
            a.tiles("🔎 جلب MAC", () -> { keep.run(); findMac(text(ip)); }, "📌 تثبيت العنوان", () -> {
                keep.run();
                if (validMac(text(mac))) a.execute("/ip dhcp-server lease make-static [find where mac-address=" + text(mac).toUpperCase() + " dynamic=yes]", false);
            });
        }
        return keep;
    }

    private void section(String title) {
        a.text(title, 18, a.color(2)).setPadding(a.dp(4), a.dp(18), a.dp(4), a.dp(6));
    }

    private EditText input(String label, String hint, String value) {
        a.text(label, 13, a.color(4));
        EditText e = a.field(hint, value);
        e.setTextDirection(View.TEXT_DIRECTION_LTR);
        noAutofill(e);
        return e;
    }

    /** التعبئة التلقائية كانت تكتب بيانات خاطئة بالحقول. */
    private static void noAutofill(EditText e) {
        e.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
    }

    private void wakeChoice() {
        String mac = pref("mac", "");
        if (!a.logged) { wake(mac, pref("ip", "")); return; }
        new Sheet(a).setTitle("إيقاظ NAS").setItems(new String[]{"من الموبايل (Wake-on-LAN)", "عن طريق الراوتر"}, (d, w) -> {
            if (w == 0) wake(mac, pref("ip", ""));
            else if (validMac(mac)) a.execute("/tool wol mac=" + mac + " interface=bridge", false);
        }).show();
    }

    /** المستخدم غير root يحتاج sudo للإطفاء وإعادة التشغيل. */
    private void power(String what, String command) {
        String full = pref("user", "root").equals("root") ? "sync; " + command : "sudo -S -p '' sh -c 'sync; " + command + "'";
        confirm(what + " NAS؟ تأكد أنه لا يوجد نسخ ملفات جارٍ.", () -> ssh(full, what));
    }

    private void adm() {
        String ip = pref("ip", "");
        new Sheet(a).setTitle("فتح ADM").setItems(new String[]{"HTTPS (مشفر)", "HTTP"}, (d, w) -> {
            if (w == 0) browse("https://", ip, ":8443/portal/");
            else browse("http://", ip, ":8443");
        }).show();
    }

    private void dashboard() {
        a.screen("📊 لوحة NAS", "تتحدث كل 10 ثوانٍ");
        TextView card = a.card("جارٍ القراءة...", a.color(3), null);
        card.setTextDirection(View.TEXT_DIRECTION_LTR);
        poll(a.gen, card);
    }

    private void poll(int g, TextView card) {
        if (g != a.gen || a.isDestroyed()) return;
        // التطبيق بالخلفية: لا نطلب شيئاً
        if (a.getWindow().getDecorView().getWindowVisibility() != android.view.View.VISIBLE) {
            card.postDelayed(() -> poll(g, card), 2000);
            return;
        }
        run("echo '== TEMP'; " + CHECKS[3][1] + "; echo '== DISK'; df -h | grep -E 'Filesystem|/volume[0-9]+$'; echo '== RAID'; cat /proc/mdstat; echo '== LOAD'; uptime", "لوحة NAS", r -> {
            boolean bad = r.matches("(?s).*\\[U*_[U_]*\\].*");
            card.setText((bad ? "⚠️ RAID: قرص ناقص!\n\n" : "") + r);
            card.postDelayed(() -> poll(g, card), 10000);
        });
    }

    private void docker() {
        a.screen("🐳 Docker", "اضغط على حاوية لتشغيلها أو إيقافها");
        a.button("🔄 تحديث", a.color(4), a::refresh);
        String sudo = pref("user", "root").equals("root") ? "" : "sudo -S -p '' ";
        run(sudo + "docker ps -a --format '{{.Names}}|{{.State}}'", "Docker", r -> {
            int count = 0;
            for (String line : r.split("\n")) {
                String[] p = line.trim().split("\\|");
                if (p.length != 2 || !p[0].matches("[A-Za-z0-9_.-]+")) continue;
                count++;
                boolean up = p[1].equals("running");
                String verb = up ? "stop" : "start";
                a.card((up ? "🟢 " : "⚪ ") + p[0] + "\n" + (up ? "تعمل، اضغط للإيقاف" : "متوقفة، اضغط للتشغيل"), a.color(3),
                    () -> confirm((up ? "إيقاف " : "تشغيل ") + p[0] + "؟",
                        () -> run(sudo + "docker " + verb + " " + p[0], "Docker", x -> { a.message("Docker", x); a.refresh(); })));
            }
            if (count == 0) a.card(r.trim().isEmpty() ? "لا توجد حاويات" : r, a.color(4), null);
        });
    }

    private static String text(EditText e) { return e.getText().toString().trim(); }

    private void confirm(String what, Runnable r) {
        new Sheet(a).setTitle("تأكيد").setMessage(what).setNegativeButton("إلغاء", null)
            .setPositiveButton("نفّذ", (d, w) -> r.run()).show();
    }

    boolean validMac(String mac) {
        if (mac.matches("([0-9A-Fa-f]{2}[:-]){5}[0-9A-Fa-f]{2}")) return true;
        a.message("تنبيه", "اكتب MAC بالشكل AA:BB:CC:DD:EE:FF");
        return false;
    }

    private boolean validIp(String ip) {
        if (ip.matches("[A-Za-z0-9.\\-]+")) return true;
        a.message("تنبيه", "اكتب IP جهاز NAS أولاً");
        return false;
    }

    void wake(String mac, String ip) {
        if (!validMac(mac)) return;
        a.task(() -> {
            String[] p = mac.split("[:-]");
            byte[] data = new byte[102];
            for (int i = 0; i < 6; i++) data[i] = (byte) 0xff;
            for (int i = 6; i < 102; i++) data[i] = (byte) Integer.parseInt(p[i % 6], 16);
            try (DatagramSocket s = new DatagramSocket()) {
                s.setBroadcast(true);
                s.send(new DatagramPacket(data, data.length, InetAddress.getByName("255.255.255.255"), 9));
                if (ip.matches("(\\d{1,3}\\.){3}\\d{1,3}"))
                    s.send(new DatagramPacket(data, data.length, InetAddress.getByName(ip.substring(0, ip.lastIndexOf('.')) + ".255"), 9));
            }
            return "أُرسلت إشارة الإيقاظ. انتظر دقيقة ثم افحص الخدمات.\nيجب تفعيل Wake-on-LAN في ADM.";
        }, r -> a.message("Wake-on-LAN", r));
    }

    private void findMac(String ip) {
        if (!validIp(ip)) return;
        a.request("GET", "ip/arp", null, r -> {
            org.json.JSONArray list = new org.json.JSONArray(r);
            for (int i = 0; i < list.length(); i++) {
                org.json.JSONObject o = list.optJSONObject(i);
                if (o != null && ip.equals(o.optString("address")) && !o.optString("mac-address").isEmpty()) {
                    save("mac", o.optString("mac-address"));
                    a.refresh();
                    return;
                }
            }
            a.message("غير موجود", "الراوتر لا يعرف هذا العنوان الآن. شغّل NAS أولاً.");
        });
    }

    private void scan(String ip) {
        if (!validIp(ip)) return;
        a.task(() -> {
            StringBuilder out = new StringBuilder();
            for (String[] s : SERVICES) {
                boolean open = false;
                try (Socket k = new Socket()) {
                    k.connect(new InetSocketAddress(ip, Integer.parseInt(s[1])), 700);
                    open = true;
                } catch (java.io.IOException ignored) { }
                out.append(open ? "✅ " : "✖ ").append(s[0]).append(" (").append(s[1]).append(")\n");
            }
            return out.toString();
        }, r -> a.message("خدمات " + ip, r));
    }

    private void browse(String scheme, String ip, String port) {
        if (!validIp(ip)) return;
        try {
            a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(scheme + ip + port)));
        } catch (android.content.ActivityNotFoundException e) {
            a.message("خطأ", "لا يوجد متصفح");
        }
    }

    /** مفتاح الخادم يُفحص قبل إرسال كلمة المرور. */
    private HostKeyRepository keys(String pinned) {
        return new HostKeyRepository() {
            public int check(String host, byte[] key) {
                try {
                    StringBuilder f = new StringBuilder();
                    for (byte b : MessageDigest.getInstance("SHA-256").digest(key)) f.append(String.format("%02X", b));
                    if (f.toString().equals(pinned)) return OK;
                    unknownKey = f.toString();
                } catch (java.security.NoSuchAlgorithmException e) {
                    unknownKey = null;
                }
                return NOT_INCLUDED;
            }
            public void add(HostKey k, UserInfo u) { }
            public void remove(String host, String type) { }
            public void remove(String host, String type, byte[] key) { }
            public String getKnownHostsRepositoryID() { return "app"; }
            public HostKey[] getHostKey() { return new HostKey[0]; }
            public HostKey[] getHostKey(String host, String type) { return new HostKey[0]; }
        };
    }

    com.jcraft.jsch.Session session() throws Exception {
        String ip = pref("ip", ""), key = pref("key:" + ip, "");
        if (key.isEmpty() || pw().isEmpty()) throw new Exception("اكتب كلمة مرور SSH وافتح \"نظرة عامة\" مرة حتى توافق على مفتاح الجهاز");
        JSch jsch = new JSch();
        jsch.setHostKeyRepository(keys(key));
        com.jcraft.jsch.Session s = jsch.getSession(pref("user", "root"), ip, Integer.parseInt(pref("port", "22")));
        s.setPassword(pw());
        s.setConfig("StrictHostKeyChecking", "yes");
        s.setConfig("PreferredAuthentications", "password,keyboard-interactive");
        return s;
    }

    private void ssh(String command, String title) {
        run(command, title, r -> a.message(title, r.trim().isEmpty() ? "تم (بدون نتيجة)" : r));
    }

    private void run(String command, String title, MainActivity.Done done) {
        String ip = pref("ip", ""), user = pref("user", "root");
        if (!validIp(ip)) return;
        if (pw().isEmpty()) { a.message("تنبيه", "اكتب كلمة مرور SSH"); return; }
        int port;
        try { port = Integer.parseInt(pref("port", "22")); } catch (NumberFormatException e) { port = 22; }
        int p = port;
        String pinned = pref("key:" + ip, "");
        unknownKey = null;
        a.task(() -> {
            JSch jsch = new JSch();
            jsch.setHostKeyRepository(keys(pinned));
            Session session = jsch.getSession(user, ip, p);
            session.setPassword(pw());
            session.setConfig("StrictHostKeyChecking", "yes");
            session.setConfig("PreferredAuthentications", "password,keyboard-interactive");
            try {
                session.connect(10000);
                ChannelExec channel = (ChannelExec) session.openChannel("exec");
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                // مسارات ADM الإضافية، ودمج رسائل الخطأ مع النتيجة
                channel.setCommand("export PATH=$PATH:/usr/builtin/bin:/usr/builtin/sbin:/usr/local/bin:/usr/sbin:/sbin; { " + command + "; } 2>&1");
                if (command.startsWith("sudo -S"))
                    channel.setInputStream(new java.io.ByteArrayInputStream((password + "\n").getBytes("UTF-8")));
                InputStream in = channel.getInputStream();
                channel.connect(10000);
                byte[] buf = new byte[4096];
                long end = System.currentTimeMillis() + 90000;
                while (out.size() < 60000 && System.currentTimeMillis() < end) {
                    if (in.available() > 0) {
                        int n = in.read(buf);
                        if (n < 0) break;
                        out.write(buf, 0, n);
                    } else if (channel.isClosed()) break;
                    else Thread.sleep(100);
                }
                channel.disconnect();
                return out.toString("UTF-8");
            } finally {
                session.disconnect();
            }
        }, done, error -> {
            if (unknownKey == null) {
                a.message("تعذر الاتصال بـ NAS", error + "\n\nتأكد من تفعيل SSH ومن الاسم وكلمة المرور.");
                return;
            }
            String key = unknownKey;
            confirm((pinned.isEmpty() ? "أول اتصال SSH بهذا الجهاز." : "⚠️ تغيّر مفتاح NAS! لا توافق إلا إذا أعدت تنصيبه.")
                + "\n\nالبصمة SHA-256:\n" + key + "\n\nهل تثق به؟", () -> { save("key:" + ip, key); run(command, title, done); });
        });
    }
}
