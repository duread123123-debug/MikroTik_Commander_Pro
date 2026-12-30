package iq.home.commander;

/** أقسام وتفرعات مرتبة مثل WinBox. كل عنصر يفتح قائمته من الراوتر نفسه. */
final class Winbox {
    // العنوان|المسار|الوصف . السطر الذي يبدأ بـ # قسم رئيسي مع وصفه
    private static final String[] MENU = {
        "#📶 WiFi|الشبكة اللاسلكية وكلمة السر",
        "📶 WiFi|interface/wifi|الشبكات اللاسلكية", "🔐 Security|interface/wifi/security|التشفير وكلمة السر", "⚙️ Configuration|interface/wifi/configuration|اسم الشبكة والإعدادات", "📡 Channel|interface/wifi/channel|القنوات والتردد", "📱 Registration|interface/wifi/registration-table|المتصلون الآن", "🚫 Access List|interface/wifi/access-list|السماح والمنع", "🧩 Datapath|interface/wifi/datapath|مسار البيانات", "🛰 Provisioning|interface/wifi/provisioning|توزيع الإعدادات", "📻 Radio|interface/wifi/radio|إمكانيات الراديو",
        "#🔌 Interfaces|المنافذ والجسر والأنفاق",
        "🔌 Interface|interface|كل المنافذ", "🧷 Ethernet|interface/ethernet|المنافذ السلكية", "📋 Lists|interface/list|مجموعات WAN و LAN", "🌉 Bridge|interface/bridge|دمج المنافذ", "🔀 Switch|interface/ethernet/switch|شريحة التبديل", "🏷 VLAN|interface/vlan|تقسيم الشبكة", "🔗 Bonding|interface/bonding|دمج السرعة", "🛡 WireGuard|interface/wireguard|نفق VPN حديث", "🌐 PPPoE Client|interface/pppoe-client|اتصال المزود", "🧵 VRRP|interface/vrrp|راوتر احتياطي", "🚇 EoIP|interface/eoip|نفق طبقة ثانية", "🚇 GRE|interface/gre|نفق GRE", "🚇 IPIP|interface/ipip|نفق IPIP", "🧿 VXLAN|interface/vxlan|شبكة افتراضية", "🪞 MACVLAN|interface/macvlan|واجهة بعنوان MAC مستقل", "🔌 VETH|interface/veth|واجهات الحاويات",
        "#🌍 IP|العناوين والحماية والخدمات",
        "🏠 Addresses|ip/address|عناوين الشبكة", "📒 ARP|ip/arp|ربط IP مع MAC", "☁️ Cloud|ip/cloud|الاسم الديناميكي", "📥 DHCP Client|ip/dhcp-client|عنوان من المزود", "📤 DHCP Server|ip/dhcp-server|توزيع العناوين", "🔁 DHCP Relay|ip/dhcp-relay|تمرير DHCP", "🧭 DNS|ip/dns|ترجمة الأسماء", "🧱 Firewall|ip/firewall|الحماية و NAT", "🚪 Hotspot|ip/hotspot|بوابة الضيوف", "🔒 IPsec|ip/ipsec|تشفير VPN", "🎬 Kid Control|ip/kid-control|أوقات الأطفال", "👀 Neighbors|ip/neighbor|أجهزة MikroTik", "📦 Packing|ip/packing|ضغط الحزم", "🏊 Pool|ip/pool|مجموعات العناوين", "🗺 Routes|ip/route|المسارات", "📁 SMB|ip/smb|مشاركة الملفات", "📊 SNMP|snmp|مراقبة خارجية", "🛎 Services|ip/service|خدمات الإدارة", "⚙️ Settings|ip/settings|إعدادات IP", "🧦 SOCKS|ip/socks|وكيل SOCKS", "🔑 SSH|ip/ssh|إعدادات SSH", "📈 Traffic Flow|ip/traffic-flow|تصدير الإحصائيات", "🪄 UPnP|ip/upnp|بورتات تلقائية", "🕸 Web Proxy|ip/proxy|وكيل الويب",
        "#🔷 IPv6|عناوين وحماية الجيل الجديد",
        "🏠 Addresses|ipv6/address|العناوين", "📥 DHCP Client|ipv6/dhcp-client|البادئة من المزود", "📤 DHCP Server|ipv6/dhcp-server|التوزيع", "🧱 Firewall|ipv6/firewall|الحماية", "📣 ND|ipv6/nd|إعلان الراوتر", "👀 Neighbors|ipv6/neighbor|الأجهزة", "🏊 Pool|ipv6/pool|المجموعات", "🗺 Routes|ipv6/route|المسارات", "⚙️ Settings|ipv6/settings|إعدادات IPv6",
        "#🧭 Routing و MPLS|توجيه الإنترنت بين الشبكات",
        "📚 Tables|routing/table|جداول التوجيه", "📏 Rules|routing/rule|قواعد التوجيه", "🧮 Filters|routing/filter|تصفية المسارات", "🔷 OSPF|routing/ospf|بروتوكول OSPF", "🔶 BGP|routing/bgp|بروتوكول BGP", "🔹 RIP|routing/rip|بروتوكول RIP", "🛣 MPLS|mpls|شبكات المزودين",
        "#⚙️ System|النظام والصيانة والتحديث",
        "📊 Resources|system/resource|موارد الجهاز", "🪪 Identity|system/identity|اسم الراوتر", "🕒 Clock|system/clock|الوقت", "⏱ NTP Client|system/ntp/client|مزامنة الوقت", "👤 Users|user|المستخدمون", "💾 Backup|system/backup|النسخ الاحتياطي", "📦 Packages|system/package|الحزم والتحديث", "🧬 RouterBOARD|system/routerboard|الإقلاع", "❤️ Health|system/health|الحرارة", "💡 LEDs|system/leds|الأضواء", "📜 Scripts|system/script|السكربتات", "⏰ Scheduler|system/scheduler|المهام", "📝 Logging|system/logging|إعداد السجل", "🗒 Note|system/note|ملاحظة الدخول", "🔄 Reset|system/reset-button|زر إعادة الضبط", "🐶 Watchdog|system/watchdog|إعادة تشغيل عند التعليق", "🧰 Device Mode|system/device-mode|الميزات المسموحة", "🪪 License|system/license|الرخصة", "🖥 Console|system/console|الطرفية",
        "#🚦 Queues|تحديد السرعة",
        "🚦 Simple|queue/simple|حد لكل جهاز", "🌳 Tree|queue/tree|تقسيم متقدم", "🧩 Types|queue/type|أنواع الطوابير", "🔌 Interface Queues|queue/interface|طابور المنافذ",
        "#🛠 Tools|أدوات الفحص",
        "📡 Netwatch|tool/netwatch|مراقبة الأجهزة", "📧 Email|tool/e-mail|إرسال البريد", "📈 Graphing|tool/graphing|رسوم الاستهلاك", "🕵️ Sniffer|tool/sniffer|التقاط الحزم", "🏁 BTest Server|tool/bandwidth-server|خادم فحص السرعة", "🖧 MAC Server|tool/mac-server|الدخول بعنوان MAC", "📨 SMS|tool/sms|الرسائل", "🔭 RoMON|tool/romon|إدارة عبر الطبقة الثانية", "🔦 Tools|tool|كل الأدوات: Ping و Torch وغيرها",
        "#🧪 Advanced|التطبيقات والحاويات والتخزين",
        "🧩 App|app|التطبيقات الجاهزة", "📦 Containers|container|الحاويات", "💽 Disks|disk|وحدات التخزين", "🧱 Partitions|partitions|أقسام التخزين", "🎫 Certificates|certificate|الشهادات", "📟 Ports|port|المنافذ التسلسلية", "🛂 RADIUS|radius|مصادقة مركزية", "📞 PPP|ppp|حسابات PPP و VPN",
        "#🗃 Files و Log|الملفات وسجل الأحداث",
        "🗃 Files|file|ملفات الراوتر", "📜 Log|log|سجل الأحداث"
    };

