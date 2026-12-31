package iq.home.commander;

/** شرح عربي لكلمات أي نتيجة. */
final class Results {
    private static final String[] WORDS = {
        "uptime:=من شوكت الراوتر شغال", "version:=إصدار النظام", "free-memory:=الذاكرة الفارغة", "total-memory:=كل الذاكرة", "cpu-load:=انشغال المعالج",
        "cpu-count:=عدد أنوية المعالج", "free-hdd-space:=التخزين الفارغ", "bad-blocks:=التالف من التخزين، 0% ممتاز", "board-name:=موديل الراوتر",
        "sent==الرسائل المرسلة", "received==الرسائل اللي رجعت", "packet-loss==نسبة الضياع، 0% أحسن شي", "avg-rtt==متوسط زمن الرد", "TTL=عمر الرسالة، ما يهمك",
        "temperature=حرارة الجهاز", "voltage=فولتية الكهرباء", "signal=قوة الإشارة، الأقرب للصفر أقوى", "rx-bits-per-second=سرعة الاستلام هسه",
        "tx-bits-per-second=سرعة الإرسال هسه", "rate:=سرعة ربط الكيبل", "link-ok=الكيبل واصل", "no-link=ماكو كيبل", "bound=العنوان مأخوذ وشغال",
        "waiting=ينتظر، بعده ما أخذ", "MAC-ADDRESS=رقم كرت الجهاز", "HOST-NAME=اسم الجهاز", "ADDRESS=عنوان IP", "INTERFACE=المنفذ", "GATEWAY=البوابة",
        "DST-ADDRESS=الوجهة", "login failure=محاولة دخول فاشلة", "error=خطأ", "warning=تحذير", "disconnected=انقطع اتصال", "connected=اتصل",
        "deassigned=انسحب العنوان من جهاز", "assigned=انعطى عنوان لجهاز", "New version=أكو تحديث جديد", "up to date=النظام محدث", "timeout=ماكو رد بالوقت",
        "drop=ممنوع", "accept=مسموح", "masquerade=يشغل النت للأجهزة"};

    static String explain(String out) {
        StringBuilder b = new StringBuilder();
        for (String w : WORDS) {
            int i = w.indexOf('=', w.startsWith("sent=") || w.contains("==") ? w.indexOf('=') + 1 : 0);
            String k = w.substring(0, i), v = w.substring(i + 1);
            if (out.contains(k)) b.append("• ").append(k.replaceAll("[:=]$", "")).append(": ").append(v).append('\n');
        }
        if (out.contains("Flags:")) b.append("• Flags: الحروف يم كل سطر. X مطفي، R شغال، D انضاف وحده.\n");
        if (out.trim().isEmpty()) return "✅ انتهى بنجاح وماكو شي ينعرض.";
        String body = Easy.read(out);
        String top = Summary.of(out);
        if (b.length() > 0) top += (top.isEmpty() ? "" : "\n") + "📖 شرح الكلمات:\n" + b;
        return top.isEmpty() ? body : top + "\n— النتيجة الأصلية —\n" + body;
    }
}
