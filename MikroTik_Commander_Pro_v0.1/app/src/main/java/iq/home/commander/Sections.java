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
        + "bandwidth-server=سيرفر فحص السرعة;mac-server=الدخول عن طريق MAC;romon=إدارة راوترات عبر راوتر;graphing=رسوم الاستهلاك;traffic-generator=توليد بيانات للفحص;"
        + "action=شنو يصير للبيانات;area=مناطق توجيه OSPF;bfd=كشف سريع لانقطاع الجار;bgp=توجيه بين الشبكات الكبيرة;bonding=دمج منفذين بواحد;cap=الراوتر كنقطة واي فاي تابعة;capsman=إدارة نقاط الواي فاي من مكان واحد;detect-internet=يكتشف أي منفذ بيه نت;device=أجهزة موصولة;device-mode=الميزات المسموحة بالجهاز;dhcp-relay=يمرر طلبات العناوين لسيرفر ثاني;dot1x=تحقق من الجهاز قبل لا يتصل بالمنفذ;eoip=نفق يربط شبكتين كأنها وحدة;forwarding-table=جدول تمرير البيانات;gre=نفق بين راوترين;id=رقم تعريف الراوتر;instance=نسخة تشغيل للبروتوكول;interface-template=المنافذ الداخلة بالبروتوكول;interworking=معلومات شبكة الواي فاي للأجهزة;ipip=نفق بسيط بين عنوانين;kid-control=أوقات نت الأطفال;l2tp-client=اتصال VPN نوع L2TP;l2tp-server=يستقبل VPN نوع L2TP;ldp=توزيع علامات MPLS;leds=أضوية الراوتر;list=قوائم تجمع عناصر;lte=مودم شريحة الموبايل;macsec=تشفير على الكيبل;macvlan=منفذ افتراضي بعنوان MAC خاص;member=أعضاء القائمة أو المجموعة;mesh=ربط نقاط واي فاي ببعض;nd=إعلان IPv6 للأجهزة;note=ملاحظة تظهر عند الدخول;ospf=توجيه تلقائي داخل شبكة كبيرة;ovpn-client=اتصال OpenVPN;peer=الطرف الثاني للاتصال;policy=قواعد تحدد شنو ينطبق;ppp-client=اتصال عبر مودم;pppoe-client=اتصالك بالمزود باسم ورمز. تعطيله يقطع النت;pppoe-server=يستقبل مشتركين PPPoE;pptp-client=VPN قديم وضعيف الحماية;provisioning=إعداد تلقائي لنقاط الواي فاي;proxy=وسيط للتصفح;radio=قطعة الراديو للواي فاي;remote-cap=نقاط الواي فاي المرتبطة;rip=بروتوكول توجيه قديم;rule=قاعدة;session=الجلسات الشغالة;smb=مشاركة ملفات مثل ويندوز;sms=رسائل عبر المودم;socks=وسيط اتصال، إذا ما شغلته فهو مشبوه;ssh=دخول مشفر بالأوامر;sstp-client=VPN عبر HTTPS;steering=توجيه الأجهزة لأحسن واي فاي;switch=شريحة المنافذ;table=جداول;traffic-flow=يرسل إحصائيات الشبكة;update=فحص وتنزيل التحديث;veth=كيبل افتراضي للحاويات;vrrp=راوتر احتياطي يستلم إذا وقع الأول;vxlan=شبكة افتراضية فوق IP";

    static String name(String n) {
        for (String p : NAMES.split(";")) if (p.startsWith(n + "=")) return p.substring(n.length() + 1);
        return "";
    }

    static String guide(String path) {
        String last = path.substring(path.lastIndexOf('/') + 1), what = name(last);
        if (what.isEmpty()) what = "قسم فرعي من /" + path.split("/")[0] + "، ما عندي شرح خاص له. اضغط «❓ اشرحلي» أو اسأل الذكاء قبل أي تغيير";
        String own = Forms.guide(path);
        if (!own.isEmpty()) return own;
        String note = path.startsWith("container") ? "\n⚠️ تحتاج حزمة container وتفعيل device-mode. لا تشغل صورة ما تعرف مصدرها."
            : path.startsWith("certificate") ? "\n⚠️ للمتقدمين. لا تحذف شهادة مستعملة بخدمة." : "";
        return "💡 شنو هذا: " + what + note + "\n\nما كتبت خطوات خاصة لهذا القسم بعد.";
    }
}
