package iq.home.commander;

import android.app.AlertDialog;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

/** شاشة المظهر: الثيم وحجم ولون الخط وإطارات الأزرار وتمييزها. */
final class Style {
    private static final String[] MODES = {"مطفأ", "عادي", "متوهج", "متحرك (ألوان متغيرة)"};
    private static final String[] BADGES = {"بدون", "⭐", "👑", "💎", "🔥", "❤️", "⚡", "✅", "📌", "🔒", "◆", "▲"};
    private static final int[] NORMAL = {0xffffffff, 0xff111827, 0xff9ca3af, 0xffef4444, 0xfff97316, 0xfffacc15,
        0xff22c55e, 0xff14b8a6, 0xff3b82f6, 0xff6366f1, 0xff8b5cf6, 0xffec4899};
    private static final int[] NEON = {0xff00ffff, 0xff39ff14, 0xffff00ff, 0xffff3131, 0xffffff33, 0xff1f51ff,
        0xffff6ec7, 0xffbf00ff, 0xffff9100, 0xff00ffa3, 0xff7df9ff, 0xffffd700};

    private final MainActivity a;
    Style(MainActivity a) { this.a = a; }

    static String key(String label) { return Ui.split(label.split("\n")[0])[1]; }

    /** كل تغيير بالمظهر يُسجل للتراجع. */
    private void put(String k, int v) { a.undo.prefs("تغيير بالمظهر", () -> a.prefs.edit().putString(k, String.valueOf(v)).apply()); }

    int fontPercent() {
        int v = a.pref("fs");
        // أول مرة: نأخذ الاختيار القديم (عادي، صغير، أصغر، كبير)
        return v > 0 ? v : new int[]{100, 85, 75, 115}[a.pref("zoom") % 4];
    }

    /** بدون اختيار من المستخدم: الفاتح متوهج، والداكن بدون إطار. */
    private int mode() { return a.prefs.contains("bm") ? a.pref("bm") % 4 : MainActivity.DARK[a.theme] ? 0 : 2; }
    private int borderColor() {
        int c = a.pref("bc");
        return c != 0 ? c : MainActivity.DARK[a.theme] ? a.color(2) : 0xff4db2ff;
    }
    private int shadePercent(String k) { return a.prefs.contains(k) ? a.pref(k) : 50; }
    private int borderWidth() { int w = a.pref("bw"); return w > 0 ? w : 2; }

    /** المساحة التي يحتاجها التوهج حول البطاقة. */
    int spread() { return mode() >= 2 ? a.dp(8) : 0; }

    /** لون المؤشر ولون النسبة، و0 يعني الافتراضي. */
    int indicator(int fallback) { int c = a.pref("ic"); return c != 0 ? c : fallback; }
    int percentColor(int fallback) { int c = a.pref("pc"); return c != 0 ? c : fallback; }

    // ───── رسم الإطار ─────
    Drawable box(int fill, String key, int radius) { return box(fill, key, radius, 0); }

    /** tone: لون خاص بالتنبيهات (برتقالي أو أحمر)، و0 للون المستخدم. */
    Drawable box(int fill, String key, int radius, int tone) {
        String[] m = a.prefs.getString("mk:" + key, "").split("\t", -1);
        int mark = 0;
        try { if (!m[0].isEmpty()) mark = Integer.parseInt(m[0]); } catch (NumberFormatException ignored) { }
        String badge = m.length > 1 ? m[1] : "";
        int mode = mode();
        if (mode == 0 && mark == 0 && badge.isEmpty()) return Ui.box(fill, 0, radius);
        return new Frame(fill, radius, mode, mark != 0 ? mark : tone, mark != 0, badge);
    }

    private final class Frame extends Drawable {
        private final int fill, radius, mode, fixed;
        private final boolean marked;
        private final String badge;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Runnable tick = this::invalidateSelf;

        Frame(int fill, int radius, int mode, int fixed, boolean marked, String badge) {
            this.fill = fill; this.radius = radius; this.mode = mode; this.fixed = fixed;
            this.marked = marked; this.badge = badge;
        }

