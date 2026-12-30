package iq.home.commander;

import org.json.JSONArray;
import org.json.JSONObject;

/** مربعات حية بالرئيسية: الإنترنت والسرعة والمتصلون والحرارة. قراءة فقط. */
final class Widgets {
    static final String NET = "الإنترنت", SPEED = "السرعة الآن", CLIENTS = "المتصلون", TEMP = "الحرارة";
    private final MainActivity a;
    Widgets(MainActivity a) { this.a = a; }

    static boolean live(String key) {
        return key.equals(NET) || key.equals(SPEED) || key.equals(CLIENTS) || key.equals(TEMP);
    }

    void start() { poll(a.gen); }

    private void later(int g) {
        a.body.postDelayed(() -> poll(g), 4000);
    }

    private void poll(int g) {
        if (g != a.gen || a.isFinishing() || a.isDestroyed()) return;
        // التطبيق بالخلفية: لا نطلب شيئاً من الراوتر
        if (a.getWindow().getDecorView().getWindowVisibility() != android.view.View.VISIBLE) { later(g); return; }
        a.task(() -> {
            JSONObject out = new JSONObject().put(NET, "غير معروف").put(SPEED, "—").put(CLIENTS, "—").put(TEMP, "غير متوفرة");
            try {
                String wan = "";
                boolean up = false;
                JSONArray routes = new JSONArray(a.api.call("GET", "ip/route", null));
                for (int i = 0; i < routes.length(); i++) {
                    JSONObject r = routes.getJSONObject(i);
                    if (!r.optString("dst-address").equals("0.0.0.0/0") || !r.optString("active").equals("true")) continue;
                    up = true;
                    String gw = r.optString("immediate-gw", r.optString("gateway"));
                    wan = gw.contains("%") ? gw.substring(gw.indexOf('%') + 1) : gw;
                }
                // وجود مسار لا يضمن وصول الإنترنت، لذلك نقول "المسار"
                out.put(NET, up ? "🟢 المسار فعال" : "🔴 لا يوجد مسار");
                if (up) {
                    JSONObject t = new JSONArray(a.api.call("POST", "interface/monitor-traffic",
                        new JSONObject().put("interface", wan).put("once", "").toString())).getJSONObject(0);
                    out.put(SPEED, "⬇ " + mbps(t.optLong("rx-bits-per-second")) + "  ⬆ " + mbps(t.optLong("tx-bits-per-second")));
                }
            } catch (Exception ignored) { }
            try {
                JSONArray leases = new JSONArray(a.api.call("GET", "ip/dhcp-server/lease", null));
                int n = 0;
                for (int i = 0; i < leases.length(); i++)
                    if (leases.getJSONObject(i).optString("status").equals("bound")) n++;
                out.put(CLIENTS, n + " جهاز");
            } catch (Exception ignored) { }
            try {
                JSONArray health = new JSONArray(a.api.call("GET", "system/health", null));
                for (int i = 0; i < health.length(); i++) {
                    JSONObject h = health.getJSONObject(i);
                    if (h.optString("name").contains("temperature")) { out.put(TEMP, h.optString("value") + "°C"); break; }
                }
            } catch (Exception ignored) { }
            return out.toString();
        }, r -> {
            JSONObject o = new JSONObject(r);
            for (String k : new String[]{NET, SPEED, CLIENTS, TEMP}) a.arrange.update(k, o.optString(k));
            later(g);
        }, error -> later(g));
    }

    private static String mbps(long bits) {
        return String.format(java.util.Locale.US, "%.1fM", bits / 1e6);
    }
}
