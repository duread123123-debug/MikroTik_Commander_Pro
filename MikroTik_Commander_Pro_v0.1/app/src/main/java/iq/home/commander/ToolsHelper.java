package iq.home.commander;

import android.app.AlertDialog;
import android.graphics.Color;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class ToolsHelper {
    public static void openDrawer(final MainActivity act) {
        ScrollView sv = new ScrollView(act);
        LinearLayout lay = new LinearLayout(act);
        lay.setOrientation(LinearLayout.VERTICAL);
        lay.setPadding(30, 30, 30, 30);
        lay.setBackgroundColor(Color.parseColor("#121212"));
        sv.addView(lay);

        String[][] tools = {
            {"WiFi (اللاسلكي)", "إدارة شبكات الواي فاي والأمان والضيوف", "interface/wifi"},
            {"Interfaces (الواجهات)", "عرض جميع المنافذ وحالتها", "interface"},
            {"WireGuard", "إدارة أنفاق VPN الحديثة", "interface/wireguard"},
            {"Bridge (الجسر)", "دمج المنافذ لشبكة واحدة", "interface/bridge"},
            {"PPP", "إدارة اتصالات PPPoE و L2TP", "ppp/secret"},
            {"Switch", "إعدادات السويتش الداخلي", "interface/ethernet/switch"},
            {"IP (بروتوكول الإنترنت)", "العناوين والمسارات و DHCP", "ip/address"},
            {"IPv6", "عناوين الجيل السادس", "ipv6/address"},
            {"MPLS", "توجيه متقدم لشبكات المزودين", "mpls/interface"},
            {"Routing (التوجيه)", "جداول التوجيه والفلاتر", "routing/route"},
            {"System (النظام)", "الهوية، الموارد، النسخ الاحتياطي", "system/resource"},
            {"Queues (قوائم الانتظار)", "تحديد السرعة وعرض النطاق", "queue/simple"},
            {"Dot1X", "المصادقة على مستوى المنفذ", "interface/dot1x/server"},
            {"Files (الملفات)", "الملفات المخزنة على الراوتر", "file"},
            {"Log (السجل)", "سجل الأحداث", "log"},
            {"New Terminal", "تنفيذ أوامر RouterOS", ""},
            {"RADIUS", "سيرفر المصادقة المركزي", "radius"},
            {"Tools (أدوات)", "Ping و Traceroute من الطرفية", ""},
            {"Partition", "تقسيم موارد الراوتر", "partitions"},
            {"App (الحزم)", "الحزم والميزات", "system/package"},
            {"Container", "تشغيل Docker داخل الراوتر", "container"},
            {"Make Supout.rif", "إنشاء ملف تشخيصي للدعم", ""},
            {"Exit (خروج)", "إغلاق القائمة الجانبية", ""}
        };

        final AlertDialog drawer = new AlertDialog.Builder(act).setView(sv).create();

        for (final String[] t : tools) {
            Button b = new Button(act);
            b.setText(t[0]);
            b.setAllCaps(false);
            b.setTextColor(Color.WHITE);
            b.setBackgroundColor(Color.parseColor("#1F6F78"));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 8, 0, 8);
            b.setLayoutParams(lp);
            b.setOnClickListener(v -> {
                drawer.dismiss();
                if (t[0].startsWith("Exit")) return;
                if (t[0].equals("New Terminal") || t[0].startsWith("Tools")) {
                    act.terminal();
                    return;
                }
                if (!act.ready()) return;
                if (t[0].equals("Make Supout.rif")) act.command("/system sup-output name=supout.rif");
                else act.page(new String[]{t[0], t[2], t[1], ""});
            });
            lay.addView(b);
        }

        drawer.show();
    }
}
