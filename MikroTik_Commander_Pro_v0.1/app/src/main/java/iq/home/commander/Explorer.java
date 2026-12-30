package iq.home.commander;

import android.widget.EditText;
import org.json.JSONArray;
import org.json.JSONObject;

/** يقرأ كل قوائم وأوامر الراوتر من الجهاز نفسه عبر console/inspect. */
final class Explorer {
    private static final String INFO = "ip=العناوين والحماية وخدمات IPv4;ipv6=إعدادات IPv6;interface=المنافذ والأنفاق والواي فاي;system=النظام والصيانة;tool=أدوات الفحص;routing=التوجيه المتقدم;queue=تحديد السرعة;ppp=اتصالات PPPoE و VPN;user=مستخدمو الراوتر وصلاحياتهم;log=سجل الأحداث;file=ملفات الراوتر;firewall=جدار الحماية;filter=قواعد السماح والمنع;nat=تحويل العناوين وفتح البورتات;mangle=وسم الحزم;raw=قواعد قبل تتبع الاتصال;address-list=قوائم عناوين للقواعد;connection=الاتصالات الحالية;address=عناوين IP;dhcp-server=يوزع العناوين على الأجهزة;dhcp-client=يأخذ العنوان من المزود;lease=الأجهزة التي أخذت عنواناً;dns=ترجمة أسماء المواقع;route=جدول المسارات;service=خدمات إدارة الراوتر;pool=مجموعات العناوين;arp=ربط IP مع MAC;neighbor=أجهزة MikroTik المجاورة;hotspot=بوابة دخول للضيوف;ipsec=تشفير VPN;cloud=الاسم الديناميكي DDNS;upnp=فتح بورتات تلقائي;bridge=دمج المنافذ;wifi=الشبكة اللاسلكية;ethernet=المنافذ السلكية;vlan=تقسيم الشبكة;wireguard=VPN حديث;package=حزم النظام وتحديثها;backup=النسخ الاحتياطي;scheduler=مهام مجدولة;script=سكربتات;clock=الوقت;ntp=ضبط الوقت تلقائياً;certificate=الشهادات;logging=إعداد السجل;health=الحرارة والفولتية;resource=موارد الجهاز;identity=اسم الراوتر;container=الحاويات;disk=وحدات التخزين;radius=مصادقة مركزية;snmp=مراقبة خارجية;print=عرض;add=إضافة;set=تعديل;remove=حذف;enable=تفعيل;disable=تعطيل;move=تغيير الترتيب;export=تصدير الإعدادات;find=بحث داخلي;get=قراءة قيمة;monitor=مراقبة حية;app=تطبيقات الراوتر;console=إعدادات الطرفية;port=المنافذ التسلسلية;mpls=شبكات المزودين;partitions=أقسام التخزين;special-login=دخول خاص;ping=فحص الاتصال;password=تغيير كلمة المرور;beep=صوت تنبيه;blink=ومض ضوء للتعرف على الجهاز;reset=إعادة ضبط;comment=ملاحظة";
    private static final String ARGS = "address=عنوان IP;interface=المنفذ;name=الاسم;comment=ملاحظة;disabled=معطل (yes/no);chain=مسار القاعدة: input للراوتر، forward للمار;action=ماذا تفعل القاعدة;src-address=عنوان المصدر;dst-address=عنوان الوجهة;protocol=البروتوكول tcp/udp;dst-port=بورت الوجهة;src-port=بورت المصدر;in-interface=المنفذ الداخل;out-interface=المنفذ الخارج;in-interface-list=مجموعة الدخول;out-interface-list=مجموعة الخروج;to-addresses=العنوان المحول إليه;to-ports=البورت المحول إليه;src-mac-address=MAC المصدر;mac-address=عنوان MAC;gateway=البوابة;servers=السيرفرات;target=الهدف;max-limit=أقصى سرعة رفع/تنزيل;password=كلمة المرور;group=مجموعة الصلاحيات;list=القائمة;ssid=اسم الشبكة;master-interface=الواجهة الأم;vlan-id=رقم VLAN;bridge=الجسر;count=عدد المرات;interval=الفاصل الزمني;detail=تفاصيل كاملة;where=شرط التصفية;file=حفظ في ملف;numbers=رقم العنصر أو اسمه;place-before=ضعها قبل قاعدة;timeout=مدة الصلاحية;pool=مجموعة العناوين;lease-time=مدة العنوان;mtu=أكبر حجم حزمة;distance=أولوية المسار";
    private static final String VERBS = "print=يعرض المعلومات فقط ولا يغير شيئاً;add=يضيف عنصراً جديداً;set=يغير إعدادات موجودة;remove=يحذف عنصراً، ولا يمكن التراجع;enable=يشغل عنصراً معطلاً;disable=يوقف عنصراً بدون حذفه;move=يغير ترتيب العناصر، والترتيب مهم في الحماية;export=يخرج الإعدادات كنص;find=يبحث ويرجع رقم العنصر، يستخدم داخل أمر آخر;get=يقرأ قيمة واحدة;comment=يضيف ملاحظة على عنصر;unset=يمسح قيمة خاصية;reset-counters=يصفر العدادات;monitor=يعرض الحالة لحظياً;edit=تعديل نص طويل، لا يعمل من التطبيق;reset=يرجع القيم للافتراضي;make-static=يثبت العنوان;scan=يبحث عن الشبكات القريبة;ping=يفحص الوصول لعنوان;reboot=يعيد تشغيل الراوتر;shutdown=يطفئ الراوتر";
    /** المسار | العنوان | الأمر | الشرح */
    static final String[] EXAMPLES = {
        "ip/address|عرض العناوين|/ip address print|يعرض عنوان كل منفذ.",
        "ip/address|إضافة عنوان|/ip address add address={العنوان مثل 192.168.10.1/24} interface={المنفذ}|يعطي المنفذ عنواناً جديداً.",
        "ip/dhcp-server|الأجهزة المتصلة|/ip dhcp-server lease print|كل جهاز أخذ عنواناً مع اسمه وMAC.",
        "ip/dhcp-server|تثبيت عنوان جهاز|/ip dhcp-server lease make-static [find where address={IP الجهاز}]|يبقى الجهاز على نفس العنوان دائماً.",
        "ip/dhcp-client|حالة عنوان المزود|/ip dhcp-client print detail|يبين العنوان والبوابة وحالة الاتصال.",
        "ip/dns|عرض الإعدادات|/ip dns print|سيرفرات DNS الحالية.",
        "ip/dns|تغيير DNS|/ip dns set servers={السيرفرات مثل 1.1.1.1,8.8.8.8}|يغير السيرفرات التي تترجم أسماء المواقع.",
        "ip/dns|مسح الذاكرة|/ip dns cache flush|يحل مشكلة موقع تغير عنوانه.",
        "ip/firewall|عرض قواعد الحماية|/ip firewall filter print stats|القواعد وعدد الحزم التي طبقت عليها.",
        "ip/firewall|منع جهاز من الإنترنت|:local r [/ip firewall filter find where dynamic=no]; :if ([:len $r] > 0) do={/ip firewall filter add chain=forward src-address={IP الجهاز} action=drop comment=app-drop place-before=($r->0)} else={/ip firewall filter add chain=forward src-address={IP الجهاز} action=drop comment=app-drop}|يحجب مرور هذا العنوان (IPv4 فقط).",
        "ip/firewall|رفع هذا المنع|/ip firewall filter remove [find where comment='app-drop']|يحذف قواعد المنع التي أضافها التطبيق من هنا.",
        "ip/firewall|فتح بورت|/ip firewall nat add chain=dstnat in-interface-list=WAN protocol=tcp dst-port={البورت الخارجي} action=dst-nat to-addresses={IP الجهاز} to-ports={البورت الداخلي}|يوصل جهازاً داخلياً من الإنترنت. انتبه: يعرضه للخطر.",
        "ip/route|المسارات|/ip route print|الطرق التي تسلكها البيانات.",
        "ip/service|خدمات الإدارة|/ip service print|طرق الدخول للراوتر ومنافذها.",
        "ip/service|إطفاء Telnet و FTP|/ip service disable telnet,ftp|خدمتان غير مشفرتين لا تحتاجهما غالباً.",
        "ip/cloud|تفعيل DDNS|/ip cloud set ddns-enabled=yes|يعطي الراوتر اسماً ثابتاً من الإنترنت.",
        "interface|عرض المنافذ|/interface print|حرف R يعني متصل و X يعني معطل.",
        "interface|سرعة منفذ الآن|/interface monitor-traffic {المنفذ} once|مقدار التنزيل والرفع لحظياً.",
        "interface/wifi|عرض الواي فاي|/interface wifi print detail|الشبكات واسمها وإعداداتها.",
        "interface/wifi|الأجهزة على الواي فاي|/interface wifi registration-table print|مع قوة الإشارة، الأقرب للصفر أفضل.",
        "interface/wifi|إطفاء شبكة|/interface wifi disable {اسم الواجهة مثل wifi1}|يوقف البث. قد يقطعك إذا كنت عليها.",
        "interface/wifi|تشغيل شبكة|/interface wifi enable {اسم الواجهة مثل wifi1}|يعيد البث.",
        "interface/ethernet|حالة المنافذ السلكية|/interface ethernet print detail|السرعة والإعدادات لكل منفذ.",
        "interface/bridge|منافذ الجسر|/interface bridge port print|المنافذ المدمجة بشبكة واحدة.",
        "system|إعادة التشغيل|/system reboot|ينقطع الإنترنت حتى يشتغل من جديد.",
        "system|موارد الجهاز|/system resource print|المعالج والذاكرة ومدة التشغيل والإصدار.",
        "system/package|فحص التحديثات|/system package update check-for-updates|يقارن إصدارك بأحدث إصدار بدون تثبيت.",
        "system/identity|تغيير اسم الراوتر|/system identity set name={الاسم}|الاسم الظاهر على الشبكة.",
        "system/clock|توقيت بغداد|/system clock set time-zone-name=Asia/Baghdad|يضبط الوقت ليصح السجل والمهام.",
        "system/backup|نسخة احتياطية|/system backup save name={اسم النسخة}|تحفظ كل الإعدادات بملف على الراوتر.",
        "system/scheduler|إعادة تشغيل يومية|/system scheduler add name=daily-reboot start-time=04:00:00 interval=1d on-event='/system reboot'|يعيد تشغيل الراوتر كل يوم 4 فجراً.",
        "queue|تحديد سرعة جهاز|/queue simple add name={اسم القاعدة} target={IP الجهاز} max-limit={الرفع مثل 5M}/{التنزيل مثل 20M}|سقف للسرعة. مع FastTrack قد لا يعمل.",
        "queue|عرض التحديدات|/queue simple print|القواعد الحالية.",
        "user|المستخدمون|/user print|حسابات الدخول للراوتر.",
        "user|من داخل الآن|/user active print|تعرف إذا أحد غيرك داخل.",
        "log|عرض السجل|/log print|كل أحداث الراوتر.",
        "file|عرض الملفات|/file print|النسخ الاحتياطية وباقي الملفات.",
        "tool|فحص الإنترنت|/ping 1.1.1.1 count=4|إذا رجعت ردود فالإنترنت يعمل.",
        "ipv6/address|عناوين IPv6|/ipv6 address print|عناوين الجيل الجديد على كل منفذ.",
        "ipv6/firewall|حماية IPv6|/ipv6 firewall filter print stats|قواعد الحماية الخاصة بـ IPv6.",
        "ip/arp|كل الأجهزة على الشبكة|/ip arp print|يربط كل IP بعنوان MAC.",
        "ip/neighbor|الأجهزة المجاورة|/ip neighbor print|راوترات وأجهزة تعلن عن نفسها.",
        "ip/pool|مجموعات العناوين|/ip pool print|المدى الذي يوزع منه DHCP.",
        "ip/upnp|إطفاء UPnP|/ip upnp set enabled=no|يمنع البرامج من فتح بورتات وحدها. بعض الألعاب تتأثر.",
        "ip/hotspot|المستخدمون النشطون|/ip hotspot active print|من داخل عبر بوابة الضيوف.",
        "interface/wireguard|واجهات VPN|/interface wireguard print|الواجهات ومنافذها ومفاتيحها العامة.",
        "interface/wireguard|الأجهزة المسموحة|/interface wireguard peers print|يبين آخر اتصال لكل جهاز.",
        "interface/vlan|عرض VLAN|/interface vlan print|الشبكات المقسمة.",
        "interface/pppoe-client|حالة PPPoE|/interface pppoe-client print|هل اتصال المزود شغال.",
        "ppp|المتصلون الآن|/ppp active print|اتصالات PPP و VPN الحالية.",
        "system/health|الحرارة|/system health print|حرارة الجهاز وما يدعمه من حساسات.",
        "system/routerboard|معلومات اللوحة|/system routerboard print|الموديل والسيريال وإصدار الإقلاع.",
        "system/ntp|مزامنة الوقت|/system ntp client set enabled=yes servers=pool.ntp.org|يضبط الساعة تلقائياً.",
        "system/script|السكربتات|/system script print|راجعها، سكربت لا تعرفه قد يكون اختراقاً.",
        "system/scheduler|المهام المجدولة|/system scheduler print|ما ينفذ تلقائياً ومتى.",
        "system/logging|إعداد السجل|/system logging print|أي الأحداث تسجل وأين.",
        "certificate|الشهادات|/certificate print|الشهادات وتاريخ انتهائها.",
        "disk|وحدات التخزين|/disk print|الفلاشة أو الهارد الموصول.",
        "routing|جداول التوجيه|/routing table print|للإعدادات المتقدمة.",
        "tool|من يستهلك الآن|/tool torch interface={المنفذ} duration=5|يعرض الاتصالات الحية على منفذ.",
        "tool|تتبع المسار|/tool traceroute address={العنوان} count=3|يبين أين يتوقف الاتصال.",
        "tool|إيقاظ جهاز|/tool wol mac={MAC الجهاز} interface=bridge|يشغل جهازاً مطفأ يدعم WOL.",
        "tool|فحص سرعة التنزيل|/tool fetch url={رابط ملف} output=none|ينزل الملف بدون حفظه ويستهلك من باقتك.",
        "interface/bridge|إضافة منفذ للجسر|/interface bridge port add bridge=bridge interface={المنفذ}|يضم المنفذ للشبكة الداخلية. لا تضف منفذ الإنترنت.",
        "interface/list|أعضاء المجموعات|/interface list member print|أي منفذ ضمن WAN أو LAN.",
        "ip/dhcp-server|مدة العنوان يوم|/ip dhcp-server set [find] lease-time=1d|يبقى العنوان محجوزاً للجهاز يوماً.",
        "ip/firewall|الاتصالات الحالية|/ip firewall connection print count-only|عدد الاتصالات المفتوحة الآن.",
        "ip/firewall|قوائم العناوين|/ip firewall address-list print|العناوين المجمعة المستخدمة بالقواعد.",
        "ip/ipsec|اتصالات IPsec|/ip ipsec active-peers print|الأنفاق المشفرة المتصلة.",
        "ip/proxy|حالة البروكسي|/ip proxy print|إذا مفعل وأنت لم تفعله فانتبه.",
        "ip/socks|حالة SOCKS|/ip socks print|المفروض مطفأ، تفعيله المجهول علامة اختراق.",
        "ip/smb|مشاركة الملفات|/ip smb print|حالة مشاركة الملفات بالشبكة.",
        "user|تغيير كلمة مرور مستخدم|/user set [find name={اسم المستخدم}] password='{كلمة المرور}'|غيرها دورياً ثم سجل دخول من جديد.",
        "container|عرض الحاويات|/container print|البرامج العاملة داخل الراوتر.",
        "snmp|حالة SNMP|/snmp print|للمراقبة الخارجية، أطفئه إن لم تحتجه.",
        "radius|سيرفرات RADIUS|/radius print|سيرفرات المصادقة المركزية."
    };
    private final MainActivity a;
    Explorer(MainActivity a) { this.a = a; }

