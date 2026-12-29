package iq.home.commander;

import android.app.AlertDialog;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class ToolsHelper {
    public interface QueryCallback {
        void runQuery(String path, String label);
        void showMessage(String msg);
    }

    public static void openDrawer(final MainActivity act, final QueryCallback cb) {
        ScrollView sv = new ScrollView(act);
        LinearLayout lay = new LinearLayout(act);
        lay.setOrientation(LinearLayout.VERTICAL);
        lay.setPadding(30, 30, 30, 30);
        lay.setBackgroundColor(Color.parseColor("#121212"));
        sv.addView(lay);

        String[][] tools = {
            {"WiFi (اللاسلكي)", "إدارة شبكات الواي فاي والأمان والضيوف", "interface/wireless"},
            {"Interfaces (الواجهات)", "عرض جميع المنافذ وحالتها", "interface"},
            {"WireGuard", "إدارة أنفاق VPN الحديثة", "interface/wireguard"},
            {"Bridge (الجسر)", "دمج المنافذ لشبكة واحدة", "interface/bridge"},
            {"PPP", "إدارة اتصالات PPPoE و L2TP", "ppp/secret"},
            {"Switch", "إعدادات السويتش الداخلي", "interface/ethernet/switch"},
            {"Mesh", "إدارة الشبكة المتشابكة", "interface/wireless"},
            {"IP (بروتوكول الإنترنت)", "العناوين والمسارات و DHCP", "ip/address"},
            {"IPv6", "عناوين الجيل السادس", "ipv6/address"},
            {"MPLS", "توجيه متقدم لشبكات المزودين", "mpls"},
            {"Routing (التوجيه)", "جداول التوجيه والفلاتر", "routing/route"},
            {"System (النظام)", "الهوية، الموارد، النسخ الاحتياطي", "system/resource"},
            {"Queues (قوائم الانتظار)", "تحديد السرعة وعرض النطاق", "queue/simple"},
            {"Dot1X", "المصادقة على مستوى المنفذ", "interface/dot1x"},
            {"Files (الملفات)", "الملفات المخزنة على الراوتر", "file"},
            {"Log (السجل)", "سجل الأحداث", "log"},
            {"New Terminal", "تنفيذ أوامر RouterOS", ""},
            {"RADIUS", "سيرفر المصادقة المركزي", "radius"},
            {"Tools (أدوات)", "Ping, Traceroute, Torch", "tool/ping"},
            {"Partition", "تقسيم موارد الراوتر", "partition"},
            {"App (الحزم)", "الحزم والميزات", "system/package"},
            {"Container", "تشغيل Docker داخل الراوتر", "container"},
            {"Make Supout.rif", "إنشاء ملف تشخيصي للدعم", ""},
            {"Exit (خروج)", "إغلاق القائمة الجانبية", ""}
        };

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
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    AlertDialog.Builder ad = new AlertDialog.Builder(act);
                    ad.setTitle(t[0]);
                    ad.setMessage(t[1] + "\n\n" + (t[2].isEmpty() ? "هذه الأداة تتطلب أوامر خاصة." : "المسار: " + t[2]));
                    ad.setPositiveButton("جلب البيانات", (d, w) -> {
                        if (!t[2].isEmpty()) cb.runQuery(t[2], t[0]);
                        else cb.showMessage("الأداة " + t[0] + " غير مدعومة بالكامل حالياً.");
                    });
                    ad.setNegativeButton("إلغاء", null);
                    ad.show();
                }
            });
            lay.addView(b);
        }

        AlertDialog.Builder dialog = new AlertDialog.Builder(act);
        dialog.setView(sv);
        dialog.show();
    }
}
