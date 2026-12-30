package iq.home.commander;

import android.app.AlertDialog;
import android.hardware.biometrics.BiometricPrompt;
import android.os.CancellationSignal;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.jcraft.jsch.ChannelExec;
import com.jcraft.jsch.Session;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

/** أدوات إضافية: الجدولة، الاستهلاك اليومي، الاسترجاع، استقرار الإنترنت، اتصالات NAS وقفل التطبيق. */
final class Plus {
    private final MainActivity a;
    boolean locked;
    private long left;
    Plus(MainActivity a) { this.a = a; }

    void screen() {
        a.screen("🧰 أدوات إضافية", "");
        if (a.logged) {
            a.card("🔔 تنبيهات الراوتر والويدجت\nجهاز جديد، انقطاع، حرارة، تحديث", a.color(3), () -> RouterWatch.setup(a));
            a.card("⏰ جدولة الإنترنت\nاختر جهازاً ثم «جدولة الإنترنت»", a.color(3), () -> a.open(a.extras::devices));
            a.card("📅 الاستهلاك اليومي والشهري\nعلى منفذ المزود", a.color(3), () -> a.open(this::usage));
            a.card("♻️ استرجاع نسخة احتياطية\nمن النسخ الموجودة على الراوتر", a.color(3), () -> a.open(this::restore));
            a.card("📉 استقرار الإنترنت\nالبنغ وضياع الحزم", a.color(3), () -> a.open(this::stability));
        }
        a.card("👀 المتصلون بالـ NAS\nتنبيه عند دخول جديد، والشاشة مفتوحة", a.color(3), () -> a.open(this::nasWatch));
        lockCard();
    }

    // ───── الجدولة ─────
    private static String esc(String s) { return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("$", "\\$"); }

    private static String both(String verb, String tag) {
        return "/ip firewall filter " + verb + " [find where comment=\"" + tag + "\"]; /ipv6 firewall filter " + verb + " [find where comment=\"" + tag + "\"]";
    }

    private static String task(String name, String when, String event) {
        return "/system scheduler add name=\"" + name + "\" " + when + " on-event=\"" + esc(event) + "\"; ";
    }

    void schedule(String mac, String name) {
        String tag = "app-time-" + mac;
        String clear = "/system scheduler remove [find where name~\"^" + tag + "\"]; ";
        new Sheet(a).setTitle("جدولة: " + name)
            .setItems(new String[]{"⏸ إيقاف لمدة ساعة", "⏸ إيقاف لمدة 3 ساعات", "🌙 إيقاف كل ليلة", "✖ إلغاء الجدولة"}, (d, w) -> {
                String block = a.blockScript(mac).replace("app-block-" + mac, tag);
                if (w < 2) {
                    int hours = w == 0 ? 1 : 3;
                    send("إيقاف إنترنت " + name + " لمدة " + hours + " ساعة", clear + block + "; "
                        + task(tag, "interval=" + hours + "h", both("remove", tag) + "; /system scheduler remove [find where name=\"" + tag + "\"]"));
                } else if (w == 2) night(mac, name, tag, clear, block);
                else send("إلغاء جدولة " + name, clear + both("remove", tag));
            }).show();
    }

