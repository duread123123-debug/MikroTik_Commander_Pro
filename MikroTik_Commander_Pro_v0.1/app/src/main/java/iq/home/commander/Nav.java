package iq.home.commander;

import android.graphics.drawable.GradientDrawable;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** القائمة السفلية: إطار ولون وسمك ولون داخلي، وضغطة مطولة لنقلها أو ترتيب أزرارها. */
final class Nav {
    private static final String[] NAMES = {"الرئيسية", "الأقسام", "الأجهزة", "الإعدادات"}, ICONS = {"🏠", "🔲", "📱", "⚙"};
    private final MainActivity a;
    LinearLayout bar;
    Nav(MainActivity a) { this.a = a; }

    /** ترتيب الأزرار كما تظهر على الشاشة من اليسار. */
    private int[] order() {
        String[] s = a.prefs.getString("navOrder", "0,1,2,3").split(",");
        int[] o = {0, 1, 2, 3};
        int seen = 0;
        try {
            int[] x = new int[4];
            for (int i = 0; i < 4; i++) { x[i] = Integer.parseInt(s[i]); seen |= 1 << x[i]; }
            if (seen == 15) return x;
        } catch (RuntimeException ignored) { }
        return o;
    }

    /** مكان القائمة: 0 أعلى الشاشة، 1000 أسفلها. */
    private int position() { return a.prefs.contains("navY") ? a.pref("navY") : 1000; }

    private void go(int index) {
        a.tab = index;
        a.stack.clear();
        a.stack.add(a::home);
        if (index == 0) a.refresh();
        else a.open(index == 1 ? a::sections : index == 2 ? a.extras::devices : a::settingsPage);
    }

    /** السحب: -1 لليسار ينقل للزر الذي على اليمين، مثل تقليب الصفحات. */
    void swipe(int direction) {
        boolean root = a.stack.size() == (a.tab == 0 ? 1 : 2);
        if (!root) { if (direction > 0) a.onBackPressed(); return; }
        int[] o = order();
        for (int i = 0; i < 4; i++)
            if (o[i] == a.tab) {
                int next = i - direction;
                if (next >= 0 && next < 4) go(o[next]);
                return;
            }
    }

