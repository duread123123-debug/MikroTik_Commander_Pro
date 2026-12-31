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
        "إعادة تشغيل|النت يوقف دقيقة أو دقيقتين|يحل التعليق|/system reboot|w|انتظر وارجع ادخل.",
        "#⚡ السرعة والاستهلاك",
        "سرعة النت هسه|يقيس المار من ether1 (منفذ المزود عادة)|تعرف السحب|/interface monitor-traffic ether1 once|r|rx تنزيل، tx رفع.",
        "منو يسحب النت؟|يراقب 5 ثواني|تعرف الجهاز المستهلك|/tool torch interface=bridge duration=5s|r|أكبر رقم هو أكثر جهاز.",
        "سرعة كيبل ether2|يعرض ربط المنفذ|تكشف كيبل ضعيف|/interface ethernet monitor ether2 once|r|rate=100Mbps على منفذ جيجا يعني كيبل أو جهاز أبطأ.",
        "شغل المعالج|يقيس 3 ثواني|تعرف شنو يتعبه|/tool profile duration=3s|r|idle عالي يعني مرتاح.",
        "التحديدات الحالية|يعرض تحديدات السرعة|تراجع اللي سويته|/queue simple print|r|max-limit هو السقف.",
        "إلغاء تحديد سرعة|يحذف تحديد باسمه|يرجع الجهاز لسرعته|/queue simple remove {اسم التحديد}|w|إذا تريده سوّه من جديد.",
        "#👨‍👩‍👧 البيت والأطفال",
        "حجب موقع|اسم الموقع يروح لعنوان فارغ|للأطفال. يشتغل إذا الجهاز يستعمل DNS الراوتر|/ip dns static add name={اسم الموقع} address=127.0.0.1 comment=easy-site|w|للتراجع: «رفع حجب المواقع».",
        "رفع حجب المواقع|يحذف كل حجب مواقع سويته من هنا|ترجع المواقع|/ip dns static remove [find comment=easy-site]|w|يشيل easy-site بس.",
        "طرد جهاز من الواي فاي|يفصله هسه، ويگدر يرجع|إعادة اتصال|/interface wifi registration-table remove [find mac-address={عنوان MAC}]|w|للمنع الدائم استعمل «منع من الواي فاي».",
        "منع من الواي فاي|الجهاز ما يگدر يتصل|للغرباء|/interface wifi access-list add mac-address={عنوان MAC} action=reject comment=easy-wifi|w|للتراجع: «رفع منع الواي فاي».",
        "رفع منع الواي فاي|يحذف المنع اللي سويته من هنا|يرجع الأجهزة|/interface wifi access-list remove [find comment=easy-wifi]|w|يشيل easy-wifi بس.",
        "واي فاي يطفي بالليل|مهمة تطفي الشبكة 1 الليل|وقت نوم|/system scheduler add name=easy-wifi-off start-time=01:00:00 interval=1d on-event=\"/interface wifi disable {اسم الشبكة}\"|w|ضيف وياها «واي فاي يشتغل الصبح».",
        "واي فاي يشتغل الصبح|مهمة تشغل الشبكة 6 الصبح|ترجع وحدها|/system scheduler add name=easy-wifi-on start-time=06:00:00 interval=1d on-event=\"/interface wifi enable {اسم الشبكة}\"|w|للإلغاء: «إلغاء جدول الواي فاي».",
        "إلغاء جدول الواي فاي|يحذف المهمتين|الشبكة تبقى على حالها|/system scheduler remove [find name~\"easy-wifi\"]|w|إذا الشبكة مطفية شغلها.",
        "تثبيت عنوان جهاز|الجهاز ياخذ نفس العنوان دائماً|يفيد قبل التحديد أو الحجب|/ip dhcp-server lease make-static [find address={عنوان الجهاز}]|w|للتراجع احذف السطر من DHCP.",
        "#🔎 معلومات أكثر",
        "عدد أجهزة الواي فاي|يعدها|نظرة سريعة|/interface wifi registration-table print count-only|r|الرقم هو عدد المتصلين.",
        "عناوين الراوتر|عنوان كل منفذ|تعرف شبكتك|/ip address print|r|اللي على bridge هو عنوان بيتك.",
        "طرق الخروج|المسارات|تعرف النت من وين يطلع|/ip route print|r|0.0.0.0/0 هو طريق النت.",
        "البورتات المفتوحة|قواعد NAT|تتأكد ماكو بورت غريب|/ip firewall nat print|r|dst-nat يعني بورت مفتوح من برّه.",
        "محاولات دخول فاشلة|من السجل|تكشف التخمين|/log print where message~\"login failure\"|r|فارغ يعني ما أكو.",
        "الأجهزة المجاورة|أجهزة تعلن عن نفسها|تعرف الموصول|/ip neighbor print|r|كل سطر جهاز.",
        "الوقت والتاريخ|يعرض ساعة الراوتر|المجدول يعتمد عليها|/system clock print|r|إذا غلط اضغط «وقت العراق».",
        "تغيير اسم الراوتر|يبدل الاسم الظاهر|تميزه|/system identity set name={الاسم الجديد}|w|للتراجع: اكتب الاسم القديم.",
        "#🧪 فحوصات إضافية",
        "فحص DNS بالتفصيل|يترجم google.com من الراوتر|تتأكد DNS شغال|:put [:resolve google.com]|r|إذا طلع عنوان IP فهو شغال.",
        "فحص كيبل ether2|يفحص أسلاك الكيبل|تكشف كيبل مقطوع|/interface ethernet cable-test ether2 once|r|link-ok سليم.",
        "الأجهزة على كل منفذ|يربط الجهاز بالمنفذ|تعرف منو على أي كيبل|/interface bridge host print|r|ابحث عن MAC وشوف ON-INTERFACE.",
        "ذاكرة DNS|المواقع المترجمة مؤخراً|تشوف النشاط|/ip dns cache print count-only|r|رقم العناوين المحفوظة.",
        "حزم النظام|المكونات المثبتة|تعرف الموجود|/system package print|r|X يعني معطلة.",
        "إصدار الإقلاع|برنامج إقلاع اللوحة|تعرف إذا يحتاج ترقية|/system routerboard print|r|قارن current-firmware و upgrade-firmware.",
        "حسابات التنبيه Netwatch|الأجهزة المراقبة|تعرف منو طافي|/tool netwatch print|r|up شغال، down طافي.",
        "الاسم الثابت من برّه|يعرض DDNS|تحتاجه للدخول من برّه|/ip cloud print|r|dns-name هو اسمك."};

    static void show(MainActivity a) {
        a.screen("⭐ أوامر سهلة", "اختر القسم أو دور");
        android.widget.EditText q = a.field("دور: واي فاي، سرعة، حجب", "");
        a.button("🔎 دور", a.color(2), () -> {
            String word = q.getText().toString().trim();
            if (!word.isEmpty()) a.open(() -> {
                a.screen("🔎 " + word, "نتائج الأوامر السهلة");
                for (String e : ALL) if (!e.startsWith("#") && e.contains(word)) card(a, e);
            });
        });
        for (int i = 0; i < ALL.length; i++)
            if (ALL[i].startsWith("#")) {
                int from = i;
                a.button(ALL[i].substring(1), a.color(2), () -> a.open(() -> section(a, from)));
            }
    }

    private static void section(MainActivity a, int from) {
        a.screen(ALL[from].substring(1), "اقرأ البطاقة واضغطها. التغيير يطلب تأكيد");
        for (int i = from + 1; i < ALL.length && !ALL[i].startsWith("#"); i++) {
            card(a, ALL[i]);
        }
    }

    private static void card(MainActivity a, String entry) {
        String[] p = entry.split("\\|");
        boolean read = p[4].equals("r");
        a.card((read ? "🔍 " : "⚡ ") + p[0] + "\nإذا نفذته: " + p[1] + "\nالفائدة: " + p[2], a.color(read ? 2 : 3),
            () -> a.open(() -> {
                a.command(new ToolsHelper.Cmd(p[0], p[3], read));
                a.card((read ? "📖 شلون تقرا النتيجة: " : "↩️ بعد التنفيذ: ") + p[5], a.color(3), null);
            }));
    }

    /** يضيف خلاصة بالعربي فوق نتيجة ping. */
    static String read(String out) {
        Matcher cpu = Pattern.compile("cpu-load: (\\d+)%").matcher(out);
        if (cpu.find()) {
            int load = Integer.parseInt(cpu.group(1));
            StringBuilder b = new StringBuilder(load < 60 ? "✅ المعالج مرتاح: " : load < 85 ? "⚠️ المعالج مشغول: " : "❌ المعالج تعبان: ").append(load).append('%');
            String[][] f = {{"free-memory", "الذاكرة الفارغة"}, {"total-memory", "كل الذاكرة"}, {"free-hdd-space", "التخزين الفارغ"},
                {"uptime", "شغال من"}, {"version", "إصدار النظام"}, {"bad-blocks", "تلف التخزين"}};
            for (String[] x : f) {
                Matcher v = Pattern.compile("(?m)^\\s*" + x[0] + ": (.+)$").matcher(out);
                if (v.find()) b.append('\n').append(x[1]).append(": ").append(v.group(1).trim());
            }
            return b + "\n\n— التفاصيل —\n" + out;
        }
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
