package iq.home.commander;

import android.content.SharedPreferences;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * التراجع عن الأوامر: نصوّر قوائم الراوتر التي يمسها الأمر قبل التنفيذ وبعده،
 * والفرق بين الصورتين هو ما نرجعه. يشمل أيضاً إعدادات التطبيق نفسه.
 * السجل بالذاكرة فقط، لأن القيم القديمة قد تحوي كلمات مرور.
 */
final class Undo {
    private static final int KEEP = 30;
    private static final long RECENT = 10 * 60 * 1000;
    private static final Pattern VERB = Pattern.compile("/([a-z0-9-]+(?: [a-z0-9-]+)*) (add|remove|set|enable|disable|make-static)\\b");
    private static final Pattern KEY = Pattern.compile("([a-z][a-z0-9.-]*)=");
    private static final Pattern UNKNOWN = Pattern.compile("unknown parameter ([\\w.-]+)");
    private static final Set<String> WRITES = new HashSet<>(Arrays.asList("set", "add", "remove", "enable", "disable", "make-static"));
    /** خصائص يحسبها الراوتر ولا تُكتب عند إعادة عنصر محذوف. */
    private static final Set<String> READ_ONLY = new HashSet<>(Arrays.asList("dynamic", "invalid", "running", "bytes", "packets",
        "default", "builtin", "inactive", "active", "status", "last-seen", "expires-after", "active-address", "active-mac-address",
        "active-client-id", "active-server", "host-name", "radius", "blocked", "creation-time", "next-run", "run-count",
        "last-started", "actual-mtu", "rate", "packet-rate", "queued-bytes", "queued-packets", "total-bytes", "total-packets",
        "dropped", "total-dropped", "last-logged-in", "expired", "slave", "link-downs", "last-link-up-time", "last-link-down-time",
        "rx-byte", "tx-byte", "rx-packet", "tx-packet", "last-handshake", "rx", "tx", "current-endpoint-address", "current-endpoint-port"));

    static final class Op {
        String method, path, json, note, oldId, next;
    }

    static final class Entry {
        String what;
        long at;
        List<Op> ops;                 // تغيير على الراوتر
        Map<String, Object> prefs;    // أو تغيير بإعدادات التطبيق (null يعني المفتاح لم يكن موجوداً)
    }

    static final class Plan {
        final List<String> menus = new ArrayList<>();
        final Set<String> keys = new LinkedHashSet<>();
        final Map<String, String> before = new HashMap<>();
    }

    private final MainActivity a;
    private final List<Entry> list = new ArrayList<>();
    private TextView bar;
    private boolean inside;
    Undo(MainActivity a) { this.a = a; }

    // ───── تحديد ما يمسه الأمر ─────
    private static void add(Plan p, String menu) {
        if (menu.isEmpty() || p.menus.contains(menu) || p.menus.size() >= 6) return;
        if (menu.contains("connection") || menu.equals("log") || menu.equals("file") || menu.startsWith("tool")
            || menu.startsWith("system/backup") || menu.startsWith("system/package")) return;
        p.menus.add(menu);
    }

    private static String parent(String path) {
        int i = path.lastIndexOf('/');
        return i < 0 ? "" : path.substring(0, i);
    }

    private static void keys(Plan p, String json) throws Exception {
        if (json == null) return;
        JSONObject j = new JSONObject(json);
        for (java.util.Iterator<String> it = j.keys(); it.hasNext(); ) p.keys.add(it.next());
    }

    /** null يعني الأمر لا يغير إعدادات يمكن إرجاعها (فحص، إعادة تشغيل، إيقاظ...). */
    Plan plan(String method, String path, String json) {
        Plan p = new Plan();
        try {
            if (path.equals("execute")) {
                String script = new JSONObject(json).optString("script");
                Matcher m = VERB.matcher(script);
                while (m.find()) add(p, m.group(1).replace(' ', '/'));
                Matcher k = KEY.matcher(script);
                while (k.find()) p.keys.add(k.group(1));
            } else if (method.equals("PUT")) add(p, path);
            else if (method.equals("PATCH") || method.equals("DELETE")) { add(p, parent(path)); keys(p, json); }
            else if (method.equals("POST") && WRITES.contains(path.substring(path.lastIndexOf('/') + 1))) { add(p, parent(path)); keys(p, json); }
        } catch (Exception e) {
            return null;
        }
        p.keys.add("disabled");
        p.keys.remove(".id");
        return p.menus.isEmpty() ? null : p;
    }

