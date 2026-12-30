package iq.home.commander;

/** شرح الأقسام الفرعية، وخطوات تشغيلها وإيقافها. */
final class Sections {
    private static final String NAMES = "envs=متغيرات تنطيها للحاوية;layers=طبقات ملفات صور الحاويات;mounts=ربط المجلدات;config=الإعدادات العامة للقسم;"
        + "ra=جهة تسجيل وسيطة تستلم طلبات الشهادات;otp=رموز تستعمل مرة وحدة لطلب شهادة;requests=طلبات الشهادات المنتظرة;scep-server=سيرفر يوزع شهادات تلقائياً;"
        + "crl=قائمة الشهادات الملغية;settings=إعدادات القسم;active=المتصلين أو الشغالين هسه;profile=قوالب إعدادات جاهزة;secret=أسماء ورموز الدخول;"
        + "server=جهة تقدم الخدمة للأجهزة;client=الراوتر يتصل كزبون بخدمة;peers=الأطراف المسموح إلها تتصل;network=إعدادات الشبكة;lease=العناوين المعطاة للأجهزة;"
        + "option=خيارات إضافية ترسل للأجهزة;static=إعدادات ثابتة تضيفها بإيدك;cache=ذاكرة مؤقتة للتسريع;filter=قواعد السماح والمنع;nat=تحويل العناوين وفتح البورتات;"
        + "mangle=تعليم البيانات;raw=قواعد قبل تتبع الاتصال;address-list=قوائم عناوين تستعملها القواعد;connection=الاتصالات المفتوحة هسه;service-port=مساعدات بروتوكولات مثل FTP و SIP;"
        + "layer7-protocol=تعرف على البرامج من محتوى البيانات;address=العناوين;pool=مجموعة عناوين للتوزيع;route=مسارات الإنترنت;arp=ربط عنوان IP بعنوان MAC;"
        + "neighbor=الأجهزة المجاورة;port=المنافذ;vlan=تقسيم الشبكة;host=الأجهزة المكتشفة;msti=أشجار منع الحلقات;mdb=أعضاء البث الجماعي;calea=نسخ البيانات للمراقبة القانونية;"
        + "access-list=منو يسمح له يتصل بالواي فاي;channel=ترددات البث;security=حماية الواي فاي;configuration=قالب إعداد الواي فاي;datapath=طريق بيانات الواي فاي;"
        + "registration-table=المتصلين بالواي فاي هسه;group=مجاميع وصلاحيات;ssh-keys=مفاتيح دخول SSH;aaa=التحقق من المستخدمين;history=سجل التغييرات;"
        + "package=حزم النظام;clock=الوقت والتاريخ;identity=اسم الراوتر;resource=موارد الجهاز;routerboard=معلومات اللوحة والإقلاع;scheduler=المهام المجدولة;script=السكربتات;"
        + "backup=النسخ الاحتياطية;license=رخصة النظام;health=الحرارة والفولتية;logging=إعدادات السجل;ntp=ضبط الوقت تلقائياً;upgrade=تحديث النظام;watchdog=يعيد التشغيل إذا علق الراوتر;"
        + "simple=تحديد سرعة بسيط;tree=تحديد سرعة متقدم;type=أنواع طوابير السرعة;netwatch=مراقبة جهاز والتنبيه;e-mail=إرسال إيميل;sniffer=التقاط البيانات;"
        + "bandwidth-server=سيرفر فحص السرعة;mac-server=الدخول عن طريق MAC;romon=إدارة راوترات عبر راوتر;graphing=رسوم الاستهلاك;traffic-generator=توليد بيانات للفحص";

    static String name(String n) {
        for (String p : NAMES.split(";")) if (p.startsWith(n + "=")) return p.substring(n.length() + 1);
        return "";
    }

    static String guide(String path) {
        String last = path.substring(path.lastIndexOf('/') + 1), what = name(last);
        if (what.isEmpty()) what = "قسم فرعي من /" + path.split("/")[0] + "، ما عندي شرح خاص له. اضغط «❓ اشرحلي» أو اسأل الذكاء قبل أي تغيير";
        String on = "افتح «عرض وتعديل الإعدادات»، اضغط «➕» للإضافة أو اضغط على عنصر وفعّله (enable).";
        String off = "اضغط على العنصر واختر تعطيل (disable). الحذف ما يرجع بسهولة.";
        String note = "";
        if (path.startsWith("container")) {
            note = "الحاويات برامج تشتغل داخل الراوتر. تحتاج حزمة container وتفعيل device-mode وذاكرة خارجية. لا تشغل صورة ما تعرف مصدرها.";
            on = "تأكد من المتطلبات، أضف الحاوية، وبعد ما يكتمل تنزيلها شغلها بأمر start.";
            off = "استعمل أمر stop على الحاوية، وبعدها تگدر تحذفها.";
        } else if (path.startsWith("certificate")) {
            note = "الشهادات للمتقدمين. إذا ما تسوي VPN أو HTTPS بشهادتك، ما تحتاج تلمسها.";
            off = "لا تحذف شهادة مستعملة بخدمة. عطل الخدمة أو غير شهادتها أولاً.";
        }
        return "💡 شنو هذا: " + what + (note.isEmpty() ? "" : "\n⚠️ " + note) + "\n\n▶️ التشغيل: " + on + "\n\n⏹ الإيقاف: " + off;
    }
}
