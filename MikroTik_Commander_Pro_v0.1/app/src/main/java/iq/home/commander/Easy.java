package iq.home.commander;

import java.util.regex.*;

/** أوامر جاهزة: كل بطاقة بيها شرحها، والنتيجة تنقرا بالعربي. */
final class Easy {
    // # قسم. غيره: العنوان|إذا نفذته|الفائدة|الأمر|r قراءة w تغيير|شلون تقرا النتيجة أو تتراجع
    private static final String[] ALL = {
        "#🌐 الإنترنت",
        "هل النت شغال؟|يرسل 4 رسائل لكوكل|تعرف الخط سليم لو لا|/ping 8.8.8.8 count=4|r|packet-loss=0% ممتاز، 100% النت مقطوع. الزمن أقل من 60ms زين.",
        "هل المواقع تفتح؟|يجرب google.com بالاسم|تفحص DNS|/ping google.com count=4|r|إذا فشل وفحص 8.8.8.8 نجح فالمشكلة DNS.",
        "جودة الخط|يرسل 20 رسالة|تكشف التقطيع|/ping 8.8.8.8 count=20|r|أي ضياع فوق 2% يعني خط غير مستقر.",
        "طريق الاتصال|يعرض المحطات لحد كوكل|تعرف وين التأخير|/tool traceroute 8.8.8.8 count=1|r|أول محطة فيها زمن عالي هي المشكلة.",
        "عنوان المزود|يعرض العنوان المأخوذ من المزود|تعرف الخط واصل|/ip dhcp-client print|r|bound يعني تمام.",
        "حالة PPPoE|يعرض اتصال الاسم والرمز|للخطوط اللي بيها PPPoE|/interface pppoe-client print|r|R يعني متصل. قائمة فارغة يعني ما تستعمله.",
        "خوادم DNS|يعرض إعدادات DNS|تعرف منو يترجم المواقع|/ip dns print|r|سطر servers أو dynamic-servers.",
        "DNS كوكل وكلاودفلير|يغير خوادم DNS|إذا DNS المزود بطيء|/ip dns set servers=1.1.1.1,8.8.8.8|w|للتراجع: /ip dns set servers=\"\"",
        "مسح ذاكرة DNS|ينسى العناوين المحفوظة|يحل موقع ما يفتح|/ip dns cache flush|w|آمن، ما يحتاج تراجع.",
        "تجديد عنوان المزود|يطلب عنوان جديد، والنت يقطع لحظات|يحل تعليق الخط|/ip dhcp-client renew [find]|w|بعدها شغل «عنوان المزود».",
        "#📱 الأجهزة والواي فاي",
        "منو على الواي فاي؟|يعرض المتصلين بالواي فاي|تكشف الغرباء|/interface wifi registration-table print|r|كل سطر جهاز. signal: ‎-50 قوي، ‎-75 ضعيف.",
        "كل الأجهزة|يعرض من أخذ عنوان|تعرف الاسم و MAC|/ip dhcp-server lease print|r|host-name اسم الجهاز.",
        "جدول العناوين|يربط كل IP بـ MAC|تلگى جهاز مخفي|/ip arp print|r|كل سطر جهاز.",
        "شبكات الواي فاي|يعرض شبكاتك|تعرف الأسماء والحالة|/interface wifi print|r|R شغالة، X مطفية.",
        "شبكات الجيران|يفحص الهوا 5 ثواني، وممكن يقطع المتصلين|تعرف الزحمة|/interface wifi scan wifi1 duration=5s|r|هواي شبكات بنفس القناة يعني زحمة.",
        "إطفاء شبكة واي فاي|يطفي الشبكة، ولا تطفي اللي متصل منها|توقف شبكة ما تحتاجها|/interface wifi disable {اسم الشبكة}|w|للتشغيل: نفس الأمر بـ enable.",
        "تشغيل شبكة واي فاي|يشغل شبكة مطفية|ترجعها|/interface wifi enable {اسم الشبكة}|w|للإطفاء: disable.",
        "تحديد سرعة جهاز|يحط سقف رفع وتنزيل|ما يأكل الخط|/queue simple add name={اسم التحديد} target={عنوان الجهاز} max-limit={السرعة}|w|للإلغاء: /queue simple remove باسم التحديد.",
        "حجب النت عن جهاز|يمنع جهاز من الإنترنت|عقوبة أو جهاز غريب|/ip firewall filter add chain=forward src-address={عنوان الجهاز} action=drop comment=easy-block place-before=0|w|للتراجع استعمل «رفع الحجب».",
        "رفع الحجب|يحذف كل حجب سويته من هنا|ترجع النت للأجهزة|/ip firewall filter remove [find comment=easy-block]|w|يشيل حجب easy-block بس.",
        "#🛡 الحماية",
        "منو داخل على الراوتر؟|المسجلين دخول هسه|تكشف غريب|/user active print|r|إذا أكو عنوان ما تعرفه غير رمزك.",
        "المستخدمين|يعرض الحسابات|تعرف منو يگدر يدخل|/user print|r|حساب ما تعرفه = خطر.",
        "خدمات الإدارة|يعرض أبواب الدخول|تعرف المفتوح|/ip service print|r|X يعني مغلق. لا تغلق www.",
        "إطفاء Telnet و FTP|يسد بابين غير مشفرين|حماية أقوى|/ip service disable telnet,ftp|w|للتراجع: enable.",
        "إطفاء UPnP|البرامج ما تفتح بورتات وحدها|يقلل الاختراق|/ip upnp set enabled=no|w|للتراجع: enabled=yes.",
        "قواعد الحماية|يعرض الجدار الناري|تعرف شنو ممنوع|/ip firewall filter print|r|drop منع، accept سماح.",
        "فحص البروكسي|يشوف إذا مشغل|مشغل بدون علمك = اختراق|/ip proxy print|r|enabled: no هو الطبيعي.",
        "المهام المجدولة|أوامر تشتغل وحدها|المخترق يزرع هنا|/system scheduler print|r|مهمة ما سويتها؟ صورها واسأل.",
        "تغيير رمز مستخدم|يبدل كلمة السر|أهم خطوة حماية|/user set [find name={اسم المستخدم}] password=\"{رمز جديد}\"|w|بعدها ادخل للتطبيق بالرمز الجديد.",
        "#🧰 الصيانة",
        "صحة الراوتر|المعالج والذاكرة|تعرف إذا تعبان|/system resource print|r|cpu-load فوق 80% باستمرار مشكلة.",
        "الحرارة|يعرض الحساسات|تحمي الجهاز|/system health print|r|فوق 70 درجة حسّن التهوية.",
        "السجل|آخر الأحداث|تعرف سبب المشكلة|/log print|r|دور على error و failure.",
        "المنافذ|حالة كل منفذ|تعرف الكيبل واصل|/interface print|r|R شغال.",
        "أي منفذ هذا؟|ضوء ether2 يرمش 10 ثواني|تعرف الكيبل|/interface ethernet blink ether2 duration=10s|r|راقب الأضوية.",
        "وقت العراق|يضبط المنطقة الزمنية|المجدول يشتغل صح|/system clock set time-zone-name=Asia/Baghdad|w|ما يحتاج تراجع.",
        "نسخة احتياطية|يحفظ كل الإعدادات بملف|ترجعها وقت الخراب|/system backup save name={اسم النسخة}|w|تلگاها بقسم file.",
        "الملفات|يعرض ملفات الراوتر|تتأكد من النسخة|/file print|r|ملف .backup هو النسخة.",
        "فحص التحديثات|يسأل وما يثبت|تعرف إصدارك|/system package update check-for-updates|r|New version يعني أكو أحدث.",
        "إعادة تشغيل|النت يوقف دقيقة أو دقيقتين|يحل التعليق|/system reboot|w|انتظر وارجع ادخل."};

