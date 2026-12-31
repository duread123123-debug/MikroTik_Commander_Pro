package iq.home.commander;

import android.app.AlertDialog;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/** شاشات ذكية: الأجهزة، المراقبة الحية، الفحص الأمني، المفضلة، الدروس. */
final class Extras {
    private final MainActivity a;
    Extras(MainActivity a) { this.a = a; }

    // ───── الأجهزة ─────
    void devices() {
        a.screen("📱 الأجهزة", "إدارة الأجهزة المتصلة بالشبكة والتحكم بها");
        EditText search = a.field("بحث بالاسم أو IP أو MAC", "");
        LinearLayout stats = new LinearLayout(a);
        stats.setLayoutDirection(android.view.View.LAYOUT_DIRECTION_RTL);
        stats.setGravity(android.view.Gravity.CENTER);
        a.body.addView(stats);
        LinearLayout out = new LinearLayout(a);
        out.setOrientation(LinearLayout.VERTICAL);
        a.body.addView(out);
        a.watch(search, key -> filter(out, key));
        a.task(() -> new JSONObject()
            .put("lease", new JSONArray(a.api.call("GET", "ip/dhcp-server/lease", null)))
            .put("filter", new JSONArray(a.api.call("GET", "ip/firewall/filter", null))).toString(), r -> {
            JSONObject all = new JSONObject(r);
            JSONArray leases = all.getJSONArray("lease"), rules = all.getJSONArray("filter"), devs = new JSONArray();
            List<String> blocked = new ArrayList<>();
            for (int i = 0; i < rules.length(); i++) blocked.add(rules.getJSONObject(i).optString("comment"));
            int on = 0;
            for (int i = 0; i < leases.length(); i++) {
                JSONObject o = leases.getJSONObject(i);
                String mac = o.optString("mac-address");
                boolean online = o.optString("status").equals("bound");
                if (online) on++;
                devs.put(new JSONObject().put("id", o.optString(".id")).put("mac", mac).put("ip", o.optString("address"))
                    .put("name", o.optString("comment", o.optString("host-name", "جهاز غير معروف")))
                    .put("on", online).put("blocked", blocked.contains("app-block-" + mac)));
            }
            a.prefs.edit().putString("devs", devs.toString()).apply();
            TextView count = new TextView(a);
            count.setText("إجمالي الأجهزة: " + leases.length() + "\n🟢 متصل: " + on + "\n⚪ غير متصل: " + (leases.length() - on));
            count.setTextColor(a.color(3));
            count.setTextSize(15);
            stats.addView(count, new LinearLayout.LayoutParams(0, -2, 1));
            Dash.Live ring = new Dash.Live(a, Dash.Live.RING, 0xff22d3ff, "متصل");
            stats.addView(ring, new LinearLayout.LayoutParams(a.dp(130), a.dp(130)));
            ring.set(leases.length() > 0 ? 100 * on / leases.length() : 0);
            a.deck.render(out, "dev");
            filter(out, search.getText().toString().trim().toLowerCase(java.util.Locale.ROOT));
        });
    }

    private void filter(android.view.ViewGroup v, String key) {
        for (int i = 0; i < v.getChildCount(); i++) {
            android.view.View c = v.getChildAt(i);
            if (c instanceof Deck.Glow) c.setVisibility(String.valueOf(c.getContentDescription()).toLowerCase(java.util.Locale.ROOT).contains(key)
                ? android.view.View.VISIBLE : android.view.View.GONE);
            else if (c instanceof android.view.ViewGroup) filter((android.view.ViewGroup) c, key);
        }
    }

    void bulk() {
        try {
            JSONArray devs = new JSONArray(a.prefs.getString("devs", "[]"));
            String[] names = new String[devs.length()], macs = new String[devs.length()];
            boolean[] on = new boolean[devs.length()];
            for (int i = 0; i < names.length; i++) {
                names[i] = devs.getJSONObject(i).getString("name");
                macs[i] = devs.getJSONObject(i).getString("mac");
            }
            new android.app.AlertDialog.Builder(a).setTitle("حدد الأجهزة")
                .setMultiChoiceItems(names, on, (d, i, x) -> on[i] = x)
                .setPositiveButton("⛔ حجب", (d, w) -> apply(macs, on, true))
                .setNegativeButton("🔓 رفع الحجب", (d, w) -> apply(macs, on, false))
                .setNeutralButton("إلغاء", null).show();
        } catch (org.json.JSONException e) { a.message("خطأ", String.valueOf(e.getMessage())); }
    }

