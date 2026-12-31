package iq.home.commander;

import java.util.regex.*;

/** ملخص عربي للنتيجة: الأجهزة سطر لكل واحد، أو عدد العناصر والأخطاء. */
final class Summary {
    private static final Pattern MAC = Pattern.compile("(?:[0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}");
    private static final Pattern IP = Pattern.compile("\\b(?:\\d{1,3}\\.){3}\\d{1,3}\\b");
    private static final Pattern ROW = Pattern.compile("^\\s*\\d+\\s+((?:[A-Z]{1,2}\\s+)*)");

    static String of(String out) {
        String[] lines = out.split("\\r?\\n");
        boolean leases = out.contains("HOST-NAME");
        StringBuilder list = new StringBuilder();
        String note = "";
        int devices = 0, fixed = 0, rows = 0, off = 0;
        for (String line : lines) {
            if (line.contains(";;;")) note = line.substring(line.indexOf(";;;") + 3).trim();
            Matcher r = ROW.matcher(line);
            boolean row = r.find();
            if (row) {
                rows++;
                if (r.group(1).contains("X")) off++;
            }
            Matcher mac = MAC.matcher(line);
            if (!leases || !mac.find()) continue;
            devices++;
            Matcher ip = IP.matcher(line);
            String name = line.substring(mac.end()).trim();
            boolean dynamic = row && r.group(1).contains("D");
            if (!dynamic) fixed++;
            list.append(devices).append(". ").append(!note.isEmpty() ? note : name.isEmpty() ? "جهاز بدون اسم" : name);
            if (!note.isEmpty() && !name.isEmpty()) list.append(" (").append(name).append(')');
            if (ip.find()) list.append("\n     العنوان: ").append(ip.group());
            list.append(dynamic ? " — تلقائي" : " — مثبت").append('\n');
            note = "";
        }
        if (devices > 0)
            return "📋 الملخص: " + devices + " أجهزة بالقائمة، منها " + fixed + " عنوانها مثبت و " + (devices - fixed) + " تلقائي.\n" + list
                + "مثبت = ياخذ نفس العنوان دائماً. تلقائي = الراوتر ينطيه عنوان ويگدر يتغير.\nإذا شفت جهاز ما تعرفه، دوره بشاشة الأجهزة.\n";
        int errors = 0, logins = 0;
        for (String line : lines) {
            if (line.contains("error") || line.contains("critical")) errors++;
            if (line.contains("login failure")) logins++;
        }
        if (errors + logins > 0)
            return "📋 الملخص: أكو " + errors + " سطر خطأ، و " + logins + " محاولة دخول فاشلة. اقرأ الأسطر جوه.\n";
        if (rows > 0)
            return "📋 الملخص: " + rows + " عنصر بالقائمة" + (off > 0 ? "، منها " + off + " مطفي." : "، وماكو شي مطفي.") + "\n";
        // ping وصحة الراوتر إلهم خلاصة خاصة
        if (out.contains("packet-loss") || out.contains("cpu-load")) return "";
        StringBuilder b = new StringBuilder();
        Matcher kv = Pattern.compile("(?m)^\\s*([a-z][a-z0-9.\\-]*): (.+)$").matcher(out);
        for (int n = 0; kv.find() && n < 10; n++) b.append("• ").append(word(kv.group(1))).append(": ").append(word(kv.group(2).trim())).append('\n');
        if (b.length() > 0) return "📋 الملخص:\n" + b;
        if (out.trim().isEmpty()) return "";
        if (lines.length == 1) return "📋 الملخص: الراوتر رجّع قيمة وحدة: " + out.trim() + "\n";
        return "📋 الملخص: الأمر اشتغل ورجّع " + lines.length + " أسطر. ما عندي ملخص أدق لهذا النوع.\n";
    }

    private static String word(String k) {
        String[] w = {"enabled=التشغيل", "disabled=مطفي", "yes=نعم", "no=لا", "name=الاسم", "status=الحالة", "address=العنوان", "gateway=البوابة",
            "servers=خوادم DNS", "dynamic-servers=خوادم DNS من المزود", "allow-remote-requests=الراوتر يجاوب أجهزتك بالـ DNS", "time=الوقت", "date=التاريخ",
            "time-zone-name=المنطقة الزمنية", "uptime=شغال من", "version=الإصدار", "latest-version=أحدث إصدار", "installed-version=إصدارك",
            "temperature=الحرارة", "voltage=الفولتية", "rate=سرعة الربط", "public-address=عنوانك العام", "dns-name=اسمك من برّه",
            "rx-bits-per-second=سرعة الاستلام", "tx-bits-per-second=سرعة الإرسال", "model=الموديل", "current-firmware=برنامج الإقلاع الحالي",
            "upgrade-firmware=برنامج الإقلاع المتوفر", "cache-used=ذاكرة DNS المستعملة", "running=شغال"};
        for (String e : w) if (e.startsWith(k + "=")) return e.substring(k.length() + 1);
        return k;
    }
}