    private static String look(String table, String name) {
        for (String p : table.split(";")) if (p.startsWith(name + "=")) return p.substring(name.length() + 1);
        return "";
    }
    static String info(String name) {
        String d = look(INFO, name);
        return d.isEmpty() ? Sections.name(name) : d;
    }
    private static ToolsHelper.Tool known(String path) {
        for (ToolsHelper.Group g : ToolsHelper.GROUPS)
            for (ToolsHelper.Tool t : g.tools) if (t.path.equals(path)) return t;
        return null;
    }
    private static String about(String path) {
        ToolsHelper.Tool t = known(path);
        return t != null ? t.desc : info(path.substring(path.lastIndexOf('/') + 1));
    }

    /** مكتبة الأوامر: زر لكل قسم، والبحث يعرض النتائج مباشرة. */
    void library() {
        a.screen("📚 مكتبة الأوامر", "اختر القسم أو ابحث");
        EditText q = a.field("بحث: DNS أو واي فاي أو reboot", "");
        android.widget.LinearLayout root = a.body, list = new android.widget.LinearLayout(a);
        list.setOrientation(android.widget.LinearLayout.VERTICAL);
        root.addView(list);
        MainActivity.Typed fill = key -> {
            list.removeAllViews();
            a.body = list;
            if (key.isEmpty()) sections();
            else {
                for (String e : Pack.ALL) if (!e.startsWith("#") && e.toLowerCase().contains(key)) packed(e);
                for (String e : EXAMPLES) {
                    String[] p = e.split("\\|");
                    if (e.toLowerCase().contains(key)) entry(p[1], p[2].replace('\'', '"'), p[3]);
                }
                for (ToolsHelper.Group g : ToolsHelper.GROUPS)
                    for (ToolsHelper.Tool t : g.tools)
                        for (ToolsHelper.Cmd c : t.cmds)
                            if ((c.title + c.script + t.desc + t.name).toLowerCase().contains(key)) entry(c.title, c.script, t.desc);
            }
            a.body = root;
        };
        a.watch(q, fill);
        fill.on("");
    }

