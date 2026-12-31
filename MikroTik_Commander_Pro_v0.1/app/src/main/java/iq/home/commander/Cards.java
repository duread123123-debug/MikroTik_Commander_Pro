package iq.home.commander;

import android.content.SharedPreferences;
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
        if (home() || key(t).startsWith("📐")) return;
        String at = screen;
        t.post(() -> {
            if (!at.equals(screen) || !(t.getParent() instanceof LinearLayout)) return;
            size(t);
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

    private static void find(View v, List<TextView> out) {
        if (v instanceof TextView && v.hasOnClickListeners() && !key(v).startsWith("📐")) out.add((TextView) v);
        else if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) find(((ViewGroup) v).getChildAt(i), out);
    }

    void menu(View page) {
        if (home()) {
            a.message("الرئيسية", "اضغط ضغطة مطولة على البطاقة حتى تتحدد، اسحبها حتى تنقلها، واسحب زاويتها حتى تغير حجمها. للرجوع استعمل «إرجاع كل البطاقات».");
            return;
        }
        List<TextView> list = new ArrayList<>();
        find(page, list);
        String[] names = new String[list.size()];
        for (int i = 0; i < names.length; i++) names[i] = key(list.get(i));
        new Sheet(a).setTitle("اختر البطاقة").setItems(names, (d, w) -> edit(names, w)).show();
    }

    private void edit(String[] names, int at) {
        String id = screen + "|" + names[at];
        String[] actions = {"⬆️ انقلها لفوق", "⬇️ انقلها لجوه", "➕ أطول", "➖ أقصر", "↔️ أعرض", "↔️ أضيق", "↺ رجّع هاي البطاقة"};
        new Sheet(a).setTitle(names[at]).setItems(actions, (d, w) -> {
            SharedPreferences.Editor e = a.prefs.edit();
            if (w < 2) {
                int to = at + (w == 0 ? -1 : 1);
                if (to < 0 || to >= names.length) return;
                List<String> l = new ArrayList<>(Arrays.asList(names));
                Collections.swap(l, at, to);
                e.putString("cl:o:" + screen, String.join("\n", l));
            } else if (w < 4) e.putInt("cl:h:" + id, Math.max(60, Math.min(300, get("cl:h:" + id, get("cl:hall", 100)) + (w == 2 ? 30 : -30))));
            else if (w < 6) e.putInt("cl:w:" + id, Math.max(50, Math.min(100, get("cl:w:" + id, 100) + (w == 4 ? 10 : -10))));
            else e.remove("cl:h:" + id).remove("cl:w:" + id);
            e.apply();
            a.refresh();
        }).show();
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