    /** لعمليات فيها عدة طلبات: تُستدعى من خيط العمل قبل أول طلب. */
    Plan open(String... menus) {
        Plan p = new Plan();
        for (String m : menus) add(p, m);
        p.keys.add("disabled");
        snapshot(p.menus, p.before);
        return p;
    }

    /** خارج خيط الواجهة. القائمة التي لا تُقرأ نتركها. */
    void snapshot(List<String> menus, Map<String, String> out) {
        for (String m : menus) {
            try { out.put(m, a.api.call("GET", m, null)); } catch (Exception ignored) { }
        }
    }

    void finish(Plan p, String what) { new Thread(() -> close(p, what)).start(); }

    /** خارج خيط الواجهة: صورة بعد التنفيذ، ثم تسجيل الفرق. */
    void close(Plan p, String what) {
        Map<String, String> after = new HashMap<>();
        snapshot(p.menus, after);
        List<Op> ops = new ArrayList<>();
        for (String menu : p.menus) {
            try { diff(menu, p.keys, p.before.get(menu), after.get(menu), ops); } catch (Exception ignored) { }
        }
        if (ops.isEmpty()) return;
        Entry e = new Entry();
        e.what = title(what);
        e.ops = ops;
        a.runOnUiThread(() -> push(e));
    }

    private static String title(String what) {
        String s = what.split("\n")[0].trim();
        return s.length() > 70 ? s.substring(0, 70) + "…" : s;
    }

    private static boolean dynamic(JSONObject o) { return o.optString("dynamic").equals("true"); }

    private static Map<String, JSONObject> index(JSONArray x) {
        Map<String, JSONObject> m = new LinkedHashMap<>();
        for (int i = 0; i < x.length(); i++) {
            JSONObject o = x.optJSONObject(i);
            if (o != null && o.has(".id")) m.put(o.optString(".id"), o);
        }
        return m;
    }

    private static String name(JSONObject o) {
        for (String k : new String[]{"comment", "name", "host-name", "address", "mac-address", "interface"})
            if (!o.optString(k).isEmpty()) return o.optString(k);
        return o.optString(".id");
    }

    private static Op op(String method, String path, String json, String note) {
        Op o = new Op();
        o.method = method; o.path = path; o.json = json; o.note = note;
        return o;
    }

    private static void diff(String menu, Set<String> keys, String before, String after, List<Op> ops) throws Exception {
        if (before == null || after == null) return;
        if (before.trim().startsWith("{")) {
            JSONObject b = new JSONObject(before), n = new JSONObject(after), back = new JSONObject();
            for (String k : keys) if (b.has(k) && !b.optString(k).equals(n.optString(k))) back.put(k, b.optString(k));
            if (back.length() > 0) ops.add(op("POST", menu + "/set", back.toString(), "إرجاع القيم القديمة في " + menu));
            return;
        }
        JSONArray old = new JSONArray(before);
        Map<String, JSONObject> b = index(old), n = index(new JSONArray(after));
        for (Map.Entry<String, JSONObject> e : n.entrySet()) {
            JSONObject x = b.get(e.getKey()), y = e.getValue();
            String item = menu + "/" + e.getKey();
            if (x == null) {
                if (!dynamic(y)) ops.add(op("DELETE", item, null, "حذف ما أضيف: " + name(y)));
                continue;
            }
            if (dynamic(x) && !dynamic(y)) { ops.add(op("DELETE", item, null, "إلغاء التثبيت: " + name(y))); continue; }
            if (dynamic(y)) continue;
            JSONObject back = new JSONObject();
            for (String k : keys) if ((x.has(k) || y.has(k)) && !x.optString(k).equals(y.optString(k))) back.put(k, x.optString(k));
            if (back.length() > 0) ops.add(op("PATCH", item, back.toString(), "إرجاع القيم القديمة: " + name(y)));
        }
        // المحذوف يرجع من الأخير للأول، حتى يوضع كل عنصر قبل الذي كان بعده
        for (int i = old.length() - 1; i >= 0; i--) {
            JSONObject o = old.optJSONObject(i);
            if (o == null || !o.has(".id") || n.containsKey(o.optString(".id")) || dynamic(o)) continue;
            JSONObject copy = new JSONObject();
            for (java.util.Iterator<String> it = o.keys(); it.hasNext(); ) {
                String k = it.next();
                if (!k.startsWith(".") && !READ_ONLY.contains(k) && !o.optString(k).isEmpty()) copy.put(k, o.optString(k));
            }
            Op op = op("PUT", menu, copy.toString(), "إرجاع المحذوف: " + name(o));
            op.oldId = o.optString(".id");
            JSONObject next = old.optJSONObject(i + 1);
            if (next != null && !dynamic(next) && ordered(menu)) op.next = next.optString(".id");
            ops.add(op);
        }
    }