    /** أمرا عرض لكل أداة في الدليل. */
    private void everyTool() {
        a.screen("🗃 أوامر كل الأدوات", "اختر الأداة");
        for (ToolsHelper.Group g : ToolsHelper.GROUPS) {
            boolean titled = false;
            for (ToolsHelper.Tool t : g.tools) {
                if (t.path.isEmpty()) continue;
                if (!titled) { a.text(g.icon + " " + g.name, 18, a.color(2)); titled = true; }
                String base = "/" + t.path.replace('/', ' ') + " print";
                a.card(t.name + "\n" + t.desc, a.color(3), () -> a.open(() -> {
                    a.screen(t.name, t.desc);
                    entry("عرض", base, "يعرض: " + t.desc);
                    entry("عرض كل التفاصيل", base + " detail", "قد لا تدعمه بعض القوائم.");
                    for (ToolsHelper.Cmd c : t.cmds) entry(c.title, c.script, t.desc);
                }));
            }
        }
    }

    private void sections() {
        a.button("🗃 أوامر كل الأدوات", a.color(2), () -> a.open(this::everyTool));
        java.util.List<String> names = new java.util.ArrayList<>();
        java.util.List<Runnable> opens = new java.util.ArrayList<>();
        for (int i = 0; i < Pack.ALL.length; i++) {
            if (!Pack.ALL[i].startsWith("#")) continue;
            int start = i, count = 0;
            while (start + count + 1 < Pack.ALL.length && !Pack.ALL[start + count + 1].startsWith("#")) count++;
            int total = count;
            String title = Pack.ALL[i].substring(1);
            names.add(title + "\n" + total + " أمر");
            opens.add(() -> a.open(() -> {
                a.screen(title, "🔍 فحص فقط  •  ⚡ يغير الإعدادات");
                for (int n = 1; n <= total; n++) packed(Pack.ALL[start + n]);
            }));
        }
        for (int i = 0; i + 1 < names.size(); i += 2) a.tiles(names.get(i), opens.get(i), names.get(i + 1), opens.get(i + 1));
        if (names.size() % 2 == 1) a.button(names.get(names.size() - 1), a.color(2), opens.get(names.size() - 1));
    }

