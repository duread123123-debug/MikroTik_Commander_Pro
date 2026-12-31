package iq.home.commander;

import android.content.ClipData;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.DragEvent;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.*;

/** لوحة بطاقات حرة: ترتيب وحجم واسم ونقل بين الواجهات وداخل بطاقات المستخدم. */
final class Deck {
    private final MainActivity a;
    Deck(MainActivity a) { this.a = a; }

    private static final class Card {
        String id, icon, name, sub, page;
        int order, w, h, color;
        Runnable run;
    }
    private Map<String, View> live = new HashMap<>();
    static boolean still;
    private boolean editing;

    private static final String[] COLOR_NAMES = {"سماوي متوهج", "بنفسجي", "وردي نيون", "أخضر نيون", "ذهبي", "برتقالي", "أحمر", "قوس قزح"};
    private static final int[] COLORS = {0xff22d3ff, 0xffa66bff, 0xffff4fd8, 0xff39ff88, 0xffffd23f, 0xffff8a3d, 0xffff4d6d, 0};

    private Map<String, Card> all() {
        Map<String, Card> m = new LinkedHashMap<>();
        Runnable[] t = a.homeTargets();
        String[] ids = {"router", "net", "cli", "spd", "tmp", "cpu", "ram", "up", "nas"};
        int[] ws = {12, 3, 3, 3, 3, 6, 6, 12, 12}, hs = {100, 100, 100, 100, 100, 140, 140, 90, 110};
        Runnable[] go = {a::refresh, () -> a.open(t[0]), () -> a.open(t[4]), () -> a.open(t[5]), () -> a.open(t[3]), a::refresh, a::refresh, a::refresh, () -> a.open(a.nas::screen)};
        String[] names = {"الراوتر", "الإنترنت", "المتصلون", "السرعة", "الحرارة", "المعالج", "الذاكرة", "مدة التشغيل", "NAS"};
        for (int i = 0; i < ids.length; i++)
            add(m, "l:" + ids[i], "", names[i], "", "home", ws[i], hs[i], 0xff17224a, go[i]);
        add(m, "bulk", "💡", "إجراءات جماعية", "على أجهزة محددة", "dev", 6, 100, 0xff3a2a18, a.extras::bulk);
        add(m, "hide", "🙈", "إخفاء/إظهار الشرح", "تبسيط الواجهة", "dev", 6, 100, 0xff0f3a35, () -> {
            a.prefs.edit().putBoolean("no-sub", !a.prefs.getBoolean("no-sub", false)).apply();
            a.refresh();
        });
        try {
            org.json.JSONArray devs = new org.json.JSONArray(a.prefs.getString("devs", "[]"));
            for (int i = 0; i < devs.length(); i++) {
                org.json.JSONObject o = devs.getJSONObject(i);
                String name = o.getString("name"), mac = o.getString("mac"), ip = o.getString("ip"), id = o.getString("id");
                String low = name.toLowerCase(Locale.ROOT);
                String icon = low.contains("docker") ? "🐳" : low.contains("asustor") ? "🗄" : "📱";
                String state = o.getBoolean("blocked") ? "⛔" : o.getBoolean("on") ? "🟢" : "⚪";
                add(m, "d:" + mac, "", state + " " + icon + " " + name, ip + "  •  " + mac, "dev", 12, 80, 0xff141d3d,
                    () -> a.extras.device(id, name, ip, mac));
            }
        } catch (org.json.JSONException ignored) { }
        add(m, "audit", "✅", "فحص الشبكة", "", "home", 4, 92, 0xff0f3a35, () -> a.open(t[6]));
        add(m, "safe", "🛟", "الوضع الآمن", "", "home", 4, 92, 0xff2a2170, () -> a.open(a.safe::screen));
        add(m, "fix", "🧯", "مشاكل شائعة", "", "home", 4, 92, 0xff3a2a18, () -> a.open(a.problems::screen));
        add(m, "undo", "↩️", "تراجع", "", "home", 6, 92, 0xff16325c, a.undo::askLast);
        add(m, "reboot", "⏻", "إعادة التشغيل", "", "home", 6, 92, 0xff3a1840, () -> a.execute("/system reboot", false));
        add(m, "devices", "📱", "الأجهزة", "كل المتصلين", "home", 12, 80, 0xff1b2a55, () -> a.open(t[4]));
        add(m, "usage", "📈", "الاستهلاك", "الأجهزة والبيانات", "home", 12, 80, 0xff0f3a35, () -> a.open(t[14]));
        add(m, "tools", "🧰", "أدوات إضافية", "جدولة واسترجاع", "home", 12, 80, 0xff2f1a4d, () -> a.open(t[18]));
        add(m, "vpn", "🛡", "الوصول من الخارج", "WireGuard", "home", 12, 80, 0xff3a2a18, () -> a.open(t[15]));
        add(m, "lists", "✨", "كل قوائم الراوتر", "مقروءة من جهازك", "sec", 4, 120, 0xff10306b, () -> a.open(() -> a.explorer.menu("")));
        add(m, "quick", "🚀", "المهام السريعة", "إجراءات شائعة", "sec", 4, 120, 0xff3a2a18, () -> a.open(a.problems::screen));
        add(m, "learn", "💡", "شرح وطرق العمل", "أدلة وشروحات", "sec", 4, 120, 0xff2a1760, () -> a.open(a.guide::screen));
        for (int i = 0; i < Winbox.MENU.length; i++) {
            if (!Winbox.MENU[i].startsWith("#")) continue;
            int at = i;
            String[] p = Winbox.MENU[i].substring(1).split("\\|");
            String[] s = Ui.split(p[0]);
            add(m, "s:" + s[1], s[0], s[1], p[1], "sec", 3, 140, 0xff17224a, () -> a.open(() -> a.winbox.section(at)));
        }
        add(m, "refresh", "🔄", "تحديث", "إعادة تحميل القائمة", "dev", 6, 100, 0xff2f1a4d, a::refresh);
        add(m, "help", "❓", "شرح الاستخدام", "دليل سريع", "dev", 6, 100, 0xff10306b,
            () -> a.message("الأجهزة", "اضغط على جهاز للتحكم به: تسمية، حجب، تحديد سرعة، تثبيت عنوان."));
        for (String id : a.prefs.getString("deck-custom", "").split(",")) {
            if (id.isEmpty()) continue;
            add(m, id, "🗂", "بطاقة", "بطاقتي", "home", 6, 100, 0xff17224a, () -> a.open(() -> folder(id)));
        }
        for (Card c : m.values()) {
            if (!c.id.startsWith("d:")) c.name = a.prefs.getString("deck-name:" + c.id, c.name);
            String[] s = a.prefs.getString("deck:" + c.id, "").split(";");
            if (s.length != 4) continue;
            try {
                c.page = s[0];
                c.order = Integer.parseInt(s[1]);
                c.w = Integer.parseInt(s[2]);
                c.h = Integer.parseInt(s[3]);
            } catch (NumberFormatException ignored) { }
        }
        return m;
    }

