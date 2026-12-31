package iq.home.commander;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.*;

/** الرئيسية الجديدة بمؤشرات حية. */
final class Dash {
    private static final int BG = 0xff070b1a, CARD = 0xff121a33, EDGE = 0xff2b3a6b, DIM = 0xff9aa6c8,
        BLUE = 0xff29c5ff, PURPLE = 0xffa66bff, GREEN = 0xff34e58a, ORANGE = 0xffffa53b;
    private final MainActivity a;
    private TextView router, net, clients, speed, temp, uptime, nas;
    private Live dot, cpu, ram, nasDot;
    private String wan = "ether1";
    Dash(MainActivity a) { this.a = a; }

    void show() {
        a.screen("", "");
        a.body.removeAllViews();
        ((View) a.body.getParent()).setBackgroundColor(BG);
        Runnable[] t = a.homeTargets();

        LinearLayout head = row();
        head.addView(label("📶 شبكتي\nإدارة ومراقبة الشبكة", 20, Color.WHITE, Gravity.RIGHT), weight(1));
        head.addView(tap(label("🔎", 22, Color.WHITE, Gravity.CENTER), a::search), size(48, 48));
        head.addView(tap(label("⚙️", 22, Color.WHITE, Gravity.CENTER), () -> a.open(a::settingsPage)), size(48, 48));

        LinearLayout top = card(row(), 0xff2a2170);
        dot = new Live(a, Live.DOT, DIM, "");
        top.addView(dot, size(34, 34));
        router = label("جارٍ الاتصال…\n" + a.api.host, 17, Color.WHITE, Gravity.RIGHT);
        top.addView(router, weight(1));
        top.addView(new Live(a, Live.ROUTER, BLUE, ""), size(110, 80));

        LinearLayout tiles = row();
        net = tile(tiles, "📡", "الإنترنت", t[0]);
        clients = tile(tiles, "👥", "المتصلون", t[4]);
        speed = tile(tiles, "⇅", "السرعة الآن", t[5]);
        temp = tile(tiles, "🌡", "الحرارة", t[3]);

        LinearLayout gauges = card(row(), CARD);
        cpu = new Live(a, Live.RING, BLUE, "CPU");
        ram = new Live(a, Live.RING, PURPLE, "RAM");
        gauges.addView(cpu, new LinearLayout.LayoutParams(0, a.dp(130), 1));
        gauges.addView(ram, new LinearLayout.LayoutParams(0, a.dp(130), 1));

        LinearLayout up = card(column(), CARD);
        uptime = label("🕒 مدة التشغيل: …", 17, Color.WHITE, Gravity.CENTER);
        up.addView(uptime);
        up.addView(new Live(a, Live.WAVE, PURPLE, ""), size(-1, 40));

        a.body.addView(label("⚡ إجراءات سريعة", 17, Color.WHITE, Gravity.RIGHT));
        LinearLayout quick = row();
        tile(quick, "✅", "فحص الشبكة", t[6]);
        tile(quick, "🛟", "الوضع الآمن", () -> a.open(a.safe::screen));
        tile(quick, "🧯", "مشاكل", () -> a.open(a.problems::screen));
        tile(quick, "↩️", "تراجع", a.undo::askLast);
        tile(quick, "⏻", "إعادة تشغيل", () -> a.execute("/system reboot", false));

        LinearLayout box = card(column(), 0xff0f2b33);
        LinearLayout h = new LinearLayout(a);
        h.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        h.setGravity(Gravity.CENTER_VERTICAL);
        box.addView(h);
        nasDot = new Live(a, Live.DOT, DIM, "");
        h.addView(label("🗄 جهاز NAS", 19, Color.WHITE, Gravity.RIGHT), weight(1));
        h.addView(nasDot, size(30, 30));
        nas = label("جارٍ الفحص…", 14, DIM, Gravity.RIGHT);
        box.addView(nas);
        tap(box, () -> a.open(a.nas::screen));

        item("📱 الأجهزة\nكل المتصلين بالشبكة", t[4]);
        item("📈 الاستهلاك\nاستهلاك الأجهزة والبيانات", t[14]);
        item("🧰 أدوات إضافية\nجدولة واستهلاك واسترجاع", t[18]);
        item("🛡 الوصول من الخارج\nWireGuard", t[15]);
        item("🔲 كل الأقسام\nباقي الأدوات", () -> a.open(a::sections));
        poll(a.gen, 0);
    }