    void packed(String e) {
        String[] p = e.split("\\|");
        String script = p[2].replace('\'', '"');
        boolean read = p[0].equals("?");
        a.card((read ? "🔍 " : "⚡ ") + p[1] + "\n" + p[3] + "\n" + script, a.color(3), () -> a.open(() -> a.command(new ToolsHelper.Cmd(p[1], script, read))));
    }

    private void entry(String title, String script, String why) {
        boolean read = script.matches("/[a-z0-9/ \\-]+ print( detail| stats| count-only)?") || script.startsWith("/ping ");
        a.card((read ? "🔍 " : "⚡ ") + title + "\n" + why + "\n" + script, a.color(3), () -> a.open(() -> a.command(new ToolsHelper.Cmd(title, script, read))));
    }

    private static String last(String path) { return path.substring(path.lastIndexOf('/') + 1); }

    /** يطابق القالب مع الأمر حتى بعد ملء خاناته. */
    private static boolean same(String template, String script) {
        StringBuilder regex = new StringBuilder();
        for (String part : template.replace('\'', '"').split("\\{[^}]*\\}", -1))
            regex.append(regex.length() == 0 ? "" : ".+?").append(java.util.regex.Pattern.quote(part));
        return script.matches(regex.toString());
    }

    /** شرح عربي لأي أمر: من الأمثلة، وإلا من أجزاء الأمر. */
    static String explain(String script) {
        for (String e : Pack.ALL) { String[] p = e.split("\\|"); if (p.length > 3 && same(p[2], script)) return p[1] + ": " + p[3]; }
        for (String e : EXAMPLES) { String[] p = e.split("\\|"); if (same(p[2], script)) return p[1] + ": " + p[3]; }
        for (ToolsHelper.Group g : ToolsHelper.GROUPS)
            for (ToolsHelper.Tool t : g.tools)
                for (ToolsHelper.Cmd c : t.cmds)
                    if (same(c.script, script)) return c.title + " — " + t.desc;
        for (ToolsHelper.Group g : ToolsHelper.GROUPS)
            for (ToolsHelper.Tool t : g.tools) {
                if (t.path.isEmpty()) continue;
                String base = "/" + t.path.replace('/', ' ') + " print";
                if (script.equals(base)) return "يعرض: " + t.desc;
                if (script.equals(base + " detail")) return "يعرض كل التفاصيل: " + t.desc;
            }
        StringBuilder out = new StringBuilder();
        for (String part : script.split(";")) {
            String where = "", what = "";
            for (String w : part.trim().split("[ /]+")) {
                if (!look(VERBS, w).isEmpty()) { what = look(VERBS, w); break; }
                if (!info(w).isEmpty()) where = info(w);
            }
            if (!what.isEmpty()) out.append("• ").append(what).append(where.isEmpty() ? "" : " (" + where + ")").append('\n');
        }
        return out.toString().trim();
    }

