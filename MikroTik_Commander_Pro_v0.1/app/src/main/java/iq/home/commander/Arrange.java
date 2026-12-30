package iq.home.commander;

import android.app.AlertDialog;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

/** ترتيب أزرار الرئيسية وحجمها وإخفاؤها، مع تأكيد قبل أي تغيير. */
final class Arrange {
    private static final String[] SIZES = {"عادي", "كبير", "صغير"};
    private final MainActivity a;
    private String[] labels;
    private Runnable[] targets;
    Arrange(MainActivity a) { this.a = a; }

    private static String key(String label) { return Ui.split(label.split("\n")[0])[1]; }
    private int size(String k) { return a.pref("size:" + k) % 3; }
    private boolean hidden(String k) { return a.pref("hide:" + k) == 1; }

    /** المفاتيح بالترتيب المحفوظ، والجديدة بالأخير. */
    private List<String> order() {
        List<String> all = new ArrayList<>(), out = new ArrayList<>();
        for (String l : labels) all.add(key(l));
        for (String k : a.prefs.getString("order", "").split("\n")) if (all.remove(k)) out.add(k);
        out.addAll(all);
        return out;
    }

    private int index(String k) {
        for (int i = 0; i < labels.length; i++) if (key(labels[i]).equals(k)) return i;
        return 0;
    }

    void show(String[] l, Runnable[] t) {
        labels = l;
        targets = t;
        boolean grid = a.pref("layout") == 1;
        LinearLayout row = null;
        int used = 0;
        for (String k : order()) {
            if (hidden(k)) continue;
            int i = index(k), s = size(k);
            Runnable open = () -> a.open(targets[i]);
            if (!grid) {
                TextView card = a.card(labels[i], a.color(3), open);
                if (s != 0) {
                    Ui.decorate(card, labels[i], a.color(3), a.color(4), a.dp(s == 1 ? 62 : 34), true);
                    card.setTextSize((s == 1 ? 18 : 13) * a.zoom());
                    int pad = a.dp(s == 1 ? 24 : 7);
                    card.setPadding(a.dp(14), pad, a.dp(14), pad);
                }
                continue;
            }
            // المربع الكبير يأخذ سطراً كاملاً
            if (s == 1) { fill(row, used); tile(newRow(), labels[i], s, open); row = null; used = 0; continue; }
            if (row == null || used == 3) { row = newRow(); used = 0; }
            tile(row, labels[i], s, open);
            used++;
        }
        fill(row, used);
    }

    private LinearLayout newRow() {
        LinearLayout row = new LinearLayout(a);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        a.body.addView(row);
        return row;
    }

    private void fill(LinearLayout row, int used) {
        if (row != null) for (int i = used; i < 3; i++) row.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1));
    }

    private void tile(LinearLayout row, String label, int s, Runnable open) {
        String[] part = Ui.split(label.split("\n")[0]);
        TextView t = new TextView(a);
        t.setText(part[1]);
        t.setTextColor(a.color(3));
        t.setTextSize((s == 1 ? 17 : s == 2 ? 11 : 13) * a.zoom());
        t.setGravity(android.view.Gravity.CENTER);
        t.setCompoundDrawablesRelativeWithIntrinsicBounds(null, Ui.badge(part[0], a.dp(s == 1 ? 58 : s == 2 ? 30 : 40)), null, null);
        t.setCompoundDrawablePadding(a.dp(6));
        t.setPadding(a.dp(4), a.dp(12), a.dp(4), a.dp(10));
        t.setBackground(Ui.ripple(Ui.box(a.color(1), a.color(2) & 0x33ffffff, a.dp(16))));
        t.setOnClickListener(v -> open.run());
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, 1);
        p.setMargins(a.dp(4), a.dp(4), a.dp(4), a.dp(4));
        row.addView(t, p);
    }

    /** رسالة تشرح التغيير، ولا يُطبق إلا بالموافقة. */
    void confirm(String why, Runnable yes) {
        new AlertDialog.Builder(a).setTitle("تأكيد التغيير").setMessage(why)
            .setNegativeButton("إلغاء", null)
            .setPositiveButton("طبّق", (d, w) -> {
                yes.run();
                a.refresh();
                android.widget.Toast.makeText(a, "تم تطبيق التغيير ✅", android.widget.Toast.LENGTH_SHORT).show();
            }).show();
    }

    void editor(String[] l, Runnable[] t) {
        labels = l;
        targets = t;
        a.screen("تخصيص الرئيسية", "اضغط أي زر لنقله أو تغيير حجمه أو إخفائه");
        a.button("↺ إرجاع الترتيب الأصلي", a.color(4), () -> confirm("يرجع كل الأزرار لمكانها وحجمها الأصلي ويظهر المخفية.", () -> {
            android.content.SharedPreferences.Editor e = a.prefs.edit().remove("order");
            for (String x : labels) e.remove("size:" + key(x)).remove("hide:" + key(x));
            e.apply();
        }));
        List<String> keys = order();
        for (int n = 0; n < keys.size(); n++) {
            String k = keys.get(n);
            int at = n;
            a.card(labels[index(k)].split("\n")[0] + "\nمكانه " + (n + 1) + " • الحجم " + SIZES[size(k)] + (hidden(k) ? " • مخفي" : ""), a.color(3), () -> actions(keys, at));
        }
    }

    private void actions(List<String> keys, int at) {
        String k = keys.get(at);
        String[] names = {"⬆️ لفوق خطوة", "⬇️ لتحت خطوة", "⏫ للبداية", "⏬ للنهاية", "🔍 أكبر", "🔎 أصغر", "↔️ حجم عادي", hidden(k) ? "👁 إظهار" : "🙈 إخفاء"};
        new AlertDialog.Builder(a).setTitle(k).setItems(names, (d, w) -> {
            if (w < 4) {
                int to = w == 0 ? at - 1 : w == 1 ? at + 1 : w == 2 ? 0 : keys.size() - 1;
                if (to < 0 || to >= keys.size() || to == at) { a.message("تنبيه", "الزر بهذا المكان أصلاً"); return; }
                confirm("ينتقل زر «" + k + "» من المكان " + (at + 1) + " إلى المكان " + (to + 1) + " بالرئيسية.", () -> {
                    List<String> moved = new ArrayList<>(keys);
                    moved.remove(at);
                    moved.add(to, k);
                    a.prefs.edit().putString("order", String.join("\n", moved)).apply();
                });
            } else if (w < 7) {
                int s = w == 4 ? 1 : w == 5 ? 2 : 0;
                confirm("يصبح حجم زر «" + k + "»: " + SIZES[s] + ".", () -> a.prefs.edit().putString("size:" + k, "" + s).apply());
            } else {
                boolean hide = !hidden(k);
                confirm(hide ? "يختفي زر «" + k + "» من الرئيسية. ترجعه من هذه الشاشة." : "يظهر زر «" + k + "» بالرئيسية من جديد.",
                    () -> a.prefs.edit().putString("hide:" + k, hide ? "1" : "0").apply());
            }
        }).show();
    }
}