    private void night(String mac, String name, String tag, String clear, String block) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(a.dp(20), a.dp(8), a.dp(20), a.dp(8));
        EditText from = new EditText(a), to = new EditText(a);
        from.setHint("من (مثل 23:00)");
        to.setHint("إلى (مثل 07:00)");
        box.addView(from);
        box.addView(to);
        new Sheet(a).setTitle("كل ليلة").setView(box).setNegativeButton("إلغاء", null)
            .setPositiveButton("متابعة", (d, w) -> {
                String f = from.getText().toString().trim(), t = to.getText().toString().trim();
                String ok = "([01]?\\d|2[0-3]):[0-5]\\d";
                if (!f.matches(ok) || !t.matches(ok) || f.equals(t)) { a.message("خطأ", "اكتب الوقت مثل 23:00"); return; }
                String add = block.substring(0, block.indexOf(":foreach")).replace(" action=drop ", " action=drop disabled=yes ");
                String kick = a.kick("[find where mac-address=" + mac + "]");
                send("إيقاف إنترنت " + name + " كل يوم من " + f + " إلى " + t + "\nيبدأ من أول موعد قادم، وساعة الراوتر يجب أن تكون صحيحة.",
                    clear + add
                    + task(tag + "-on", "start-time=" + f + ":00 interval=1d", both("enable", tag) + "; " + kick)
                    + task(tag + "-off", "start-time=" + t + ":00 interval=1d", both("disable", tag)));
            }).show();
    }

    private void send(String what, String script) {
        try {
            a.change(what, "POST", "execute", new JSONObject().put("script", script).put("as-string", "true").toString(), r -> {
                String out = r.startsWith("{") ? new JSONObject(r).optString("ret") : r;
                a.message("النتيجة", out.trim().isEmpty() ? "تم ✅" : out);
                a.refresh();
            });
        } catch (Exception e) { a.message("خطأ", String.valueOf(e.getMessage())); }
    }

    // ───── الاستهلاك اليومي ─────
    private void usage() {
        a.screen("📅 الاستهلاك", "الراوتر يأخذ قراءة كل منتصف ليل، حتى لو التطبيق مغلق");
        String wan = a.prefs.getString("wan", "");
        a.button("🌐 منفذ المزود: " + (wan.isEmpty() ? "اختر" : wan), a.color(4), this::chooseWan);
        if (wan.isEmpty()) return;
        a.button("▶️ تشغيل التسجيل على الراوتر", a.color(2), () -> {
            String port = "[/interface get [find where name=\"" + wan + "\"] ";
            String snap = ":local n (\"app-day-\" . [/system clock get date]); :if ([:len [/system scheduler find where name=$n]] = 0) do={"
                + "/system scheduler add name=$n disabled=yes comment=(" + port + "rx-byte] . \",\" . " + port + "tx-byte])}; "
                + ":local l [/system scheduler find where name~\"^app-day-\"]; :if ([:len $l] > 62) do={/system scheduler remove ($l->0)}";
            send("تسجيل استهلاك " + wan + " يومياً", "/system scheduler remove [find where name=\"app-usage\"]; "
                + task("app-usage", "start-time=00:00:00 interval=1d", snap) + snap);
        });
        a.task(() -> new JSONObject().put("s", new JSONArray(a.api.call("GET", "system/scheduler", null)))
            .put("i", new JSONArray(a.api.call("GET", "interface", null))).toString(), r -> {
            JSONObject all = new JSONObject(r);
            JSONArray s = all.getJSONArray("s"), ports = all.getJSONArray("i");
            java.util.TreeMap<String, long[]> days = new java.util.TreeMap<>();
            for (int i = 0; i < s.length(); i++) {
                JSONObject o = s.getJSONObject(i);
                String n = o.optString("name");
                String[] v = o.optString("comment").split(",");
                if (n.startsWith("app-day-") && v.length == 2) days.put(n.substring(8), new long[]{Long.parseLong(v[0]), Long.parseLong(v[1])});
            }
            if (days.isEmpty()) { a.card("لا توجد قراءات بعد. شغّل التسجيل أولاً.", a.color(4), null); return; }
            long[] now = null;
            for (int i = 0; i < ports.length(); i++) {
                JSONObject o = ports.getJSONObject(i);
                if (wan.equals(o.optString("name"))) now = new long[]{o.optLong("rx-byte"), o.optLong("tx-byte")};
            }
            java.util.TreeMap<String, long[]> months = new java.util.TreeMap<>();
            List<String> lines = new ArrayList<>();
            long[] next = now;
            for (String day : days.descendingKeySet()) {
                long[] start = days.get(day);
                if (next == null) break;
                // العداد يتصفر عند إعادة التشغيل
                long down = next[0] >= start[0] ? next[0] - start[0] : next[0];
                long up = next[1] >= start[1] ? next[1] - start[1] : next[1];
                lines.add(day + "\n⬇ " + gb(down) + "   ⬆ " + gb(up));
                long[] m = months.computeIfAbsent(day.substring(0, Math.min(7, day.length())), k -> new long[2]);
                m[0] += down;
                m[1] += up;
                next = start;
            }
            a.text("الشهري", 18, a.color(3));
            for (String m : months.descendingKeySet()) a.card("🗓 " + m + "\n⬇ " + gb(months.get(m)[0]) + "   ⬆ " + gb(months.get(m)[1]), a.color(3), null);
            a.text("اليومي (أول يوم يُحسب من لحظة التشغيل)", 18, a.color(3));
            for (String line : lines) a.card(line, a.color(3), null);
        });
    }

    private static String gb(long b) { return String.format(java.util.Locale.US, "%.2f GB", b / 1e9); }

    private void chooseWan() {
        a.request("GET", "interface", null, r -> {
            JSONArray l = new JSONArray(r);
            String[] names = new String[l.length()];
            for (int i = 0; i < names.length; i++) names[i] = l.getJSONObject(i).optString("name");
            new Sheet(a).setTitle("منفذ المزود").setItems(names, (d, w) -> {
                a.prefs.edit().putString("wan", names[w]).apply();
                a.refresh();
            }).show();
        });
    }

    // ───── الاسترجاع ─────
    private void restore() {
        a.screen("♻️ استرجاع نسخة", "الاسترجاع يبدل كل الإعدادات ويعيد تشغيل الراوتر");
        a.request("GET", "file", null, r -> {
            JSONArray l = new JSONArray(r);
            int n = 0;
            for (int i = 0; i < l.length(); i++) {
                JSONObject o = l.getJSONObject(i);
                String name = o.optString("name");
                if (!name.endsWith(".backup")) continue;
                n++;
                a.card("💾 " + name + "\n" + o.optString("last-modified", o.optString("creation-time")), a.color(3), () -> load(name));
            }
            if (n == 0) a.card("لا توجد نسخ على الراوتر", a.color(4), null);
        });
    }

    private void load(String name) {
        EditText pass = new EditText(a);
        pass.setHint("كلمة سر النسخة (اتركها فارغة إذا ماكو)");
        pass.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        Eye.add(pass);
        new Sheet(a).setTitle("⛔ استرجاع " + name)
            .setMessage("كل الإعدادات الحالية تنمسح وتحل محلها هذه النسخة، والإنترنت ينقطع لدقائق. استرجع فقط نسخة من هذا الراوتر نفسه.")
            .setView(pass).setNegativeButton("إلغاء", null)
            .setPositiveButton("استرجع", (d, w) -> {
                String p = pass.getText().toString();
                a.task(() -> a.api.call("POST", "system/backup/load", new JSONObject().put("name", name).put("password", p).toString()),
                    x -> a.message("تم الإرسال", "الراوتر يعيد التشغيل. انتظر دقيقتين."),
                    error -> a.message("انتبه", "إذا انقطع الاتصال فالراوتر غالباً يعيد التشغيل. وإلا فالخطأ:\n" + error));
            }).show();
    }

    // ───── استقرار الإنترنت ─────
    private void stability() {
        a.screen("📉 استقرار الإنترنت", "فحص 1.1.1.1 كل ثانيتين. ✖ يعني حزمة ضائعة");
        TextView now = a.card("جارٍ الفحص...", a.color(3), null);
        pingLoop(a.gen, now, new ArrayList<>());
    }

    private void pingLoop(int g, TextView view, List<Integer> past) {
        if (g != a.gen || a.isFinishing() || a.isDestroyed()) return;
        // التطبيق بالخلفية: لا نطلب شيئاً
        if (a.getWindow().getDecorView().getWindowVisibility() != android.view.View.VISIBLE) {
            view.postDelayed(() -> pingLoop(g, view, past), 2000);
            return;
        }
        a.task(() -> a.api.call("POST", "ping", "{\"address\":\"1.1.1.1\",\"count\":\"1\"}"), r -> {
            String time = new JSONArray(r).getJSONObject(0).optString("time");
            Matcher m = Pattern.compile("(?:(\\d+)s)?(?:(\\d+)ms)?(?:\\d+us)?").matcher(time);
            int ms = -1;
            if (!time.isEmpty() && m.matches()) ms = (m.group(1) == null ? 0 : Integer.parseInt(m.group(1)) * 1000) + (m.group(2) == null ? 0 : Integer.parseInt(m.group(2)));
            past.add(ms);
            if (past.size() > 60) past.remove(0);
            int lost = 0, sum = 0, max = 0;
            StringBuilder bars = new StringBuilder();
            for (int v : past) {
                if (v < 0) { lost++; bars.append('✖'); continue; }
                sum += v;
                max = Math.max(max, v);
                bars.append("▁▂▃▄▅▆▇█".charAt(Math.min(7, v / 25)));
            }
            int got = past.size() - lost;
            view.setText((ms < 0 ? "✖ ضاعت" : ms + " ms") + "\n\n" + bars + "\n\nالمعدل: " + (got > 0 ? sum / got : 0) + " ms   الأعلى: " + max
                + " ms\nالضياع: " + 100 * lost / past.size() + "% (" + lost + " من " + past.size() + ")");
            view.postDelayed(() -> pingLoop(g, view, past), 2000);
        });
    }

    // ───── من متصل بالـ NAS ─────
    private void nasWatch() {
        a.screen("👀 المتصلون بالـ NAS", "يتحدث كل 10 ثوانٍ ما دامت هذه الشاشة مفتوحة");
        TextView view = a.card("جارٍ الاتصال...", a.color(3), null);
        nasLoop(a.gen, view, new java.util.HashSet<>(), true);
    }

    private void nasLoop(int g, TextView view, java.util.Set<String> seen, boolean first) {
        if (g != a.gen || a.isFinishing() || a.isDestroyed()) return;
        // التطبيق بالخلفية: لا نطلب شيئاً
        if (a.getWindow().getDecorView().getWindowVisibility() != android.view.View.VISIBLE) {
            view.postDelayed(() -> nasLoop(g, view, seen, first), 2000);
            return;
        }
        a.task(() -> {
            Session s = a.nas.session();
            try {
                s.connect(10000);
                ChannelExec c = (ChannelExec) s.openChannel("exec");
                c.setCommand("echo ME $SSH_CLIENT; netstat -tn");
                java.io.InputStream in = c.getInputStream();
                c.connect(10000);
                java.util.Scanner all = new java.util.Scanner(in, "UTF-8").useDelimiter("\\A");
                return all.hasNext() ? all.next() : "";
            } finally {
                s.disconnect();
            }
        }, r -> {
            String me = "";
            java.util.Set<String> now = new java.util.TreeSet<>();
            for (String line : r.split("\n")) {
                String[] p = line.trim().split("\\s+");
                if (p.length > 1 && p[0].equals("ME")) me = p[1];
                if (p.length < 6 || !p[5].equals("ESTABLISHED")) continue;
                String port = p[3].substring(p[3].lastIndexOf(':') + 1);
                String ip = p[4].substring(0, p[4].lastIndexOf(':')).replace("::ffff:", "");
                String service = port.equals("445") ? "مشاركة الملفات" : port.equals("22") ? "SSH" : port.equals("21") ? "FTP"
                    : port.equals("8000") || port.equals("8001") || port.equals("8443") ? "واجهة ADM" : port.equals("2049") ? "NFS"
                    : port.equals("32400") ? "Plex" : port.equals("8096") ? "Jellyfin" : null;
                if (service != null && !(port.equals("22") && ip.equals(me))) now.add(ip + "  •  " + service);
            }
            List<String> fresh = new ArrayList<>(now);
            fresh.removeAll(seen);
            seen.clear();
            seen.addAll(now);
            view.setText(now.isEmpty() ? "لا يوجد أحد متصل الآن" : String.join("\n", now));
            if (!first && !fresh.isEmpty()) {
                view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
                a.message("🔔 دخول جديد على NAS", String.join("\n", fresh));
            }
            view.postDelayed(() -> nasLoop(g, view, seen, false), 10000);
        });
    }

    // ───── قفل التطبيق ─────
    boolean enabled() { return Vault.available() && a.prefs.getString("lock", "0").equals("1"); }

    void lockCard() {
        if (!Vault.available()) return;
        a.card("🔒 قفل التطبيق بالبصمة: " + (enabled() ? "مفعّل" : "مطفأ") + "\nيطلب البصمة عند الفتح", a.color(3), () ->
            finger(() -> {
                a.prefs.edit().putString("lock", enabled() ? "0" : "1").apply();
                a.refresh();
            }));
    }

    private void finger(Runnable ok) {
        new BiometricPrompt.Builder(a).setTitle("تأكيد البصمة")
            .setNegativeButton("إلغاء", a.getMainExecutor(), (d, w) -> { }).build()
            .authenticate(new CancellationSignal(), a.getMainExecutor(), new BiometricPrompt.AuthenticationCallback() {
                @Override public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult r) { ok.run(); }
                @Override public void onAuthenticationError(int code, CharSequence m) {
                    // لا بصمة مسجلة أو لا يوجد حساس: نطفئ القفل حتى لا تنحبس خارج التطبيق
                    if (code == 11 || code == 12) {
                        a.prefs.edit().putString("lock", "0").apply();
                        ok.run();
                    } else a.message("البصمة", String.valueOf(m));
                }
            });
    }

    void lock() {
        locked = true;
        a.gen++;
        Sheet.closeAll();
        LinearLayout page = new LinearLayout(a);
        page.setGravity(android.view.Gravity.CENTER);
        page.setBackgroundColor(a.color(0));
        Button b = new Button(a);
        b.setText("👆 افتح بالبصمة");
        Runnable ask = () -> finger(() -> {
            locked = false;
            if (a.stack.isEmpty()) a.open(a::login); else a.refresh();
        });
        b.setOnClickListener(v -> ask.run());
        page.addView(b);
        a.setContentView(page);
        ask.run();
    }

    void stopped() { if (!locked) left = android.os.SystemClock.elapsedRealtime(); }

    void started() {
        if (!locked && left > 0 && enabled() && android.os.SystemClock.elapsedRealtime() - left > 60000) lock();
        left = 0;
    }
}