    private void examples(String path) {
        boolean title = false;
        for (String e : EXAMPLES) {
            String[] p = e.split("\\|");
            if (!p[0].equals(path)) continue;
            if (!title) { a.text("⭐ أوامر جاهزة مع الشرح", 18, a.color(3)); title = true; }
            String script = p[2].replace('\'', '"');
            boolean read = script.contains(" print") || script.startsWith("/ping");
            a.card((read ? "🔍 " : "⚡ ") + p[1] + "\n" + p[3] + "\n" + script, a.color(3), () -> a.open(() -> a.command(new ToolsHelper.Cmd(p[1], script, read))));
        }
    }

    private void inspect(String path, MainActivity.Done done) {
        try {
            a.request("POST", "console/inspect", new JSONObject().put("request", "child").put("path", path.replace('/', ',')).toString(), done);
        } catch (Exception e) { a.message("خطأ", String.valueOf(e.getMessage())); }
    }

    private static final String FIRST = " ip interface system ipv6 queue tool ppp user log file routing ";

    /** شاشة القائمة: الإعدادات، ثم الأقسام الفرعية، ثم أزرار الأوامر. */
    void menu(String path) {
        a.screen(path.isEmpty() ? "🗂 كل قوائم الراوتر" : "/" + path, path.isEmpty() ? "الأقسام المهمة أولاً" : about(path));
        if (!path.isEmpty()) a.card(Sections.guide(path), a.color(3), null);
        inspect(path, r -> {
            JSONArray list = new JSONArray(r);
            java.util.List<String> dirs = new java.util.ArrayList<>(), cmds = new java.util.ArrayList<>();
            for (int i = 0; i < list.length(); i++) {
                JSONObject o = list.getJSONObject(i);
                if (!o.optString("type").equals("child")) continue;
                String name = o.optString("name"), type = o.optString("node-type");
                if (type.equals("cmd")) cmds.add(name);
                else if (!type.equals("arg")) dirs.add(name);
            }
            java.util.Collections.sort(dirs, (x, y) -> rank(path, x) != rank(path, y) ? rank(path, x) - rank(path, y) : x.compareTo(y));
            if (!path.isEmpty()) {
                if (cmds.contains("print"))
                    a.button("📋 عرض وتعديل الإعدادات", a.color(2), () -> a.open(() -> a.tool(new ToolsHelper.Tool(path, path, about(path), new ToolsHelper.Cmd[0]))));
                a.tiles("⭐ أوامر جاهزة", () -> a.open(() -> ready(path, cmds)), "⚡ أوامر القائمة", () -> a.open(() -> all(path, cmds)));
                a.button("✍️ اكتب أمر بنفسك", a.color(4), () -> a.open(() -> write(path)));
            }
            if (!dirs.isEmpty()) a.text("📁 الأقسام (" + dirs.size() + ")", 18, a.color(3));
            for (int i = 0; i < dirs.size(); i += 2) {
                String x = dirs.get(i), px = path.isEmpty() ? x : path + "/" + x;
                if (i + 1 == dirs.size()) { a.card("📁 " + x + "\n" + about(px), a.color(3), () -> a.open(() -> menu(px))); break; }
                String y = dirs.get(i + 1), py = path.isEmpty() ? y : path + "/" + y;
                a.tiles(x + "\n" + info(x), () -> a.open(() -> menu(px)), y + "\n" + info(y), () -> a.open(() -> menu(py)));
            }
        });
    }

