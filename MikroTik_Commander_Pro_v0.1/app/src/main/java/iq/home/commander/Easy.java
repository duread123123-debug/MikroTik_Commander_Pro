package iq.home.commander;

/** أوامر جاهزة بشرحها داخل البطاقة نفسها. */
final class Easy {
    // العنوان|إذا نفذته|فائدته|الأمر|r للقراءة، w يغير. "#" = عنوان قسم
    private static final String[] ALL = {
        "#🌐 الإنترنت",
        "هل النت شغال؟|يرسل 4 رسائل لكوكل|إذا رجعت كلها فالنت سليم|/ping 8.8.8.8 count=4|r",
        "هل المواقع تترجم؟|يدور عنوان google.com|إذا فشل فالمشكلة بالـ DNS|/ping google.com count=4|r",
        "عنوان من المزود|يعرض العنوان اللي ماخذه الراوتر|تعرف إذا الخط واصل|/ip dhcp-client print|r",
        "مسح ذاكرة DNS|ينسى العناوين المحفوظة|يحل موقع ما يفتح. آمن|/ip dns cache flush|w",
        "#📱 الأجهزة والواي فاي",
        "منو على الواي فاي؟|يعرض المتصلين وقوة إشارتهم|تكشف الغرباء|/interface wifi registration-table print|r",
        "كل الأجهزة وعناوينها|يعرض من أخذ عنوان|تعرف اسم وMAC كل جهاز|/ip dhcp-server lease print|r",
        "شبكات الواي فاي عندي|يعرض الشبكات وحالتها|تعرف أساميها|/interface wifi print|r",
        "#🛡 الحماية",
        "منو داخل على الراوتر؟|يعرض المسجلين دخول هسه|إذا أكو غريب فغير الرمز|/user active print|r",
        "محاولات الدخول والأخطاء|يعرض السجل|تشوف محاولات login failure|/log print|r",
        "إطفاء Telnet و FTP|يسد بابين قديمين غير مشفرين|حماية أقوى، وما يأثر على التطبيق|/ip service disable telnet,ftp|w",
        "إطفاء UPnP|يمنع البرامج تفتح بورتات وحدها|يقلل الاختراق، وممكن لعبة تتأثر|/ip upnp set enabled=no|w",
        "تغيير رمز مستخدم|يبدل كلمة السر، وبعدها ادخل بالجديدة|أهم خطوة حماية|/user set [find name={اسم المستخدم}] password=\"{رمز جديد}\"|w",
        "#🧰 الصيانة",
        "صحة الراوتر|يعرض المعالج والذاكرة والإصدار|تعرف إذا تعبان|/system resource print|r",
        "وقت العراق|يضبط المنطقة الزمنية|المجدول والسجل يصيرون بالوقت الصح|/system clock set time-zone-name=Asia/Baghdad|w",
        "نسخة احتياطية|يحفظ ملف بكل الإعدادات|ترجعها إذا خربت شي|/system backup save name={اسم النسخة}|w",
        "فحص التحديثات|يسأل إذا أكو إصدار أحدث، وما يثبته|تعرف حالتك|/system package update check-for-updates|r",
        "أي منفذ هذا؟|ضوء المنفذ يرمش 10 ثواني|تعرف مكان الكيبل|/interface ethernet blink ether2 duration=10s|r",
        "إعادة تشغيل|النت يوقف دقيقة أو دقيقتين|يحل التعليق|/system reboot|w"};

    static void show(MainActivity a) {
        a.screen("⭐ أوامر سهلة", "اقرأ البطاقة، واضغطها. بعدها تأكيد قبل أي تغيير");
        for (String e : ALL) {
            if (e.startsWith("#")) { a.text(e.substring(1), 18, a.color(3)); continue; }
            String[] p = e.split("\\|");
            boolean read = p[4].equals("r");
            a.card((read ? "🔍 " : "⚡ ") + p[0] + "\nإذا نفذته: " + p[1] + "\nالفائدة: " + p[2], a.color(read ? 2 : 3),
                () -> a.open(() -> a.command(new ToolsHelper.Cmd(p[0], p[3], read))));
        }
    }
}
