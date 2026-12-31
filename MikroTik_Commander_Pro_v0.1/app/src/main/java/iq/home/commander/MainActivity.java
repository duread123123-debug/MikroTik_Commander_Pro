package iq.home.commander;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

public class MainActivity extends Activity {
    // الثيمات: الاسم، داكن، الخلفية، البطاقة، اللون الرئيسي، النص، النص الثانوي
    static final String[] THEME_NAMES = {"ليلي أزرق", "أسود AMOLED", "فاتح", "زمردي", "بنفسجي",
        "نيون سماوي", "أحمر ليلي", "ذهبي فاخر", "محيطي", "وردي فاتح", "كريمي فاتح", "أخضر فاتح"};
    static final boolean[] DARK = {true, true, false, true, true,
        true, true, true, true, false, false, false};
    static final int[][] COLORS = {
        {0xff0b0f19, 0xff161c2b, 0xff5b93ff, 0xfff4f6fb, 0xff9aa4b8},
        {0xff000000, 0xff121212, 0xff22d3ee, 0xffffffff, 0xff9ca3af},
        {0xffeaf3fd, 0xfffbfdff, 0xff0a6cff, 0xff0b1f4d, 0xff55688f},
        {0xff06140f, 0xff0f261d, 0xff34d399, 0xffecfdf5, 0xff8fb8a8},
        {0xff130f22, 0xff211a38, 0xffa78bfa, 0xfff5f3ff, 0xffa59fc0},
        {0xff05010f, 0xff0e0a24, 0xff00e5ff, 0xffeafcff, 0xff8aa6c1},
        {0xff140709, 0xff261013, 0xffff5a67, 0xfffff1f2, 0xffc59da1},
        {0xff0f0c05, 0xff1f1a0c, 0xffe6b422, 0xfffff8e1, 0xffbcae85},
        {0xff04141f, 0xff0a2533, 0xff22b8cf, 0xffe6fbff, 0xff8db4c2},
        {0xfffff5f8, 0xffffffff, 0xffdb2777, 0xff3b0a20, 0xff8a5a6d},
        {0xfffaf6ec, 0xfffffdf7, 0xffb45309, 0xff2b2111, 0xff7c6f57},
        {0xfff1faf4, 0xffffffff, 0xff15803d, 0xff0f2417, 0xff5b7364}};
    static final int DANGER = 0xffef4444, WARN = 0xfff59e0b, OK = 0xff22c55e;

    static final String[][] LABELS = {{"name", "الاسم"}, {"host-name", "اسم الجهاز"}, {"address", "العنوان"}, {"mac-address", "MAC"}, {"status", "الحالة"}, {"type", "النوع"}, {"running", "متصل"}, {"disabled", "معطّل"}, {"dynamic", "تلقائي"}, {"chain", "السلسلة"}, {"action", "الإجراء"}, {"protocol", "البروتوكول"}, {"dst-port", "منفذ الوجهة"}, {"src-address", "المصدر"}, {"dst-address", "الوجهة"}, {"gateway", "البوابة"}, {"interface", "الواجهة"}, {"servers", "الخوادم"}, {"cpu-load", "المعالج %"}, {"free-memory", "الذاكرة الفارغة"}, {"total-memory", "كل الذاكرة"}, {"uptime", "مدة التشغيل"}, {"version", "الإصدار"}, {"board-name", "الطراز"}, {"comment", "ملاحظة"}, {"time", "الوقت"}, {"message", "الحدث"}, {"size", "الحجم"}, {"ssid", "اسم الشبكة"}, {"port", "المنفذ"}, {"password", "كلمة المرور"}, {"dst-port", "منفذ الوجهة"}, {"mtu", "حجم الحزمة MTU"}, {"network", "الشبكة"}, {"max-limit", "أقصى سرعة"}, {"target", "الهدف"}, {"group", "المجموعة"}, {"bytes", "البيانات"}, {"configuration.ssid", "اسم الشبكة"}, {"security.passphrase", "رمز الواي فاي"}, {"invalid", "غير صالح"}, {"src-port", "بورت المصدر"}, {"packets", "الحزم"}, {"in-interface", "منفذ الدخول"}, {"out-interface", "منفذ الخروج"}, {"to-addresses", "يحول إلى"}, {"to-ports", "إلى البورت"}, {"server", "السيرفر"}, {"expires-after", "ينتهي بعد"}, {"last-seen", "آخر ظهور"}, {"active-address", "العنوان الحالي"}, {"actual-mtu", "MTU الفعلي"}, {"rx-byte", "المستلم"}, {"tx-byte", "المرسل"}, {"last-link-up-time", "آخر اتصال"}, {"link-downs", "مرات الانقطاع"}, {"dynamic-servers", "سيرفرات المزود"}, {"cache-size", "حجم الذاكرة"}, {"cache-used", "المستعمل"}, {"allow-remote-requests", "يجيب الأجهزة"}, {"address-pool", "مجموعة العناوين"}, {"lease-time", "مدة العنوان"}, {"ranges", "المدى"}, {"bridge", "الجسر"}, {"vlan-id", "رقم VLAN"}, {"speed", "السرعة"}, {"last-logged-in", "آخر دخول"}, {"date", "التاريخ"}, {"topics", "النوع"}, {"creation-time", "تاريخ الإنشاء"}, {"public-key", "المفتاح العام"}, {"listen-port", "منفذ الاستماع"}, {"allowed-address", "العناوين المسموحة"}, {"last-handshake", "آخر مصافحة"}, {"signal", "الإشارة"}, {"on-event", "ينفذ"}, {"next-run", "التشغيل القادم"}, {"interval", "التكرار"}, {"run-count", "مرات التشغيل"}};

    interface Done { void run(String r) throws Exception; }

    final Api api = new Api();
    final List<Runnable> stack = new ArrayList<>();
    final Nas nas = new Nas(this);
    final Extras extras = new Extras(this);
    final Vault vault = new Vault(this);
    final Wifi wifi = new Wifi(this);
    final Insights insights = new Insights(this);
    final Vpn vpn = new Vpn(this);
    final NasFiles files = new NasFiles(this);
    final Explorer explorer = new Explorer(this);
    final Assistant assistant = new Assistant(this);
    final SafeMode safe = new SafeMode(this);
    final Arrange arrange = new Arrange(this);
    final Widgets widgets = new Widgets(this);
    final Winbox winbox = new Winbox(this);
    final Style look = new Style(this);
    final Plus plus = new Plus(this);
    final SmartSearch smart = new SmartSearch(this);
    final Guide guide = new Guide(this);
    final Coach coach = new Coach(this);
    final Cards cards = new Cards(this);
    final Pro pro = new Pro(this);
    final Help help = new Help(this);
    final Nav nav = new Nav(this);
    final Backup backup = new Backup(this);
    final Problems problems = new Problems(this);
    final Undo undo = new Undo(this);
    /** البطاقات المحددة بالضغطة المطولة في الشاشة الحالية. */
    final java.util.Set<String> sel = new java.util.LinkedHashSet<>();
    private LinearLayout selBar;
    private TextView selCount;
    private Sheet.Swipe swipe;
    private ScrollView scroller;
    int tab;
    private String lastTitle = "";
    SharedPreferences prefs;
    LinearLayout body;
    int theme, gen;
    boolean logged, backedUp;

    /** خط النظام الكبير جداً يكسر التصميم، فنحده. حجم الخط يتغير من إعدادات التطبيق. */
    @Override
    protected void attachBaseContext(android.content.Context base) {
        android.content.res.Configuration c = new android.content.res.Configuration(base.getResources().getConfiguration());
        c.fontScale = Math.min(c.fontScale, 1.1f);
        super.attachBaseContext(base.createConfigurationContext(c));
    }

    @Override
    public void onCreate(Bundle b) {
        prefs = getPreferences(0);
        // نمسح مفاتيح الذكاء الاصطناعي المحفوظة من النسخ القديمة
        for (String k : prefs.getAll().keySet().toArray(new String[0])) if (k.startsWith("ai:")) prefs.edit().remove(k).apply();
        try { theme = Integer.parseInt(prefs.getString("t", "0")); } catch (NumberFormatException e) { theme = 0; }
        if (theme < 0 || theme >= COLORS.length) theme = 0;
        setTheme(DARK[theme] ? android.R.style.Theme_Material_NoActionBar : android.R.style.Theme_Material_Light_NoActionBar);
        super.onCreate(b);
        api.host = prefs.getString("h", "192.168.88.1");
        api.user = prefs.getString("u", "");
        api.https = prefs.getString("s", "1").equals("1");
        api.pin = prefs.getString("pin:" + api.host, "");
        splash();
    }

