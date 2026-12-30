package iq.home.commander;

import android.app.AlertDialog;
import android.widget.EditText;
import org.json.JSONArray;
import org.json.JSONObject;

/** معالج WireGuard: ينشئ السيرفر أول مرة، ثم جهازاً جديداً مع QR. */
final class Vpn {
    private final MainActivity a;
    Vpn(MainActivity a) { this.a = a; }
    private static final String IF = "wg-app", NET = "10.77.0.";

    void screen() {
        a.screen("🛡 الوصول من خارج البيت", "يحتاج تطبيق WireGuard على الجهاز، وعنوان إنترنت عام (لا يعمل مع CGNAT)");
        a.button("➕ إضافة موبايل أو حاسبة", a.color(2), () -> {
            EditText name = new EditText(a);
            name.setHint("اسم الجهاز، مثل phone");
            new AlertDialog.Builder(a).setTitle("جهاز جديد").setView(name)
                .setMessage("ستُحفظ نسخة احتياطية، ثم يُفعّل DDNS ويُفتح منفذ UDP 13231 على الراوتر.")
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("نفّذ", (d, w) -> create(name.getText().toString().trim())).show();
        });
    }

    private JSONObject put(String path, JSONObject body) throws Exception {
        return new JSONObject(a.api.call("PUT", path, body.toString()));
    }
    private JSONArray get(String path) throws Exception { return new JSONArray(a.api.call("GET", path, null)); }
    private static JSONObject find(JSONArray x, String key, String value) {
        for (int i = 0; i < x.length(); i++)
            if (value.equals(x.optJSONObject(i).optString(key))) return x.optJSONObject(i);
        return null;
    }

    private void create(String name) {
        if (!name.matches("[A-Za-z0-9_-]{1,20}")) { a.message("خطأ", "اسم إنگليزي بدون فراغات"); return; }
        a.task(() -> {
            a.api.call("POST", "system/backup/save", new JSONObject().put("name", "app-wg").toString());
            JSONObject server = find(get("interface/wireguard"), "name", IF);
            if (server == null) {
                put("interface/wireguard", new JSONObject().put("name", IF).put("listen-port", "13231"));
                server = find(get("interface/wireguard"), "name", IF);
            }
            // كل خطوة تُفحص وحدها، فيكمل المعالج إعداداً انقطع سابقاً
            if (find(get("ip/address"), "interface", IF) == null)
                put("ip/address", new JSONObject().put("address", NET + "1/24").put("interface", IF));
            if (find(get("ip/firewall/filter"), "comment", "app-wg") == null) {
                String add = "/ip firewall filter add chain=input protocol=udp dst-port=13231 action=accept comment=app-wg";
                a.api.call("POST", "execute", new JSONObject().put("as-string", "true").put("script",
                    ":local r [/ip firewall filter find where dynamic=no]; :if ([:len $r] > 0) do={" + add + " place-before=($r->0)} else={" + add + "}").toString());
            }
            if (find(get("interface/list"), "name", "LAN") != null && find(get("interface/list/member"), "interface", IF) == null)
                put("interface/list/member", new JSONObject().put("list", "LAN").put("interface", IF));
            a.api.call("POST", "ip/cloud/set", "{\"ddns-enabled\":\"yes\"}");
            String host = "";
            for (int i = 0; i < 5 && host.isEmpty(); i++) {
                Thread.sleep(2000);
                host = new JSONObject(a.api.call("GET", "ip/cloud", null)).optString("dns-name");
            }
            if (host.isEmpty()) throw new Exception("لم يحصل الراوتر على اسم DDNS، حاول بعد دقيقة");
            JSONArray peers = get("interface/wireguard/peers");
            int n = 2;
            while (find(peers, "allowed-address", NET + n + "/32") != null) n++;
            JSONObject peer = put("interface/wireguard/peers", new JSONObject().put("interface", IF).put("name", name)
                .put("private-key", "auto").put("allowed-address", NET + n + "/32"));
            String key = peer.optString("private-key");
            // نستعمل DNS الراوتر فقط إذا كان يجيب الأجهزة
            String dns = "true".equals(new JSONObject(a.api.call("GET", "ip/dns", null)).optString("allow-remote-requests")) ? NET + "1" : "1.1.1.1";
            if (key.length() < 40) throw new Exception("لم يرجع المفتاح. يحتاج المستخدم صلاحية sensitive");
            return "[Interface]\nPrivateKey = " + key + "\nAddress = " + NET + n + "/32\nDNS = " + dns + "\n\n[Peer]\nPublicKey = "
                + server.optString("public-key") + "\nEndpoint = " + host + ":13231\nAllowedIPs = 0.0.0.0/0\nPersistentKeepalive = 25\n";
        }, config -> {
            a.message("إعداد " + name, "امسح الـ QR من تطبيق WireGuard، أو انسخ النص. لا تشاركه مع أحد.\n\n" + config);
            a.wifi.showQr(name, config);
        });
    }
}
