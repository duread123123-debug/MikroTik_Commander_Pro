package iq.home.commander;

import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.net.Uri;
import android.view.View;
import android.widget.TextView;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

/** الرسم البياني، استهلاك الأجهزة، الأجهزة الجديدة، وحفظ الإعدادات على الموبايل. */
final class Insights {
    static final int SAVE = 41;
    private final MainActivity a;
    private String export = "";
    Insights(MainActivity a) { this.a = a; }

    static final class Graph extends View {
        private final List<long[]> points = new ArrayList<>();
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        boolean percent;
        Graph(Context c) { super(c); int v = c instanceof MainActivity ? ((MainActivity) c).pref("gw") : 0; p.setStrokeWidth(v <= 0 ? 5 : v / 20f); p.setTextSize(32); }
        void add(long rx, long tx) {
            points.add(new long[]{rx, tx});
            if (points.size() > 60) points.remove(0);
            invalidate();
        }
        @Override protected void onDraw(Canvas c) {
            long max = percent ? 100 : 1000000;
            for (long[] v : points) max = Math.max(max, Math.max(v[0], v[1]));
            int w = getWidth(), h = getHeight() - 8;
            for (int k = 0; k < 2; k++) {
                p.setColor(k == 0 ? 0xff38bdf8 : 0xfff59e0b);
                for (int i = 1; i < points.size(); i++)
                    c.drawLine((i - 1) * w / 59f, h - points.get(i - 1)[k] * (h - 40f) / max,
                        i * w / 59f, h - points.get(i)[k] * (h - 40f) / max, p);
            }
            p.setColor(0xff9ca3af);
            c.drawText(percent ? "100%   (المعالج أزرق، الذاكرة برتقالي)" : "max " + max / 1000000 + " Mbps   (rx أزرق، tx برتقالي)", 8, 32, p);
        }
    }

    void usage() {
        a.screen("📈 استهلاك الأجهزة", "مجموع الاتصالات المفتوحة الآن فقط، وليس استهلاك اليوم أو الشهر");
        a.button("🔄 تحديث", a.color(2), a::refresh);
        a.task(() -> new JSONObject()
            .put("l", new JSONArray(a.api.call("GET", "ip/dhcp-server/lease", null)))
            .put("c", new JSONArray(a.api.call("GET", "ip/firewall/connection", null))).toString(), r -> {
            JSONObject all = new JSONObject(r);
            JSONArray leases = all.getJSONArray("l"), cons = all.getJSONArray("c");
            List<Object[]> rows = new ArrayList<>();
            long top = 1;
            for (int i = 0; i < leases.length(); i++) {
                JSONObject l = leases.getJSONObject(i);
                String ip = l.optString("address");
                long down = 0, up = 0;
                for (int j = 0; j < cons.length(); j++) {
                    JSONObject c = cons.getJSONObject(j);
                    if (!c.optString("src-address").split(":")[0].equals(ip)) continue;
                    up += c.optLong("orig-bytes");
                    down += c.optLong("repl-bytes");
                }
                if (up + down == 0) continue;
                top = Math.max(top, up + down);
                rows.add(new Object[]{l.optString("comment", l.optString("host-name", ip)), down, up});
            }
            rows.sort((x, y) -> Long.compare((long) y[1] + (long) y[2], (long) x[1] + (long) x[2]));
            for (Object[] v : rows)
                a.card(v[0] + "\n" + a.bar((int) (100 * ((long) v[1] + (long) v[2]) / top))
                    + "\n⬇ " + size((long) v[1]) + "   ⬆ " + size((long) v[2]), a.color(3), null);
            if (rows.isEmpty()) a.card("لا توجد بيانات", a.color(4), null);
        });
    }

    private static String size(long b) {
        return b >= 1000000000 ? b / 100000000 / 10.0 + " GB" : b / 100000 / 10.0 + " MB";
    }

    /** يعرض تنبيهاً بالأجهزة التي لم تُشاهد سابقاً. أول مرة تُحفظ بصمت. */
    void newDevices(TextView card) {
        String key = "known:" + a.api.host;
        a.task(() -> a.api.call("GET", "ip/dhcp-server/lease", null), r -> {
            JSONArray list = new JSONArray(r);
            Set<String> known = a.prefs.getStringSet(key, null), now = new HashSet<>();
            if (known != null) now.addAll(known);
            StringBuilder fresh = new StringBuilder();
            for (int i = 0; i < list.length(); i++) {
                JSONObject o = list.getJSONObject(i);
                String mac = o.optString("mac-address");
                if (mac.isEmpty() || !now.add(mac)) continue;
                fresh.append("\n").append(o.optString("host-name", "جهاز غير معروف")).append("  ").append(mac);
            }
            if (known == null) { a.prefs.edit().putStringSet(key, now).apply(); return; }
            if (fresh.length() == 0) return;
            card.setText("🆕 أجهزة جديدة على الشبكة (اضغط بعد مراجعتها):" + fresh);
            card.setVisibility(View.VISIBLE);
            card.setOnClickListener(v -> { a.prefs.edit().putStringSet(key, now).apply(); v.setVisibility(View.GONE); });
        }, error -> { });
    }

    void backup() {
        a.request("POST", "execute", "{\"script\":\"/export\",\"as-string\":\"true\"}", r -> {
            export = new JSONObject(r).optString("ret");
            if (export.isEmpty()) { a.message("خطأ", "لم يرجع الراوتر أي إعدادات"); return; }
            a.startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType("text/plain").putExtra(Intent.EXTRA_TITLE, "router-export.rsc"), SAVE);
        });
    }

    void write(Uri uri) {
        try (OutputStream o = a.getContentResolver().openOutputStream(uri)) {
            o.write(export.getBytes("UTF-8"));
            a.message("تم", "حُفظ ملف الإعدادات (نص للقراءة والاستعادة اليدوية، وليس نسخة .backup كاملة).");
        } catch (Exception e) {
            a.message("خطأ", String.valueOf(e.getMessage()));
        }
    }
}