    private void add(Map<String, Card> m, String id, String icon, String name, String sub, String page, int w, int h, int color, Runnable run) {
        Card c = new Card();
        c.id = id; c.icon = icon; c.name = name; c.sub = sub; c.page = page;
        c.w = w; c.h = h; c.color = color; c.run = run; c.order = m.size() * 10;
        m.put(id, c);
    }

    private void put(Card c) {
        a.prefs.edit().putString("deck:" + c.id, c.page + ";" + c.order + ";" + c.w + ";" + c.h).apply();
    }

    private void folder(String id) {
        Card c = all().get(id);
        if (c == null) return;
        a.screen("🗂 " + c.name, "اسحب البطاقات أو اضغط مطولاً");
        render(a.body, id);
    }

    void render(LinearLayout out, String page) {
        still = a.prefs.getBoolean("still", false);
        TextView bar = new TextView(a);
        bar.setText(editing ? "✅ إنهاء التعديل  (اضغط أي بطاقة)" : "✏️ تعديل البطاقات");
        bar.setTextColor(editing ? 0xff39ff88 : 0xff9aa6c8);
        bar.setGravity(Gravity.CENTER);
        bar.setPadding(0, a.dp(10), 0, a.dp(10));
        bar.setOnClickListener(v -> { editing = !editing; a.refresh(); });
        out.addView(bar);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        out.addView(box);
        List<Card> list = new ArrayList<>();
        for (Card c : all().values()) if (c.page.equals(page)) list.add(c);
        Collections.sort(list, (x, y) -> x.order - y.order);
        for (Card c : list) if (c.id.startsWith("l:")) { live = a.dash.make(); break; }
        LinearLayout row = null;
        int used = 12;
        for (Card c : list) {
            if (used + c.w > 12) {
                row = new LinearLayout(a);
                row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                row.setWeightSum(12);
                box.addView(row);
                used = 0;
            }
            used += c.w;
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, a.dp(c.h), c.w);
            p.setMargins(a.dp(3), a.dp(4), a.dp(3), a.dp(4));
            row.addView(view(c), p);
        }
        TextView more = new TextView(a);
        more.setText("➕ إضافة بطاقة   •   🎨 لون الضوء");
        more.setTextColor(0xff9aa6c8);
        more.setGravity(Gravity.CENTER);
        more.setPadding(0, a.dp(12), 0, a.dp(12));
        more.setOnClickListener(v -> new Sheet(a).setTitle("تخصيص").setItems(new String[]{"➕ إضافة بطاقة (فولدر)", "🎨 لون الضوء",
            still ? "▶️ تشغيل الحركة" : "⏸ إيقاف الحركة", "↩️ إرجاع كل شي للأصل"}, (d, w) -> {
            if (w == 0) ask("اسم البطاقة", "", name -> create(name, page));
            else if (w == 1) colors();
            else if (w == 2) { a.prefs.edit().putBoolean("still", !still).apply(); a.refresh(); }
            else new Sheet(a).setTitle("إرجاع للأصل").setMessage("ترجع الأماكن والأحجام والأسماء والألوان، وتنحذف البطاقات اللي ضفتها.")
                .setNegativeButton("إلغاء", null).setPositiveButton("أرجع", (x, y) -> reset()).show();
        }).show());
        box.addView(more);
    }

    private void reset() {
        android.content.SharedPreferences.Editor e = a.prefs.edit();
        for (String k : a.prefs.getAll().keySet()) if (k.startsWith("deck:") || k.startsWith("deck-name:")) e.remove(k);
        e.remove("deck-custom").remove("no-sub").remove("glow").remove("still").apply();
        editing = false;
        a.refresh();
    }

    private void step(Card c, int by) {
        List<Card> list = new ArrayList<>();
        for (Card k : all().values()) if (k.page.equals(c.page)) list.add(k);
        Collections.sort(list, (x, y) -> x.order - y.order);
        int at = 0;
        while (at < list.size() && !list.get(at).id.equals(c.id)) at++;
        int to = at + by;
        if (at >= list.size() || to < 0 || to >= list.size()) return;
        Collections.swap(list, at, to);
        for (int i = 0; i < list.size(); i++) { list.get(i).order = i * 10; put(list.get(i)); }
        a.refresh();
    }

    private View view(Card c) {
        Glow v = new Glow(a);
        v.glow = true;
        v.setOrientation(LinearLayout.VERTICAL);
        v.setGravity(Gravity.CENTER);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{c.color, 0xff0e1530});
        bg.setCornerRadius(a.dp(20));
        v.setBackground(bg);
        String[] lines = {c.icon, c.name, c.h >= 80 && !a.prefs.getBoolean("no-sub", false) ? c.sub : ""};
        View in = live.get(c.id);
        if (in != null) {
            if (in.getParent() != null) ((android.view.ViewGroup) in.getParent()).removeView(in);
            v.addView(in, new LinearLayout.LayoutParams(-1, -1));
        }
        v.setContentDescription(c.name + " " + c.sub);
        for (int i = 0; in == null && i < 3; i++) {
            if (lines[i].isEmpty() || (i == 0 && c.h < 90)) continue;
            TextView t = new TextView(a);
            t.setText(lines[i]);
            t.setGravity(Gravity.CENTER);
            t.setTextSize((i == 0 ? 24 : i == 1 ? 14 : 11) * a.zoom());
            t.setTextColor(i == 2 ? 0xff9aa6c8 : Color.WHITE);
            t.setMaxLines(2);
            v.addView(t);
        }
        v.setOnClickListener(x -> { if (editing) menu(c.id); else c.run.run(); });
        v.setOnLongClickListener(x -> x.startDragAndDrop(ClipData.newPlainText("card", c.id), new View.DragShadowBuilder(x), c.id, 0));
        v.setOnDragListener((x, e) -> {
            if (e.getAction() == DragEvent.ACTION_DROP && e.getLocalState() instanceof String) {
                String from = (String) e.getLocalState();
                // الإفلات على نفس البطاقة يفتح قائمتها
                if (from.equals(c.id)) menu(c.id);
                else drop(from, c.id, e.getX() > x.getWidth() / 4f && e.getX() < x.getWidth() * 3 / 4f);
            }
            return true;
        });
        return v;
    }

    private void drop(String from, String to, boolean middle) {
        Map<String, Card> m = all();
        Card f = m.get(from), t = m.get(to);
        if (f == null || t == null) return;
        if (middle && to.startsWith("u")) { move(m, f, to); return; }
        f.page = t.page;
        List<Card> list = new ArrayList<>();
        for (Card c : m.values()) if (c.page.equals(t.page) && c != f) list.add(c);
        Collections.sort(list, (x, y) -> x.order - y.order);
        list.add(list.indexOf(t), f);
        for (int i = 0; i < list.size(); i++) { list.get(i).order = i * 10; put(list.get(i)); }
        a.refresh();
    }

    private void move(Map<String, Card> m, Card c, String page) {
        // لا نسمح ببطاقة داخل نفسها أو داخل أولادها
        String at = page;
        for (int i = 0; i <= m.size() && m.containsKey(at); i++) {
            if (at.equals(c.id)) { a.message("النقل", "ما يصير تنقل البطاقة داخل نفسها"); return; }
            at = m.get(at).page;
        }
        c.page = page;
        c.order = (int) (System.currentTimeMillis() / 1000);
        put(c);
        a.refresh();
    }

    private void menu(String id) {
        Map<String, Card> m = all();
        Card c = m.get(id);
        if (c == null) return;
        String[] items = {"➕ عرض أكبر", "➖ عرض أصغر", "⬆️ طول أكبر", "⬇️ طول أصغر", "◀️ قدّم", "▶️ أخّر",
            "📤 انقل إلى قسم أو فولدر", "✏️ الاسم", id.startsWith("u") ? "🗑 حذف البطاقة" : "إغلاق"};
        new Sheet(a).setTitle(c.name).setItems(items, (d, w) -> {
            if (w < 4) {
                if (w < 2) c.w = Math.max(3, Math.min(12, c.w + (w == 0 ? 3 : -3)));
                else c.h = Math.max(60, Math.min(260, c.h + (w == 2 ? 20 : -20)));
                put(c);
                a.refresh();
            } else if (w < 6) step(c, w == 4 ? -1 : 1);
            else if (w == 6) targets(m, c);
            else if (w == 7) ask("اسم البطاقة", c.name, name -> { a.prefs.edit().putString("deck-name:" + id, name).apply(); a.refresh(); });
            else if (id.startsWith("u")) {
                for (Card k : m.values()) if (k.page.equals(id)) { k.page = c.page; put(k); }
                a.prefs.edit().putString("deck-custom", a.prefs.getString("deck-custom", "").replace(id + ",", ""))
                    .remove("deck:" + id).remove("deck-name:" + id).apply();
                a.refresh();
            }
        }).show();
    }

    private void targets(Map<String, Card> m, Card c) {
        List<String> ids = new ArrayList<>(Arrays.asList("home", "sec", "dev"));
        List<String> names = new ArrayList<>(Arrays.asList("🏠 الرئيسية", "🔲 الأقسام", "📱 الأجهزة"));
        for (Card k : m.values()) if (k.id.startsWith("u") && k != c) { ids.add(k.id); names.add("🗂 " + k.name); }
        new Sheet(a).setTitle("انقل إلى").setItems(names.toArray(new String[0]), (d, i) -> move(m, c, ids.get(i))).show();
    }

    private void create(String name, String page) {
        String id = "u" + System.currentTimeMillis();
        a.prefs.edit().putString("deck-custom", a.prefs.getString("deck-custom", "") + id + ",")
            .putString("deck-name:" + id, name)
            .putString("deck:" + id, page + ";" + (int) (System.currentTimeMillis() / 1000) + ";6;100").apply();
        a.refresh();
    }

    private void colors() {
        new Sheet(a).setTitle("لون الضوء المتحرك").setItems(COLOR_NAMES, (d, i) -> {
            a.prefs.edit().putString("glow", String.valueOf(COLORS[i])).apply();
            a.refresh();
        }).show();
    }

    private interface Text { void on(String s); }

    private void ask(String title, String value, Text done) {
        EditText e = new EditText(a);
        e.setText(value);
        new Sheet(a).setTitle(title).setView(e).setNegativeButton("إلغاء", null)
            .setPositiveButton("حفظ", (d, w) -> { String s = e.getText().toString().trim(); if (!s.isEmpty()) done.on(s); }).show();
    }

    /** إطار بضوء يدور حول البطاقة. */
    static final class Glow extends LinearLayout {
        boolean glow;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Matrix turn = new Matrix();
        private final int color;

        Glow(MainActivity a) {
            super(a);
            int c = a.pref("glow");
            color = a.prefs.contains("glow") ? c : COLORS[0];
        }

        @Override protected void dispatchDraw(Canvas c) {
            super.dispatchDraw(c);
            if (!glow) return;
            float d = getResources().getDisplayMetrics().density, w = getWidth(), h = getHeight();
            SweepGradient s = new SweepGradient(w / 2, h / 2, color != 0
                ? new int[]{color & 0x33ffffff, color, color & 0x33ffffff, color & 0x33ffffff}
                : new int[]{0xff22d3ff, 0xffa66bff, 0xffff4fd8, 0xffffd23f, 0xff39ff88, 0xff22d3ff}, null);
            turn.setRotate(still ? 0 : (android.os.SystemClock.uptimeMillis() % 4000) * .09f, w / 2, h / 2);
            s.setLocalMatrix(turn);
            p.setShader(s);
            p.setStyle(Paint.Style.STROKE);
            for (int i = 0; i < 2; i++) {
                p.setStrokeWidth((i == 0 ? 6 : 1.5f) * d);
                p.setAlpha(i == 0 ? 60 : 255);
                c.drawRoundRect(d, d, w - d, h - d, 20 * d, 20 * d, p);
            }
            if (!still) postInvalidateDelayed(50);
        }
    }

    /** الخلفية الكحلية بالموجة المتوهجة. */
    static final class Backdrop extends Drawable {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        @Override public void draw(Canvas c) {
            float w = getBounds().width(), h = getBounds().height();
            p.setShader(null);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xff070b1a);
            c.drawRect(getBounds(), p);
            Path path = new Path();
            path.moveTo(0, 0);
            path.lineTo(w * .7f, 0);
            path.cubicTo(w * .45f, h * .14f, w * .2f, h * .06f, 0, h * .18f);
            p.setShader(new LinearGradient(0, h * .18f, w * .7f, 0, new int[]{0x883b1470, 0x552547c9, 0x223b7bff}, null, Shader.TileMode.CLAMP));
            c.drawPath(path, p);
        }

        @Override public void setAlpha(int x) { }
        @Override public void setColorFilter(ColorFilter f) { }
        @Override public int getOpacity() { return PixelFormat.OPAQUE; }
    }
}
