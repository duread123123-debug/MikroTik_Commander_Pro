package iq.home.commander;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

/** مشاكل شائعة: فحوص قراءة فقط تظهر خطوة خطوة. */
final class Problems {
    private final MainActivity a;
    Problems(MainActivity a) { this.a = a; }

    private interface Check { String run() throws Exception; }
    private static final class Step {
        final String title; final Check check;
        Step(String t, Check c) { title = t; check = c; }
    }

    // النتيجة تبدأ بـ ✅ أو ⚠️ أو ❌ أو ℹ️
    void screen() {
        a.screen("🧯 مشاكل شائعة", "اختر المشكلة، والفحص لا يغير شيئاً");
        a.card("🚀 الإنترنت بطيء\nالمزود، الكيبل، ومن يستهلك", a.color(3), () -> a.open(this::slow));
        a.card("📶 جهاز ما يتصل بالواي فاي\nالشبكة، المنع، والعناوين", a.color(3), () -> a.open(this::wifi));
        a.card("🎮 اللعبة بيها لاك\nالبنغ والتذبذب والإشارة", a.color(3), () -> a.open(this::game));
    }

    private void run(String title, List<Step> steps) {
        a.screen(title, steps.size() + " خطوات");
        a.button("🔄 إعادة الفحص", a.color(4), a::refresh);
        next(steps, 0);
    }

    private void next(List<Step> steps, int i) {
        if (i == steps.size()) { a.card("انتهى الفحص. ابدأ بحل ما عليه ❌ ثم ⚠️", a.color(4), null); return; }
        Step s = steps.get(i);
        String head = (i + 1) + ". " + s.title + "\n";
        android.widget.TextView card = a.card(head + "جارٍ الفحص...", a.color(3), null);
        a.task(s.check::run, r -> {
            Ui.decorate(card, head + r, a.color(3), a.color(4), a.dp(40), false);
            next(steps, i + 1);
        }, error -> {
            Ui.decorate(card, head + "ℹ️ تعذرت هذه الخطوة: " + error, a.color(3), a.color(4), a.dp(40), false);
            next(steps, i + 1);
        });
    }

    private JSONArray get(String path) throws Exception { return new JSONArray(a.api.call("GET", path, null)); }
    private JSONArray post(String path, JSONObject body) throws Exception { return new JSONArray(a.api.call("POST", path, body.toString())); }

    /** منفذ الإنترنت من المسار الافتراضي الفعال. */
    private String wan() throws Exception {
        JSONArray r = get("ip/route");
        for (int i = 0; i < r.length(); i++) {
            JSONObject o = r.getJSONObject(i);
            if (!o.optString("dst-address").equals("0.0.0.0/0") || !o.optString("active").equals("true")) continue;
            String gw = o.optString("immediate-gw", o.optString("gateway"));
            return gw.contains("%") ? gw.substring(gw.indexOf('%') + 1) : gw;
        }
        throw new Exception("لا يوجد مسار للإنترنت");
    }

    private static int ms(String time) {
        Matcher m = Pattern.compile("(?:(\\d+)s)?(?:(\\d+)ms)?(?:\\d+us)?").matcher(time);
        if (time.isEmpty() || !m.matches()) return -1;
        return (m.group(1) == null ? 0 : Integer.parseInt(m.group(1)) * 1000) + (m.group(2) == null ? 0 : Integer.parseInt(m.group(2)));
    }

    private String ping() throws Exception {
        JSONArray r = post("ping", new JSONObject().put("address", "1.1.1.1").put("count", "20").put("interval", "200ms"));
        int got = 0, sum = 0, max = 0, jitter = 0, last = -1;
        for (int i = 0; i < r.length(); i++) {
            int t = ms(r.getJSONObject(i).optString("time"));
            if (t < 0) continue;
            got++;
            sum += t;
            max = Math.max(max, t);
            if (last >= 0) jitter += Math.abs(t - last);
            last = t;
        }
        if (got == 0) return "❌ لا يوجد رد من الإنترنت";
        int avg = sum / got, lost = 100 * (r.length() - got) / r.length(), j = got > 1 ? jitter / (got - 1) : 0;
        String mark = lost > 5 || avg > 150 ? "❌ " : lost > 0 || avg > 80 || j > 20 ? "⚠️ " : "✅ ";
        return mark + "البنغ " + avg + " ms، الأعلى " + max + "، التذبذب " + j + "، الضياع " + lost + "%"
            + (lost > 0 ? "\nالضياع سببه غالباً المزود أو الكيبل." : "");
    }

    private String cpu() throws Exception {
        int c = new JSONObject(a.api.call("GET", "system/resource", null)).optInt("cpu-load");
        return (c > 85 ? "❌ " : c > 60 ? "⚠️ " : "✅ ") + "المعالج " + c + "%";
    }