    static void show(MainActivity a) {
        a.screen("⭐ أوامر سهلة", "اختر القسم");
        for (int i = 0; i < ALL.length; i++)
            if (ALL[i].startsWith("#")) {
                int from = i;
                a.button(ALL[i].substring(1), a.color(2), () -> a.open(() -> section(a, from)));
            }
    }

    private static void section(MainActivity a, int from) {
        a.screen(ALL[from].substring(1), "اقرأ البطاقة واضغطها. التغيير يطلب تأكيد");
        for (int i = from + 1; i < ALL.length && !ALL[i].startsWith("#"); i++) {
            String[] p = ALL[i].split("\\|");
            boolean read = p[4].equals("r");
            a.card((read ? "🔍 " : "⚡ ") + p[0] + "\nإذا نفذته: " + p[1] + "\nالفائدة: " + p[2], a.color(read ? 2 : 3),
                () -> a.open(() -> {
                    a.command(new ToolsHelper.Cmd(p[0], p[3], read));
                    a.card((read ? "📖 شلون تقرا النتيجة: " : "↩️ بعد التنفيذ: ") + p[5], a.color(3), null);
                }));
        }
    }

    /** يضيف خلاصة بالعربي فوق نتيجة ping. */
    static String read(String out) {
        Matcher m = Pattern.compile("packet-loss=(\\d+)%").matcher(out);
        int loss = -1;
        while (m.find()) loss = Integer.parseInt(m.group(1));
        if (loss < 0) return out;
        String verdict = loss == 0 ? "✅ الاتصال سليم، ماكو أي ضياع." : loss >= 100 ? "❌ ماكو أي رد. الاتصال مقطوع أو الهدف ما يرد."
            : "⚠️ ضاع " + loss + "% من الرسائل. الخط غير مستقر.";
        Matcher t = Pattern.compile("avg-rtt=(\\d+)ms").matcher(out);
        String time = "";
        while (t.find()) {
            int ms = Integer.parseInt(t.group(1));
            time = "\nمتوسط الزمن " + ms + "ms: " + (ms < 60 ? "سريع." : ms < 150 ? "متوسط." : "بطيء.");
        }
        return verdict + time + "\n\n— التفاصيل —\n" + out;
    }
}