    private void splash() {
        screen("", "");
        body.removeAllViews();
        body.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
        android.widget.ImageView logo = new android.widget.ImageView(this);
        logo.setImageResource(R.drawable.app_icon);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(150), dp(150));
        p.topMargin = dp(160);
        body.addView(logo, p);
        text("MikroTik Commander Pro", 24, color(2)).setGravity(android.view.Gravity.CENTER);
        text("إدارة الراوتر بالعربي", 15, color(4)).setGravity(android.view.Gravity.CENTER);
        body.postDelayed(() -> { if (isFinishing() || isDestroyed() || !stack.isEmpty()) return; if (plus.enabled()) plus.lock(); else open(this::login); }, 1300);
    }

    @Override protected void onStop() { super.onStop(); plus.stopped(); }
    @Override protected void onStart() { super.onStart(); plus.started(); }

    /** السحب يميناً ويساراً يقلب بين أقسام القائمة، ويرجع من الشاشات الداخلية. */
    @Override
    public boolean dispatchTouchEvent(android.view.MotionEvent e) {
        if (swipe == null) swipe = new Sheet.Swipe(this);
        int way = swipe.feed(e, getWindow().getDecorView());
        if (way != 0 && logged && !plus.locked && !arrange.busy() && !onNav(e)) {
            Sheet.cancel(super::dispatchTouchEvent, e);
            nav.swipe(way);
            return true;
        }
        return super.dispatchTouchEvent(e);
    }

    private boolean onNav(android.view.MotionEvent e) {
        if (nav.bar == null) return false;
        android.graphics.Rect r = new android.graphics.Rect();
        return nav.bar.getGlobalVisibleRect(r) && r.contains((int) e.getX(), (int) e.getY());
    }

    @Override
    public void onBackPressed() {
        if (plus.locked) { moveTaskToBack(true); return; }
        if (!sel.isEmpty() || arrange.count() > 0) { clearSelection(); return; }
        if (stack.size() > 1) back();
        else super.onBackPressed();
    }

    @Override
    protected void onActivityResult(int code, int result, android.content.Intent data) {
        if (code == Insights.SAVE && result == RESULT_OK && data != null) insights.write(data.getData());
        if ((code == Backup.SAVE || code == Backup.LOAD) && result == RESULT_OK && data != null) backup.result(code, data.getData());
        if ((code == NasFiles.DOWN || code == NasFiles.UP) && result == RESULT_OK && data != null) files.result(code, data);
    }

    // ───── عناصر الواجهة ─────
    int color(int i) {
        // لون خط يختاره المستخدم، لكل من الفاتح والداكن
        if (i == 3 && prefs != null) {
            int c = pref(DARK[theme] ? "fc1" : "fc0");
            if (c != 0) return c;
        }
        if (i <= 1 && prefs != null) return shade(COLORS[theme][i]);
        return COLORS[theme][i];
    }

    /** تدرج الخلفية والبطاقات: 50% هو الأصلي، أقل أغمق وأكثر أفتح. */
    private int shade(int base) {
        String key = DARK[theme] ? "sh1" : "sh0";
        if (!prefs.contains(key)) return base;
        int v = pref(key);
        int end = v < 50 ? (DARK[theme] ? 0xff000000 : 0xffa9bfdc) : (DARK[theme] ? 0xff414a60 : 0xffffffff);
        return mix(base, end, Math.abs(v - 50) / 50f);
    }

    static int mix(int from, int to, float t) {
        int out = 0xff000000;
        for (int bit = 0; bit <= 16; bit += 8) {
            int x = (from >> bit) & 0xff, y = (to >> bit) & 0xff;
            out |= Math.round(x + (y - x) * t) << bit;
        }
        return out;
    }
    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    // مكان التمرير وآخر عنصر دخلت عليه لكل شاشة، حتى يرجعك الرجوع لنفس المكان
    private final java.util.Map<Runnable, Integer> places = new java.util.HashMap<>();
    private final java.util.Map<Runnable, String> marks = new java.util.HashMap<>();
    private Runnable shown;
    private String lit;
    String picked;

    void open(Runnable screen) {
        if (!stack.isEmpty() && shown == stack.get(stack.size() - 1) && scroller != null) {
            places.put(shown, scroller.getScrollY());
            marks.put(shown, picked);
        }
        picked = null;
        lastTitle = null;
        sel.clear();
        arrange.clear();
        stack.add(screen);
        shown = screen;
        screen.run();
    }

    void refresh() {
        if (stack.isEmpty()) return;
        shown = stack.get(stack.size() - 1);
        shown.run();
    }

    /** دخول مجلد: الشاشة الحالية تتذكر مجلدها حتى يرجعك السهم إله. */
    void dive(Runnable restore, Runnable next) {
        Runnable old = stack.get(stack.size() - 1);
        Runnable wrapped = () -> { restore.run(); old.run(); };
        stack.set(stack.size() - 1, wrapped);
        if (shown == old) shown = wrapped;
        open(next);
    }

    private void back() {
        places.remove(shown);
        marks.remove(shown);
        sel.clear();
        arrange.clear();
        stack.remove(stack.size() - 1);
        if (stack.size() == 1) tab = 0;
        lastTitle = null;
        refresh();
        Integer y = places.get(shown);
        if (y != null && y > 0) restore(scroller, y, 80);
    }

    /** القوائم تتحمل من الراوتر بالتدريج، فنحاول لحد ما يصير المكان متوفر. */
    private void restore(ScrollView s, int y, int tries) {
        s.postDelayed(() -> {
            if (s != scroller) return;
            s.scrollTo(0, y);
            if (s.getScrollY() < y && tries > 0) restore(s, y, tries - 1);
        }, 100);
    }

    /** إطار برتقالي على آخر شي دخلت عليه. */
    void highlight(View v, String key) {
        if (key == null || !key.equals(lit)) return;
        GradientDrawable d = new GradientDrawable();
        d.setStroke(dp(3), 0xffff9f1a);
        d.setCornerRadius(dp(22));
        v.setForeground(d);
    }

    void screen(String title, String subtitle) {
        gen++;
        // عند تحديث نفس الشاشة نبقى بنفس المكان
        int keep = scroller != null && title.equals(lastTitle) ? scroller.getScrollY() : 0;
        getWindow().setStatusBarColor(color(0));
        getWindow().setNavigationBarColor(color(0));
        if (android.os.Build.VERSION.SDK_INT >= 23) getWindow().getDecorView().setSystemUiVisibility(DARK[theme] ? 0 : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        if (DARK[theme]) page.setBackgroundColor(color(0));
        else page.setBackground(Ui.gradient(mix(color(0), 0xffffffff, 0.85f), color(0), 0));
        Ui.solid = !DARK[theme];
        ScrollView s = new ScrollView(this);
        scroller = s;
        if (keep > 0) s.post(() -> s.scrollTo(0, keep));
        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        body.setPadding(dp(16), dp(14), dp(16), dp(24));
        s.addView(body);
        lit = marks.get(shown);
        if (stack.size() > 1) {
            TextView arrow = new TextView(this);
            arrow.setText("➜  رجوع");
            arrow.setTextSize(17 * zoom());
            arrow.setTextColor(color(2));
            arrow.setGravity(android.view.Gravity.RIGHT);
            arrow.setPadding(dp(18), dp(10), dp(18), dp(10));
            arrow.setOnClickListener(v -> onBackPressed());
            page.addView(arrow, new LinearLayout.LayoutParams(-1, -2));
        }
        selectionBar(page);
        if (logged) nav.attach(page, s);
        else page.addView(s, new LinearLayout.LayoutParams(-1, 0, 1));
        undo.attach(page);
        setContentView(page);
        TextView head = text(title.replace("◈ ", ""), 24, color(3));
        head.setTypeface(android.graphics.Typeface.create("sans-serif-medium", 1));
        if (!subtitle.isEmpty()) text(subtitle, 13, color(4));
        LinearLayout here = body;
        boolean simple = prefs.getBoolean("simple", false);
        button(simple ? "👁 إظهار الشرح" : "🙈 إخفاء الشرح", color(4), () -> {
            prefs.edit().putBoolean("simple", !simple).apply();
            refresh();
        });
        if (title.contains("شبكتي")) {
            button("🩺 افحصلي شبكتي", color(2), () -> open(pro::check));
            button("📱 إجراءات على جهاز", color(2), () -> open(pro::devices));
            button("↩️ رجّعني مثل قبل", color(4), () -> open(plus::restore));
        }
        cards.screen = title;
        if (title.contains("شبكتي")) button("📐 ↺ إرجاع كل البطاقات لمكانها", color(4), cards::resetAll);
        if (title.contains("شبكتي")) button("⭐ أوامر سهلة بشرحها", color(2), () -> open(() -> Easy.show(this)));
        String about = Screens.guide(title);
        if (!about.isEmpty() && !title.startsWith("❓") && !title.startsWith("📘") && !title.startsWith("💡") && !title.startsWith("/")) card(about, color(3), null);
        if (!title.startsWith("❓")) button("❓ اشرحلي هاي الشاشة", color(4), () -> help.explain(title, here));
        // حركة دخول عند الانتقال لشاشة جديدة فقط
        if (!title.equals(lastTitle)) {
            body.setAlpha(0);
            body.setTranslationY(dp(24));
            body.animate().alpha(1).translationY(0).setDuration(220).start();
        }
        lastTitle = title;
    }

    private android.graphics.drawable.Drawable appLogo(int size) {
        android.graphics.drawable.Drawable d = getDrawable(R.drawable.app_icon);
        d.setBounds(0, 0, size, size);
        return d;
    }

    /** تبديل بين الوضع الداكن والفاتح، ويتذكر آخر ثيم لكل وضع. */
    void toggleTheme() {
        boolean dark = !DARK[theme];
        int now = theme, next = pref("last" + (dark ? 1 : 0));
        int to = next >= 0 && next < COLORS.length && DARK[next] == dark ? next : dark ? 0 : 2;
        undo.prefs(dark ? "الوضع الداكن" : "الوضع الفاتح", () -> prefs.edit().putString("last" + (DARK[now] ? 1 : 0), String.valueOf(now)).putString("t", String.valueOf(to)).apply());
        reloadTheme();
        refresh();
    }

    /** بعد أي تغيير أو تراجع بالثيم. */
    void reloadTheme() {
        int t = pref("t");
        theme = t >= 0 && t < COLORS.length ? t : 0;
        setTheme(DARK[theme] ? android.R.style.Theme_Material_NoActionBar : android.R.style.Theme_Material_Light_NoActionBar);
    }

    // ───── التحديد بالضغطة المطولة ─────
    /** شريط يظهر أعلى الشاشة ما دام هناك شيء محدد. */
    private void selectionBar(LinearLayout page) {
        selBar = new LinearLayout(this);
        selBar.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        String[] names = {"", "✖ إلغاء التحديد"};
        for (int i = 0; i < 2; i++) {
            TextView t = new TextView(this);
            t.setText(names[i]);
            t.setTextSize(14 * zoom());
            t.setTextColor(0xffffffff);
            t.setGravity(android.view.Gravity.CENTER);
            t.setPadding(dp(10), dp(10), dp(10), dp(10));
            t.setBackground(Ui.ripple(Ui.box(i == 0 ? 0xff1259d6 : 0xff64748b, 0, dp(14))));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, i == 0 ? 3 : 2);
            p.setMargins(dp(4), 0, dp(4), 0);
            selBar.addView(t, p);
            if (i == 0) { selCount = t; t.setOnClickListener(v -> markSelected()); }
            else t.setOnClickListener(v -> clearSelection());
        }
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(dp(12), dp(4), dp(12), dp(4));
        page.addView(selBar, p);
        selChanged();
    }

    void selChanged() {
        if (selBar == null) return;
        int n = sel.size() + arrange.count();
        selBar.setVisibility(n > 0 ? View.VISIBLE : View.GONE);
        selCount.setText("👑 تمييز المحدد (" + n + ")");
    }

    void clearSelection() {
        sel.clear();
        arrange.clear();
        refresh();
    }

    /** مربع التمييز لكل المحدد مرة واحدة. */
    void markSelected() {
        List<String> keys = new ArrayList<>(sel);
        for (String k : arrange.markKeys()) if (!keys.contains(k)) keys.add(k);
        if (keys.isEmpty()) Toast.makeText(this, "حدد عنصراً أولاً بضغطة مطولة", Toast.LENGTH_SHORT).show();
        else look.mark(keys);
    }

    /** إطار التحديد، أو إطار آخر شيء دخلت عليه. */
    private void outline(View v, String key) {
        if (sel.contains(key)) {
            GradientDrawable d = new GradientDrawable();
            d.setStroke(dp(3), color(2));
            d.setColor((color(2) & 0x00ffffff) | 0x22000000);
            d.setCornerRadius(dp(22));
            v.setForeground(d);
        } else {
            v.setForeground(null);
            highlight(v, key);
        }
    }

    /** ما دام هناك تحديد، اللمسة تضيف البطاقة للتحديد أو تخرجها منه بدل فتحها. */
    private boolean tapSelects(View v, String key) {
        if (sel.isEmpty()) return false;
        if (!sel.remove(key)) sel.add(key);
        outline(v, key);
        selChanged();
        return true;
    }

    /** ضغطة مطولة تحدد البطاقة، وإذا بقي الإصبع أطول يفتح مربع التمييز للمحدد. */
    private void selectable(View v, String key) {
        outline(v, key);
        v.setOnLongClickListener(x -> {
            sel.add(key);
            outline(v, key);
            selChanged();
            v.postDelayed(() -> {
                if (!v.isPressed() || !v.isAttachedToWindow() || !sel.contains(key)) return;
                v.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
                markSelected();
            }, Arrange.LONGER);
            return true;
        });
    }

    void sections() { winbox.sections(); }

    void settingsPage() {
        screen("الإعدادات", "ضبط التطبيق والراوتر");
        text("المظهر", 17, color(2));
        card((DARK[theme] ? "☀️ الوضع الفاتح" : "🌙 الوضع الداكن") + "\nتبديل مظهر التطبيق", color(3), () -> arrange.confirm("يتبدل مظهر التطبيق كله بين الداكن والفاتح.", this::toggleTheme));
        card("🎨 المظهر\nالثيمات والخط والإطار والتمييز", color(3), () -> open(look::screen));
        card("🧭 القائمة السفلية\nالإطار والألوان والمكان والترتيب", color(3), () -> open(nav::screen));
        text("الرئيسية والمؤشرات", 17, color(2));
        card("🧲 تخصيص الرئيسية\nحدد بضغطة مطولة ثم انقل وكبّر وصغّر وأخفِ", color(3), () -> open(this::home));
        card("🔲 ترتيب الرئيسية\nقائمة أو مربعات", color(3), () -> choose("ترتيب الرئيسية", "layout", "مربعات", "قائمة"));
        card("⏱ شكل المعالج والذاكرة\nدائري أو شريط أو عداد بإبرة", color(3), () -> choose("شكل العرض", "gauge", "دائري", "شريط", "عداد بإبرة"));
        text("الراوتر", 17, color(2));
        card("↩️ سجل التراجع\nإرجاع آخر الأوامر والتغييرات", color(3), () -> open(undo::screen));
        card("🧰 إعدادات سريعة\nأهم إعدادات الراوتر", color(3), () -> open(assistant::quick));
        card("💾 حفظ الإعدادات\nنسخة احتياطية من الراوتر", color(3), insights::backup);
        card("🔄 تحديث النظام\nفحص إصدار RouterOS", color(3), () -> open(() -> explorer.menu("system/package")));
        card("⛔ إعادة التشغيل\nتشغيل الراوتر من جديد", DANGER, () -> execute("/system reboot", false));
        text("التطبيق والأمان", 17, color(2));
        plus.lockCard();
        card("⚙️ بيانات التطبيق\nمسح السجل والمفاتيح", color(3), () -> open(assistant::settings));
        backup.card();
        button("خروج", DANGER, () -> { api.pass = ""; logged = false; stack.clear(); open(this::login); });
    }

    TextView text(String s, int size, int col) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size * zoom());
        t.setTextColor(col);
        t.setPadding(dp(4), dp(4), dp(4), dp(4));
        body.addView(t);
        return t;
    }

    GradientDrawable shape(int fill) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(14));
        return d;
    }

    TextView card(String s, int col, Runnable click) {
        TextView t = text(s, 15, col);
        boolean themed = col == color(2) || col == color(3) || col == color(4);
        Ui.decorate(t, s, themed ? color(3) : col, color(4), dp(40), click != null);
        if (click != null) t.post(() -> cards.apply(t));
        else if (prefs.getBoolean("simple", false) && (s.startsWith("💡") || s.startsWith("▶️") || s.startsWith("📖"))) t.setVisibility(View.GONE);
        t.setTextSize(14 * zoom());
        t.setElevation(0);
        // في الفاتح: بطاقات التنبيه بخلفية هادئة ولون أغمق حتى تنقرأ
        boolean alert = !DARK[theme] && (col == WARN || col == DANGER);
        int fill = alert ? (col == WARN ? 0xfffff1e3 : 0xffffeceb) : color(1);
        if (alert) Ui.decorate(t, s, col == WARN ? 0xffb45309 : 0xffc62828, color(4), dp(40), click != null);
        android.graphics.drawable.Drawable back = look.box(fill, Style.key(s), dp(22), alert ? col : 0);
        t.setBackground(click != null ? Ui.ripple(back) : back);
        LiveFrame.attach(this, t);
        int pad = dp(14) + look.spread();
        t.setPadding(pad, pad, pad, pad);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        int side = -look.spread() / 2, gap = look.spread() > 0 ? 0 : dp(5);
        p.setMargins(side, gap, side, gap);
        t.setLayoutParams(p);
        String key = Style.key(s);
        t.setOnClickListener(v -> { if (tapSelects(t, key)) return; if (click != null) { picked = key; click.run(); } });
        selectable(t, key);
        return t;
    }

    /** زر برمز يظهر كبطاقة، وبدون رمز يظهر زراً متدرجاً. */
    Button button(String s, int fill, Runnable r) {
        Button b = new Button(this);
        b.setAllCaps(false);
        b.setStateListAnimator(null);
        b.setTextSize(14 * zoom());
        boolean tile = Ui.split(s)[0] != null && fill != DANGER && fill != OK;
        if (tile) {
            Ui.decorate(b, s, color(3), color(4), dp(46), true);
            b.setBackground(Ui.ripple(look.box(color(1), Style.key(s), dp(18))));
            int pad = dp(12) + look.spread();
            b.setPadding(pad, pad, pad, pad);
        } else {
            b.setText(s);
            b.setTextSize(16 * zoom());
            boolean soft = fill == color(4);
            b.setTextColor(soft ? color(3) : 0xffffffff);
            b.setBackground(Ui.ripple(soft ? look.box(color(1), Style.key(s), dp(18))
                : fill == color(2) ? Ui.gradient(0xff2f8bff, 0xff1259d6, dp(18)) : Ui.box(fill, 0, dp(18))));
        }
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(5), 0, dp(5));
        b.setLayoutParams(p);
        // أزرار التنفيذ الملونة لا تدخل التحديد، حتى تبقى تعمل دائماً
        boolean pick = tile || fill == color(4);
        b.setOnClickListener(v -> { if (pick && tapSelects(b, Style.key(s))) return; picked = Style.key(s); r.run(); });
        if (pick) selectable(b, Style.key(s));
        else highlight(b, Style.key(s));
        body.addView(b);
        return b;
    }

    EditText field(String hint, String value) {
        EditText e = new EditText(this);
        e.setSingleLine(true);
        e.setHint(hint);
        e.setText(value);
        e.setTextColor(color(3));
        e.setHintTextColor(color(4));
        e.setTextSize(16 * zoom());
        e.setBackground(Ui.box(color(1), color(2) & 0x55ffffff, dp(14)));
        e.setPadding(dp(14), dp(14), dp(14), dp(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(5), 0, dp(5));
        e.setLayoutParams(lp);
        body.addView(e);
        return e;
    }

    void message(String title, String m) { message(title, m, title.equals("النتيجة")); }

    void message(String title, String m, boolean framed) {
        if (isFinishing()) return;
        android.app.AlertDialog box = new Sheet(this).setTitle(title).setMessage(m).setPositiveButton("تم", null)
            .setNeutralButton("نسخ", (d, w) -> copy(m)).show();
        if (framed) frameResult(box);
    }

    /** إطار عرض النتائج: السمك نسبة من 0 إلى 100، واللون يختاره المستخدم من المظهر. */
    private void frameResult(android.app.AlertDialog box) {
        android.util.TypedValue v = new android.util.TypedValue();
        box.getContext().getTheme().resolveAttribute(android.R.attr.colorBackgroundFloating, v, true);
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(v.resourceId != 0 ? box.getContext().getColor(v.resourceId) : v.data);
        g.setCornerRadius(dp(16));
        int percent = prefs.contains("rw") ? pref("rw") : 30;
        if (percent > 0) g.setStroke(Math.max(1, dp(12) * percent / 100), prefs.contains("rc") ? pref("rc") : 0xff3b82f6);
        box.getWindow().setBackgroundDrawable(new android.graphics.drawable.InsetDrawable(g, dp(12)));
    }

    void copy(String s) {
        ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("router", s));
        Toast.makeText(this, "تم النسخ", Toast.LENGTH_SHORT).show();
    }

    // ───── الاتصال ─────
    void request(String method, String path, String json, Done done) {
        int g = gen;
        Toast.makeText(this, "جارٍ التنفيذ...", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            try {
                String r = api.call(method, path, json);
                runOnUiThread(() -> {
                    if (g != gen) return;
                    try { done.run(r); } catch (Exception e) { message("خطأ", String.valueOf(e.getMessage())); }
                });
            } catch (Exception e) {
                runOnUiThread(() -> { if (g == gen) failed(method, path, json, done, String.valueOf(e.getMessage())); });
            }
        }).start();
    }

    interface Job { String run() throws Exception; }
    interface Fail { void on(String error); }

    void task(Job job, Done done) { task(job, done, error -> message("تعذر التنفيذ", error)); }

    /** ينفذ خارج خيط الواجهة، ويهمل النتيجة إذا غادر المستخدم الشاشة. */
    void task(Job job, Done done, Fail fail) {
        int g = gen;
        new Thread(() -> {
            try {
                String r = job.run();
                runOnUiThread(() -> {
                    if (g != gen) return;
                    try { done.run(r); } catch (Exception e) { message("خطأ", String.valueOf(e.getMessage())); }
                });
            } catch (Exception e) {
                runOnUiThread(() -> { if (g == gen && !isFinishing()) fail.on(String.valueOf(e.getMessage())); });
            }
        }).start();
    }

    String blockScript(String mac) {
        String tag = "app-block-" + mac;
        String add = "/ip firewall filter add chain=forward src-mac-address=" + mac + " action=drop comment=\"" + tag + "\"";
        return "/ip firewall filter remove [find where comment=\"" + tag + "\"]; :local r [/ip firewall filter find where dynamic=no]; :if ([:len $r] > 0) do={" + add + " place-before=($r->0)} else={" + add + "}; "
            + "/ipv6 firewall filter remove [find where comment=\"" + tag + "\"]; :local s [/ipv6 firewall filter find where dynamic=no]; :if ([:len $s] > 0) do={" + add.replace("/ip firewall", "/ipv6 firewall") + " place-before=($s->0)} else={" + add.replace("/ip firewall", "/ipv6 firewall") + "}; " + kick("[find where mac-address=" + mac + "]");
    }

    String kick(String leases) {
        return ":foreach l in=[/ip dhcp-server lease " + leases + "] do={:local a [/ip dhcp-server lease get $l address]; /ip firewall connection remove [find where src-address~(\"^\" . $a . \":\")]}";
    }

    void failed(String method, String path, String json, Done done, String error) {
        if (isFinishing()) return;
        if (api.https && api.seen != null) {
            String fp = api.seen;
            String warn = api.pin.isEmpty()
                ? "أول اتصال HTTPS بهذا الراوتر. تأكد أنك على شبكتك ثم وافق."
                : "⚠️ تغيّرت شهادة الراوتر! قد يكون أحد يتنصت. لا توافق إلا إذا غيّرت الشهادة بنفسك.";
            new Sheet(this).setTitle("شهادة الراوتر").setMessage(warn + "\n\nSHA-256:\n" + fp)
                .setNegativeButton("رفض", null)
                .setPositiveButton("أثق بها", (d, w) -> {
                    api.pin = fp;
                    prefs.edit().putString("pin:" + api.host, fp).apply();
                    request(method, path, json, done);
                }).show();
            return;
        }
        String hint;
        if (error.contains("HTTP 401")) hint = "اسم المستخدم أو كلمة المرور خطأ.";
        else if (error.contains("no such command") || error.contains("HTTP 404")) hint = "هذه الأداة غير متوفرة على جهازك أو إصدارك.";
        else if (error.startsWith("HTTP")) hint = "الراوتر رفض الطلب. راجع الرسالة.";
        else hint = "تأكد أنك على شبكة الراوتر وأن خدمة " + (api.https ? "www-ssl" : "www") + " مفعّلة.";
        message("تعذر التنفيذ", hint + "\n\n" + error);
    }

    /** نسخة احتياطية واحدة باسم فيه الوقت قبل أول تغيير في كل جلسة، فلا تُكتب فوق القديمة. */
    void change(String what, String method, String path, String json, Done done) {
        String note = backedUp ? "" : "\n\nستُحفظ نسخة احتياطية على الراوتر أولاً.";
        new Sheet(this).setTitle("تأكيد التغيير")
            .setMessage(what + note + "\n\n⚠️ تعطيل الواجهة أو القاعدة التي تتصل من خلالها يقطع اتصالك.")
            .setNegativeButton("إلغاء", null)
            .setPositiveButton("نفّذ", (d, w) -> {
                backedRequest(what, method, path, json, done);
            }).show();
    }

    /** لا ينفذ أي أمر قبل تحذير يشرح عمله. */
    void execute(String script, boolean readOnly) {
        boolean danger = script.matches("(?s).*\\b(remove|reboot|shutdown|reset|disable|upgrade|install)\\b.*");
        String why = Explorer.explain(script);
        if (why.isEmpty()) why = "أمر مكتوب يدوياً وليس له شرح جاهز. لا تنفذه إذا لا تعرف معناه.";
        String level = readOnly ? "🔍 قراءة فقط، لا يغير شيئاً."
            : danger ? "⛔ أمر خطر: قد يحذف أو يوقف شيئاً أو يقطع اتصالك."
            : "⚠️ هذا الأمر يغير إعدادات الراوتر.";
        if (!readOnly && !backedUp) level += "\nستُحفظ نسخة احتياطية على الراوتر أولاً.";
        new Sheet(this).setTitle(readOnly ? "قبل التنفيذ" : "تحذير")
            .setMessage(level + "\n\n💡 ماذا يعمل:\n" + why + "\n\nالأمر:\n" + script)
            .setNegativeButton("إلغاء", null)
            .setPositiveButton("نفّذ", (d, w) -> run(script, readOnly)).show();
    }

    private void run(String script, boolean readOnly) {
        assistant.remember(script);
        try {
            String json = new JSONObject().put("script", script).put("as-string", "true").toString();
            Done show = r -> {
                String out = r.startsWith("{") ? new JSONObject(r).optString("ret") : r;
                message("النتيجة", Results.explain(out));
            };
            if (readOnly) request("POST", "execute", json, show);
            else backedRequest(why(script), "POST", "execute", json, show);
        } catch (Exception e) {
            message("خطأ", String.valueOf(e.getMessage()));
        }
    }

    /** اسم الأمر كما يظهر بسجل التراجع. */
    private String why(String script) {
        String w = Explorer.explain(script).split("\n")[0].trim();
        return w.isEmpty() ? script : w;
    }

    /** ينفذ التغيير ويسجل ما تغير على الراوتر حتى يمكن التراجع عنه. */
    void tracked(String what, String method, String path, String json, Done done) {
        Undo.Plan p = undo.plan(method, path, json);
        if (p == null) { request(method, path, json, done); return; }
        task(() -> { undo.snapshot(p.menus, p.before); return ""; },
            x -> request(method, path, json, r -> { undo.finish(p, what); done.run(r); }),
            error -> request(method, path, json, done));
    }

    private void backedRequest(String what, String method, String path, String json, Done done) {
        if (backedUp) { tracked(what, method, path, json, done); return; }
        String key = "slot:" + api.host;
        int slot = pref(key) % 3 + 1;
        String name = "app-backup-" + slot;
        request("POST", "system/backup/save", "{\"name\":\"" + name + "\"}", x -> {
            backedUp = true;
            Backup.toPhone(this, name);
            prefs.edit().putString(key, String.valueOf(slot)).apply();
            tracked(what, method, path, json, done);
        });
    }

    // ───── الشاشات ─────
    void login() {
        logged = false;
        screen("تسجيل الدخول", "اتصل بالراوتر لإدارة شبكتك");
        android.widget.ImageView big = new android.widget.ImageView(this);
        big.setImageDrawable(appLogo(dp(96)));
        body.addView(big, 1, new LinearLayout.LayoutParams(-1, dp(120)));
        text("عنوان الراوتر", 15, color(3));
        EditText h = field("192.168.88.1", api.host);
        text("اسم المستخدم", 15, color(3));
        EditText u = field("اسم دخول المدير", api.user);
        text("كلمة السر", 15, color(3));
        EditText p = field("كلمة سر الراوتر", api.pass);
        p.setInputType(129);
        Eye.add(p);
        android.widget.CheckBox remember = new android.widget.CheckBox(this);
        remember.setText("احفظ كلمة المرور بالبصمة");
        remember.setTextColor(color(3));
        if (Vault.available()) body.addView(remember);
        Button[] mode = new Button[1];
        mode[0] = button(modeName(), color(4), () -> { api.https = !api.https; Ui.decorate(mode[0], modeName(), color(3), color(4), dp(46), true); });
        Button enter = button("الدخول وإدارة الراوتر", color(2), () -> {
            String host = h.getText().toString().trim();
            api.host = host;
            api.user = u.getText().toString().trim();
            api.pass = p.getText().toString();
            api.pin = prefs.getString("pin:" + host, "");
            if (host.isEmpty() || api.user.isEmpty() || api.pass.isEmpty()) { message("تنبيه", "املأ كل الحقول"); return; }
            prefs.edit().putString("h", host).putString("u", api.user).putString("s", api.https ? "1" : "0").apply();
            request("GET", "system/resource", null, r -> {
                logged = true;
                backedUp = false;
                undo.forgetRouter();
                tab = 0;
                keepRouter(api.host, api.user);
                stack.clear();
                open(this::home);
                if (remember.isChecked()) vault.save("router:" + api.user + "@" + api.host, api.pass);
            });
        });
        if (Vault.available()) button("👆 دخول بالبصمة", color(2), () -> {
            String n = "router:" + u.getText().toString().trim() + "@" + h.getText().toString().trim();
            if (!vault.has(n)) { message("تنبيه", "ادخل أول مرة بكلمة المرور وفعّل خيار الحفظ"); return; }
            vault.load(n, secret -> { p.setText(secret); enter.performClick(); });
        });
        savedRouters(h, u);
        backup.restoreCard();
        button("🗄 أدوات NAS بدون الراوتر", color(4), () -> open(nas::screen));
        button("🎓 دليل ودروس", color(4), () -> open(extras::lessons));
        button(DARK[theme] ? "☀️ الوضع الفاتح" : "🌙 الوضع الداكن", color(4), this::toggleTheme);
    }

    String modeName() {
        return api.https ? "🔒 HTTPS (مشفر)" : "🔓 HTTP (كلمة المرور غير مشفرة)";
    }

    void themes() {
        new Sheet(this).setTitle("اختر الثيم").setItems(THEME_NAMES, (d, w) -> {
            undo.prefs("الثيم: " + THEME_NAMES[w], () -> prefs.edit().putString("t", String.valueOf(w)).apply());
            reloadTheme();
            refresh();
        }).show();
    }

    private boolean homeShown;

    @Override
    protected void onNewIntent(android.content.Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (homeShown && intent.hasExtra("block")) open(this::home);
    }

    void home() {
        screen("شبكتي", "");
        arrange.reset();
        homeShown = true;
        String blockMac = getIntent().getStringExtra("block");
        if (blockMac != null) {
            getIntent().removeExtra("block");
            if (blockMac.matches("[0-9A-Fa-f:]{17}")) execute(blockScript(blockMac), false);
        }
        card("🔎 ابحث عن أي أداة أو أمر\nمثلاً: تنبيه، حجب، بطء", color(3), () -> open(this::search));
        card("🤖 المساعد الذكي\nاسأله: شلون أسوي...؟ وينطيك الخطوات", color(2), () -> open(guide::screen));
        TextView fresh = card("", WARN, null);
        fresh.setText("✅ ماكو أجهزة جديدة على الشبكة");
        TextView status = card("🛜 جارٍ قراءة حالة الراوتر...\n" + api.host, color(3), this::refresh);
        arrange.extra("حالة الراوتر", Style.key("🛜 جارٍ قراءة حالة الراوتر..."), status, 4, 2);
        boolean dark = DARK[theme];
        if (dark) {
            status.setBackground(Ui.ripple(Ui.gradient(0xff3b7bff, 0xff6d4aff, dp(26))));
            status.setTextColor(0xffffffff);
        }
        // اتجاه اليمين لليسار: المعالج يمين والذاكرة يسار
        LinearLayout gauges = new LinearLayout(this);
        gauges.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int style = pref("gauge");
        if (style == 1) gauges.setOrientation(LinearLayout.VERTICAL);
        gauges.setBackground(look.box(color(1), "العدادات", dp(26)));
        int edge = dp(8) + look.spread();
        gauges.setPadding(edge, edge, edge, edge);
        int accent = look.indicator(DARK[theme] ? 0xff29c5ff : color(2));
        Gauge cpuGauge = new Gauge(this, "المعالج", "CPU", accent, color(3), color(4));
        Gauge memGauge = new Gauge(this, "الذاكرة", "RAM", accent, color(3), color(4));
        cpuGauge.style = memGauge.style = style;
        cpuGauge.valueColor = memGauge.valueColor = look.percentColor(color(3));
        for (Gauge g : new Gauge[]{cpuGauge, memGauge})
            gauges.addView(g, style == 1 ? new LinearLayout.LayoutParams(-1, -2) : new LinearLayout.LayoutParams(0, -2, 1));
        gauges.setGravity(android.view.Gravity.CENTER);
        // كل ما في الرئيسية يدخل اللوحة: يُحدد بضغطة مطولة ثم يُنقل ويتغير حجمه
        arrange.extra("العدادات", "العدادات", gauges, 4, new int[]{6, 4, 5}[Math.max(0, Math.min(2, style))]);
        TextView uptime = card("🕒 مدة التشغيل: …", color(3), null);
        arrange.extra("مدة التشغيل", Style.key("🕒 مدة التشغيل: …"), uptime, 4, 2);
        String safeName = SafeMode.active() ? "🛟 الوضع الآمن مفعل — اضغط للحفظ أو التراجع" : "🛟 الوضع الآمن";
        arrange.extra("الوضع الآمن", Style.key(safeName), button(safeName, SafeMode.active() ? OK : color(2), () -> open(safe::screen)), 4, 2);
        String modeName = DARK[theme] ? "☀️ الوضع الفاتح" : "🌙 الوضع الداكن";
        arrange.extra("تبديل الوضع", Style.key(modeName), button(modeName, color(4), this::toggleTheme), 4, 2);
        arrange.extra("المظهر", "المظهر", button("🎨 المظهر", color(4), () -> open(look::screen)), 2, 2);
        arrange.extra("الإطار", "الإطار", button("✨ الإطار", color(4), look::nextMode), 2, 2);
        String fix = "🧯 مشاكل شائعة: بطء، واي فاي، لاك";
        arrange.extra("مشاكل شائعة", Style.key(fix), button(fix, color(4), () -> open(problems::screen)), 4, 2);
        insights.newDevices(fresh);
        request("GET", "system/resource", null, r -> {
            JSONObject o = new JSONObject(r);
            long total = o.optLong("total-memory"), free = o.optLong("free-memory");
            int cpu = o.optInt("cpu-load"), mem = total > 0 ? (int) (100 * (total - free) / total) : 0;
            Ui.decorate(status, "🟢 " + o.optString("board-name") + " • RouterOS " + o.optString("version")
                + "\nمتصل " + api.host, dark ? 0xffffffff : color(3), dark ? 0xddffffff : color(4), dp(40), false);
            cpuGauge.set(cpu);
            memGauge.set(mem);
            Ui.decorate(uptime, "🕒 مدة التشغيل: " + o.optString("uptime"), color(3), color(4), dp(32), false);
            liveGauges(gen, cpuGauge, memGauge, uptime);
        });
        // كل البطاقات العلوية تدخل لوحة الرئيسية حتى تتحرك ويتغير حجمها
        for (int i = body.getChildCount() - 1; i >= 0; i--) {
            View v = body.getChildAt(i);
            if (!(v instanceof TextView)) continue;
            String t = ((TextView) v).getText().toString();
            if (t.equals("شبكتي") || t.isEmpty()) continue;
            String k = v == fresh ? "c:fresh" : "c:" + t.split("\n")[0];
            arrange.extraFirst(k, k, v, 4, v == fresh || !v.hasOnClickListeners() ? 3 : 2);
        }
        arrange.show(homeLabels(), homeTargets());
        widgets.start();
    }

    /** يحدث المعالج والذاكرة كل 4 ثوان ما دامت الرئيسية ظاهرة. */
    private void liveGauges(int g, Gauge cpu, Gauge mem, TextView uptime) {
        cpu.postDelayed(() -> {
            if (g != gen || isFinishing() || isDestroyed()) return;
            if (getWindow().getDecorView().getWindowVisibility() != View.VISIBLE) { liveGauges(g, cpu, mem, uptime); return; }
            task(() -> api.call("GET", "system/resource", null), r -> {
                JSONObject o = new JSONObject(r);
                long total = o.optLong("total-memory"), free = o.optLong("free-memory");
                cpu.set(o.optInt("cpu-load"));
                mem.set(total > 0 ? (int) (100 * (total - free) / total) : 0);
                Ui.decorate(uptime, "🕒 مدة التشغيل: " + o.optString("uptime"), color(3), color(4), dp(32), false);
                liveGauges(g, cpu, mem, uptime);
            }, error -> liveGauges(g, cpu, mem, uptime));
        }, 4000);
    }

    /** زرّان متجاوران. */
    void tiles(String a, Runnable ra, String b, Runnable rb) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout root = body;
        root.addView(row);
        for (int i = 0; i < 2; i++) {
            Runnable run = i == 0 ? ra : rb;
            Button btn = new Button(this);
            btn.setText(i == 0 ? a : b);
            btn.setAllCaps(false);
            btn.setTextColor(color(3));
            btn.setTextSize(16 * zoom());
            String key = Style.key(i == 0 ? a : b);
            btn.setBackground(Ui.ripple(look.box(color(1), key, dp(14))));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1);
            btn.setMinHeight(dp(76));
            p.setMargins(dp(4), dp(4), dp(4), dp(4));
            btn.setLayoutParams(p);
            btn.setOnClickListener(v -> { if (tapSelects(btn, key)) return; picked = key; run.run(); });
            selectable(btn, key);
            row.addView(btn);
        }
    }

    int pref(String key) {
        try { return Integer.parseInt(prefs.getString(key, "0")); } catch (NumberFormatException e) { return 0; }
    }

    float zoom() { return look.fontPercent() / 100f; }

    String[] homeLabels() {
        return new String[]{"🌐 الإنترنت\nحالة الاتصال", "🚀 السرعة الآن\nعلى منفذ المزود", "👥 المتصلون\nعدد الأجهزة", "🌡 الحرارة\nحرارة الراوتر", "📱 الأجهزة\nكل المتصلين بالشبكة", "📊 مراقبة حية\nالسرعة والاستهلاك مباشرة", "👷 فحص الشبكة\nاكتشاف المشاكل والأعطال", "🩺 تشخيص الإنترنت\nليش الإنترنت ما يشتغل", "📶 الواي فاي السهل\nالاسم وكلمة السر", "⌨️ الطرفية\nكتابة الأوامر مباشرة", "📚 مكتبة الأوامر\nأوامر جاهزة بشرحها", "🔎 بحث\nالبحث عن أي إعداد", "⭐ المفضلة\nأدواتك الأكثر استعمالاً", "💾 أوامري\nالمحفوظة وآخر الأوامر", "📈 الاستهلاك\nاستهلاك الأجهزة", "🛡 الوصول من الخارج\nWireGuard", "🗄 NAS\nإدارة جهاز التخزين", "🎓 دليل\nشرح وتعليم", "🧰 أدوات إضافية\nجدولة واستهلاك واسترجاع"};
    }

    private Runnable[] homeTargets() {
        return new Runnable[]{assistant::diagnose, extras::traffic, extras::devices, () -> explorer.menu("system/health"), extras::devices, extras::traffic, extras::audit, assistant::diagnose, wifi::screen, this::terminal, explorer::library, this::search, extras::favorites, assistant::mine, insights::usage, vpn::screen, nas::screen, extras::lessons, plus::screen};
    }

    private void choose(String title, String key, String... names) {
        new Sheet(this).setTitle(title).setSingleChoiceItems(names, pref(key), (d, w) -> {
            d.dismiss();
            arrange.confirm(title + ": يتغير من «" + names[pref(key)] + "» إلى «" + names[w] + "».",
                () -> prefs.edit().putString(key, String.valueOf(w)).apply());
        }).show();
    }

    /** الراوترات المحفوظة (بدون كلمات المرور): ضغطة تملأ الحقول، وضغطة طويلة للتسمية أو الحذف. */
    private void savedRouters(EditText h, EditText u) {
        String all = prefs.getString("routers", "");
        if (all.isEmpty()) return;
        text("الراوترات المحفوظة (اضغط مطولاً للتسمية أو الحذف)", 15, color(3));
        for (String line : all.split("\n")) {
            String[] r = line.split("\t");
            if (r.length < 2) continue;
            String title = r.length > 2 ? r[2] : r[0];
            card("🛜 " + title + "\n" + r[0] + " — " + r[1], color(3), () -> { h.setText(r[0]); u.setText(r[1]); })
                .setOnLongClickListener(v -> { editRouter(line); return true; });
        }
    }

    private void editRouter(String line) {
        String[] r = line.split("\t");
        EditText name = new EditText(this);
        name.setHint("اسم الراوتر، مثل البيت");
        if (r.length > 2) name.setText(r[2]);
        new Sheet(this).setTitle(r[0]).setView(name)
            .setPositiveButton("حفظ الاسم", (d, w) -> {
                String n = name.getText().toString().replaceAll("[\t\n]", " ").trim();
                replaceRouter(line, r[0] + "\t" + r[1] + (n.isEmpty() ? "" : "\t" + n));
            })
            .setNeutralButton("حذف", (d, w) -> {
                prefs.edit().remove("v:router:" + r[1] + "@" + r[0]).apply();
                replaceRouter(line, "");
            })
            .setNegativeButton("إلغاء", null).show();
    }

    private void replaceRouter(String old, String now) {
        StringBuilder s = new StringBuilder();
        for (String line : prefs.getString("routers", "").split("\n")) {
            String x = line.equals(old) ? now : line;
            if (!x.isEmpty()) s.append(s.length() == 0 ? "" : "\n").append(x);
        }
        prefs.edit().putString("routers", s.toString()).apply();
        refresh();
    }

    private void keepRouter(String host, String user) {
        String first = host + "\t" + user;
        StringBuilder rest = new StringBuilder();
        int n = 1;
        for (String line : prefs.getString("routers", "").split("\n")) {
            String[] r = line.split("\t");
            if (r.length > 2 && r[0].equals(host)) first += "\t" + r[2];
            if (!line.isEmpty() && !r[0].equals(host) && n++ < 8) rest.append('\n').append(line);
        }
        prefs.edit().putString("routers", first + rest).apply();
    }

    String bar(int percent) {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < 10; i++) s.append(i < (percent + 5) / 10 ? '▰' : '▱');
        return s.append(' ').append(percent).append('%').toString();
    }

    void group(ToolsHelper.Group g) {
        screen(g.icon + " " + g.name, g.desc);
        for (ToolsHelper.Tool t : g.tools) card(t.name + "\n" + t.desc, color(3), () -> open(() -> tool(t)));
    }

    void search() { smart.screen(); }

    interface Typed { void on(String s); }

    void watch(EditText e, Typed t) {
        e.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { }
            public void afterTextChanged(Editable s) { t.on(s.toString().trim().toLowerCase(Locale.ROOT)); }
        });
    }

    void tool(ToolsHelper.Tool t) {
        screen(t.name, t.desc);
        if (!t.path.isEmpty()) card(Sections.guide(t.path), color(3), null);
        button(extras.isFavorite(t) ? "★ إزالة من المفضلة" : "☆ إضافة للمفضلة", color(4), () -> extras.toggle(t));
        if (t.cmds.length > 0) {
            text("أوامر جاهزة", 18, color(3));
            for (ToolsHelper.Cmd c : t.cmds)
                card((c.readOnly ? "🔍 " : "⚡ ") + c.title, color(2), () -> open(() -> command(c)));
        }
        if (t.path.isEmpty()) return;
        button("🔄 تحديث", color(2), this::refresh);
        if (!Forms.readOnly(t.path)) button("➕ إضافة عنصر", color(4), () -> editor(t, null, false));
        text("الإعدادات الحالية", 18, color(3));
        EditText filter = field("تصفية النتائج...", "");
        LinearLayout root = body, list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        root.addView(list);
        request("GET", t.path, null, r -> {
            boolean single = r.trim().startsWith("{");
            JSONArray a = single ? new JSONArray().put(new JSONObject(r)) : new JSONArray(r);
            watch(filter, key -> items(t, a, single, list, root, key));
            items(t, a, single, list, root, "");
        });
    }

    void items(ToolsHelper.Tool t, JSONArray a, boolean single, LinearLayout list, LinearLayout root, String key) {
        list.removeAllViews();
        body = list;
        boolean log = t.path.equals("log");
        int shown = 0, found = 0;
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(log ? a.length() - 1 - i : i);
            if (o == null) continue;
            String summary = describe(o, 9);
            if (!key.isEmpty() && !describe(o, 1000).toLowerCase(Locale.ROOT).contains(key)) continue;
            found++;
            if (shown >= 100) continue;
            shown++;
            int col = o.optString("disabled").equals("true") ? color(4) : color(3);
            card(summary, col, () -> actions(t, o, single));
        }
        if (found == 0) card("لا توجد عناصر", color(4), null);
        else if (found > shown) text("معروض " + shown + " من " + found + ". استعمل التصفية.", 13, color(4));
        body = root;
    }

    boolean secret(String k) {
        return k.contains("password") || k.contains("passphrase") || k.contains("secret") || k.contains("private-key") || k.contains("preshared-key");
    }

    String label(String k) {
        for (String[] l : LABELS) if (l[0].equals(k)) return l[1];
        return k;
    }

    /** الحقول المهمة أولاً بترتيب LABELS. */
    List<String> ordered(JSONObject o) {
        List<String> keys = new ArrayList<>();
        for (String[] l : LABELS) if (o.has(l[0])) keys.add(l[0]);
        for (Iterator<String> it = o.keys(); it.hasNext(); ) {
            String k = it.next();
            if (!keys.contains(k) && !k.equals(".id")) keys.add(k);
        }
        return keys;
    }

    String describe(JSONObject o, int limit) {
        List<String> keys = ordered(o);
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < Math.min(keys.size(), limit); i++) {
            String k = keys.get(i), v = o.optString(k);
            if (v.equals("true")) v = "نعم";
            else if (v.equals("false")) v = "لا";
            if (secret(k) && !v.isEmpty()) v = "••••••";
            if (i > 0) s.append('\n');
            s.append(label(k)).append(": ").append(v);
        }
        return s.toString();
    }

    void actions(ToolsHelper.Tool t, JSONObject o, boolean single) {
        String id = o.optString(".id"), path = t.path, mac = o.optString("mac-address");
        List<String> names = new ArrayList<>();
        names.add("📄 كل التفاصيل");
        if (single || !id.isEmpty()) names.add("✏️ تعديل");
        if (!single && !id.isEmpty()) {
            if (o.has("disabled")) names.add(o.optString("disabled").equals("true") ? "✅ تفعيل" : "⏸ تعطيل");
            if (path.equals("ip/dhcp-server/lease")) {
                if (mac.matches("[0-9A-Fa-f:]{17}")) { names.add("⛔ حجب الإنترنت"); names.add("🔓 رفع الحجب"); }
                names.add("📌 تثبيت العنوان");
            }
            names.add("🗑 حذف");
        }
        new Sheet(this).setItems(names.toArray(new String[0]), (d, w) -> {
            String n = names.get(w);
            Done ok = r -> { Toast.makeText(this, "تم ✅", Toast.LENGTH_SHORT).show(); refresh(); };
            String item = path + "/" + id, tag = "app-block-" + mac;
            String unblock = "/ip firewall filter remove [find where comment=\"" + tag + "\"]; /ipv6 firewall filter remove [find where comment=\"" + tag + "\"]";
            if (n.startsWith("📄")) message(t.name, describe(o, 1000));
            else if (n.startsWith("✏️")) editor(t, o, single);
            else if (n.startsWith("✅") || n.startsWith("⏸"))
                change(n, "PATCH", item, "{\"disabled\":\"" + n.startsWith("⏸") + "\"}", ok);
            else if (n.startsWith("⛔")) {
                execute(blockScript(mac), false);
            } else if (n.startsWith("🔓")) execute(unblock, false);
            else if (n.startsWith("📌")) change(n, "POST", path + "/make-static", "{\".id\":\"" + id + "\"}", ok);
            else change("حذف هذا العنصر:\n" + describe(o, 4), "DELETE", item, null, ok);
        }).show();
    }

    /** الخصائص ذات القيم المعروفة تُختار من قائمة بدل الكتابة. */
    void choices(EditText e, String key) {
        String v = e.getText().toString();
        String[] values, names;
        if (v.equals("true") || v.equals("false")) {
            values = new String[]{"true", "false"};
            names = new String[]{"نعم", "لا"};
        } else if (key.equals("protocol")) {
            values = new String[]{"tcp", "udp", "icmp"};
            names = new String[]{"TCP", "UDP", "ICMP (ping)"};
        } else if (key.equals("chain") && (v.equals("input") || v.equals("forward") || v.equals("output"))) {
            values = new String[]{"input", "forward", "output"};
            names = new String[]{"الداخل للراوتر", "المار عبر الراوتر", "الخارج من الراوتر"};
        } else return;
        e.setFocusable(false);
        e.setOnClickListener(x -> new Sheet(this).setTitle(label(key))
            .setItems(names, (d, w) -> e.setText(values[w])).show());
    }

    /** تعديل عنصر موجود أو إضافة جديد (o == null). يُرسل فقط ما تغيّر. */
    void editor(ToolsHelper.Tool t, JSONObject o, boolean single) {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(8), dp(20), dp(8));
        List<String> keys = new ArrayList<>();
        List<EditText> fields = new ArrayList<>();
        EditText free = new EditText(this);
        if (o != null) for (String k : ordered(o)) {
            TextView name = new TextView(this);
            name.setText(label(k) + "  (" + k + ")");
            form.addView(name);
            EditText e = new EditText(this);
            e.setText(o.optString(k));
            if (secret(k)) { e.setInputType(129); Eye.add(e); }
            choices(e, k);
            form.addView(e);
            keys.add(k);
            fields.add(e);
        }
        TextView help = new TextView(this);
        help.setText(o == null ? Forms.example(t.path) : "خصائص إضافية (سطر لكل key=value):");
        form.addView(help);
        free.setMinLines(o == null ? 5 : 2);
        free.setTextDirection(View.TEXT_DIRECTION_LTR);
        form.addView(free);
        ScrollView s = new ScrollView(this);
        s.addView(form);
        new Sheet(this).setTitle(o == null ? "إضافة: " + t.name : "تعديل: " + t.name).setView(s)
            .setNegativeButton("إلغاء", null)
            .setPositiveButton("متابعة", (d, w) -> {
                try {
                    JSONObject j = new JSONObject();
                    for (int i = 0; i < keys.size(); i++) {
                        String v = fields.get(i).getText().toString();
                        if (!v.equals(o.optString(keys.get(i)))) j.put(keys.get(i), v);
                    }
                    for (String line : free.getText().toString().split("\n")) {
                        int eq = line.indexOf('=');
                        if (eq > 0) j.put(line.substring(0, eq).trim(), line.substring(eq + 1).trim());
                    }
                    if (j.length() == 0) return;
                    List<String> summary = new ArrayList<>();
                    for (Iterator<String> it = j.keys(); it.hasNext(); ) {
                        String k = it.next();
                        summary.add(k + "=" + (secret(k) ? "••••••" : j.optString(k)));
                    }
                    String method = "PUT", path = t.path;
                    if (o != null && single) { method = "POST"; path = t.path + "/set"; }
                    else if (o != null) { method = "PATCH"; path = t.path + "/" + o.optString(".id"); }
                    change(String.join("\n", summary), method, path, j.toString(), r -> refresh());
                } catch (Exception e) {
                    message("خطأ", String.valueOf(e.getMessage()));
                }
            }).show();
    }

    /** أمر جاهز: نملأ الخانات {..} ثم نعرض الأمر النهائي. */
    void command(ToolsHelper.Cmd c) {
        screen(c.title, c.readOnly ? "أمر فحص، لا يغيّر الإعدادات." : "هذا الأمر يغيّر إعدادات الراوتر.");
        String why = Explorer.explain(c.script);
        if (!why.isEmpty()) card("💡 الشرح:\n" + why, color(3), null);
        card("▶️ التشغيل: املأ الخانات، اضغط «تنفيذ» واقرأ التحذير.\n⏹ الإيقاف: " + (c.readOnly ? "أمر فحص، ما يغير شي."
            : Explain.reverse(c.script) != null ? "نفذ: " + Explain.reverse(c.script) : Explain.offText(c.script)), color(3), null);
        List<String> names = new ArrayList<>();
        List<EditText> fields = new ArrayList<>();
        // الخانة تبدأ بحرف عربي أو لاتيني كبير، فلا تختلط بأقواس سكربت RouterOS
        Pattern hole = Pattern.compile("\\{([\\u0600-\\u06FFA-Z][^\\{\\}]*)\\}");
        Matcher m = hole.matcher(c.script);
        while (m.find()) if (!names.contains(m.group(1))) {
            names.add(m.group(1));
            fields.add(field(m.group(1), ""));
            card("✍️ شنو أكتب بخانة «" + m.group(1) + "»: " + Writer.hole(m.group(1)), color(4), null);
        }
        text("الكود", 16, color(4));
        card(c.script, color(3), null).setTextDirection(View.TEXT_DIRECTION_LTR);
        button("📋 نسخ القالب", color(4), () -> copy(c.script));
        // يملأ الخانات ويتأكد منها، ثم يسلم الأمر النهائي
        Typed[] next = new Typed[1];
        Runnable fill = () -> {
            String script = c.script;
            for (int i = 0; i < names.size(); i++) {
                String v = fields.get(i).getText().toString().trim(), slot = "{" + names.get(i) + "}";
                boolean quoted = c.script.contains("\"" + slot + "\"");
                if (v.isEmpty() || v.matches("(?s).*[\"\\\\$\\[\\];\\{\\}\\r\\n].*") || (!quoted && v.matches(".*\\s.*"))) {
                    message("خطأ", "تأكد من خانة: " + names.get(i) + "\nممنوع الفراغ أو تركها خالية أو الرموز \" \\ $ [ ] ; { }");
                    return;
                }
                script = script.replace(slot, v);
            }
            next[0].on(script);
        };
        button("💾 حفظ في أوامري", color(4), () -> { next[0] = s -> assistant.save(c.title, s); fill.run(); });
        button(c.readOnly ? "🔍 تنفيذ" : "⚡ تنفيذ", color(2), () -> { next[0] = s -> execute(s, c.readOnly); fill.run(); });
    }

    void terminal() {
        screen("⌨️ الطرفية", "أي أمر RouterOS. لا تلصق أمراً لا تفهمه.");
        EditText c = field("/ip address print", "");
        c.setTextDirection(View.TEXT_DIRECTION_LTR);
        button("تنفيذ", color(2), () -> {
            String s = c.getText().toString().trim();
            if (!s.isEmpty()) execute(s, s.matches("(?!.*\\b(add|set|remove|disable|enable|reset|reboot|shutdown|move|import|run)\\b)(/[a-z0-9/ \\-]+ print( detail)?|/ping [A-Za-z0-9.:\\-]+ count=[0-9]+)"));
        });
    }
}
