package iq.home.commander;

import android.widget.EditText;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** مشخص أعطال الإنترنت وأوامر المستخدم المحفوظة. */
final class Assistant {
    private final MainActivity a;
    Assistant(MainActivity a) { this.a = a; }

    void diagnose() {
        a.screen("🩺 ليش الإنترنت ما يشتغل؟", "فحص فقط، لا يغير شيئاً");
        String script = ":put (\"route=\" . [:len [/ip route find where dst-address=0.0.0.0/0 and active]]);"
            + ":put (\"ping=\" . [/ping 1.1.1.1 count=3]);"
            + ":do {:resolve google.com; :put \"dns=1\"} on-error={:put \"dns=0\"};"
            + ":put (\"cpu=\" . [/system resource get cpu-load])";
        a.card("جارٍ الفحص...", a.color(4), null);
        try {
            a.request("POST", "execute", new JSONObject().put("script", script).put("as-string", "true").toString(), r -> {
                String out = new JSONObject(r).optString("ret");
                int route = value(out, "route"), ping = value(out, "ping"), dns = value(out, "dns"), cpu = value(out, "cpu");
                if (route < 0 || ping < 0 || dns < 0) { a.card("تعذرت قراءة النتيجة:\n" + out, MainActivity.WARN, null); return; }
                step(route > 0, "يوجد طريق للإنترنت", "لا يوجد طريق للإنترنت. افحص كيبل المزود واتصال PPPoE أو DHCP.");
                step(ping > 0, "الإنترنت يرد (" + ping + " من 3)", "لا يوجد رد من الإنترنت. قد يكون العطل من المزود أو الاشتراك.");
                step(dns == 1, "أسماء المواقع تعمل", "DNS لا يعمل، المواقع لن تفتح.");
                step(cpu < 80, "المعالج طبيعي " + cpu + "%", "المعالج مرتفع " + cpu + "%، قد يسبب بطئاً.");
                if (route == 0 || ping == 0) a.button("تجديد عنوان المزود (DHCP)", a.color(2), () -> a.execute("/ip dhcp-client renew [find]", false));
                if (dns == 0) a.button("ضبط DNS على 1.1.1.1", a.color(2), () -> a.execute("/ip dns set servers=1.1.1.1,8.8.8.8", false));
                a.button("🔄 إعادة الفحص", a.color(4), a::refresh);
            });
        } catch (JSONException e) { a.message("خطأ", e.getMessage()); }
    }

    private static int value(String out, String key) {
        for (String line : out.split("\n"))
            if (line.trim().startsWith(key + "=")) {
                try { return Integer.parseInt(line.trim().substring(key.length() + 1)); } catch (NumberFormatException e) { return -1; }
            }
        return -1;
    }

    private void step(boolean ok, String good, String bad) {
        a.card(ok ? "✅ " + good : "❌ " + bad, ok ? MainActivity.OK : MainActivity.DANGER, null);
    }

    private JSONArray saved() {
        try { return new JSONArray(a.prefs.getString("mine", "[]")); } catch (JSONException e) { return new JSONArray(); }
    }

    void save(String n, String c) {
        if (c.matches("(?is).*(password|passphrase|secret|key)=.*") || c.matches("(?s).*\\{[\\u0600-\\u06FFA-Z][^{}]*\\}.*")) { a.message("تنبيه", "لا يحفظ أمر فيه خانات فارغة أو كلمة مرور"); return; }
        try {
            a.prefs.edit().putString("mine", saved().put(new JSONObject().put("n", n).put("c", c)).toString()).apply();
            a.message("أوامري", "تم الحفظ ✅");
        } catch (JSONException e) { a.message("خطأ", e.getMessage()); }
    }

    /** آخر 10 أوامر، بدون ما فيه كلمات مرور. */
    void remember(String c) {
        if (c.length() > 300 || c.contains("\n") || c.matches("(?is).*(password|passphrase|secret|key)=.*")) return;
        StringBuilder s = new StringBuilder(c);
        int n = 1;
        for (String old : a.prefs.getString("recent", "").split("\n"))
            if (!old.isEmpty() && !old.equals(c) && n++ < 10) s.append('\n').append(old);
        a.prefs.edit().putString("recent", s.toString()).apply();
    }