    private static int rank(String path, String name) {
        int i = path.isEmpty() ? FIRST.indexOf(" " + name + " ") : -1;
        return i < 0 ? 1000 : i;
    }

    private void write(String path) {
        String base = "/" + path.replace('/', ' ') + " ";
        a.screen("✍️ /" + path, "أكمل الأمر ثم اضغط تنفيذ");
        EditText own = a.field("", base);
        own.setSingleLine(false);
        own.setTextDirection(android.view.View.TEXT_DIRECTION_LTR);
        a.button("تنفيذ", a.color(2), () -> {
            String x = own.getText().toString().trim();
            if (!x.isEmpty()) a.execute(x, x.matches("/[a-z0-9/ \\-]+ print( detail)?"));
        });
    }

    private void ready(String path, java.util.List<String> cmds) {
        a.screen("⭐ أوامر جاهزة", "/" + path);
        String base = "/" + path.replace('/', ' ') + " ";
        examples(path);
        ToolsHelper.Tool k = known(path);
        if (k != null) for (ToolsHelper.Cmd c : k.cmds) entry(c.title, c.script, k.desc);
        a.text("🔍 عرض", 18, a.color(3));
        if (cmds.contains("print")) {
            entry("عرض مختصر", base + "print", look(VERBS, "print"));
            entry("كل التفاصيل", base + "print detail", "يعرض كل خاصية لكل عنصر.");
            entry("عدد العناصر", base + "print count-only", "رقم فقط بدون تفاصيل.");
        }
        if (cmds.contains("export")) entry("نسخ إعدادات القسم كنص", base + "export", look(VERBS, "export"));
        String[][] change = {{"disable", "تعطيل عنصر"}, {"enable", "تفعيل عنصر"}, {"remove", "حذف عنصر"}};
        a.text("⚡ تغيير", 18, a.color(3));
        for (String[] q : change)
            if (cmds.contains(q[0])) entry(q[1], base + q[0] + " {رقم أو اسم العنصر}", look(VERBS, q[0]));
    }