    /** قوائم ترتيب عناصرها يغير عملها. */
    private static boolean ordered(String menu) {
        return menu.contains("firewall") || menu.contains("filter") || menu.contains("queue") || menu.contains("rule");
    }

    // ───── إعدادات التطبيق ─────
    /** ينفذ تغييراً على إعدادات التطبيق ويسجل القيم القديمة لما تغير فقط. */
    void prefs(String what, Runnable change) {
        if (inside) { change.run(); return; }
        Map<String, Object> before = new HashMap<>(a.prefs.getAll());
        inside = true;
        try { change.run(); } finally { inside = false; }
        Map<String, ?> after = a.prefs.getAll();
        Set<String> all = new HashSet<>(before.keySet());
        all.addAll(after.keySet());
        Map<String, Object> old = new HashMap<>();
        for (String k : all) if (!java.util.Objects.equals(before.get(k), after.get(k))) old.put(k, before.get(k));
        if (old.isEmpty()) return;
        Entry e = new Entry();
        e.what = title(what);
        e.prefs = old;
        push(e);
    }

    @SuppressWarnings("unchecked")
    private void restore(Entry e) {
        SharedPreferences.Editor ed = a.prefs.edit();
        for (Map.Entry<String, Object> x : e.prefs.entrySet()) {
            Object v = x.getValue();
            if (v == null) ed.remove(x.getKey());
            else if (v instanceof String) ed.putString(x.getKey(), (String) v);
            else if (v instanceof Set) ed.putStringSet(x.getKey(), new HashSet<>((Set<String>) v));
            else if (v instanceof Boolean) ed.putBoolean(x.getKey(), (Boolean) v);
            else if (v instanceof Integer) ed.putInt(x.getKey(), (Integer) v);
            else if (v instanceof Long) ed.putLong(x.getKey(), (Long) v);
            else if (v instanceof Float) ed.putFloat(x.getKey(), (Float) v);
        }
        ed.apply();
        list.remove(e);
        a.reloadTheme();
        Toast.makeText(a, "تم التراجع ↩️", Toast.LENGTH_SHORT).show();
        a.refresh();
    }

    // ───── السجل والواجهة ─────
    private void push(Entry e) {
        e.at = System.currentTimeMillis();
        list.add(e);
        while (list.size() > KEEP) list.remove(0);
        show();
    }

    /** عند الدخول لراوتر آخر لا يصح إرجاع تغييرات الراوتر السابق. */
    void forgetRouter() {
        for (int i = list.size() - 1; i >= 0; i--) if (list.get(i).ops != null) list.remove(i);
        show();
    }

    private Entry last() { return list.isEmpty() ? null : list.get(list.size() - 1); }

    /** شريط أعلى الشاشة يظهر بعد أي تغيير يمكن إرجاعه. */
    void attach(LinearLayout page) {
        bar = new TextView(a);
        bar.setTextSize(14 * a.zoom());
        bar.setTextColor(0xffffffff);
        bar.setGravity(android.view.Gravity.CENTER);
        bar.setPadding(a.dp(14), a.dp(10), a.dp(14), a.dp(10));
        bar.setBackground(Ui.ripple(Ui.box(0xff475569, 0, a.dp(14))));
        bar.setOnClickListener(v -> askLast());
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(a.dp(16), a.dp(4), a.dp(16), a.dp(4));
        page.addView(bar, p);
        show();
    }

    private void show() {
        if (bar == null) return;
        Entry e = last();
        boolean on = e != null && System.currentTimeMillis() - e.at < RECENT && (e.ops == null || a.logged);
        bar.setVisibility(on ? View.VISIBLE : View.GONE);
        if (on) bar.setText("↩️ تراجع عن: " + e.what);
    }