    private static final String[] QUICK = {
        "c|اسم الراوتر|/system identity set name={الاسم}|يغير الاسم الظاهر على الشبكة.",
        "c|اسم شبكة الواي فاي|/interface wifi set {الواجهة مثل wifi1} configuration.ssid='{الاسم الجديد}'|تنقطع الأجهزة وتتصل بالاسم الجديد.",
        "c|رمز الواي فاي|/interface wifi set {الواجهة مثل wifi1} security.passphrase='{الرمز}'|يغير الرمز، 8 أحرف على الأقل.",
        "c|كلمة مرور مستخدم|/user set [find name={المستخدم}] password='{كلمة المرور}'|بعدها سجل الدخول من جديد.",
        "c|سيرفرات DNS|/ip dns set servers={السيرفرات مثل 1.1.1.1,8.8.8.8}|يغير ترجمة أسماء المواقع.",
        "c|توقيت بغداد|/system clock set time-zone-name=Asia/Baghdad|يضبط المنطقة الزمنية.",
        "c|نسخة احتياطية|/system backup save name={اسم النسخة}|تحفظ الإعدادات بملف على الراوتر.",
        "?|فحص التحديثات|/system package update print|يعرض القناة والإصدار المثبت.",
        "c|إعادة تشغيل|/system reboot|ينقطع الإنترنت حتى يشتغل من جديد."
    };

    void quick() {
        a.screen("🧰 إعدادات سريعة", "أهم إعدادات الراوتر بمكان واحد");
        for (String q : QUICK) a.explorer.packed(q);
    }

    void settings() {
        a.screen("⚙️ إعدادات التطبيق", "تخص التطبيق فقط، لا تغير الراوتر");
        a.button("🕘 مسح سجل آخر الأوامر", a.color(4), () -> forget("recent", "سجل الأوامر"));
        a.button("💾 مسح كل الأوامر المحفوظة", a.color(4), () -> forget("mine", "الأوامر المحفوظة"));
        a.button("🔑 نسيان مفتاح SSH للراوتر", a.color(4), () -> forget("rkey:" + a.api.host.split(":")[0], "مفتاح SSH، وسيطلب الموافقة من جديد"));
    }

    private void forget(String key, String what) {
        new android.app.AlertDialog.Builder(a).setTitle("تأكيد")
            .setMessage("سيتم مسح " + what + ".")
            .setNegativeButton("إلغاء", null)
            .setPositiveButton("امسح", (d, w) -> a.prefs.edit().remove(key).apply()).show();
    }

    void mine() {
        a.screen("💾 أوامري المحفوظة", "احفظ الأوامر التي تستعملها كثيراً");
        EditText name = a.field("اسم الأمر بالعربي", ""), cmd = a.field("/ip address print", "");
        cmd.setTextDirection(android.view.View.TEXT_DIRECTION_LTR);
        a.button("حفظ", a.color(2), () -> {
            String n = name.getText().toString().trim(), c = cmd.getText().toString().trim();
            if (n.isEmpty() || c.isEmpty()) return;
            if (c.matches("(?is).*(password|passphrase|secret|key)=.*")) { a.message("تنبيه", "لا تحفظ أمراً فيه كلمة مرور أو مفتاح"); return; }
            try {
                a.prefs.edit().putString("mine", saved().put(new JSONObject().put("n", n).put("c", c)).toString()).apply();
                a.refresh();
            } catch (JSONException e) { a.message("خطأ", e.getMessage()); }
        });
        a.text("🕘 آخر الأوامر (اضغط لنقله للمستطيل)", 18, a.color(3));
        for (String old : a.prefs.getString("recent", "").split("\n"))
            if (!old.isEmpty()) a.card(old, a.color(4), () -> cmd.setText(old));
        a.text("⭐ المحفوظة", 18, a.color(3));
        JSONArray list = saved();
        for (int i = 0; i < list.length(); i++) {
            JSONObject o = list.optJSONObject(i);
            if (o == null) continue;
            int index = i;
            String n = o.optString("n"), c = o.optString("c");
            a.card("▶️ " + n + "\n" + c, a.color(3), () -> a.execute(c, c.matches("/[a-z0-9/ \\-]+ print( detail)?")));
            a.button("🗑 حذف " + n, a.color(4), () -> {
                JSONArray left = saved();
                left.remove(index);
                a.prefs.edit().putString("mine", left.toString()).apply();
                a.refresh();
            });
        }
    }
}