        private RectF body() {
            float in = mode >= 2 ? a.dp(8) : a.dp(borderWidth()) / 2f;
            RectF r = new RectF(getBounds());
            r.inset(in, in);
            return r;
        }

        private void ring(Canvas c, RectF r, float width, int color, int alpha) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(width);
            p.setColor((color & 0x00ffffff) | (alpha << 24));
            c.drawRoundRect(r, radius, radius, p);
        }

        @Override public void draw(Canvas c) {
            RectF r = body();
            boolean moving = mode == 3 && fixed == 0;
            int color = fixed != 0 ? fixed : moving
                ? Color.HSVToColor(new float[]{(SystemClock.uptimeMillis() / 20) % 360, 0.75f, 1f}) : borderColor();
            boolean glow = mode >= 2;
            float strength = borderWidth() / 2f;
            // هالة ناعمة خارج البطاقة: طبقات شفافة تتراكم قرب الحافة
            if (glow) for (int k = 1; k <= 14; k++)
                ring(c, r, a.dp(16) * k / 14f, color, Math.min(40, Math.round(13 * strength)));
            p.setStyle(Paint.Style.FILL);
            p.setColor(fill);
            c.drawRoundRect(r, radius, radius, p);
            if (marked) {
                p.setColor((fixed & 0x00ffffff) | 0x1f000000);
                c.drawRoundRect(r, radius, radius, p);
            }
            if (glow) {
                // توهج داخلي خفيف
                for (int k = 1; k <= 6; k++) {
                    RectF in = new RectF(r);
                    in.inset(a.dp(1) * k, a.dp(1) * k);
                    ring(c, in, a.dp(1) + 1, color, 34 - k * 5);
                }
                ring(c, r, a.dp(borderWidth()), color, 255);
                RectF line = new RectF(r);
                line.inset(a.dp(borderWidth()) / 2f, a.dp(borderWidth()) / 2f);
                ring(c, line, a.dp(1), 0xffffff, 170);
            } else if (mode > 0 || marked) ring(c, r, a.dp(borderWidth()), color, 255);
            if (!badge.isEmpty()) {
                p.setStyle(Paint.Style.FILL);
                p.setTextSize(a.dp(18));
                p.setColor(marked ? fixed : a.color(3));
                p.setTextAlign(Paint.Align.LEFT);
                c.drawText(badge, r.left + a.dp(10), r.top + a.dp(22), p);
            }
            if (moving) {
                unscheduleSelf(tick);
                scheduleSelf(tick, SystemClock.uptimeMillis() + 80);
            }
        }

        @Override public void getOutline(Outline o) {
            RectF r = body();
            o.setRoundRect((int) r.left, (int) r.top, (int) r.right, (int) r.bottom, radius);
        }
        @Override public void setAlpha(int alpha) { }
        @Override public void setColorFilter(android.graphics.ColorFilter f) { }
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    // ───── شاشة المظهر ─────
    private static int demo = 60;

    private void gaugeMotion() {
        Gauge g = new Gauge(a, "تجربة", "Preview", indicator(a.color(2)), a.color(3), a.color(4));
        a.body.addView(g, new LinearLayout.LayoutParams(-1, -2));
        g.set(demo);
        slider("جرّب المؤشر", "%", 0, 100, demo, v -> demo = v, v -> { demo = v; g.set(v); });
        String[][] options = {{"ga:glow", "توهج تفاعلي"}, {"ga:pulse", "نبض"}, {"ga:dots", "جزيئات تمشي"},
            {"ga:smooth", "انتقال ناعم"}, {"ga:load", "لون حسب الحمل"}};
        for (String[] o : options) {
            boolean on = a.prefs.contains(o[0]) && a.pref(o[0]) == 1;
            a.button((on ? "✅ " : "⬜ ") + o[1], a.color(4), () -> { put(o[0], on ? 0 : 1); a.refresh(); });
        }
        slider("سرعة الحركة", "%", 0, 100, a.prefs.contains("ga:speed") ? a.pref("ga:speed") : 50, v -> put("ga:speed", v), null);
        slider("قوة التوهج", "%", 0, 100, a.prefs.contains("ga:power") ? a.pref("ga:power") : 50, v -> put("ga:power", v), null);
    }

    private String openSection = "";

