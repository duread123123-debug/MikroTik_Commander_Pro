package iq.home.commander;

import android.view.View;
import android.widget.*;
import java.util.*;

/** شاشة البحث الذكي: كل الشاشات والأقسام والأوامر، مع مرشحات. */
final class SmartSearch {
    private static final String[] KINDS = {"الكل", "الأدوات", "الأقسام", "الأوامر"};
    private static final String[] QUICK = {"تنبيه", "واي فاي", "حماية", "حجب", "سرعة", "نسخة احتياطية", "VPN", "مراقبة"};

    private static final class Item {
        final int kind; final String title, desc, t, b; final Runnable open; int score; boolean dialog; Found found;
        Item(int kind, String title, String desc, String extra, Runnable open) {
            this.kind = kind; this.title = title; this.desc = desc; this.open = open;
            t = " " + SmartMatch.norm(title) + " ";
            b = " " + SmartMatch.norm(desc + " " + extra) + " ";
        }
    }

    private final MainActivity a;
    private String query = "";
    private int kind;
    private List<Item> items;

    SmartSearch(MainActivity a) { this.a = a; }

    void screen() {
        a.screen("🔎 بحث ذكي", "اكتب ما تريده: تنبيه، حجب، بطء، رمز الواي فاي...");
        items = build();
        EditText q = a.field("🔎 ابحث بكل الأدوات والأوامر", query);
        q.setSelection(q.length());
        LinearLayout root = a.body;
        LinearLayout chips = row(root), out = new LinearLayout(a);
        out.setOrientation(LinearLayout.VERTICAL);
        root.addView(out);
        a.watch(q, key -> { query = key; show(chips, out, q); });
        show(chips, out, q);
        q.requestFocus();
    }

    private LinearLayout row(LinearLayout parent) {
        HorizontalScrollView scroll = new HorizontalScrollView(a);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(a);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        scroll.addView(row);
        parent.addView(scroll);
        return row;
    }

    private void chip(LinearLayout row, String label, boolean on, Runnable click) {
        TextView t = new TextView(a);
        t.setText(label);
        t.setTextSize(14 * a.zoom());
        t.setTextColor(on ? 0xffffffff : a.color(3));
        t.setBackground(Ui.box(on ? a.color(2) : a.color(1), 0, a.dp(18)));
        t.setPadding(a.dp(14), a.dp(8), a.dp(14), a.dp(8));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.setMargins(a.dp(3), a.dp(6), a.dp(3), a.dp(6));
        t.setOnClickListener(v -> click.run());
        row.addView(t, p);
    }

    private void show(LinearLayout chips, LinearLayout out, EditText field) {
        chips.removeAllViews();
        out.removeAllViews();
        LinearLayout page = a.body;
        a.body = out;
        List<List<String>> parts = SmartMatch.expand(query);
        if (parts.isEmpty()) {
            a.text("اقتراحات", 16, a.color(4));
            LinearLayout quick = row(out);
            for (String s : QUICK) chip(quick, s, false, () -> field.setText(s));
        } else {
            List<Item> found = new ArrayList<>();
            int[] count = new int[KINDS.length];
            for (Item i : items) {
                i.score = SmartMatch.score(parts, i.t, i.b);
                if (i.score == 0) continue;
                found.add(i);
                count[0]++;
                count[i.kind]++;
            }
            for (int k = 0; k < KINDS.length; k++) {
                int pick = k;
                chip(chips, KINDS[k] + " " + count[k], kind == k, () -> { kind = pick; show(chips, out, field); });
            }
            found.sort((x, y) -> y.score != x.score ? y.score - x.score : x.kind - y.kind);
            int shown = 0;
            for (Item i : found) {
                if (kind != 0 && i.kind != kind) continue;
                if (++shown > 80) { a.text("اكتب كلمة أخرى لتضييق النتائج", 13, a.color(4)); break; }
                a.card(i.title + "\n" + i.desc, a.color(3), i.dialog ? i.open : () -> a.open(i.open));
            }
            if (shown == 0) a.card("لا توجد نتائج\nجرّب كلمة أخرى أو مرشح «الكل»", a.color(4), null);
        }
        a.body = page;
    }

    private void tool(List<Item> l, String title, String desc, String words, Runnable open) {
        l.add(new Item(1, title, desc, words, open));
    }

    private void command(List<Item> l, String title, String why, String script, boolean read, String extra) {
        String s = script.replace('\'', '"');
        Found found = new Found(new ToolsHelper.Cmd(title, s, read), why);
        Item item = new Item(3, (read ? "🔍 " : "⚡ ") + title, why + "\n" + s, extra, () -> a.command(found.cmd));
        item.found = found;
        l.add(item);
    }

    static final class Found {
        final ToolsHelper.Cmd cmd; final String why;
        Found(ToolsHelper.Cmd cmd, String why) { this.cmd = cmd; this.why = why; }
    }

