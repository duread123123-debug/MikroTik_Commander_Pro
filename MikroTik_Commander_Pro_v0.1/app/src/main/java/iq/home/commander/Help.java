package iq.home.commander;

import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import java.util.*;

/** «اشرحلي»: يشرح كل شي ظاهر بالشاشة، وقاموس لكل المصطلحات. */
final class Help {
    // الكلمة (وبدائلها بفاصلة) = الشرح
    private static final String[] WORDS = {
        "ip address,address,العنوان=رقم الجهاز بالشبكة، مثل رقم البيت", "mac,mac-address=رقم ثابت لكرت الشبكة، يميز كل جهاز",
        "gateway,البوابة=الباب اللي يطلع منه النت، عادة الراوتر أو المزود", "dns,servers=يحول اسم الموقع إلى عنوان",
        "dhcp=يوزع العناوين على الأجهزة تلقائياً", "lease,leases=عنوان محجوز لجهاز لمدة معينة", "pool,address-pool,ranges=مجموعة العناوين اللي تتوزع",
        "nat=يطلع كل أجهزتك للنت بعنوان واحد", "masquerade=نوع NAT اللي يشغل النت للأجهزة. لا تحذفه", "dst-nat=فتح بورت من برّه لجهاز داخلي",
        "firewall,الحماية=حارس يقرر منو يدخل ومنو لا", "filter=قواعد السماح والمنع", "mangle=يعلّم على البيانات حتى تتعامل وياها قواعد ثانية",
        "chain,السلسلة=مكان تطبيق القاعدة: input للراوتر، forward للي يمر منه، output للطالع منه", "accept=اسمح", "drop=امنع بدون رد", "reject=امنع وگله مرفوض",
        "protocol,البروتوكول=طريقة الكلام: tcp مضمون، udp سريع، icmp للـ ping", "port,dst-port,src-port,المنفذ=رقم باب الخدمة، مثل 80 للمواقع",
        "src-address,المصدر=منو دز", "dst-address=لوين رايح", "interface,الواجهة=منفذ كيبل أو واي فاي", "ether1=أول منفذ، عادة يروح عليه كيبل المزود",
        "bridge,الجسر=يجمع المنافذ بشبكة وحدة", "vlan,vlan-id=تقسيم الشبكة إلى أقسام معزولة", "wifi,الواي فاي=الشبكة اللاسلكية",
        "ssid,اسم الشبكة=الاسم اللي يظهر بالموبايل", "passphrase,password,كلمة المرور=الرمز السري", "channel,القنوات=التردد اللي يبث عليه الواي فاي",
        "signal,الإشارة=قوة الواي فاي، الأقرب للصفر أحسن", "pppoe=دخولك للمزود باسم ورمز", "wireguard=نفق مشفر تدخل بيه لبيتك من برّه",
        "vpn=اتصال مشفر", "peer,peers=جهاز مسموح له يدخل بالنفق", "public-key=مفتاح عام، تنطيه للطرف الثاني", "allowed-address=العناوين المسموحة بالنفق",
        "ipv6=الجيل الجديد من العناوين", "route,routes,المسارات=خارطة تقول من وين يطلع كل اتصال", "queue,queues,max-limit=تحديد أقصى سرعة",
        "fasttrack=يسرّع الاتصالات بس يتجاوز التحديد", "mtu=أكبر حجم لحزمة البيانات", "ping=يقيس توصل لمكان وبكم ملي ثانية",
        "traceroute=يبين الطريق خطوة خطوة", "torch=يبين منو يسحب النت هسه", "cpu-load,المعالج=شغل عقل الراوتر، إذا ظل فوق 80% أكو مشكلة",
        "memory,free-memory,الذاكرة=ذاكرة الراوتر المؤقتة", "uptime=من شوكت الراوتر شغال", "version=إصدار نظام الراوتر",
        "scheduler=ينفذ أمر بوقت محدد", "script,السكربت=أوامر محفوظة تنفذ سوه", "log,السجل=دفتر يكتب كل شي صار",
        "backup,النسخة=صورة من الإعدادات ترجعها وقت الخراب", "reboot=إعادة تشغيل، النت يوقف دقيقة", "reset=مسح الإعدادات. خطر",
        "upgrade,التحديث=تحديث النظام، لا تطفي الكهرباء وقته", "enable=تشغيل", "disable,disabled,معطّل=إيقاف بدون حذف", "remove=حذف",
        "add=إضافة", "set=تعديل", "print=عرض فقط، آمن", "dynamic,تلقائي=انضاف وحده من النظام", "running,متصل=شغال هسه", "invalid=إعداد بيه غلط وما يشتغل",
        "comment,ملاحظة=اسم تكتبه حتى تتذكر", "service,services=أبواب إدارة الراوتر", "telnet,ftp=خدمات قديمة غير مشفرة، طفيها",
        "ssh=دخول مشفر بالأوامر", "winbox=برنامج إدارة MikroTik", "www,www-ssl=الباب اللي يتصل منه هذا التطبيق. لا تطفيه",
        "user,group=المستخدمين وصلاحياتهم", "upnp=يخلي البرامج تفتح بورتات وحدها. الأفضل مطفي", "proxy,socks=وسيط، إذا ما شغلته أنت فهذا مؤشر اختراق",
        "nas=جهاز تخزين الملفات بالشبكة", "docker,container,الحاويات=برامج معزولة تشتغل على الجهاز", "netwatch=يراقب جهاز وينبهك إذا انقطع",
        "ntp=يضبط الوقت تلقائياً", "qr=مربع تصوره بالموبايل ويتصل", "الوضع الآمن,safe mode=إذا انقطعت يتراجع الراوتر عن التغييرات"};