    private void all(String path, java.util.List<String> cmds) {
        a.screen("⚡ أوامر القائمة", "/" + path + "  •  اضغط لاختيار الخيارات");
        for (String name : cmds) {
            String d = look(VERBS, name).isEmpty() ? info(name) : look(VERBS, name);
            a.card("⚡ " + name + (d.isEmpty() ? "" : "\n" + d), a.color(2), () -> a.open(() -> command(path, name)));
        }
    }

    private void command(String path, String name) {
        String line = path.isEmpty() ? "/" + name : "/" + path.replace('/', ' ') + " " + name;
        String d = look(VERBS, name).isEmpty() ? info(name) : look(VERBS, name);
        a.screen(line, (d.isEmpty() ? "أمر خاص بهذه القائمة" : d) + (path.isEmpty() ? "" : "\nالقسم: " + info(last(path))));
        a.card("▶️ التشغيل: أضف الخيارات واضغط «تنفيذ».\n⏹ الإيقاف: " + (name.equals("print") ? "عرض فقط، ما يغير شي."
            : name.equals("enable") ? "استعمل disable على نفس العنصر." : name.equals("disable") ? "استعمل enable على نفس العنصر."
            : name.equals("remove") ? "الحذف ما يرجع بزر، خذ نسخة احتياطية قبله." : "راجع «سجل التراجع»، وسجل القيمة القديمة قبل التغيير."), a.color(3), null);
        a.text("الأمر (أضف الخيارات من الأسفل، واكتب القيمة بعد =)", 14, a.color(4));
        EditText cmd = a.field("", line);
        cmd.setSingleLine(false);
        cmd.setTextDirection(android.view.View.TEXT_DIRECTION_LTR);
        a.button("تنفيذ", a.color(2), () -> {
            String x = cmd.getText().toString().trim();
            a.execute(x, x.equals(line) && name.equals("print"));
        });
        a.text("الخيارات المتاحة (اضغط للإضافة)", 18, a.color(3));
        inspect(path.isEmpty() ? name : path + "/" + name, r -> {
            JSONArray list = new JSONArray(r);
            java.util.List<String> known = new java.util.ArrayList<>(), other = new java.util.ArrayList<>();
            for (int i = 0; i < list.length(); i++) {
                JSONObject o = list.getJSONObject(i);
                if (!o.optString("node-type").equals("arg")) continue;
                String k = o.optString("name");
                (look(ARGS, k).isEmpty() ? other : known).add(k);
            }
            int split = known.size();
            known.addAll(other);
            for (int i = 0; i < known.size(); i++) {
                if (i == split) a.text("خيارات متقدمة", 16, a.color(4));
                String k = known.get(i), m = look(ARGS, k);
                boolean flag = k.equals("detail") || k.equals("where");
                a.card("➕ " + k + (m.isEmpty() ? "" : "\n" + m), a.color(3), () -> {
                    cmd.append(" " + k + (flag ? "" : "="));
                    cmd.requestFocus();
                });
            }
        });
    }
}
