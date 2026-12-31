package iq.home.commander;

import android.content.SharedPreferences;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.*;

/** حجم وموقع البطاقات بكل الشاشات، مع إرجاعها للأصل. */
final class Cards {
    private final MainActivity a;
    String screen = "";
    Cards(MainActivity a) { this.a = a; }

    private boolean home() { return screen.contains("شبكتي"); }
    private static String key(View v) { return ((TextView) v).getText().toString().split("\n")[0]; }
    private int get(String k, int d) { return a.prefs.getInt(k, d); }

    void apply(TextView t) {
        if (home()) return;
        String at = screen;
        t.post(() -> {
            if (!at.equals(screen) || !(t.getParent() instanceof LinearLayout)) return;
            size(t);
            if (((LinearLayout) t.getParent()).getOrientation() == LinearLayout.VERTICAL && t.hasOnClickListeners()) drag(t);
            order((LinearLayout) t.getParent());
        });
    }

    private void size(TextView t) {
        int h = get("cl:h:" + screen + "|" + key(t), get("cl:hall", 100));
        int w = get("cl:w:" + screen + "|" + key(t), 100);
        if (h != 100) t.setMinHeight(a.dp(72) * h / 100);
        LinearLayout p = (LinearLayout) t.getParent();
        if (w != 100 && p.getOrientation() == LinearLayout.VERTICAL && p.getWidth() > 0) {
            t.getLayoutParams().width = p.getWidth() * w / 100;
            t.requestLayout();
        }
    }

    private void order(LinearLayout p) {
        String saved = a.prefs.getString("cl:o:" + screen, "");
        if (saved.isEmpty() || p.getOrientation() != LinearLayout.VERTICAL) return;
        List<String> want = Arrays.asList(saved.split("\n"));
        List<Integer> slots = new ArrayList<>();
        List<View> views = new ArrayList<>();
        for (int i = 0; i < p.getChildCount(); i++) {
            View v = p.getChildAt(i);
            if (v instanceof TextView && want.contains(key(v))) { slots.add(i); views.add(v); }
        }
        List<View> sorted = new ArrayList<>(views);
        sorted.sort(Comparator.comparingInt(v -> want.indexOf(key(v))));
        if (sorted.equals(views)) return;
        for (int i = views.size() - 1; i >= 0; i--) p.removeViewAt(slots.get(i));
        for (int i = 0; i < sorted.size(); i++) p.addView(sorted.get(i), (int) slots.get(i));
    }

    /** ضغطة مطولة ثم سحب ينقل. من الزاوية اليسرى السفلى يغير الحجم. */
    private void drag(TextView t) {
        float[] d = new float[4];
        boolean[] on = new boolean[2];
        Runnable hold = () -> {
            on[0] = true;
            t.getParent().requestDisallowInterceptTouchEvent(true);
            t.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
            t.setAlpha(0.7f);
        };
        t.setOnTouchListener((v, e) -> {
            float dx = e.getRawX() - d[0], dy = e.getRawY() - d[1];
            int act = e.getActionMasked();
            if (act == MotionEvent.ACTION_DOWN) {
                d[0] = e.getRawX();
                d[1] = e.getRawY();
                d[2] = t.getWidth();
                d[3] = t.getHeight();
                on[0] = false;
                on[1] = e.getX() < a.dp(60) && e.getY() > t.getHeight() - a.dp(50);
                t.postDelayed(hold, 300);
            } else if (act == MotionEvent.ACTION_MOVE) {
                if (!on[0]) {
                    if (Math.hypot(dx, dy) > a.dp(10)) t.removeCallbacks(hold);
                } else if (on[1]) {
                    t.setMinHeight(Math.max(a.dp(44), (int) (d[3] + dy)));
                    t.getLayoutParams().width = Math.max(a.dp(160), Math.min(((View) t.getParent()).getWidth(), (int) (d[2] - dx)));
                    t.requestLayout();
                } else t.setTranslationY(dy);
            } else {
                t.removeCallbacks(hold);
                if (on[0]) drop(t, on[1]);
                else if (act == MotionEvent.ACTION_UP && Math.hypot(dx, dy) <= a.dp(10)) t.performClick();
            }
            return true;
        });
    }

    private void drop(TextView t, boolean resize) {
        LinearLayout p = (LinearLayout) t.getParent();
        SharedPreferences.Editor e = a.prefs.edit();
        t.setAlpha(1f);
        if (resize) {
            String id = screen + "|" + key(t);
            e.putInt("cl:h:" + id, Math.max(60, t.getHeight() * 100 / a.dp(72)));
            if (p.getWidth() > 0) e.putInt("cl:w:" + id, Math.max(40, t.getWidth() * 100 / p.getWidth()));
        } else {
            float mid = t.getTop() + t.getTranslationY() + t.getHeight() / 2f;
            t.setTranslationY(0);
            List<View> l = new ArrayList<>();
            for (int i = 0; i < p.getChildCount(); i++) {
                View v = p.getChildAt(i);
                if (v != t && v instanceof TextView && v.hasOnClickListeners()) l.add(v);
            }
            int at = 0;
            while (at < l.size() && l.get(at).getTop() + l.get(at).getHeight() / 2f < mid) at++;
            l.add(at, t);
            StringBuilder s = new StringBuilder();
            for (View v : l) s.append(key(v)).append('\n');
            e.putString("cl:o:" + screen, s.toString());
        }
        e.apply();
        order(p);
    }

    /** يرجع كل البطاقات بكل الشاشات، ومنها الرئيسية. */
    void resetAll() {
        a.arrange.confirm("ترجع كل البطاقات لمكانها وحجمها الأصلي.", () -> {
            SharedPreferences.Editor e = a.prefs.edit();
            for (String k : a.prefs.getAll().keySet()) if (k.startsWith("cl:") || k.startsWith("ui4board")) e.remove(k);
            e.apply();
        });
    }
}
