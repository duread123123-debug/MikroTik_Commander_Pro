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

    private TextView item(int index) {
        TextView t = new TextView(a);
        t.setText(NAMES[index]);
        t.setGravity(android.view.Gravity.CENTER);
        t.setTextColor(a.tab == index ? a.color(2) : a.color(4));
        t.setTextSize(11 * a.zoom());
        t.setCompoundDrawablesWithIntrinsicBounds(null, Ui.badge(ICONS[index], a.dp(34)), null, null);
        t.setPadding(0, a.dp(4), 0, a.dp(4));
        t.setBackground(Ui.ripple(Ui.box(a.tab == index ? a.color(2) & 0x22ffffff : 0, 0, a.dp(20))));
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

    void screen() {
        a.screen("🧭 القائمة السفلية", "اضغط مطولاً على أحد أزرارها: اسحب لفوق أو جوه لنقلها، ويمين أو يسار لترتيبها");
        boolean frame = a.pref("navFrame") == 1;
        a.button(frame ? "⏹ إزالة الإطار" : "▶️ إضافة إطار", a.color(2), () -> put("navFrame", frame ? 0 : 1));
        a.button("🎨 لون الإطار", a.color(4), () -> a.look.pick("لون الإطار", a.pref("navColor") != 0 ? a.pref("navColor") : a.color(2),
            c -> { a.prefs.edit().putString("navFrame", "1").apply(); put("navColor", c); }));
        a.look.slider("سمك الإطار", "", 1, 8, a.prefs.contains("navWidth") ? a.pref("navWidth") : 2,
            v -> a.prefs.edit().putString("navFrame", "1").putString("navWidth", String.valueOf(v)).apply(), null);
        a.button("🖌 لون داخل الإطار", a.color(4), () -> a.look.pick("لون الداخل", a.pref("navFill") != 0 ? a.pref("navFill") : a.color(1),
            c -> put("navFill", c)));
        a.button("↺ إرجاع القائمة الأصلية", a.color(4), () -> {
            a.prefs.edit().remove("navFrame").remove("navColor").remove("navWidth").remove("navFill").remove("navY").remove("navOrder").apply();
            a.refresh();
        });
    }
}