    /** قائمة منسدلة: قسم واحد مفتوح بكل مرة. */
    private boolean section(String name) {
        boolean open = name.equals(openSection);
        a.button(name + (open ? "  ▴" : "  ▾"), a.color(3), () -> { openSection = open ? "" : name; a.refresh(); });
        return open;
    }

    void screen() {
        a.screen("🎨 المظهر", "كل تغيير يظهر مباشرة");
        TextView sample = a.card("👁 معاينة\nهكذا يظهر الخط والإطار", a.color(3), null);
        if (section("🔤 الخط")) {
            slider("حجم الخط", "%", 70, 150, fontPercent(), v -> put("fs", v),
                v -> sample.setTextSize(14 * v / 100f));
            String fontKey = MainActivity.DARK[a.theme] ? "fc1" : "fc0";
            a.button("🖍 لون الخط (للوضع " + (MainActivity.DARK[a.theme] ? "الداكن" : "الفاتح") + ")", a.color(4),
                () -> pick("لون الخط", a.color(3), c -> { put(fontKey, c); a.refresh(); }));
        }
        if (section("🖼 الإطار")) {
            a.button("🎞 الإطار الحي للبطاقات", a.color(2), () -> a.open(() -> LiveFrame.screen(a)));
            a.button("✨ نوع الإطار: " + MODES[mode()], a.color(4), () ->
                new Sheet(a).setTitle("نوع الإطار").setItems(MODES, (d, w) -> { setMode(w); a.refresh(); }).show());
            a.button("🎨 لون الإطار", a.color(4), () -> pick("لون الإطار", borderColor(), c -> {
                put("bc", c);
                if (mode() == 0 || mode() == 3) setMode(1);
                a.refresh();
            }));
            slider("سمك الإطار", "", 1, 6, borderWidth(), v -> put("bw", v), null);
            a.button(mode() == 0 ? "▶️ تشغيل الإطار" : "⏹ إيقاف الإطار", a.color(2), () -> {
                setMode(mode() == 0 ? Math.max(1, a.pref("bm-last")) : 0);
                a.refresh();
            });
            slider("سمك إطار النتائج (0 = مخفي)", "%", 0, 100, a.prefs.contains("rw") ? a.pref("rw") : 30, v -> put("rw", v), null);
            a.button("🎨 لون إطار النتائج", a.color(4), () -> pick("لون إطار النتائج",
                a.prefs.contains("rc") ? a.pref("rc") : 0xff3b82f6, c -> { put("rc", c); a.refresh(); }));
            a.button("👁 معاينة الإطار", a.color(2), () -> a.message("النتيجة", "هيج يصير شكل مربع النتيجة."));
        }
        if (section("🎨 الألوان والثيم")) {
            a.button(MainActivity.DARK[a.theme] ? "☀️ الوضع الفاتح" : "🌙 الوضع الداكن", a.color(2), a::toggleTheme);
            a.button("🎭 الثيم: " + MainActivity.THEME_NAMES[a.theme], a.color(4), a::themes);
            slider("تدرج الوضع الفاتح", "%", 0, 100, shadePercent("sh0"), v -> put("sh0", v), null);
            slider("تدرج الوضع الداكن", "%", 0, 100, shadePercent("sh1"), v -> put("sh1", v), null);
        }
        if (section("📊 المؤشرات")) {
            a.button("🎚 لون المؤشر", a.color(4), () -> pick("لون المؤشر", indicator(a.color(2)), c -> { put("ic", c); a.refresh(); }));
            a.button("💯 لون النسبة المئوية", a.color(4), () -> pick("لون النسبة المئوية", percentColor(a.color(3)), c -> { put("pc", c); a.refresh(); }));
            gaugeMotion();
            slider("سمك كل المؤشرات والرسوم", "%", 40, 250, a.pref("gw") <= 0 ? 100 : a.pref("gw"), v -> put("gw", v), null);
        }
        if (section("🧩 البطاقات")) {
            slider("طول كل البطاقات", "%", 60, 250, a.prefs.getInt("cl:hall", 100), v -> a.prefs.edit().putInt("cl:hall", v).apply(), null);
            a.button("↺ إرجاع كل البطاقات لمكانها وحجمها", a.color(4), a.cards::resetAll);
        }
        if (section("👑 التمييز")) {
            a.card("ضغطة مطولة على أي بطاقة تحددها، وتقدر تحدد أكثر من واحدة. استمر بالضغط أطول، أو اضغط «تمييز المحدد» بالأعلى، ليفتح مربع التمييز لكل المحدد.", a.color(4), null);
            a.button("👑 تمييز أزرار الرئيسية", a.color(4), () -> {
                String[] labels = a.homeLabels(), names = new String[labels.length];
                for (int i = 0; i < names.length; i++) names[i] = key(labels[i]);
                new Sheet(a).setTitle("اختر الزر").setItems(names, (d, w) -> mark(names[w])).show();
            });
            a.button("🧹 مسح كل التمييز", a.color(4), () -> a.arrange.confirm("تنمسح كل الألوان والعلامات المميزة.", () -> {
                android.content.SharedPreferences.Editor e = a.prefs.edit();
                for (String k : a.prefs.getAll().keySet()) if (k.startsWith("mk:")) e.remove(k);
                e.apply();
            }));
        }
        a.button("↺ إرجاع المظهر الأصلي", a.color(4), () -> a.arrange.confirm("يرجع حجم الخط ولونه والإطار وتدرج الوضعين للأصل. الثيم والتمييز يبقون.", () ->
            a.prefs.edit().remove("fs").remove("zoom").remove("fc0").remove("fc1").remove("bm").remove("bc").remove("bw").remove("sh0").remove("sh1").remove("ic").remove("pc").apply()));
    }