    private final MainActivity a;
    private String search = "";
    Help(MainActivity a) { this.a = a; }

    private static void collect(View v, List<String> all, List<String> clicks) {
        if (v instanceof TextView && !(v instanceof EditText)) {
            String s = ((TextView) v).getText().toString();
            all.add(s);
            if (v.hasOnClickListeners() && !s.startsWith("❓")) clicks.add(s.split("\n")[0]);
        }
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) collect(((ViewGroup) v).getChildAt(i), all, clicks);
    }

    private static boolean has(String text, String keys) {
        for (String k : keys.split(","))
            if (java.util.regex.Pattern.compile("(?<![a-z\\-])" + java.util.regex.Pattern.quote(k) + "(?![a-z\\-])").matcher(text).find()) return true;
        return false;
    }

    void explain(String title, View page) {
        List<String> all = new ArrayList<>(), clicks = new ArrayList<>();
        all.add(title);
        collect(page, all, clicks);
        String text = String.join(" \n ", all).toLowerCase();
        a.open(() -> {
            a.screen("❓ شرح: " + title, "كل شي شفته بالشاشة");
            a.text("الكلمات", 18, a.color(3));
            for (String w : WORDS) {
                String[] p = w.split("=", 2);
                if (has(text, p[0])) a.card("🔤 " + p[0].split(",")[0] + ": " + p[1], a.color(3), null);
            }
            a.text("الأزرار والبطاقات", 18, a.color(3));
            Set<String> seen = new HashSet<>();
            for (String c : clicks) {
                List<SmartSearch.Item> found = a.coach.find(c);
                if (!found.isEmpty() && seen.add(found.get(0).title)) {
                    a.text("«" + c + "» أقرب شرح إله:", 13, a.color(4));
                    a.coach.card(found.get(0));
                }
            }
            a.button("✨ اسأل الذكاء عن هاي الشاشة", a.color(2),
                () -> a.ai.ask("اشرحلي كل زر بهاي الشاشة وشنو يسوي: " + title + "، الأزرار: " + String.join("، ", clicks)));
            a.button("📖 القاموس كله", a.color(4), () -> a.open(this::dictionary));
        });
    }

    private void dictionary() {
        a.screen("📖 القاموس", "كل مصطلح بالعربي");
        EditText q = a.field("دور على كلمة", search);
        a.button("🔎 دور", a.color(2), () -> { search = q.getText().toString().trim().toLowerCase(); a.refresh(); });
        for (String w : WORDS)
            if (w.toLowerCase().contains(search)) a.card("🔤 " + w.replaceFirst("=", "\n"), a.color(3), null);
    }
}
