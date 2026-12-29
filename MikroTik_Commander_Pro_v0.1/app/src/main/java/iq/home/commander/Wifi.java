package iq.home.commander;

import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.text.InputType;
import android.widget.EditText;
import android.widget.ImageView;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import java.util.Collections;
import org.json.JSONArray;
import org.json.JSONObject;

/** شاشة واي فاي سهلة: الاسم والرمز وشبكة الضيوف و QR. */
final class Wifi {
    private final MainActivity a;
    Wifi(MainActivity a) { this.a = a; }

    void screen() {
        a.screen("📶 الواي فاي", "اضغط على الزر المطلوب");
        a.request("GET", "interface/wifi", null, r -> {
            JSONArray list = new JSONArray(r);
            for (int i = 0; i < list.length(); i++) {
                JSONObject o = list.getJSONObject(i);
                String id = o.optString(".id"), name = o.optString("name"),
                    ssid = o.optString("configuration.ssid"), pass = o.optString("security.passphrase");
                a.text(ssid + "  (" + name + ")", 18, a.color(3));
                a.button("✏️ تغيير الاسم والرمز", a.color(2), () -> form("تغيير الشبكة", ssid, (s, p) ->
                    a.change("الشبكة: " + s, "PATCH", "interface/wifi/" + id, body(s, p).toString(), x -> a.refresh())));
                if (!pass.isEmpty()) a.button("🔳 مشاركة QR", a.color(4), () -> showQr(ssid, "WIFI:T:WPA;S:" + esc(ssid) + ";P:" + esc(pass) + ";;"));
                if (o.optString("master-interface").isEmpty())
                    a.button("👥 إضافة شبكة ضيوف", a.color(4), () -> guest(name));
            }
        });
    }

    private JSONObject body(String ssid, String pass) throws Exception {
        return new JSONObject().put("configuration.ssid", ssid).put("security.passphrase", pass)
            .put("security.authentication-types", "wpa2-psk,wpa3-psk");
    }

    /** الضيوف على نفس الـ bridge حتى يأخذوا عنواناً (الشبكة غير معزولة). */
    private void guest(String master) {
        a.request("GET", "interface/bridge/port", null, r -> {
            JSONArray ports = new JSONArray(r);
            String found = "";
            for (int i = 0; i < ports.length(); i++)
                if (master.equals(ports.getJSONObject(i).optString("interface"))) found = ports.getJSONObject(i).optString("bridge");
            if (found.isEmpty()) { a.message("تنبيه", "هذه الواجهة ليست ضمن Bridge"); return; }
            String bridge = found, name = "guest-" + master;
            form("شبكة ضيوف (تصل إلى أجهزة البيت أيضاً)", "Guest", (s, p) -> {
                JSONObject j = body(s, p).put("name", name).put("master-interface", master).put("disabled", "false");
                a.change("إنشاء شبكة ضيوف: " + s, "PUT", "interface/wifi", j.toString(), x ->
                    a.request("PUT", "interface/bridge/port",
                        new JSONObject().put("bridge", bridge).put("interface", name).toString(), y -> a.refresh()));
            });
        });
    }

    private interface Pair { void on(String s, String p) throws Exception; }

    private void form(String title, String ssid, Pair done) {
        android.widget.LinearLayout box = new android.widget.LinearLayout(a);
        box.setOrientation(android.widget.LinearLayout.VERTICAL);
        box.setPadding(a.dp(20), a.dp(8), a.dp(20), a.dp(8));
        EditText s = new EditText(a), p = new EditText(a);
        s.setHint("اسم الشبكة");
        s.setText(ssid);
        p.setHint("الرمز (8 أحرف أو أكثر)");
        p.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
        box.addView(s);
        box.addView(p);
        new AlertDialog.Builder(a).setTitle(title).setView(box).setNegativeButton("إلغاء", null)
            .setPositiveButton("متابعة", (d, w) -> {
                String n = s.getText().toString().trim(), k = p.getText().toString();
                if (n.isEmpty() || k.length() < 8 || k.length() > 63) { a.message("خطأ", "الاسم مطلوب والرمز من 8 إلى 63 حرفاً"); return; }
                try { done.on(n, k); } catch (Exception e) { a.message("خطأ", String.valueOf(e.getMessage())); }
            }).show();
    }

    private static String esc(String s) { return s.replaceAll("([\\\\;,:\"])", "\\\\$1"); }

    void showQr(String title, String content) {
        try {
            BitMatrix m = new QRCodeWriter().encode(content,
                BarcodeFormat.QR_CODE, 600, 600, Collections.singletonMap(EncodeHintType.CHARACTER_SET, "UTF-8"));
            Bitmap b = Bitmap.createBitmap(600, 600, Bitmap.Config.RGB_565);
            for (int x = 0; x < 600; x++)
                for (int y = 0; y < 600; y++) b.setPixel(x, y, m.get(x, y) ? 0xff000000 : 0xffffffff);
            ImageView v = new ImageView(a);
            v.setImageBitmap(b);
            v.setAdjustViewBounds(true);
            new AlertDialog.Builder(a).setTitle(title).setView(v).setPositiveButton("تم", null).show();
        } catch (Exception e) {
            a.message("خطأ", String.valueOf(e.getMessage()));
        }
    }
}