    private String cable() throws Exception {
        String wan = wan();
        try {
            JSONObject o = post("interface/ethernet/monitor", new JSONObject().put("numbers", wan).put("once", "")).getJSONObject(0);
            String rate = o.optString("rate");
            boolean slow = rate.startsWith("10M") || rate.startsWith("100M");
            return (slow ? "⚠️ " : "✅ ") + wan + " مربوط بسرعة " + rate + (slow ? "\nإذا اشتراكك أسرع، بدل الكيبل أو افحص المنفذ." : "");
        } catch (java.io.IOException e) {
            return "ℹ️ " + wan + " ليس منفذاً سلكياً مباشراً (مثل PPPoE)، افحص الكيبل بنفسك.";
        }
    }

    private String traffic() throws Exception {
        String wan = wan();
        JSONObject t = post("interface/monitor-traffic", new JSONObject().put("interface", wan).put("once", "")).getJSONObject(0);
        return "ℹ️ الآن على " + wan + ": تنزيل " + mbps(t.optLong("rx-bits-per-second")) + "، رفع " + mbps(t.optLong("tx-bits-per-second"))
            + "\nقارنه بسرعة اشتراكك. إذا قريب منها فأحد يستهلكها.";
    }

    private static String mbps(long bits) { return String.format(java.util.Locale.US, "%.1f Mbps", bits / 1e6); }

    private String heavy() throws Exception {
        JSONArray leases = get("ip/dhcp-server/lease"), cons = get("ip/firewall/connection");
        List<Object[]> rows = new ArrayList<>();
        for (int i = 0; i < leases.length(); i++) {
            JSONObject l = leases.getJSONObject(i);
            String ip = l.optString("address");
            long rate = 0;
            for (int j = 0; j < cons.length(); j++) {
                JSONObject c = cons.getJSONObject(j);
                if (c.optString("src-address").split(":")[0].equals(ip)) rate += c.optLong("orig-rate") + c.optLong("repl-rate");
            }
            if (rate > 500000) rows.add(new Object[]{l.optString("comment", l.optString("host-name", ip)), rate});
        }
        rows.sort((x, y) -> Long.compare((long) y[1], (long) x[1]));
        if (rows.isEmpty()) return "✅ لا يوجد جهاز يستهلك بشكل واضح الآن";
        StringBuilder s = new StringBuilder("⚠️ الأكثر استهلاكاً الآن:");
        for (int i = 0; i < Math.min(3, rows.size()); i++) s.append('\n').append(rows.get(i)[0]).append(": ").append(mbps((long) rows.get(i)[1]));
        return s.toString();
    }

