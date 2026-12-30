package iq.home.commander;

import android.widget.EditText;
import java.util.*;

/** أفكار جاهزة: سيناريوهات مرتبة، وفوقها فكرة لكل أداة وأمر بالتطبيق. */
final class Ideas {
    private final MainActivity a;
    private final Coach coach;
    private String group = "", search = "";
    private String[] plan;
    private int page;
    Ideas(MainActivity a, Coach coach) { this.a = a; this.coach = coach; }

    // الهدف | الخطوات بالترتيب (أسماء أدوات أو أوامر)
    private static final String[] PLANS = {
        "النت مقطوع، وين العطل؟|تشخيص الإنترنت;هل الراوتر يصل للمزود;البوابة والمسارات;أحداث PPPoE;ترجمة اسم موقع",
        "النت بطيء|مراقبة الإنترنت حياً;أعلى العمليات استهلاكاً;استهلاك التحديدات;هل FastTrack مفعل;ضياع الحزم",
        "النت يقطع ويرجع|انقطاعات المنافذ;أخطاء الكيبل;فحص منفذ الكيبل;تحذيرات السجل;ضياع الحزم",
        "اللعبة بيها لاك|Ping سريع متكرر;تتبع Google;مراقبة الإنترنت حياً;Ping بحزمة كبيرة;فحص حجم الحزمة",
        "مواقع ما تفتح|ترجمة اسم موقع;ذاكرة DNS;السجلات اليدوية;فحص حجم الحزمة;تتبع موقع",
        "الواي فاي ضعيف|فحص الشبكات المجاورة;قنوات البث المستعملة;مسح ضغط القنوات;إعدادات الشبكات بالتفصيل",
        "جهاز ما يتصل بالواي فاي|تاريخ السجل للواي فاي;قائمة الوصول;ملفات الحماية;آخر أحداث DHCP",
        "جهاز ما ياخذ عنوان|إعدادات موزع العناوين;مدى العناوين;العناوين المستعملة;التنبيهات من DHCP;تعارض العناوين",
        "منو على شبكتي؟|الأجهزة;عدد المتصلين بالواي فاي;عدد الأجهزة;اكتشاف الجيران;جدول MAC",
        "وين هذا الجهاز؟|البحث عن جهاز بالعنوان;المنفذ الذي عليه الجهاز;فحص جهاز داخلي;استهلاك جهاز محدد",
        "أشك الراوتر مخترق|محاولات دخول فاشلة;من متصل بالإدارة;كل المستخدمين;هل توجد سكربتات غريبة;المجدول بالتفصيل;هل البروكسي مفعل;هل SOCKS مفعل;تغييرات الإعدادات",
        "أأمّن الراوتر|الخدمات المفتوحة;مجموعات الصلاحيات;مفاتيح SSH المضافة;إعداد MAC-Winbox;قواعد NAT;حماية IPv6",
        "المعالج عالي|حمل كل نواة;ضغط المعالج الكلي;أعلى العمليات استهلاكاً;إعدادات تتبع الاتصالات;السكربتات العاملة الآن",
        "فحص أسبوعي للراوتر|مدة التشغيل والإصدار;المساحة الفارغة;الأحداث الحرجة;حزم النظام;النسخ والملفات",
        "قبل تحديث الراوتر|المساحة الفارغة;حزم النظام;إصدار الإقلاع;عرض ملفات النسخ;أدوات إضافية",
        "الـ VPN ما يشتغل|واجهات WireGuard;آخر اتصال للأجهزة;أحداث WireGuard;عنوانك العام;اتصالات VPN الحالية",
        "فتح منفذ ما يشتغل|قواعد NAT بالتفصيل;عداد قواعد NAT;عنوانك العام;فحص جهاز داخلي",
        "أرتب شبكة الضيوف|الواي فاي السهل;واجهات الضيوف;الأجهزة",
        "أفحص IPv6|عناوين IPv6;طلب البادئة من المزود;مسارات IPv6;هل IPv6 يصل للإنترنت;حماية IPv6",
        "مشكلة كيبل أو منفذ|سرعة وربط منفذ;إحصائيات المنافذ;أخطاء الكيبل;فحص منفذ الكيبل;منافذ الجسر وحالتها",
        "الوقت غلط|الوقت والتاريخ;فحص وقت NTP",
        "أتعلم لغة الأوامر|طباعة نص;اسم الراوتر;قراءة قيمة واحدة;عرض أعمدة محددة;تصفية بشرط;الطرفية",
        "مراقبة وتنبيهات|تنبيهات الراوتر;مراقبة الأجهزة Netwatch;إعداد البريد;رسم الاستهلاك"};