    private void apply(String[] macs, boolean[] on, boolean block) {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < macs.length; i++) {
            if (!on[i] || !macs[i].matches("[0-9A-Fa-f:]{17}")) continue;
            if (s.length() > 0) s.append("; ");
            s.append(block ? a.blockScript(macs[i]) : "/ip firewall filter remove [find where comment=\"app-block-" + macs[i]
                + "\"]; /ipv6 firewall filter remove [find where comment=\"app-block-" + macs[i] + "\"]");
        }
        if (s.length() > 0) a.execute(s.toString(), false);
    }

    void device(String id, String name, String ip, String mac) {
        if (!mac.matches("[0-9A-Fa-f:]{17}") || !ip.matches("[0-9.]+")) return;
        String[] options = {"✏️ تسمية الجهاز", "⛔ حجب الإنترنت", "🔓 رفع الحجب", "🐢 تحديد السرعة", "🚀 إلغاء تحديد السرعة", "📌 تثبيت العنوان", "⚡ إيقاظ (WOL)", "⏰ جدولة الإنترنت"};
        new Sheet(a).setTitle(name).setItems(options, (d, w) -> {
            String unlimit = "/queue simple remove [find where name=\"app-limit-" + ip + "\"]";
            if (w == 0) ask("اسم الجهاز", new String[]{"الاسم"}, v -> a.change("تسمية الجهاز: " + v[0], "PATCH", "ip/dhcp-server/lease/" + id,
                new JSONObject().put("comment", v[0]).toString(), x -> a.refresh()));
            else if (w == 1) a.execute(a.blockScript(mac), false);
            else if (w == 2) a.execute("/ip firewall filter remove [find where comment=\"app-block-" + mac + "\"]; /ipv6 firewall filter remove [find where comment=\"app-block-" + mac + "\"]", false);
            else if (w == 3) ask("تحديد السرعة", new String[]{"الرفع مثل 5M", "التنزيل مثل 20M"}, v -> {
                if (!v[0].matches("\\d+[kKMG]") || !v[1].matches("\\d+[kKMG]")) { a.message("خطأ", "اكتب مثل 5M أو 512k"); return; }
                a.execute(unlimit + "; /queue simple add name=\"app-limit-" + ip + "\" target=" + ip + "/32 max-limit=" + v[0] + "/" + v[1]
                    + "; /ip firewall filter disable [find where action=fasttrack-connection]; " + a.kick("[find where address=" + ip + "]"), false);
            });
            else if (w == 4) a.execute(unlimit + "; :if ([:len [/queue simple find where name~\"^app-limit-\"]] = 0) do={/ip firewall filter enable [find where action=fasttrack-connection]}", false);
            else if (w == 5) a.change("تثبيت العنوان " + ip, "POST", "ip/dhcp-server/lease/make-static", "{\".id\":\"" + id + "\"}", x -> a.refresh());
            else if (w == 7) a.plus.schedule(mac, name);
            else a.execute("/tool wol mac=" + mac + " interface=bridge", false);
        }).show();
    }

    interface Values { void on(String[] v) throws Exception; }

    private void ask(String title, String[] hints, Values done) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(a.dp(20), a.dp(8), a.dp(20), a.dp(8));
        EditText[] f = new EditText[hints.length];
        for (int i = 0; i < hints.length; i++) {
            f[i] = new EditText(a);
            f[i].setHint(hints[i]);
            box.addView(f[i]);
        }
        new Sheet(a).setTitle(title).setView(box).setNegativeButton("إلغاء", null)
            .setPositiveButton("متابعة", (d, w) -> {
                String[] v = new String[f.length];
                for (int i = 0; i < f.length; i++) v[i] = f[i].getText().toString().trim();
                try { done.on(v); } catch (Exception e) { a.message("خطأ", String.valueOf(e.getMessage())); }
            }).show();
    }

    // ───── المراقبة الحية ─────
    void traffic() {
        a.screen("📊 المراقبة الحية", "اختر منفذاً لمشاهدة سرعته كل ثانيتين");
        a.card("🧠 المعالج والذاكرة\nرسم حي", a.color(3), () -> a.open(this::load));
        a.request("GET", "interface", null, r -> {
            JSONArray list = new JSONArray(r);
            for (int i = 0; i < list.length(); i++) {
                String name = list.getJSONObject(i).optString("name");
                a.card(name, a.color(3), () -> a.open(() -> monitor(name)));
            }
        });
    }

    private void load() {
        a.screen("🧠 المعالج والذاكرة", "تحديث كل ثانيتين، آخر دقيقتين تقريباً");
        TextView now = a.card("...", a.color(3), null);
        Insights.Graph graph = new Insights.Graph(a);
        graph.percent = true;
        a.body.addView(graph, -1, a.dp(180));
        pollLoad(a.gen, now, graph);
    }

    private void pollLoad(int g, TextView now, Insights.Graph graph) {
        if (g != a.gen || a.isFinishing() || a.isDestroyed()) return;
        // التطبيق بالخلفية: لا نطلب شيئاً
        if (a.getWindow().getDecorView().getWindowVisibility() != android.view.View.VISIBLE) {
            now.postDelayed(() -> pollLoad(g, now, graph), 2000);
            return;
        }
        a.task(() -> a.api.call("GET", "system/resource", null), r -> {
            JSONObject o = new JSONObject(r);
            long total = o.optLong("total-memory"), cpu = o.optLong("cpu-load");
            long mem = total > 0 ? 100 * (total - o.optLong("free-memory")) / total : 0;
            now.setText("المعالج " + cpu + "%    الذاكرة " + mem + "%");
            graph.add(cpu, mem);
            now.postDelayed(() -> pollLoad(g, now, graph), 2000);
        });
    }

    private void monitor(String name) {
        a.screen("📊 " + name, "rx = الداخل للراوتر من هذا المنفذ، tx = الخارج منه");
        TextView now = a.card("...", a.color(3), null);
        Insights.Graph graph = new Insights.Graph(a);
        a.body.addView(graph, -1, a.dp(180));
        TextView history = a.card("", a.color(4), null);
        poll(a.gen, name, now, history, new ArrayList<>(), graph);
    }

    private void poll(int g, String name, TextView now, TextView history, List<String> past, Insights.Graph graph) {
        if (g != a.gen || a.isFinishing() || a.isDestroyed()) return;
        // التطبيق بالخلفية: لا نطلب شيئاً
        if (a.getWindow().getDecorView().getWindowVisibility() != android.view.View.VISIBLE) {
            now.postDelayed(() -> poll(g, name, now, history, past, graph), 2000);
            return;
        }
        a.task(() -> a.api.call("POST", "interface/monitor-traffic", new JSONObject().put("interface", name).put("once", "").toString()), r -> {
            JSONObject o = new JSONArray(r).getJSONObject(0);
            String line = "⬇ rx " + speed(o.optLong("rx-bits-per-second")) + "    ⬆ tx " + speed(o.optLong("tx-bits-per-second"));
            now.setText(line);
            graph.add(o.optLong("rx-bits-per-second"), o.optLong("tx-bits-per-second"));
            past.add(0, line);
            if (past.size() > 15) past.remove(past.size() - 1);
            history.setText(String.join("\n", past));
            now.postDelayed(() -> poll(g, name, now, history, past, graph), 2000);
        });
    }

    private String speed(long bits) {
        if (bits >= 1000000) return String.format(java.util.Locale.US, "%.1f Mbps", bits / 1e6);
        return (bits / 1000) + " kbps";
    }

    // ───── الفحص الأمني ─────
    void audit() {
        a.screen("👷 المهندس: فحص الشبكة", "فحص أساسي، وليس تدقيقاً أمنياً كاملاً");
        TextView wait = a.card("جارٍ الفحص...", a.color(4), null);
        String[] paths = {"system/resource", "ip/service", "user", "ip/upnp", "ip/firewall/filter", "ip/dns", "file", "tool/bandwidth-server", "ip/firewall/nat"};
        a.task(() -> {
            JSONObject all = new JSONObject();
            for (String p : paths) {
                try { all.put(p, a.api.call("GET", p, null)); } catch (Exception e) { all.put(p, ""); }
            }
            return all.toString();
        }, r -> {
            JSONObject all = new JSONObject(r);
            int problems = 0;
            String res = all.optString("system/resource");
            if (res.isEmpty()) { wait.setText("تعذرت قراءة الراوتر"); return; }
            int cpu = new JSONObject(res).optInt("cpu-load");
            a.card((cpu < 80 ? "✅ المعالج: " : "⚠️ المعالج مضغوط: ") + cpu + "%", a.color(3), null);
            for (JSONObject s : rows(all, "ip/service")) {
                String n = s.optString("name");
                if ((n.equals("telnet") || n.equals("ftp")) && !on(s, "disabled") && !on(s, "dynamic")) {
                    problems += issue("خدمة " + n + " شغالة وغير مشفرة", "/ip service disable " + n);
                }
            }
            for (JSONObject u : rows(all, "user"))
                if (u.optString("name").equals("admin") && !on(u, "disabled"))
                    problems += issue("المستخدم admin مفعّل. أنشئ مستخدماً باسم آخر بصلاحية full، وجرّبه، ثم عطّل admin.", null);
            for (JSONObject u : rows(all, "ip/upnp"))
                if (on(u, "enabled")) problems += issue("UPnP مفعّل ويسمح للأجهزة بفتح منافذ", "/ip upnp set enabled=no");
            boolean drop = false;
            for (JSONObject f : rows(all, "ip/firewall/filter"))
                if (f.optString("chain").equals("input") && f.optString("action").equals("drop") && !on(f, "disabled")) drop = true;
            if (!drop && !all.optString("ip/firewall/filter").isEmpty())
                problems += issue("لا توجد قاعدة drop في سلسلة input. الراوتر قد يكون مكشوفاً. راجع الإعداد الافتراضي للـ Firewall.", null);
            for (JSONObject b : rows(all, "tool/bandwidth-server"))
                if (on(b, "enabled")) problems += issue("Bandwidth Server مفعّل", "/tool bandwidth-server set enabled=no");
            String files = all.optString("file");
            if (!files.isEmpty() && !files.contains(".backup")) problems += issue("لا توجد نسخة احتياطية", "/system backup save name=manual");
            int forwards = 0;
            for (JSONObject n : rows(all, "ip/firewall/nat")) if (n.optString("chain").equals("dstnat") && !on(n, "disabled")) forwards++;
            if (forwards > 0) a.card("ℹ️ توجد " + forwards + " قاعدة dstnat (منافذ مفتوحة). تأكد أنك تعرفها.", MainActivity.WARN, null);
            wait.setText(problems == 0 ? "✅ لم يظهر الفحص مشاكل من الأنواع التي يفحصها" : "عدد الملاحظات: " + problems);
        });
    }

    private boolean on(JSONObject o, String key) { return o.optString(key).equals("true"); }

    private List<JSONObject> rows(JSONObject all, String key) throws Exception {
        List<JSONObject> out = new ArrayList<>();
        String s = all.optString(key);
        if (s.startsWith("{")) out.add(new JSONObject(s));
        else if (s.startsWith("[")) {
            JSONArray x = new JSONArray(s);
            for (int i = 0; i < x.length(); i++) out.add(x.getJSONObject(i));
        }
        return out;
    }

    private int issue(String text, String fix) {
        a.card("⚠️ " + text + (fix == null ? "" : "\nاضغط للإصلاح"), MainActivity.WARN, fix == null ? null : () -> a.execute(fix, false));
        return 1;
    }

    // ───── المفضلة ─────
    private String key(ToolsHelper.Tool t) { return "|" + t.name + "@" + t.path + "|"; }
    boolean isFavorite(ToolsHelper.Tool t) { return a.prefs.getString("fav", "").contains(key(t)); }

    void toggle(ToolsHelper.Tool t) {
        String f = a.prefs.getString("fav", "");
        f = isFavorite(t) ? f.replace(key(t), "") : f + key(t);
        a.prefs.edit().putString("fav", f).apply();
        a.refresh();
    }

    void favorites() {
        a.screen("⭐ المفضلة", "أضف أي أداة من داخل شاشتها");
        for (ToolsHelper.Group g : ToolsHelper.GROUPS)
            for (ToolsHelper.Tool t : g.tools)
                if (isFavorite(t)) a.card(g.icon + " " + g.name + " ← " + t.name, a.color(3), () -> a.open(() -> a.tool(t)));
    }

    // ───── الدروس ─────
    private static final String[][] LESSONS = {
        {"الشبكة ببساطة", "الإنترنت يدخل من منفذ WAN، والراوتر يوزعه على أجهزتك (LAN)."},
        {"DHCP و DNS", "DHCP يعطي كل جهاز عنواناً. DNS يحول اسم الموقع إلى عنوان."},
        {"Firewall", "input يحمي الراوتر نفسه، و forward ما يمر من خلاله. القواعد تُقرأ من الأعلى للأسفل."},
        {"NAT و CGNAT", "NAT يخرج كل أجهزتك بعنوان واحد. مع CGNAT من المزود لا يعمل فتح المنافذ."},
        {"مستخدم خاص للتطبيق", "لا تستعمل admin. أنشئ مستخدماً من System ← Users. للقراءة فقط يكفي group=read، وللتغيير يحتاج صلاحية أعلى."},
        {"تفعيل HTTPS", "من IP ← Services نفّذ أمر تجهيز HTTPS، ثم اختر HTTPS بشاشة الدخول ووافق على البصمة."},
        {"الوصول من خارج البيت", "استعمل WireGuard. لا تفتح ADM أو إدارة الراوتر للإنترنت مباشرة."},
        {"تجهيز NAS", "من ADM فعّل SSH و Wake-on-LAN، وثبّت عنوانه من الراوتر، وخذ نسخة خارجية لملفاتك المهمة."},
        {"RAID ليس نسخة احتياطية", "RAID يحميك من تلف قرص، لا من الحذف أو الفيروسات أو الحريق."},
        {"مشاكل الاتصال", "تأكد أنك على واي فاي الراوتر، وأن خدمة www أو www-ssl مفعّلة، وأن العنوان صحيح."}};

    void lessons() {
        a.screen("🎓 دليل ودروس", "");
        for (String[] l : LESSONS) a.card(l[0] + "\n" + l[1], a.color(3), null);
    }
}
