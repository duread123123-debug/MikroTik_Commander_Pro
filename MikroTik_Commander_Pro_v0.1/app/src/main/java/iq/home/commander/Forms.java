package iq.home.commander;

/** خطوات ومثال خاص بكل قسم. القيم أمثلة، تتبدل حسب شبكتك. */
final class Forms {
    // المسار § شنو هو § مثال الإضافة § التشغيل § الإيقاف. مثال "-" = عرض فقط
    private static final String[] ALL = {
        "interface/wifi/registration-table§الأجهزة المتصلة بالواي فاي هسه§-§1. وصّل جهاز بالواي فاي.\n2. افتح الجدول واضغط «تحديث».\n3. اقرأ signal: ‎-50 ممتاز، ‎-75 ضعيف.§ما يتطفى. لمنع جهاز استعمل access-list.",
        "interface/wifi§شبكات الواي فاي نفسها§name=wifi-guest\nmaster-interface=wifi1\nconfiguration.ssid=Guest\nsecurity.authentication-types=wpa2-psk\nsecurity.passphrase=Ab12345678§1. تأكد اسم الشبكة الأم (wifi1) من القائمة.\n2. اضغط «إضافة» واكتب المثال باسمك ورمزك.\n3. فعّلها (enable).\n4. أضف wifi-guest للجسر من bridge/port حتى تاخذ نت. هذا مو عزل للضيوف.§اضغط على الشبكة ← disable. إذا أنت متصل بيها راح تنقطع.",
        "interface/wifi/datapath§قالب يحدد لوين تروح أجهزة الواي فاي§name=dp-home\nbridge=bridge\nclient-isolation=no§1. اضغط «إضافة» واكتب المثال.\n2. اربطه بالشبكة: بشاشة interface/wifi عدّل الشبكة واكتب datapath=dp-home.\n3. client-isolation=yes يمنع أجهزة نفس الواي فاي تشوف بعضها.§بالشبكة نفسها شيل datapath، وبعدها احذف القالب.",
        "interface/wifi/security§قالب رمز وتشفير الواي فاي§name=sec-home\nauthentication-types=wpa2-psk,wpa3-psk\npassphrase=Ab12345678§1. أضف القالب برمز قوي.\n2. بالشبكة اكتب security=sec-home.\n3. اتصل من جديد بالرمز.§رجّع القالب القديم للشبكة، وبعدها احذف هذا.",
        "interface/wifi/configuration§قالب كامل: الاسم والبلد والحماية§name=cfg-home\nssid=MyHome\ncountry=Iraq\nsecurity=sec-home§1. سوِّ قالب security أولاً.\n2. أضف هذا القالب.\n3. بالشبكة اكتب configuration=cfg-home.§رجّع القالب السابق للشبكة.",
        "interface/wifi/access-list§منو مسموح أو ممنوع من الواي فاي§mac-address=AA:BB:CC:DD:EE:FF\naction=reject\ncomment=blocked§1. انسخ MAC الجهاز من registration-table.\n2. أضف القاعدة.\n3. افصل الجهاز وحاول يتصل، لازم ينرفض.§اضغط على القاعدة ← disable.",
        "ip/address§عناوين الراوتر§address=192.168.50.1/24\ninterface=ether5§1. اختر منفذ مو عضو بالجسر وما تستعمله.\n2. أضف العنوان.\n3. الجهاز بهذا المنفذ لازم ياخذ عنوان يدوي من نفس الشبكة.§disable على العنوان الجديد فقط. لا تلمس عنوان الشبكة اللي متصل منها.",
        "ip/dns/static§تعطي اسم لجهاز بشبكتك§name=nas.home\naddress=192.168.88.10§1. اكتب عنوان جهازك الحقيقي.\n2. أضف السطر.\n3. بجهاز يستعمل DNS الراوتر افتح nas.home.§disable على السطر.",
        "ip/dhcp-server/lease§تثبيت عنوان لجهاز§address=192.168.88.50\nmac-address=AA:BB:CC:DD:EE:FF\ncomment=tv§1. خذ MAC الجهاز من نفس القائمة.\n2. أضف بعنوان فارغ غير مستعمل، أو على السطر الموجود نفذ make-static.\n3. طفي الواي فاي بالجهاز وشغله.§احذف التثبيت، فيرجع ياخذ أي عنوان.",
        "ip/firewall/filter§قواعد المنع والسماح§chain=forward\nsrc-address=192.168.88.50\naction=drop\ncomment=block-tv§1. ادخل «الوضع الآمن».\n2. أضف القاعدة بعنوان الجهاز.\n3. اسحبها فوق قواعد السماح (مثل fasttrack)، وإلا ممكن ما تشتغل.\n4. جرّب من الجهاز.§disable على قاعدة block-tv.",
        "ip/firewall/nat§فتح بورت لجهاز داخلي§chain=dstnat\nin-interface-list=WAN\nprotocol=tcp\ndst-port=8080\naction=dst-nat\nto-addresses=192.168.88.50\nto-ports=80§1. ثبّت عنوان الجهاز أولاً.\n2. أضف القاعدة.\n3. جرّب من بيانات الموبايل: عنوانك العام:8080. ما يشتغل إذا المزود ما ينطيك عنوان عام.\n⚠️ هذا يعرض الجهاز للإنترنت.§disable على القاعدة. ولا تلمس قاعدة masquerade.",
        "queue/simple§تحديد سرعة جهاز§name=limit-tv\ntarget=192.168.88.50/32\nmax-limit=5M/10M§1. ثبّت عنوان الجهاز.\n2. أضف التحديد (الرفع/التنزيل).\n3. سوِّ فحص سرعة من الجهاز. إذا ما تأثر فالسبب غالباً fasttrack.§disable على limit-tv.",
        "system/scheduler§ينفذ أمر بوقت§name=night-reboot\nstart-time=04:00:00\ninterval=1d\non-event=/system reboot§1. تأكد من وقت الراوتر من system/clock.\n2. أضف المهمة.\n3. شوف next-run.§disable على المهمة.",
        "tool/netwatch§يراقب جهاز إذا انقطع§host=192.168.88.10\ninterval=1m\ncomment=nas§1. اكتب عنوان الجهاز.\n2. أضف.\n3. شوف status: up أو down.§disable على السطر.",
        "ip/neighbor§أجهزة مجاورة تعلن عن نفسها§-§افتح واقرأ القائمة.§ما يتطفى من هنا.",
        "ip/firewall/connection§الاتصالات المفتوحة هسه§-§افتح واضغط «تحديث».§ما يتطفى.",
        "log§دفتر الأحداث§-§افتح واقرأ آخر الأسطر، ودور على error أو warning.§ما يتطفى.",
        "ip/dns§تغيير DNS للشبكة§-§1. افتح واضغط على السطر.\n2. servers=1.1.1.1,8.8.8.8\n3. خلي allow-remote-requests=yes ووافق.\n4. افتح موقع للتأكد.§رجّع القيمة القديمة (صورها قبل التغيير).",
        "ip/dhcp-client§الراوتر ياخذ عنوان من المزود§interface=ether1\nadd-default-route=yes\nuse-peer-dns=yes§1. شوف إذا موجود سطر على ether1، فلا تضيف ثاني.\n2. أضف.\n3. status لازم يصير bound.§disable. النت يوقف.",
        "interface/pppoe-client§اتصال المزود باسم ورمز§name=pppoe-out1\ninterface=ether1\nuser=اسمك\npassword=رمزك\nadd-default-route=yes\nuse-peer-dns=yes\ndisabled=no§1. خذ الاسم والرمز من المزود.\n2. أضف.\n3. لازم تظهر R (running).\n4. تأكد pppoe-out1 بقائمة WAN.§disable. النت يوقف.",
        "ip/route§طرق الخروج لشبكات ثانية§dst-address=10.20.0.0/24\ngateway=192.168.88.2§1. تحتاجه بس إذا عندك راوتر ثاني وراه شبكة.\n2. أضف.\n3. جرّب ping.§disable على سطرك. لا تلمس 0.0.0.0/0.",
        "ip/pool§مجموعة العناوين الموزعة§name=pool-guest\nranges=192.168.50.10-192.168.50.100§1. أضف المدى.\n2. يستعمله dhcp-server.§احذفه بعد ما تشيله من dhcp-server.",
        "ip/dhcp-server§يوزع العناوين على منفذ§name=dhcp-guest\ninterface=ether5\naddress-pool=pool-guest\ndisabled=no§1. أضف ip/address للمنفذ (مو عضو بالجسر).\n2. أضف pool.\n3. أضف السيرفر.\n4. بقسم network أضف 192.168.50.0/24 و gateway=192.168.50.1.§disable على dhcp-guest.",
        "ip/firewall/address-list§قائمة عناوين تستعملها القواعد§list=blocked\naddress=192.168.88.50§1. أضف العنوان للقائمة.\n2. بـ filter سوِّ قاعدة: chain=forward و src-address-list=blocked و action=drop، وارفعها فوق fasttrack.§disable على السطر.",
        "ip/service§أبواب إدارة الراوتر§-§1. اضغط telnet ← disable.\n2. وكذلك ftp.\n3. لا تطفي www أو www-ssl لأن التطبيق يتصل منها.§enable على الخدمة.",
        "ip/upnp§البرامج تفتح بورتات وحدها§-§الأفضل يبقى enabled=no. شغله بس إذا لعبة تطلبه.§اضغط السطر ← enabled=no.",
        "ip/cloud§اسم ثابت لراوترك من برّه (DDNS)§-§1. اضغط السطر ← ddns-enabled=yes.\n2. انسخ dns-name بعد دقيقة.§ddns-enabled=no.",
        "ip/kid-control§أوقات النت للأطفال§name=ali\nmon=8h-22h\ntue=8h-22h\nwed=8h-22h\nthu=8h-22h\nfri=8h-23h\nsat=8h-22h\nsun=8h-22h§1. تأكد من system/clock.\n2. أضف الطفل.\n3. بقسم device أضف name و mac-address و user=ali.§disable على اسم الطفل.",
        "interface§كل المنافذ والأنفاق§-§افتح وشوف R يعني شغال، و X يعني معطل.§disable على منفذ يقطع كل اللي عليه.",
        "interface/ethernet§منافذ الكيبل§-§1. اضغط المنفذ لتشوف الإعدادات.\n2. عدّل comment حتى تعرف وين يروح.§disable، بس مو على المنفذ اللي متصل منه.",
        "interface/bridge/port§المنافذ الداخلة بالجسر§interface=wifi-guest\nbridge=bridge§1. شوف المنفذ مو مضاف أصلاً.\n2. أضف.\n3. جرّب النت من الجهاز.§disable على السطر.",
        "interface/vlan§شبكة معزولة برقم§name=vlan20\nvlan-id=20\ninterface=bridge§للمتقدمين: 1. أضف.\n2. يحتاج عنوان و DHCP وإعداد vlan بالجسر. ادخل «الوضع الآمن» أولاً.§disable على vlan20.",
        "interface/wireguard§نفق الدخول من برّه§name=wg-home\nlisten-port=13231§أسهل طريقة: أداة «الوصول من خارج البيت». يدوياً تحتاج أيضاً عنوان للنفق و peer وقاعدة input تسمح udp 13231.§disable على wg-home.",
        "interface/wireguard/peers§الأجهزة المسموحة بالنفق§interface=wg-home\npublic-key=مفتاح_الموبايل\nallowed-address=10.10.10.2/32§1. انسخ المفتاح العام من تطبيق WireGuard.\n2. أضف.\n3. جرّب من بيانات الموبايل.§disable على الجهاز.",
        "user§منو يدخل على الراوتر§name=viewer\ngroup=read\npassword=رمز_قوي§1. أضف مستخدم للقراءة فقط.\n2. غيّر رمز المدير من القائمة.§disable. لا تعطل آخر مدير.",
        "system/identity§اسم الراوتر§-§اضغط السطر ← name=Home.§رجّع الاسم القديم.",
        "system/clock§الوقت والتاريخ§-§اضغط السطر ← time-zone-name=Asia/Baghdad.§ما يتطفى.",
        "system/ntp/client§ضبط الوقت تلقائياً§-§1. enabled=yes.\n2. بقسم servers أضف address=pool.ntp.org.§enabled=no.",
        "system/script§أوامر محفوظة§name=hello\nsource=:log info \"hello\"§1. أضف.\n2. شغله بأمر run.\n3. شوف النتيجة بالـ log.§احذف السكربت أو المجدول اللي يشغله.",
        "system/backup§نسخة من الإعدادات§-§1. من «اكتب أمر بنفسك» نفذ: /system backup save name=before-change\n2. تلگاها بقسم file. نزّلها خارج الراوتر.§ما يتطفى. الاسترجاع يعيد تشغيل الراوتر.",
        "system/package/update§تحديث النظام§-§1. خذ نسخة.\n2. نفذ check-for-updates.\n3. إذا أكو جديد نفذ install، ولا تطفي الكهرباء.§ما يتوقف بعد البدء.",
        "ip/arp§ربط كل IP بـ MAC§-§افتح ودور على العنوان حتى تعرف MAC الجهاز.§ما يتطفى من هنا.",
        "system/resource§المعالج والذاكرة والإصدار§-§افتح واقرأ cpu-load و free-memory.§ما يتطفى."};

    private static String[] find(String path) {
        for (String e : ALL) {
            String[] p = e.split("§");
            if (p[0].equals(path)) return p;
        }
        return null;
    }

    static boolean readOnly(String path) {
        String[] p = find(path);
        return p != null && p[2].equals("-");
    }

    static String guide(String path) {
        String[] p = find(path);
        if (p == null) return "";
        return "💡 " + p[1] + "\n\n▶️ التشغيل:\n" + p[3] + "\n\n⏹ الإيقاف:\n" + p[4];
    }

    static String example(String path) {
        String[] p = find(path);
        return p == null || p[2].equals("-") ? "ما عندي مثال مؤكد لهذا القسم. لا تضيف شي بالتخمين.\nاكتب كل خاصية بسطر: key=value"
            : "مثال (بدّل القيم بقيمك)، كل خاصية بسطر:\n" + p[2];
    }
}
