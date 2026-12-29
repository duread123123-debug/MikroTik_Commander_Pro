package iq.home.commander;

import android.widget.EditText;
import org.json.JSONArray;
import org.json.JSONObject;

/** يقرأ كل قوائم وأوامر الراوتر من الجهاز نفسه عبر console/inspect. */
final class Explorer {
    private static final String INFO = "ip=العناوين والحماية وخدمات IPv4;ipv6=إعدادات IPv6;interface=المنافذ والأنفاق والواي فاي;system=النظام والصيانة;tool=أدوات الفحص;routing=التوجيه المتقدم;queue=تحديد السرعة;ppp=اتصالات PPPoE و VPN;user=مستخدمو الراوتر وصلاحياتهم;log=سجل الأحداث;file=ملفات الراوتر;firewall=جدار الحماية;filter=قواعد السماح والمنع;nat=تحويل العناوين وفتح البورتات;mangle=وسم الحزم;raw=قواعد قبل تتبع الاتصال;address-list=قوائم عناوين للقواعد;connection=الاتصالات الحالية;address=عناوين IP;dhcp-server=يوزع العناوين على الأجهزة;dhcp-client=يأخذ العنوان من المزود;lease=الأجهزة التي أخذت عنواناً;dns=ترجمة أسماء المواقع;route=جدول المسارات;service=خدمات إدارة الراوتر;pool=مجموعات العناوين;arp=ربط IP مع MAC;neighbor=أجهزة MikroTik المجاورة;hotspot=بوابة دخول للضيوف;ipsec=تشفير VPN;cloud=الاسم الديناميكي DDNS;upnp=فتح بورتات تلقائي;bridge=دمج المنافذ;wifi=الشبكة اللاسلكية;ethernet=المنافذ السلكية;vlan=تقسيم الشبكة;wireguard=VPN حديث;package=حزم النظام وتحديثها;backup=النسخ الاحتياطي;scheduler=مهام مجدولة;script=سكربتات;clock=الوقت;ntp=ضبط الوقت تلقائياً;certificate=الشهادات;logging=إعداد السجل;health=الحرارة والفولتية;resource=موارد الجهاز;identity=اسم الراوتر;container=الحاويات;disk=وحدات التخزين;radius=مصادقة مركزية;snmp=مراقبة خارجية;print=عرض;add=إضافة;set=تعديل;remove=حذف;enable=تفعيل;disable=تعطيل;move=تغيير الترتيب;export=تصدير الإعدادات;find=بحث داخلي;get=قراءة قيمة;monitor=مراقبة حية;reset=إعادة ضبط;comment=ملاحظة";
    private final MainActivity a;
    Explorer(MainActivity a) { this.a = a; }

    static String info(String name) {
        for (String p : INFO.split(";")) if (p.startsWith(name + "=")) return p.substring(name.length() + 1);
        return "";
    }

    private void inspect(String request, String path, MainActivity.Done done) {
        try {
            a.request("POST", "console/inspect", new JSONObject().put("request", request).put("path", path.replace('/', ',')).toString(), done);
        } catch (Exception e) { a.message("خطأ", String.valueOf(e.getMessage())); }
    }

    void menu(String path) {
        a.screen(path.isEmpty() ? "🗂 كل قوائم الراوتر" : "/" + path, path.isEmpty() ? "مقروءة من جهازك وإصدارك" : info(path.substring(path.lastIndexOf('/') + 1)));
        inspect("child", path, r -> {
            JSONArray list = new JSONArray(r);
            for (int i = 0; i < list.length(); i++) {
                JSONObject o = list.getJSONObject(i);
                if (!o.optString("type").equals("child")) continue;
                String name = o.optString("name"), type = o.optString("node-type"), sub = path.isEmpty() ? name : path + "/" + name;
                if (type.equals("cmd")) {
                    if (name.equals("print") && !path.isEmpty())
                        a.button("📋 عرض وتعديل الإعدادات", a.color(2), () -> a.open(() -> a.tool(new ToolsHelper.Tool(path, path, info(path.substring(path.lastIndexOf('/') + 1)), new ToolsHelper.Cmd[0]))));
                    a.card("⚡ " + name + "  " + info(name), a.color(2), () -> a.open(() -> command(path, name)));
                } else if (!type.equals("arg")) {
                    a.card("📁 " + name + (info(name).isEmpty() ? "" : "\n" + info(name)), a.color(3), () -> a.open(() -> menu(sub)));
                }
            }
        });
    }

    private void command(String path, String name) {
        String line = (path.isEmpty() ? "/" + name : "/" + path.replace('/', ' ') + " " + name);
        a.screen(line, info(name));
        EditText args = a.field("الخيارات، مثل: disabled=no", "");
        args.setTextDirection(android.view.View.TEXT_DIRECTION_LTR);
        a.button("تنفيذ", a.color(2), () -> {
            String x = args.getText().toString().trim();
            a.execute((line + " " + x).trim(), name.equals("print") && x.isEmpty());
        });
        a.text("الخيارات المتاحة (شرح الراوتر بالإنكليزي)", 16, a.color(4));
        inspect("syntax", path.isEmpty() ? name : path + "/" + name, r -> {
            JSONArray list = new JSONArray(r);
            for (int i = 0; i < list.length(); i++) {
                JSONObject o = list.getJSONObject(i);
                a.text(o.optString("symbol") + "  " + o.optString("text"), 13, a.color(3)).setTextDirection(android.view.View.TEXT_DIRECTION_LTR);
            }
        });
    }
}