    private void poll(int g, int n) {
        if (g != a.gen || a.isFinishing() || a.isDestroyed()) return;
        if (a.getWindow().getDecorView().getWindowVisibility() != View.VISIBLE) {
            a.body.postDelayed(() -> poll(g, n), 2000);
            return;
        }
        a.task(() -> {
            JSONObject o = new JSONObject();
            o.put("r", new JSONObject(a.api.call("GET", "system/resource", null)));
            // كل طلب لوحده حتى فشل واحد ما يوقف الباقي
            try {
                String up = "";
                JSONArray routes = new JSONArray(a.api.call("GET", "ip/route?dst-address=0.0.0.0/0", null));
                for (int i = 0; i < routes.length(); i++) {
                    JSONObject x = routes.getJSONObject(i);
                    if (!"true".equals(x.optString("active"))) continue;
                    up = "المسار فعّال";
                    String gw = x.optString("immediate-gw");
                    if (gw.contains("%")) wan = gw.substring(gw.indexOf('%') + 1);
                }
                o.put("net", up.isEmpty() ? "ماكو مسار" : up);
            } catch (Exception ignored) { }
            try {
                JSONArray l = new JSONArray(a.api.call("GET", "ip/dhcp-server/lease", null));
                int c = 0;
                for (int i = 0; i < l.length(); i++) if ("bound".equals(l.getJSONObject(i).optString("status"))) c++;
                o.put("c", c);
            } catch (Exception ignored) { }
            try {
                JSONObject m = new JSONArray(a.api.call("POST", "interface/monitor-traffic",
                    new JSONObject().put("interface", wan).put("once", "").toString())).getJSONObject(0);
                o.put("s", "↓" + mb(m.optLong("rx-bits-per-second")) + " ↑" + mb(m.optLong("tx-bits-per-second")));
            } catch (Exception ignored) { }
            try {
                JSONArray l = new JSONArray(a.api.call("GET", "system/health", null));
                for (int i = 0; i < l.length(); i++) {
                    JSONObject x = l.getJSONObject(i);
                    if (x.optString("name").contains("temperature")) { o.put("t", x.optString("value") + "°C"); break; }
                }
            } catch (Exception ignored) { }
            return o.toString();
        }, s -> {
            if (g != a.gen) return;
            JSONObject o = new JSONObject(s), r = o.getJSONObject("r");
            long total = r.optLong("total-memory"), free = r.optLong("free-memory");
            cpu.set(r.optInt("cpu-load"));
            ram.set(total > 0 ? (int) (100 * (total - free) / total) : 0);
            router.setText(r.optString("board-name") + "\nRouterOS " + r.optString("version"));
            dot.color = GREEN;
            uptime.setText("🕒 مدة التشغيل: " + r.optString("uptime"));
            net.setText(o.optString("net", "—"));
            clients.setText(o.has("c") ? o.optInt("c") + " جهاز" : "—");
            speed.setText(o.optString("s", "—"));
            temp.setText(o.optString("t", "—"));
            if (n % 5 == 0) checkNas(g);
            a.body.postDelayed(() -> poll(g, n + 1), 3000);
        }, error -> {
            if (g != a.gen) return;
            dot.color = 0xffef4444;
            router.setText("تعذر الوصول للراوتر\n" + a.api.host);
            a.body.postDelayed(() -> poll(g, n), 5000);
        });
    }

    private void checkNas(int g) {
        String ip = a.prefs.getString("nas-ip", "");
        if (ip.isEmpty()) { nas.setText("اضغط لإعداد الاتصال"); return; }
        // خيط منفصل حتى لا يؤخر تحديث الراوتر
        new Thread(() -> {
            boolean on = false;
            for (int port : new int[]{8000, 8001, 445, 22}) {
                try (java.net.Socket s = new java.net.Socket()) {
                    s.connect(new java.net.InetSocketAddress(ip, port), 700);
                    on = true;
                    break;
                } catch (Exception ignored) { }
            }
            boolean ok = on;
            a.runOnUiThread(() -> {
                if (g != a.gen) return;
                nasDot.color = ok ? GREEN : 0xffef4444;
                nas.setText(ip + (ok ? " • شغال" : " • ما يرد"));
            });
        }).start();
    }

    private static String mb(long bits) { return String.format(java.util.Locale.US, "%.1fM", bits / 1e6); }

    private TextView label(String s, int sp, int color, int gravity) {
        TextView v = new TextView(a);
        v.setText(s);
        v.setTextSize(sp * a.zoom());
        v.setTextColor(color);
        v.setGravity(gravity | Gravity.CENTER_VERTICAL);
        v.setPadding(a.dp(4), a.dp(4), a.dp(4), a.dp(4));
        return v;
    }

    private <T extends View> T tap(T v, Runnable r) { v.setOnClickListener(x -> r.run()); return v; }
    private LinearLayout.LayoutParams weight(int w) { return new LinearLayout.LayoutParams(0, -2, w); }
    private LinearLayout.LayoutParams size(int w, int h) { return new LinearLayout.LayoutParams(w < 0 ? w : a.dp(w), a.dp(h)); }
    private LinearLayout column() { LinearLayout l = new LinearLayout(a); l.setOrientation(LinearLayout.VERTICAL); return l; }

    private LinearLayout row() {
        LinearLayout l = new LinearLayout(a);
        l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        a.body.addView(l);
        return l;
    }