    private String queues() throws Exception {
        JSONArray q = get("queue/simple");
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < q.length(); i++) {
            JSONObject o = q.getJSONObject(i);
            if (!o.optString("disabled").equals("true")) s.append('\n').append(o.optString("name")).append(": ").append(o.optString("max-limit"));
        }
        return s.length() == 0 ? "✅ لا يوجد تحديد سرعة" : "⚠️ تحديدات سرعة مفعلة:" + s;
    }

    private void slow() {
        List<Step> s = new ArrayList<>();
        s.add(new Step("معالج الراوتر", this::cpu));
        s.add(new Step("البنغ وضياع الحزم", this::ping));
        s.add(new Step("كيبل الإنترنت", this::cable));
        s.add(new Step("الاستهلاك الحالي", this::traffic));
        s.add(new Step("من يستهلك", this::heavy));
        s.add(new Step("تحديد السرعة", this::queues));
        run("🚀 الإنترنت بطيء", s);
    }

    private String radios() throws Exception {
        JSONArray w = get("interface/wifi");
        StringBuilder s = new StringBuilder();
        boolean bad = false;
        for (int i = 0; i < w.length(); i++) {
            JSONObject o = w.getJSONObject(i);
            boolean off = o.optString("disabled").equals("true");
            bad |= off;
            s.append('\n').append(o.optString("configuration.ssid", o.optString("name"))).append(" (").append(o.optString("name")).append("): ")
                .append(off ? "مطفأة" : "تعمل");
            if (o.optString("security.authentication-types").equals("wpa3-psk")) {
                bad = true;
                s.append("، WPA3 فقط والأجهزة القديمة لا تتصل");
            }
        }
        if (w.length() == 0) return "❌ لا توجد واجهة واي فاي";
        return (bad ? "⚠️ الشبكات:" : "✅ الشبكات:") + s;
    }

    private String denied() throws Exception {
        JSONArray l = get("interface/wifi/access-list");
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < l.length(); i++) {
            JSONObject o = l.getJSONObject(i);
            if (o.optString("action").equals("reject") && !o.optString("disabled").equals("true"))
                s.append('\n').append(o.optString("mac-address", "قاعدة عامة"));
        }
        JSONArray d = get("ip/dhcp-server/lease");
        for (int i = 0; i < d.length(); i++) {
            JSONObject o = d.getJSONObject(i);
            if (o.optString("block-access").equals("true") || o.optString("blocked").equals("true"))
                s.append('\n').append(o.optString("host-name", o.optString("mac-address"))).append(" (DHCP)");
        }
        return s.length() == 0 ? "✅ لا يوجد منع من الاتصال" : "⚠️ ممنوعون من الاتصال، تأكد أن جهازك ليس منهم:" + s;
    }

    private String addresses() throws Exception {
        JSONArray servers = get("ip/dhcp-server"), pools = get("ip/pool"), used = get("ip/pool/used");
        StringBuilder s = new StringBuilder();
        String mark = "✅ ";
        for (int i = 0; i < servers.length(); i++) {
            JSONObject o = servers.getJSONObject(i);
            String pool = o.optString("address-pool");
            if (o.optString("disabled").equals("true")) { mark = "❌ "; s.append("\nموزع ").append(o.optString("name")).append(" مطفأ"); continue; }
            for (int j = 0; j < pools.length(); j++) {
                JSONObject p = pools.getJSONObject(j);
                if (!p.optString("name").equals(pool)) continue;
                long size = 0;
                for (String range : p.optString("ranges").split(",")) {
                    String[] ends = range.split("-");
                    size += ends.length == 2 ? number(ends[1]) - number(ends[0]) + 1 : 1;
                }
                int n = 0;
                for (int k = 0; k < used.length(); k++) if (used.getJSONObject(k).optString("pool").equals(pool)) n++;
                if (n >= size) mark = "❌ ";
                s.append('\n').append(pool).append(": مستعمل ").append(n).append(" من ").append(size);
            }
        }
        if (servers.length() == 0) return "ℹ️ الراوتر لا يوزع العناوين";
        return mark + "العناوين:" + s;
    }

    private static long number(String ip) {
        long n = 0;
        for (String p : ip.trim().split("\\.")) n = n * 256 + Long.parseLong(p);
        return n;
    }

    private String wifiLog() throws Exception {
        JSONArray l = get("log");
        List<String> found = new ArrayList<>();
        for (int i = l.length() - 1; i >= 0 && found.size() < 5; i--) {
            JSONObject o = l.getJSONObject(i);
            String topics = o.optString("topics"), m = o.optString("message");
            if ((topics.contains("wifi") || topics.contains("wireless")) && (m.contains("disconnected") || m.contains("rejected") || m.contains("fail")))
                found.add(o.optString("time") + "  " + m);
        }
        if (found.isEmpty()) return "ℹ️ لا توجد أخطاء حديثة بالسجل. جرّب تتصل الآن ثم أعد الفحص.";
        return "⚠️ آخر الأخطاء:\n" + String.join("\n", found) + "\nإذا ظهر key-handshake فالرمز غالباً خطأ.";
    }

    private void wifi() {
        List<Step> s = new ArrayList<>();
        s.add(new Step("الشبكات", this::radios));
        s.add(new Step("قوائم المنع", this::denied));
        s.add(new Step("عناوين الأجهزة", this::addresses));
        s.add(new Step("سجل الواي فاي", this::wifiLog));
        s.add(new Step("على الجهاز نفسه", () -> "ℹ️ انسَ الشبكة ثم اتصل من جديد وتأكد من الرمز. الأجهزة القديمة تحتاج 2.4GHz."));
        run("📶 جهاز ما يتصل بالواي فاي", s);
    }

    private String signal() throws Exception {
        JSONArray r = get("interface/wifi/registration-table");
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < r.length(); i++) {
            JSONObject o = r.getJSONObject(i);
            Matcher m = Pattern.compile("-?\\d+").matcher(o.optString("signal"));
            if (m.find() && Integer.parseInt(m.group()) < -70) s.append('\n').append(o.optString("mac-address")).append(": ").append(m.group()).append(" dBm");
        }
        if (s.length() == 0) return "✅ إشارة المتصلين بالواي فاي مقبولة";
        return "⚠️ إشارة ضعيفة:" + s + "\nقرّب الجهاز أو استعمل كيبل للعب.";
    }

    private String nat() throws Exception {
        String wan = wan();
        JSONArray l = get("ip/address");
        for (int i = 0; i < l.length(); i++) {
            JSONObject o = l.getJSONObject(i);
            if (!o.optString("interface").equals(wan) && !o.optString("actual-interface").equals(wan)) continue;
            String ip = o.optString("address").split("/")[0];
            boolean cg = ip.matches("100\\.(6[4-9]|[7-9]\\d|1[01]\\d|12[0-7])\\..*");
            boolean local = ip.matches("(10\\.|192\\.168\\.|172\\.(1[6-9]|2\\d|3[01])\\.).*");
            return cg || local ? "⚠️ عنوانك " + ip + " خلف NAT عند المزود أو المودم. قد يؤثر على استضافة اللعب وليس على البنغ." : "✅ عنوانك عام: " + ip;
        }
        return "ℹ️ لم أجد عنوان منفذ الإنترنت";
    }

    private void game() {
        List<Step> s = new ArrayList<>();
        s.add(new Step("البنغ والتذبذب", this::ping));
        s.add(new Step("هل الخط مشغول", this::traffic));
        s.add(new Step("من يستهلك", this::heavy));
        s.add(new Step("إشارة الواي فاي", this::signal));
        s.add(new Step("معالج الراوتر", this::cpu));
        s.add(new Step("نوع العنوان", this::nat));
        run("🎮 اللعبة بيها لاك", s);
    }
}