    private void setMode(int m) {
        a.undo.prefs("الإطار: " + MODES[m], () -> {
            if (m > 0) put("bm-last", m);
            put("bm", m);
        });
    }

    /** زر الرئيسية السريع: مطفأ ← عادي ← متوهج ← متحرك. */
    void nextMode() {
        int m = (mode() + 1) % 4;
        setMode(m);
        Toast.makeText(a, "الإطار: " + MODES[m], Toast.LENGTH_SHORT).show();
        a.refresh();
    }

    // ───── التمييز ─────
    void mark(String key) { mark(java.util.Collections.singletonList(key)); }

    /** تمييز واحد يطبق على كل المحدد. */
    void mark(java.util.List<String> keys) {
        String key = keys.size() == 1 ? keys.get(0) : keys.size() + " عناصر محددة";
        String[] m = a.prefs.getString("mk:" + keys.get(0), "").split("\t", -1);
        String color = m[0], badge = m.length > 1 ? m[1] : "";
        new Sheet(a).setTitle("تمييز: " + key)
            .setItems(new String[]{"🎨 لون مميز للإطار والخلفية", "👑 علامة (تاج، نجمة...)", "🧹 إزالة التمييز"}, (d, w) -> {
                if (w == 0) pick("لون التمييز", color.isEmpty() ? a.color(2) : Integer.parseInt(color),
                    c -> saveMark(keys, c == 0 ? "" : String.valueOf(c), keys.size() == 1 ? badge : null));
                else if (w == 1) new Sheet(a).setTitle("اختر العلامة")
                    .setItems(BADGES, (x, i) -> saveMark(keys, keys.size() == 1 ? color : null, i == 0 ? "" : BADGES[i])).show();
                else saveMark(keys, "", "");
            }).show();
    }

    /** null يعني: أبقِ لون أو علامة كل عنصر كما هي. */
    private void saveMark(java.util.List<String> keys, String color, String badge) {
        a.undo.prefs(keys.size() == 1 ? "تمييز: " + keys.get(0) : "تمييز " + keys.size() + " عناصر", () -> {
            android.content.SharedPreferences.Editor e = a.prefs.edit();
            for (String key : keys) {
                String[] m = a.prefs.getString("mk:" + key, "").split("\t", -1);
                String c = color != null ? color : m[0], b = badge != null ? badge : m.length > 1 ? m[1] : "";
                if (c.isEmpty() && b.isEmpty()) e.remove("mk:" + key);
                else e.putString("mk:" + key, c + "\t" + b);
            }
            e.apply();
        });
        a.refresh();
    }