    void screen() {
        a.screen("💡 أفكار جاهزة", "اختر مشكلة أو هدف، أو دور");
        EditText q = a.field("مثلاً: DNS أو واي فاي", search);
        a.button("🔎 دور", a.color(2), () -> { search = q.getText().toString().trim(); a.refresh(); });
        if (!search.isEmpty()) for (SmartSearch.Item i : coach.find(search)) coach.card(i);
        a.text("مشاكل وأهداف", 18, a.color(3));
        for (String e : PLANS) {
            String[] p = e.split("\\|");
            a.card("🎯 " + p[0], a.color(3), () -> { plan = p; a.open(this::plan); });
        }
        a.text("فكرة لكل أداة وأمر", 18, a.color(3));
        for (Map.Entry<String, List<SmartSearch.Item>> g : groups().entrySet())
            a.card(g.getKey() + " (" + g.getValue().size() + ")", a.color(2), () -> { group = g.getKey(); page = 0; a.open(this::list); });
    }

    private void plan() {
        a.screen("🎯 " + plan[0], "نفذ بالترتيب، ووقف إذا انحلت");
        List<SmartSearch.Item> all = a.smart.build();
        int n = 1;
        for (String name : plan[1].split(";")) {
            SmartSearch.Item best = null;
            for (SmartSearch.Item i : all) {
                if (i.title.endsWith(name)) { best = i; break; }
                if (best == null && i.title.contains(name)) best = i;
            }
            if (best == null) continue;
            a.text("الخطوة " + n++, 16, a.color(3));
            coach.card(best);
        }
    }

    /** كل عنصر بالتطبيق يدخل بقسم واحد. */
    private Map<String, List<SmartSearch.Item>> groups() {
        Map<String, String> pack = new HashMap<>();
        String cat = "";
        for (String e : Pack.ALL) {
            if (e.startsWith("#")) cat = e.substring(1);
            else pack.put(e.split("\\|")[1], cat);
        }
        Map<String, List<SmartSearch.Item>> m = new LinkedHashMap<>();
        for (SmartSearch.Item i : a.smart.build()) {
            String k = i.kind == 1 ? "🧰 أدوات التطبيق" : i.kind == 2 ? "⚙️ أقسام الإعدادات" : pack.get(i.found.cmd.title);
            if (k == null) k = i.found.cmd.readOnly ? "🔍 أوامر فحص إضافية" : "⚡ أوامر تغيير إضافية";
            m.computeIfAbsent(k, x -> new ArrayList<>()).add(i);
        }
        return m;
    }

    private void list() {
        List<SmartSearch.Item> l = groups().get(group);
        a.screen(group, "صفحة " + (page + 1) + " من " + ((l.size() + 29) / 30));
        for (SmartSearch.Item i : l.subList(page * 30, Math.min(page * 30 + 30, l.size()))) {
            if (i.found != null) a.text("💭 " + (i.found.why.isEmpty() ? "أريد: " + i.found.cmd.title : "إذا تريد: " + i.found.why), 13, a.color(4));
            coach.card(i);
        }
        if (page * 30 + 30 < l.size()) a.button("التالي", a.color(2), () -> { page++; a.refresh(); });
        if (page > 0) a.button("السابق", a.color(4), () -> { page--; a.refresh(); });
    }
}
