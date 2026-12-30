package iq.home.commander;

import java.util.*;

/** مطابقة ذكية: توحيد الحروف العربية، ومرادفات عربي/إنكليزي، وتحمل الأخطاء الإملائية. */
final class SmartMatch {
    /** كل سطر مجموعة كلمات بمعنى واحد. لإضافة مرادف جديد أضفه لسطره. */
    private static final String[] CONCEPTS = {
        "تنبيه,تنبيهات,اشعار,اشعارات,انذار,انذارات,اخطار,notification,alert,e-mail,email,بريد,sms,netwatch,توقف,انقطاع,جهاز جديد",
        "واي فاي,وايرلس,لاسلكي,لاسلكيه,wifi,wireless,ssid,شبكه الضيوف",
        "حمايه,امان,امن,جدار,جدار ناري,firewall,filter,منع,address-list,هجوم",
        "حجب,حظر,منع,قطع,block,drop,kid control,اطفال,access-list,اباحي",
        "سرعه,تحديد السرعه,queue,bandwidth,speed,limit",
        "بطء,بطيء,لاك,تقطيع,بنغ,ping,تاخير,استقرار",
        "جهاز,اجهزه,متصل,متصلين,متصلون,lease,arp,client,registration",
        "رمز,باسورد,كلمه السر,كلمه المرور,password,passphrase",
        "نسخ,نسخه,احتياطي,حفظ,استرجاع,backup,export,restore",
        "تحديث,اصدار,ترقيه,update,upgrade,package",
        "اعاده تشغيل,ريستارت,ريبوت,اطفاء,reboot,restart,shutdown,watchdog",
        "vpn,wireguard,ipsec,ppp,نفق,من الخارج,وصول من بعيد,عن بعد",
        "انترنت,نت,wan,pppoe,مزود,internet",
        "دي ان اس,dns,اسماء المواقع",
        "بورت,منفذ,منافذ,port,ethernet,interface,فتح بورت,nat,upnp",
        "عنوان,عناوين,ايبي,اي بي,ip,address,dhcp,pool",
        "سجل,لوك,احداث,اخطاء,log,logging",
        "حراره,فولتيه,temperature,health",
        "مراقبه,فحص,تشخيص,monitor,torch,traffic,استهلاك",
        "ملفات,ملف,تخزين,قرص,nas,disk,file,smb",
        "وقت,ساعه,تاريخ,clock,ntp",
        "جدوله,موعد,مهام,scheduler,script,سكربت",
        "مستخدم,مستخدمين,صلاحيات,user,radius",
        "توجيه,مسارات,route,routing,ospf,bgp",
        "مظهر,لون,الوان,خط,داكن,فاتح,theme,اطار"
    };

    static String norm(String s) {
        StringBuilder b = new StringBuilder(" ");
        for (char c : s.toLowerCase(Locale.ROOT).toCharArray()) {
            if ((c >= 0x064B && c <= 0x065F) || c == 'ـ' || c == 'ء') continue;
            if (c == 'أ' || c == 'إ' || c == 'آ') c = 'ا';
            else if (c == 'ة') c = 'ه';
            else if (c == 'ى' || c == 'ئ') c = 'ي';
            else if (c == 'ؤ') c = 'و';
            if (Character.isLetterOrDigit(c)) b.append(c);
            else if (b.charAt(b.length() - 1) != ' ') b.append(' ');
        }
        String[] words = b.toString().trim().split(" ");
        for (int i = 0; i < words.length; i++) {
            String w = words[i];
            if (w.length() > 4 && (w.startsWith("وال") || w.startsWith("بال"))) w = w.substring(3);
            else if (w.length() > 3 && (w.startsWith("ال") || w.startsWith("لل"))) w = w.substring(2);
            words[i] = w;
        }
        return String.join(" ", words);
    }

    private static final List<String[]> GROUPS = new ArrayList<>();
    static {
        for (String line : CONCEPTS) {
            String[] terms = line.split(",");
            for (int i = 0; i < terms.length; i++) terms[i] = norm(terms[i]);
            GROUPS.add(terms);
        }
    }

    /** الكلمات القصيرة تطابق كلمة كاملة، والأطول تطابق بداية كلمة. text محاط بمسافات. */
    private static boolean has(String text, String term) {
        boolean latin = term.charAt(0) < 128;
        if (term.length() <= (latin ? 3 : 2)) return text.contains(" " + term + " ");
        return latin ? text.contains(" " + term) : text.contains(term);
    }

    /** خطأ واحد: حرف ناقص أو زائد أو مبدل. */
    private static boolean near(String a, String b) {
        if (Math.abs(a.length() - b.length()) > 1) return false;
        int i = 0, j = 0, miss = 0;
        while (i < a.length() && j < b.length()) {
            if (a.charAt(i) == b.charAt(j)) { i++; j++; continue; }
            if (++miss > 1) return false;
            if (a.length() > b.length()) i++;
            else if (a.length() < b.length()) j++;
            else { i++; j++; }
        }
        return miss + (a.length() - i) + (b.length() - j) <= 1;
    }

    private static boolean matches(String typed, String term) {
        if (typed.equals(term)) return true;
        if (typed.length() >= 3 && term.startsWith(typed)) return true;
        return typed.length() >= 4 && term.length() >= 4 && near(typed, term);
    }

    /** لكل جزء من الطلب: الكلمة نفسها أولاً ثم مرادفاتها. */
    static List<List<String>> expand(String query) {
        List<List<String>> out = new ArrayList<>();
        String q = norm(query).replace("واي فاي", "wifi");
        if (q.isEmpty()) return out;
        List<String> parts = new ArrayList<>();
        boolean phrase = false;
        for (String[] g : GROUPS) for (String t : g) if (t.equals(q)) phrase = true;
        if (phrase) parts.add(q);
        else for (String w : q.split(" "))
            if (!w.equals("في") && !w.equals("من") && !w.equals("على") && !w.equals("عن")) parts.add(w);
        for (String w : parts) {
            List<String> terms = new ArrayList<>();
            terms.add(w);
            for (String[] g : GROUPS) {
                boolean hit = false;
                for (String t : g) if (matches(w, t)) hit = true;
                if (hit) for (String t : g) if (!terms.contains(t)) terms.add(t);
            }
            out.add(terms);
        }
        return out;
    }

    /** title و body بعد norm ومحاطان بمسافات. صفر يعني لا تطابق. */
    static int score(List<List<String>> query, String title, String body) {
        int total = 0;
        for (List<String> terms : query) {
            int best = 0;
            for (int i = 0; i < terms.size(); i++) {
                String t = terms.get(i);
                if (has(title, t)) best = Math.max(best, i == 0 ? 100 : 50);
                else if (has(body, t)) best = Math.max(best, i == 0 ? 60 : 20);
            }
            if (best == 0) return 0;
            total += best;
        }
        return total;
    }
}