    /** أقرب أوامر المكتبة لكلمات السؤال، للمساعد الذكي. */
    List<Found> commands(List<List<String>> words, int max) {
        List<Item> hits = new ArrayList<>();
        for (Item i : build()) {
            if (i.found == null) continue;
            i.score = 0;
            for (List<String> w : words) i.score += SmartMatch.score(Collections.singletonList(w), i.t, i.b);
            if (i.score >= 60) hits.add(i);
        }
        hits.sort((x, y) -> y.score - x.score);
        List<Found> out = new ArrayList<>();
        Set<String> titles = new HashSet<>();
        for (Item i : hits) if (out.size() < max && titles.add(i.found.cmd.title)) out.add(i.found);
        return out;
    }

    private List<Item> build() {
        List<Item> l = new ArrayList<>();
        tool(l, "🔔 تنبيهات الراوتر والويدجت", "جهاز جديد، انقطاع، حرارة، تحديث", "اشعارات", () -> RouterWatch.setup(a));
        l.get(0).dialog = true;
        tool(l, "🤖 المساعد الذكي", "خطوات بالترتيب لكل شي تريد تسويه", "شلون شرح", a.guide::screen);
        tool(l, "🔔 تنبيه توقف NAS", "إشعار عند توقف جهاز التخزين", "تنبيهات", a.nas::screen);
        tool(l, "👀 المتصلون بالـ NAS", "تنبيه عند دخول جديد", "", a.plus::nasWatch);
        tool(l, "📱 الأجهزة", "كل المتصلين بالشبكة، وحجبهم وجدولتهم", "حظر", a.extras::devices);
        tool(l, "📊 مراقبة حية", "السرعة والاستهلاك مباشرة", "", a.extras::traffic);
        tool(l, "👷 فحص الشبكة", "اكتشاف المشاكل والأعطال والحماية", "", a.extras::audit);
        tool(l, "🩺 تشخيص الإنترنت", "ليش الإنترنت ما يشتغل", "", a.assistant::diagnose);
        tool(l, "🧯 مشاكل شائعة", "بطء، واي فاي، لاك", "", a.problems::screen);
        tool(l, "📶 الواي فاي السهل", "الاسم وكلمة السر وشبكة الضيوف", "رمز QR", a.wifi::screen);
        tool(l, "⌨️ الطرفية", "كتابة الأوامر مباشرة", "terminal", a::terminal);
        tool(l, "📚 مكتبة الأوامر", "أوامر جاهزة بشرحها", "", a.explorer::library);
        tool(l, "⭐ المفضلة", "أدواتك الأكثر استعمالاً", "", a.extras::favorites);
        tool(l, "💾 أوامري", "المحفوظة وآخر الأوامر", "", a.assistant::mine);
        tool(l, "📈 الاستهلاك", "استهلاك الأجهزة", "", a.insights::usage);
        tool(l, "🛡 الوصول من الخارج", "WireGuard", "vpn", a.vpn::screen);
        tool(l, "🗄 NAS", "إدارة جهاز التخزين والملفات و Docker", "", a.nas::screen);
        tool(l, "🎓 دليل", "شرح وتعليم", "", a.extras::lessons);
        tool(l, "🧰 أدوات إضافية", "جدولة واسترجاع واستقرار الإنترنت وقفل التطبيق", "بنغ نسخة احتياطية", a.plus::screen);
        tool(l, "🛟 الوضع الآمن", "تجربة التغييرات مع التراجع", "حماية", a.safe::screen);
        tool(l, "↩️ سجل التراجع", "إرجاع آخر الأوامر والتغييرات", "", a.undo::screen);
        tool(l, "🧰 إعدادات سريعة", "أهم إعدادات الراوتر", "", a.assistant::quick);
        tool(l, "🎨 المظهر", "الألوان والخط والإطار", "داكن فاتح", a.look::screen);

        for (ToolsHelper.Group g : ToolsHelper.GROUPS)
            for (ToolsHelper.Tool t : g.tools) {
                l.add(new Item(2, g.icon + " " + g.name + " ← " + t.name, t.desc, t.path, () -> a.tool(t)));
                for (ToolsHelper.Cmd c : t.cmds) command(l, c.title, t.desc, c.script, c.readOnly, g.name + " " + t.name);
            }
        for (String line : Winbox.MENU) {
            if (line.startsWith("#")) continue;
            String[] p = line.split("\\|");
            l.add(new Item(2, p[0], p[2], p[1], () -> a.explorer.menu(p[1])));
        }
        for (String e : Pack.ALL) {
            if (e.startsWith("#")) continue;
            String[] p = e.split("\\|");
            command(l, p[1], p[3], p[2], p[0].equals("?"), "");
        }
        for (String e : Explorer.EXAMPLES) {
            String[] p = e.split("\\|");
            boolean read = p[2].matches("/[a-z0-9/ \\-]+ print( detail| stats| count-only)?") || p[2].startsWith("/ping ");
            command(l, p[1], p[3], p[2], read, "");
        }
        return l;
    }
}