    private void style() {
        boolean frame = a.pref("navFrame") == 1;
        int fill = a.pref("navFill"), color = a.pref("navColor"), width = a.prefs.contains("navWidth") ? a.pref("navWidth") : 2;
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill != 0 ? fill : a.color(1));
        if (frame) {
            d.setStroke(a.dp(width), color != 0 ? color : a.color(2));
            d.setCornerRadius(a.dp(24));
        }
        bar.setBackground(d);
        int pad = a.dp(frame ? 4 + width : 4);
        bar.setPadding(pad, a.dp(8), pad, a.dp(8));
    }

    /** يضع المحتوى والقائمة في الصفحة. */
    void attach(LinearLayout page, ScrollView content) {
        FrameLayout root = new FrameLayout(a);
        bar = new LinearLayout(a);
        bar.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        for (int index : order()) bar.addView(item(index), new LinearLayout.LayoutParams(0, -2, 1));
        style();
        root.addView(content, new FrameLayout.LayoutParams(-1, -1));
        root.addView(bar, new FrameLayout.LayoutParams(-1, -2));
        page.addView(root, new LinearLayout.LayoutParams(-1, 0, 1));
        root.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> place(root, content));
    }

    private void place(FrameLayout root, ScrollView content) {
        int free = root.getHeight() - bar.getHeight();
        if (free <= 0) return;
        int y = free * position() / 1000;
        bar.setTranslationY(y);
        // القائمة بالأعلى أو الأسفل لا تغطي المحتوى
        int top = position() < 100 ? bar.getHeight() : 0, bottom = position() < 100 ? 0 : bar.getHeight();
        if (content.getPaddingTop() != top || content.getPaddingBottom() != bottom) {
            content.setClipToPadding(false);
            content.post(() -> content.setPadding(0, top, 0, bottom));
        }
    }

    private int num(String key, int fallback) { return a.prefs.contains(key) ? a.pref(key) : fallback; }
    private int color(String key, int fallback) { int c = a.pref(key); return c != 0 ? c : fallback; }

    /** خلفية الزر: بطاقته وإطارها، ثم تظليل الاختيار وإطاره والمؤشر. */
    private android.graphics.drawable.Drawable card(int index, boolean selected) {
        int fill = a.pref("navCard" + index), line = color("navCardLine" + index, a.color(2));
        int lineWidth = a.dp(num("navCardW", 0));
        int tint = color("navSelColor", a.color(2)), alpha = num("navSelAlpha", 13) * 255 / 100;
        int shade = (tint & 0x00ffffff) | (alpha << 24);
        boolean frame = selected && a.pref("navSelFrame") == 1, mark = selected && a.pref("navMark") == 1;
        int frameColor = color("navSelLine", a.color(2)), frameWidth = a.dp(num("navSelW", 2));
        int markColor = color("navMarkColor", a.color(2)), markWidth = a.dp(num("navMarkW", 4));
        int markLength = num("navMarkLen", 40);
        return new android.graphics.drawable.Drawable() {
            private final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);

            @Override public void draw(android.graphics.Canvas c) {
                android.graphics.RectF r = new android.graphics.RectF(getBounds());
                r.inset(a.dp(2), 0);
                float radius = a.dp(20);
                p.setStyle(android.graphics.Paint.Style.FILL);
                if (fill != 0) { p.setColor(fill); c.drawRoundRect(r, radius, radius, p); }
                if (selected) { p.setColor(shade); c.drawRoundRect(r, radius, radius, p); }
                int width = frame ? frameWidth : lineWidth;
                if (width > 0) {
                    android.graphics.RectF in = new android.graphics.RectF(r);
                    in.inset(width / 2f, width / 2f);
                    p.setStyle(android.graphics.Paint.Style.STROKE);
                    p.setStrokeWidth(width);
                    p.setColor(frame ? frameColor : line);
                    c.drawRoundRect(in, radius, radius, p);
                }
                if (mark) {
                    float half = r.width() * markLength / 200f, bottom = r.bottom - (width > 0 ? width : 0) - a.dp(2);
                    p.setStyle(android.graphics.Paint.Style.FILL);
                    p.setColor(markColor);
                    c.drawRoundRect(new android.graphics.RectF(r.centerX() - half, bottom - markWidth, r.centerX() + half, bottom),
                        markWidth / 2f, markWidth / 2f, p);
                }
            }
            @Override public void setAlpha(int x) { }
            @Override public void setColorFilter(android.graphics.ColorFilter f) { }
            @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
        };
    }

    private TextView item(int index) {
        TextView t = new TextView(a);
        t.setText(NAMES[index]);
        t.setGravity(android.view.Gravity.CENTER);
        t.setTextColor(a.tab == index ? a.color(2) : a.color(4));
        float size = num("navSize", 100) / 100f;
        t.setTextSize(11 * a.zoom() * size);
        t.setCompoundDrawablesWithIntrinsicBounds(null, Ui.badge(ICONS[index], (int) (a.dp(34) * size)), null, null);
        t.setPadding(0, a.dp(4), 0, a.dp(8));
        t.setBackground(Ui.ripple(card(index, a.tab == index)));
        t.setOnClickListener(v -> go(index));
        drag(t, index);
        return t;
    }

    private void drag(TextView t, int index) {
        int slop = ViewConfiguration.get(a).getScaledTouchSlop();
        float[] start = new float[3];
        boolean[] held = new boolean[1];
        int[] axis = new int[1]; // 1 ترتيب، 2 نقل القائمة
        Runnable press = () -> {
            held[0] = true;
            t.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            t.setAlpha(0.6f);
        };
        t.setOnTouchListener((v, e) -> {
            float dx = e.getRawX() - start[0], dy = e.getRawY() - start[1];
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    start[0] = e.getRawX();
                    start[1] = e.getRawY();
                    start[2] = bar.getTranslationY();
                    held[0] = false;
                    axis[0] = 0;
                    t.postDelayed(press, ViewConfiguration.getLongPressTimeout());
                    return false;
                case MotionEvent.ACTION_MOVE:
                    if (!held[0]) {
                        if (Math.hypot(dx, dy) > slop) { t.removeCallbacks(press); t.setPressed(false); }
                        return false;
                    }
                    if (axis[0] == 0 && Math.hypot(dx, dy) > 2 * slop) axis[0] = Math.abs(dy) > 1.5f * Math.abs(dx) ? 2 : 1;
                    if (axis[0] == 1) t.setTranslationX(dx);
                    if (axis[0] == 2) {
                        View root = (View) bar.getParent();
                        bar.setTranslationY(Math.max(0, Math.min(root.getHeight() - bar.getHeight(), start[2] + dy)));
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    t.removeCallbacks(press);
                    if (!held[0]) return false;
                    held[0] = false;
                    t.setPressed(false);
                    t.setAlpha(1);
                    t.setTranslationX(0);
                    if (e.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                        bar.setTranslationY(start[2]);
                        return true;
                    }
                    // إعادة بناء الشاشة أثناء اللمس تُخرج من التطبيق، لذلك نؤجلها لما بعده
                    int moved = axis[0];
                    float center = t.getLeft() + t.getWidth() / 2f + dx, y = bar.getTranslationY();
                    int width = t.getWidth();
                    a.getWindow().getDecorView().post(() -> {
                        if (moved == 1) reorder(index, center, width);
                        else if (moved == 2) dock(y);
                        else a.open(this::screen);
                    });
                    return true;
                default:
                    return held[0];
            }
        });
    }

    /** يثبت مكان القائمة، وقرب الحافة تلتصق بها. */
    private void dock(float top) {
        View root = (View) bar.getParent();
        int y = (int) (1000 * top / Math.max(1, root.getHeight() - bar.getHeight()));
        if (y < 100) y = 0;
        if (y > 900) y = 1000;
        a.prefs.edit().putString("navY", String.valueOf(y)).apply();
        a.refresh();
    }

    private void reorder(int index, float center, int width) {
        java.util.List<Integer> list = new java.util.ArrayList<>();
        for (int x : order()) if (x != index) list.add(x);
        int slot = Math.max(0, Math.min(3, (int) ((center - bar.getPaddingLeft()) / Math.max(1, width))));
        list.add(slot, index);
        a.prefs.edit().putString("navOrder", android.text.TextUtils.join(",", list)).apply();
        a.refresh();
    }

    private void put(String key, int value) {
        a.prefs.edit().putString(key, String.valueOf(value)).apply();
        a.refresh();
    }

    private void pick(String title, String key, int fallback) {
        a.look.pick(title, color(key, fallback), c -> put(key, c));
    }

    private void slider(String name, String key, int min, int max, int fallback, String unit) {
        a.look.slider(name, unit, min, max, num(key, fallback),
            v -> a.prefs.edit().putString(key, String.valueOf(v)).apply(), null);
    }

    private void toggle(String name, String key) {
        boolean on = a.pref(key) == 1;
        a.button((on ? "⏹ إخفاء " : "▶️ إظهار ") + name, a.color(on ? 4 : 2), () -> put(key, on ? 0 : 1));
    }

    private void title(String s) { a.text(s, 18, a.color(3)); }

    void screen() {
        a.screen("🧭 القائمة السفلية", "كل تغيير يظهر مباشرة. ضغطة مطولة على زر: يمين ويسار للترتيب، فوق وجوه للنقل");

        title("تظليل الاختيار");
        a.button("🎨 لون التظليل", a.color(4), () -> pick("لون التظليل", "navSelColor", a.color(2)));
        slider("قوة التظليل", "navSelAlpha", 0, 100, 13, "%");
        toggle("إطار الاختيار", "navSelFrame");
        if (a.pref("navSelFrame") == 1) {
            a.button("🖌 لون إطار الاختيار", a.color(4), () -> pick("لون إطار الاختيار", "navSelLine", a.color(2)));
            slider("سمك إطار الاختيار", "navSelW", 1, 8, 2, "");
        }

        title("المؤشر");
        toggle("المؤشر", "navMark");
        if (a.pref("navMark") == 1) {
            a.button("🎚 لون المؤشر", a.color(4), () -> pick("لون المؤشر", "navMarkColor", a.color(2)));
            slider("طول المؤشر", "navMarkLen", 10, 90, 40, "%");
            slider("سمك المؤشر", "navMarkW", 2, 10, 4, "");
        }
        slider("حجم أزرار القائمة", "navSize", 70, 130, 100, "%");

        title("البطاقات");
        slider("سمك إطار البطاقات (0 = مخفي)", "navCardW", 0, 8, 0, "");
        for (int i = 0; i < 4; i++) {
            int index = i;
            a.button(ICONS[i] + " بطاقة " + NAMES[i], a.color(4), () -> new Sheet(a).setTitle("بطاقة " + NAMES[index])
                .setItems(new String[]{"لون البطاقة", "لون إطارها", "إرجاعها للأصل"}, (d, w) -> {
                    if (w == 0) pick("لون البطاقة", "navCard" + index, a.color(1));
                    else if (w == 1) a.look.pick("لون الإطار", color("navCardLine" + index, a.color(2)), c -> {
                        if (num("navCardW", 0) == 0) a.prefs.edit().putString("navCardW", "2").apply();
                        put("navCardLine" + index, c);
                    });
                    else {
                        a.prefs.edit().remove("navCard" + index).remove("navCardLine" + index).apply();
                        a.refresh();
                    }
                }).show());
        }

        title("إطار القائمة كلها");
        boolean frame = a.pref("navFrame") == 1;
        a.button(frame ? "⏹ إخفاء الإطار" : "▶️ إظهار الإطار", a.color(frame ? 4 : 2), () -> put("navFrame", frame ? 0 : 1));
        a.button("🎨 لون الإطار", a.color(4), () -> a.look.pick("لون الإطار", color("navColor", a.color(2)),
            c -> { a.prefs.edit().putString("navFrame", "1").apply(); put("navColor", c); }));
        a.look.slider("سمك الإطار", "", 1, 8, num("navWidth", 2),
            v -> a.prefs.edit().putString("navFrame", "1").putString("navWidth", String.valueOf(v)).apply(), null);
        a.button("🖌 لون داخل الإطار", a.color(4), () -> pick("لون الداخل", "navFill", a.color(1)));

        a.button("↺ إرجاع القائمة الأصلية", a.color(4), () -> a.arrange.confirm("ترجع ألوان القائمة وإطاراتها ومكانها وترتيبها للأصل.", () -> {
            android.content.SharedPreferences.Editor e = a.prefs.edit();
            for (String k : a.prefs.getAll().keySet()) if (k.startsWith("nav")) e.remove(k);
            e.apply();
        }));
    }
}
