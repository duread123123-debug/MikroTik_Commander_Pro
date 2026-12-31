package iq.home.commander;

/** شرح كل نوع أمر: شنو يصير، شنو فائدته، ومثال كامل جاهز للقسم نفسه. */
final class Verbs {
    // الأمر|إذا نفذته|فائدته|اللي يجي بعده ({i} = اسم العنصر، ! = ما يشتغل من التطبيق)
    private static final String[] ALL = {
        "print|يعرض القائمة، وما يغير شي|تعرف الأسماء والإعدادات الحالية|", "add|يضيف عنصر جديد|تسوي إعداد جديد|name=test1",
        "set|يغير إعداد بعنصر موجود|تعدل بدون ما تحذف|{i} comment=mine1", "remove|يحذف العنصر، وما يرجع|تنظف شي ما تحتاجه|{i}",
        "enable|يشغل عنصر مطفي|ترجع شي وقفته|{i}", "disable|يطفي العنصر ويبقى محفوظ|توقف شي مؤقتاً. انتبه: لا تطفي اللي متصل منه|{i}",
        "blink|ضوء المنفذ يرمش، وما يتغير أي إعداد|تعرف أي كيبل بأي منفذ|{i} duration=10s", "comment|يكتب ملاحظة على العنصر|تتذكر شنو هو|{i} comment=mine1",
        "export|يطلع الإعدادات كنص|تحتفظ بيها أو تقارن|", "find|يدور على عنصر ويرجع رقمه، وما يغير شي|يستعمل داخل أوامر ثانية|where name={i}",
        "get|يقرا قيمة وحدة|تعرف قيمة معينة بس|{i} name", "move|يغير ترتيب القواعد|الترتيب يحدد أي قاعدة تشتغل أول|0 destination=1",
        "monitor|يعرض الحالة هسه، وما يغير شي|تشوف السرعة والإشارة|{i} once", "monitor-traffic|يقيس السرعة هسه|تعرف كم يمر من المنفذ|{i} once",
        "reset-counters|يصفر عدادات الحزم والبيانات|تبدي تحسب من جديد|{i}", "reset-traffic-stats|يصفر عداد البيانات للمنفذ|تقيس الصرف من هسه|{i}",
        "make-static|يثبت العنوان للجهاز|ما يتغير عنوانه بعد|{i}", "release|يترك العنوان الحالي|الخطوة الأولى لطلب عنوان جديد. ممكن يقطع النت|{i}",
        "renew|يطلب تجديد العنوان|تحل مشاكل عنوان المزود|{i}", "run|ينفذ السكربت هسه|تجربه بدون انتظار|{i}",
        "scan|يدور على شبكات الواي فاي المجاورة. ممكن يقطع المتصلين لحظات|تختار قناة أقل زحمة|{i} duration=5s",
        "unset|يمسح قيمة خاصية|ترجعها للوضع الافتراضي|{i} comment", "edit|يفتح محرر نصوص بالطرفية|استعمل set بداله|!"};

    private static final String[] ITEMS = {"interface/wifi=wifi1", "interface/ethernet=ether2", "interface=ether2", "ip/dhcp-client=0", "ip/service=telnet", "system/script=hello"};

    static String[] of(String verb) {
        for (String e : ALL) {
            String[] p = e.split("\\|", -1);
            if (p[0].equals(verb)) return p;
        }
        return null;
    }

    static String example(String path, String verb) {
        String base = "/" + path.replace('/', ' ') + (path.isEmpty() ? "" : " ") + verb, item = "0";
        String[] p = of(verb);
        if (p == null || p[3].equals("!")) return base;
        for (String e : ITEMS)
            if (e.startsWith(path + "=")) { item = e.substring(path.length() + 1); break; }
        return (base + " " + p[3].replace("{i}", item)).trim();
    }
}
