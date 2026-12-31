package iq.home.commander;

import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.TextView;
import java.util.regex.*;
import org.json.*;

/** مربعات الشرح والمثال والتراجع تحت خانة كتابة الأمر، وتتحدث وأنت تكتب. */
final class Writer {
    // الخاصية|شنو تعني|مثال لقيمتها
    private static final String[] ARGS = {
        "name|اسم من اختيارك، إنكليزي بدون فراغات|test1", "comment|ملاحظة حتى تعرفه بعدين|mine1", "disabled|yes = مطفي، no = شغال|no",
        "mac-address|رقم كرت الجهاز، تلگاه بشاشة الأجهزة|AA:BB:CC:DD:EE:FF", "address|عنوان IP. بقسم ip/address يحتاج /24 بالأخير|192.168.88.50",
        "src-address|عنوان الجهاز المرسل|192.168.88.50", "dst-address|العنوان المقصود|8.8.8.8", "interface|اسم المنفذ من قسم interface|ether2",
        "master-interface|شبكة الواي فاي الأم|wifi1", "ssid|اسم الواي فاي اللي يظهر بالموبايل|MyHome", "passphrase|رمز الواي فاي، 8 أحرف على الأقل|Ab12345678",
        "authentication-types|نوع حماية الواي فاي|wpa2-psk,wpa3-psk", "password|كلمة السر|Ab12345678", "user|اسم المستخدم|ahmed", "group|صلاحية المستخدم: read للقراءة، full كاملة|read",
        "chain|مكان القاعدة: input للراوتر، forward للأجهزة، dstnat لفتح بورت|forward", "action|شنو يصير: accept يسمح، drop يمنع|drop", "protocol|نوع الاتصال|tcp",
        "dst-port|رقم البورت المقصود|8080", "src-port|بورت المرسل|5000", "to-addresses|الجهاز الداخلي اللي يتحول إله|192.168.88.50", "to-ports|بورت الجهاز الداخلي|80",
        "list|اسم قائمة العناوين|blocked", "max-limit|أقصى سرعة: رفع/تنزيل|5M/10M", "target|الجهاز اللي تحدد سرعته|192.168.88.50/32", "gateway|عنوان البوابة|192.168.88.1",
        "servers|خوادم DNS|1.1.1.1,8.8.8.8", "ranges|مدى العناوين|192.168.50.10-192.168.50.100", "interval|كل شكد يتكرر|1d", "start-time|وقت البدء|04:00:00",
        "on-event|الأمر اللي ينفذه المجدول|/system reboot", "host|عنوان الجهاز المراقب|192.168.88.10", "port|رقم البورت|8080", "bridge|اسم الجسر|bridge",
        "vlan-id|رقم الشبكة المعزولة من 1 إلى 4094|20", "mtu|أكبر حجم حزمة. اتركه إذا ما تعرفه|1500", "count|عدد المرات|4", "where|شرط تصفية|name=wifi1", "file|اسم الملف|backup1",
        "country|البلد، يحدد القنوات المسموحة|Iraq", "frequency|تردد الواي فاي. اتركه حتى يختار وحده|5180", "steering.wnm|يساعد الموبايل ينتقل لنقطة واي فاي أحسن. للمتقدمين|yes"};

    private final MainActivity a;
    private TextView about, example, undo;
    private String path, verb;
    private EditText cmd;
    private String undoScript;
    Writer(MainActivity a) { this.a = a; }

    static String hole(String n) {
        String s = n.toLowerCase();
        String[][] h = {{"mac", "mac-address"}, {"رمز", "passphrase"}, {"password", "password"}, {"مرور", "password"}, {"ssid", "ssid"},
            {"بورت", "port"}, {"port", "port"}, {"منفذ", "interface"}, {"interface", "interface"}, {"عنوان", "address"}, {"ip", "address"},
            {"address", "address"}, {"سرعة", "max-limit"}, {"مستخدم", "user"}, {"user", "user"}, {"اسم", "name"}, {"name", "name"}, {"عدد", "count"}, {"ملف", "file"}};
        for (String[] e : h)
            if (s.contains(e[0])) {
                String[] p = arg(e[1]);
                return p[1] + ". مثال: " + p[2];
            }
        return "القيمة اللي يطلبها اسم الخانة.";
    }

    static String[] arg(String k) {
        for (String k2 : new String[]{k, k.substring(k.lastIndexOf('.') + 1)})
            for (String e : ARGS) {
                String[] p = e.split("\\|");
                if (p[0].equals(k2)) return p;
            }
        return null;
    }

