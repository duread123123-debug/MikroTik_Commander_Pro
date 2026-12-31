package iq.home.commander;

import org.json.*;

/** فحص الشبكة بضغطة، إجراءات على الجهاز بدون كتابة، والرجوع للنسخة السابقة. */
final class Pro {
    private final MainActivity a;
    Pro(MainActivity a) { this.a = a; }

    private static final String CHECK =
        ":do {:put (\"ping=\" . [/ping 8.8.8.8 count=4])} on-error={:put \"ping=0\"};"
        + ":do {:put (\"dns=\" . [:resolve google.com])} on-error={:put \"dns=fail\"};"
        + ":do {:put (\"cpu=\" . [/system resource get cpu-load])} on-error={};"
        + ":do {:put (\"upnp=\" . [/ip upnp get enabled])} on-error={};"
        + ":do {:put (\"telnet=\" . [/ip service get [find name=telnet and !dynamic] disabled])} on-error={};"
        + ":do {:put (\"ftp=\" . [/ip service get [find name=ftp and !dynamic] disabled])} on-error={};"
        + ":do {:put (\"fail=\" . [:len [/log find where message~\"login failure\"]])} on-error={};"
        + ":do {:put (\"dev=\" . [:len [/ip dhcp-server lease find where status=bound]])} on-error={}";

    void check() {
        a.screen("🩺 افحصلي شبكتي", "فحص فقط، ما يغير شي. انتظر ثواني");
        try {
            String body = new JSONObject().put("script", CHECK).put("as-string", "true").toString();
            a.request("POST", "execute", body, r -> report(r.startsWith("{") ? new JSONObject(r).optString("ret") : r));
        } catch (JSONException e) { a.message("خطأ", String.valueOf(e.getMessage())); }
    }

    private static String get(String out, String k) {
        for (String l : out.split("\\r?\\n")) if (l.startsWith(k + "=")) return l.substring(k.length() + 1).trim();
        return "";
    }

    private void line(boolean ok, String good, String bad, String fix) {
        a.card(ok ? "✅ " + good : "⚠️ " + bad, a.color(3), null);
        if (!ok && fix != null) a.button("🔧 صلّحها", a.color(2), () -> a.execute(fix, false));
    }

    private void report(String o) {
        String ping = get(o, "ping"), dns = get(o, "dns"), cpu = get(o, "cpu"), fail = get(o, "fail");
        if (ping.isEmpty()) { a.card("ما گدرت أقرا نتيجة الفحص:\n" + o, a.color(3), null); return; }
        line(ping.equals("4"), "النت شغال", "النت ضعيف أو مقطوع: رجعت " + ping + " من 4", null);
        line(!dns.equals("fail") && !dns.isEmpty(), "المواقع تترجم (DNS)", "DNS ما يشتغل", "/ip dns set servers=1.1.1.1,8.8.8.8");
        if (cpu.matches("\\d+")) line(Integer.parseInt(cpu) < 80, "المعالج مرتاح: " + cpu + "%", "المعالج تعبان: " + cpu + "%", null);
        if (!get(o, "upnp").isEmpty()) line(get(o, "upnp").equals("false"), "UPnP مطفي", "UPnP شغال (البرامج تفتح بورتات)", "/ip upnp set enabled=no");
        if (!get(o, "telnet").isEmpty()) line(get(o, "telnet").equals("true"), "Telnet مغلق", "Telnet مفتوح (غير مشفر)", "/ip service disable telnet");
        if (!get(o, "ftp").isEmpty()) line(get(o, "ftp").equals("true"), "FTP مغلق", "FTP مفتوح (غير مشفر)", "/ip service disable ftp");
        if (fail.matches("\\d+")) line(fail.equals("0"), "ماكو محاولات دخول فاشلة", "أكو " + fail + " محاولة دخول فاشلة. غيّر رمز الراوتر", null);
        a.card("📱 الأجهزة المتصلة: " + get(o, "dev"), a.color(2), () -> a.open(this::devices));
    }

    void devices() {
        a.screen("📱 إجراءات على جهاز", "اضغط الجهاز واختر. ما تحتاج تكتب عنوان");
        a.request("GET", "ip/dhcp-server/lease", null, r -> {
            JSONArray list = new JSONArray(r);
            for (int i = 0; i < list.length(); i++) {
                JSONObject d = list.getJSONObject(i);
                String ip = d.optString("address"), mac = d.optString("mac-address");
                if (ip.isEmpty()) continue;
                String name = d.optString("comment", d.optString("host-name", mac));
                a.card("📱 " + name + "\n" + ip + (d.optString("status").equals("bound") ? " — متصل" : " — غير متصل"),
                    a.color(3), () -> actions(name, ip, mac));
            }
        });
    }

    private void actions(String name, String ip, String mac) {
        String find = "[find address=" + ip + "]", tag = "pro-" + ip;
        String[] names = {"⛔ احجب النت عنه", "✅ ارفع الحجب", "🐢 حدد سرعته 5 ميگا", "🚶 حدد سرعته 20 ميگا", "🚀 ألغ التحديد", "📌 ثبّت عنوانه"};
        String[] cmds = {
            "/ip firewall filter add chain=forward src-address=" + ip + " action=drop comment=" + tag + " place-before=0",
            "/ip firewall filter remove [find comment=" + tag + "]",
            "/queue simple remove [find name=" + tag + "]; /queue simple add name=" + tag + " target=" + ip + "/32 max-limit=5M/5M",
            "/queue simple remove [find name=" + tag + "]; /queue simple add name=" + tag + " target=" + ip + "/32 max-limit=20M/20M",
            "/queue simple remove [find name=" + tag + "]",
            "/ip dhcp-server lease make-static " + find};
        new Sheet(a).setTitle(name).setItems(names, (dialog, w) -> a.execute(cmds[w], false)).show();
    }

}