    // ───── أدوات الاختيار ─────
    interface Num { void on(int v); }

    void slider(String name, String unit, int min, int max, int now, Num save, Num live) {
        TextView label = a.text(name + ": " + now + unit, 15, a.color(3));
        SeekBar bar = new SeekBar(a);
        bar.setMax(max - min);
        bar.setProgress(now - min);
        bar.setPadding(a.dp(16), a.dp(12), a.dp(16), a.dp(12));
        android.content.res.ColorStateList tint = android.content.res.ColorStateList.valueOf(indicator(a.color(2)));
        bar.setProgressTintList(tint);
        bar.setThumbTintList(tint);
        // النسبة وحدها تأخذ لونها المختار
        label.setText(colored(name, now, unit));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int v, boolean user) {
                label.setText(colored(name, v + min, unit));
                if (live != null) live.on(v + min);
            }
            public void onStartTrackingTouch(SeekBar s) { }
            public void onStopTrackingTouch(SeekBar s) { save.on(s.getProgress() + min); a.refresh(); }
        });
        a.body.addView(bar, new LinearLayout.LayoutParams(-1, -2));
    }

    private CharSequence colored(String name, int value, String unit) {
        android.text.SpannableString s = new android.text.SpannableString(name + ": " + value + unit);
        s.setSpan(new android.text.style.ForegroundColorSpan(percentColor(a.color(3))), name.length() + 2, s.length(), 0);
        return s;
    }

    /** ألوان عادية ومتوهجة، أو أي لون بالمؤشرات. القيمة 0 تعني الافتراضي. */
    void pick(String title, int start, Num done) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(a.dp(16), a.dp(8), a.dp(16), a.dp(8));
        View preview = new View(a);
        box.addView(preview, new LinearLayout.LayoutParams(-1, a.dp(36)));
        SeekBar[] rgb = new SeekBar[3];
        int[] now = {start | 0xff000000};
        Runnable show = () -> preview.setBackground(Ui.box(now[0], 0, a.dp(10)));
        Num set = c -> {
            now[0] = c;
            rgb[0].setProgress(Color.red(c));
            rgb[1].setProgress(Color.green(c));
            rgb[2].setProgress(Color.blue(c));
            show.run();
        };
        swatches(box, "ألوان عادية", NORMAL, set);
        swatches(box, "ألوان متوهجة", NEON, set);
        String[] names = {"أحمر", "أخضر", "أزرق"};
        for (int i = 0; i < 3; i++) {
            TextView t = new TextView(a);
            t.setText(names[i]);
            box.addView(t);
            rgb[i] = new SeekBar(a);
            rgb[i].setMax(255);
            box.addView(rgb[i]);
        }
        set.on(now[0]);
        for (SeekBar s : rgb) s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar x, int v, boolean user) {
                if (!user) return;
                now[0] = Color.rgb(rgb[0].getProgress(), rgb[1].getProgress(), rgb[2].getProgress());
                show.run();
            }
            public void onStartTrackingTouch(SeekBar x) { }
            public void onStopTrackingTouch(SeekBar x) { }
        });
        ScrollView scroll = new ScrollView(a);
        scroll.addView(box);
        new Sheet(a).setTitle(title).setView(scroll)
            .setPositiveButton("طبّق", (d, w) -> done.on(now[0]))
            .setNegativeButton("إلغاء", null)
            .setNeutralButton("الافتراضي", (d, w) -> done.on(0)).show();
    }

    private void swatches(LinearLayout box, String title, int[] colors, Num set) {
        TextView t = new TextView(a);
        t.setText(title);
        box.addView(t);
        LinearLayout row = null;
        for (int i = 0; i < colors.length; i++) {
            if (i % 6 == 0) { row = new LinearLayout(a); box.addView(row); }
            int c = colors[i];
            View v = new View(a);
            v.setBackground(Ui.box(c, 0x88888888, a.dp(20)));
            v.setOnClickListener(x -> set.on(c));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, a.dp(40), 1);
            p.setMargins(a.dp(3), a.dp(3), a.dp(3), a.dp(3));
            row.addView(v, p);
        }
    }
}