    private void paint(View v, int color) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{color, CARD});
        d.setCornerRadius(a.dp(20));
        d.setStroke(a.dp(1), EDGE);
        v.setBackground(d);
        v.setPadding(a.dp(10), a.dp(10), a.dp(10), a.dp(10));
    }

    /** يلبس الصف أو العمود شكل البطاقة. */
    private LinearLayout card(LinearLayout l, int color) {
        paint(l, color);
        if (l.getParent() == null) a.body.addView(l);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, a.dp(5), 0, a.dp(5));
        l.setLayoutParams(p);
        return l;
    }

    private TextView tile(LinearLayout row, String icon, String name, Runnable run) {
        LinearLayout box = column();
        paint(box, CARD);
        box.setPadding(a.dp(2), a.dp(10), a.dp(2), a.dp(10));
        box.addView(label(icon, 22, Color.WHITE, Gravity.CENTER));
        box.addView(label(name, 12, Color.WHITE, Gravity.CENTER));
        TextView value = label("", 12, DIM, Gravity.CENTER);
        box.addView(value);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, 1);
        p.setMargins(a.dp(3), a.dp(4), a.dp(3), a.dp(4));
        row.addView(tap(box, run), p);
        return value;
    }

    private void item(String s, Runnable run) {
        LinearLayout l = column();
        l.addView(label(s, 15, Color.WHITE, Gravity.RIGHT));
        tap(card(l, CARD), run);
    }

    /** رسوم متحركة: حلقة، موجة، نقطة نابضة، راوتر. */
    static final class Live extends View {
        static final int RING = 0, WAVE = 1, DOT = 2, ROUTER = 3;
        private final int kind;
        private final String name;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float shown;
        private ValueAnimator anim;
        int color;

        Live(Context c, int kind, int color, String name) {
            super(c);
            this.kind = kind;
            this.color = color;
            this.name = name;
        }

        void set(int v) {
            if (anim != null) anim.cancel();
            anim = ValueAnimator.ofFloat(shown, v);
            anim.setDuration(900);
            anim.addUpdateListener(x -> { shown = (float) x.getAnimatedValue(); invalidate(); });
            anim.start();
            setContentDescription(name + " " + v + "%");
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), d = getResources().getDisplayMetrics().density;
            float phase = (android.os.SystemClock.uptimeMillis() % 2000) / 2000f;
            float beat = (float) (0.5 + 0.5 * Math.sin(phase * 2 * Math.PI));
            p.setStyle(Paint.Style.FILL);
            p.setColor(color);
            if (kind == DOT) {
                p.setAlpha((int) (90 * (1 - phase)));
                c.drawCircle(w / 2, h / 2, w / 4 + w / 4 * phase, p);
                p.setAlpha(255);
                c.drawCircle(w / 2, h / 2, w / 4, p);
            } else if (kind == WAVE) {
                Path path = new Path();
                path.moveTo(0, h);
                for (int i = 0; i <= 40; i++)
                    path.lineTo(w * i / 40, h * (0.55f + 0.3f * (float) Math.sin(i / 5.0 + phase * 2 * Math.PI)));
                path.lineTo(w, h);
                p.setAlpha(90);
                c.drawPath(path, p);
            } else if (kind == RING) {
                float r = Math.min(w, h) / 2 - 10 * d;
                RectF o = new RectF(w / 2 - r, h / 2 - r, w / 2 + r, h / 2 + r);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeWidth(9 * d);
                p.setColor(EDGE);
                c.drawArc(o, 135, 270, false, p);
                p.setColor(color);
                p.setShadowLayer((3 + 6 * beat) * d, 0, 0, color);
                c.drawArc(o, 135, Math.max(2, 2.7f * shown), false, p);
                p.clearShadowLayer();
                p.setStyle(Paint.Style.FILL);
                p.setTextAlign(Paint.Align.CENTER);
                p.setColor(Color.WHITE);
                p.setTextSize(22 * d);
                c.drawText(Math.round(shown) + "%", w / 2, h / 2 + 4 * d, p);
                p.setColor(DIM);
                p.setTextSize(13 * d);
                c.drawText(name, w / 2, h / 2 + 24 * d, p);
            } else {
                p.setStrokeWidth(5 * d);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setColor(0xffdfe6ff);
                for (int i = 1; i <= 3; i++) c.drawLine(w * i / 4, h * .6f, w * i / 4 + (i - 2) * w / 12, h * .1f, p);
                c.drawRoundRect(w * .08f, h * .55f, w * .92f, h * .85f, 8 * d, 8 * d, p);
                p.setColor(color);
                p.setAlpha(100 + (int) (155 * beat));
                c.drawLine(w * .28f, h * .72f, w * .72f, h * .72f, p);
            }
            p.setAlpha(255);
            postInvalidateDelayed(40);
        }
    }
}