    void askLast() {
        Entry e = last();
        if (e == null) Toast.makeText(a, "لا يوجد تغيير للتراجع عنه", Toast.LENGTH_SHORT).show();
        else ask(e);
    }

    private void ask(Entry e) {
        StringBuilder s = new StringBuilder("التراجع عن:\n" + e.what);
        if (e.ops == null) s.append("\n\nترجع إعدادات التطبيق كما كانت قبل هذا التغيير.");
        else {
            s.append("\n\nسيُنفذ على الراوتر:");
            for (int i = 0; i < e.ops.size() && i < 8; i++) s.append("\n• ").append(e.ops.get(i).note);
            if (e.ops.size() > 8) s.append("\n• و").append(e.ops.size() - 8).append(" أخرى");
            s.append("\n\nإذا تغير نفس الشيء بعد هذا الأمر فالتراجع يكتب القيمة القديمة فوقه.");
        }
        new Sheet(a).setTitle("↩️ تراجع").setMessage(s.toString())
            .setNegativeButton("إلغاء", null)
            .setPositiveButton("تراجع", (d, w) -> { if (e.ops == null) restore(e); else run(e); }).show();
    }

    private void run(Entry e) {
        if (!list.contains(e)) return;
        Toast.makeText(a, "جارٍ التراجع...", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            Map<String, String> ids = new HashMap<>();
            StringBuilder errors = new StringBuilder();
            int done = 0;
            for (Op op : e.ops) {
                try {
                    if (op.method.equals("PUT")) {
                        JSONObject j = new JSONObject(op.json);
                        String next = op.next == null ? null : ids.containsKey(op.next) ? ids.get(op.next) : op.next;
                        if (next != null && !next.isEmpty()) j.put("place-before", next);
                        String r = put(op.path, j);
                        if (r.trim().startsWith("{")) ids.put(op.oldId, new JSONObject(r).optString(".id"));
                    } else a.api.call(op.method, op.path, op.json);
                    done++;
                } catch (Exception x) {
                    errors.append("• ").append(op.note).append("\n").append(x.getMessage()).append("\n");
                }
            }
            int ok = done;
            a.runOnUiThread(() -> {
                if (a.isFinishing()) return;
                // ما نجح لا يُعاد، وما فشل يبقى بالسجل فقط إذا لم ينجح شيء
                if (ok > 0 || errors.length() == 0) list.remove(e);
                if (errors.length() > 0) a.message("التراجع لم يكتمل", "نجح " + ok + " من " + e.ops.size() + ".\n\n" + errors);
                else Toast.makeText(a, "تم التراجع ↩️", Toast.LENGTH_SHORT).show();
                a.refresh();
            });
        }).start();
    }

    /** الراوتر يرفض الخصائص التي لا تُكتب، فنحذف المرفوضة ونعيد المحاولة. */
    private String put(String path, JSONObject j) throws Exception {
        for (int tries = 0; ; tries++) {
            try {
                return a.api.call("PUT", path, j.toString());
            } catch (java.io.IOException x) {
                Matcher m = UNKNOWN.matcher(String.valueOf(x.getMessage()));
                String bad = m.find() ? m.group(1) : j.has("place-before") ? "place-before" : null;
                if (bad == null || !j.has(bad) || tries > 40) throw x;
                j.remove(bad);
            }
        }
    }

    void screen() {
        a.screen("↩️ سجل التراجع", "آخر التغييرات التي يمكن إرجاعها. اضغط على واحد للتراجع عنه.");
        if (list.isEmpty()) a.card("لا يوجد تغيير للتراجع عنه\nيظهر هنا كل أمر تنفذه ويمكن إرجاعه. السجل يُمسح عند إغلاق التطبيق.", a.color(4), null);
        java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("HH:mm", java.util.Locale.US);
        for (int i = list.size() - 1; i >= 0; i--) {
            Entry e = list.get(i);
            a.card((e.ops == null ? "🎨 " : "🛜 ") + e.what + "\n" + f.format(new java.util.Date(e.at))
                + (e.ops == null ? " • إعدادات التطبيق" : " • الراوتر • " + e.ops.size() + " خطوة"), a.color(3), () -> ask(e));
        }
    }
}