    private final MainActivity a;
    Winbox(MainActivity a) { this.a = a; }

    void sections() {
        a.screen("جميع الأقسام", "مرتبة مثل WinBox");
        android.widget.EditText search = a.field("🔎 ابحث بالأقسام", query);
        android.widget.LinearLayout out = new android.widget.LinearLayout(a);
        out.setOrientation(android.widget.LinearLayout.VERTICAL);
        a.body.addView(out);
        search.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int x, int y, int z) { }
            @Override public void onTextChanged(CharSequence s, int x, int y, int z) { }
            @Override public void afterTextChanged(android.text.Editable e) { query = e.toString(); list(out); }
        });
        list(out);
    }

    private String query = "";

    private void list(android.widget.LinearLayout out) {
        out.removeAllViews();
        android.widget.LinearLayout page = a.body;
        a.body = out;
        String q = query.trim().toLowerCase();
        if (!q.isEmpty()) {
            for (String line : MENU) {
                if (line.startsWith("#") || !line.toLowerCase().contains(q)) continue;
                String[] p = line.split("\\|");
                a.card(p[0] + "\n" + p[2], a.color(3), () -> a.open(() -> a.explorer.menu(p[1])));
            }
        } else for (int i = 0; i < MENU.length; i++) {
            if (!MENU[i].startsWith("#")) continue;
            int at = i;
            String[] p = MENU[i].substring(1).split("\\|");
            a.card(p[0] + "\n" + p[1], a.color(3), () -> a.open(() -> section(at)));
        }
        a.card("🗂 كل قوائم الراوتر\nأي قائمة غير مذكورة، مقروءة من جهازك", a.color(3), () -> a.open(() -> a.explorer.menu("")));
        a.body = page;
    }

    private void section(int at) {
        String[] head = MENU[at].substring(1).split("\\|");
        a.screen(Ui.split(head[0])[1], head[1]);
        for (int i = at + 1; i < MENU.length && !MENU[i].startsWith("#"); i++) {
            String[] p = MENU[i].split("\\|");
            a.card(p[0] + "\n" + p[2], a.color(3), () -> a.open(() -> a.explorer.menu(p[1])));
        }
    }
}