    void attach(EditText field, String menuPath, String name) {
        cmd = field;
        path = menuPath;
        verb = name;
        a.text("📘 الشرح", 17, a.color(3));
        about = a.card("…", a.color(3), null);
        a.text("✍️ مثال: شنو أكتب", 17, a.color(3));
        example = a.card("…", a.color(3), null);
        a.button("📝 حط المثال بخانة الأمر (بعدها بدّل القيم)", a.color(4), () -> {
            String k = lastKey();
            String[] p = arg(k);
            String t = cmd.getText().toString();
            if (p != null && t.endsWith("=")) cmd.append(p[2]);
            else a.message("مثال", "اضغط أولاً على خيار من القائمة جوه حتى ينكتب ويا =");
        });
        a.button("📡 شنو القيم المسموحة؟ (من الراوتر)", a.color(2), this::ask);
        a.text("↩️ كيف أتراجع", 17, a.color(3));
        undo = a.card("…", a.color(3), null);
        a.button("↩️ نفذ التراجع", a.color(4), () -> {
            if (undoScript == null) a.message("التراجع", undo.getText().toString());
            else a.open(() -> a.command(new ToolsHelper.Cmd("تراجع", undoScript, false)));
        });
        cmd.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int x, int y, int z) { }
            public void onTextChanged(CharSequence s, int x, int y, int z) { }
            public void afterTextChanged(Editable s) { update(); }
        });
        update();
    }

    private String lastKey() {
        Matcher m = Pattern.compile("([a-z0-9.\\-]+)=").matcher(cmd.getText());
        String k = "";
        while (m.find()) k = m.group(1);
        return k;
    }

    private String value(String k) {
        Matcher m = Pattern.compile("(?<=\\s)" + k + "=(\"[^\"]+\"|[^\\s\"]+)").matcher(cmd.getText());
        return m.find() ? m.group(1) : null;
    }

    private void update() {
        String k = lastKey(), where = Forms.guide(path);
        String[] p = arg(k);
        about.setText(k.isEmpty() ? (where.isEmpty() ? "اضغط على أي خيار جوه، ويطلع هنا شرحه ومثاله." : where)
            : k + ": " + (p == null ? "ما عندي شرح مؤكد لهذا الخيار. إذا ما تعرفه لا تضيفه، مو ضروري." : p[1]));
        String base = "/" + path.replace('/', ' ') + " " + verb;
        example.setText(p != null ? "بعد = اكتب مثلاً:\n" + k + "=" + p[2]
            : k.isEmpty() ? (verb.equals("add") ? Forms.example(path) : base) : "اضغط «القيم المسموحة» حتى الراوتر يگلك.");
        undoScript = null;
        String menu = "/" + path.replace('/', ' ');
        if (verb.equals("print") || verb.equals("export")) undo.setText("هذا عرض فقط، ما يغير شي.");
        else if (verb.equals("add")) {
            String n = value("name"), c = value("comment");
            if (n != null) undoScript = menu + " remove [find name=" + n + "]";
            else if (c != null) undoScript = menu + " remove [find comment=" + c + "]";
            undo.setText(undoScript == null ? "أضف name=test1 أو comment=mine1 لأمرك، وهنا يطلع أمر التراجع جاهز."
                : "بعد التنفيذ، هذا يحذف اللي ضفته:\n" + undoScript);
        } else if (verb.equals("enable") || verb.equals("disable")) {
            String t = cmd.getText().toString().trim();
            undoScript = t.replaceFirst(" " + verb + "(?= |$)", verb.equals("enable") ? " disable" : " enable");
            undo.setText("العكس:\n" + undoScript);
        } else if (verb.equals("remove")) undo.setText("الحذف ما يرجع. قبل التنفيذ نفذ print وصوّر العنصر.");
        else undo.setText("قبل التنفيذ نفذ:\n" + menu + " print detail\nوصوّر القيمة القديمة. للتراجع اكتب نفس أمرك بالقيمة القديمة.");
    }

    private void ask() {
        try {
            String body = new JSONObject().put("request", "completion").put("input", cmd.getText().toString()).toString();
            a.request("POST", "console/inspect", body, r -> {
                JSONArray list = new JSONArray(r);
                StringBuilder out = new StringBuilder();
                for (int i = 0; i < list.length() && i < 60; i++) {
                    JSONObject o = list.getJSONObject(i);
                    String v = o.optString("completion");
                    if (o.optString("show").equals("false") || !v.matches(".*[A-Za-z0-9].*")) continue;
                    out.append("• ").append(v).append('\n');
                }
                a.message("القيم المسموحة", out.length() == 0 ? "هاي خانة حرة: اكتب قيمتك مثل المثال." : out.toString());
            });
        } catch (Exception e) { a.message("خطأ", String.valueOf(e.getMessage())); }
    }
}
