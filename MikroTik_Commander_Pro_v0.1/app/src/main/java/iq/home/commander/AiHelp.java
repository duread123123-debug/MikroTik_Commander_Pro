package iq.home.commander;

import android.text.InputType;
import android.widget.EditText;
import java.io.*;
import java.net.*;
import java.util.Scanner;
import org.json.*;

/** يسأل Claude أو Gemini لما المساعد المحلي ما يعرف. يرسل السؤال وقائمة أدوات التطبيق فقط. */
final class AiHelp {
    private final MainActivity a;
    private String question = "", answer = "";
    AiHelp(MainActivity a) { this.a = a; }

    private static final String RULES = "أنت مساعد داخل تطبيق MikroTik Commander Pro (راوتر hAP be3 Media، RouterOS 7.25). "
        + "جاوب بالعربي العراقي البسيط بخطوات مرقمة قصيرة، واستعمل أدوات التطبيق أولاً. بدون Markdown. "
        + "لفتح شاشة اكتب سطر مستقل: OPEN: المفتاح\n"
        + "المفاتيح: wifi (اسم ورمز الواي فاي والضيوف)، devices (الأجهزة والحجب)، diagnose (تشخيص الإنترنت)، problems (مشاكل شائعة)، "
        + "usage (الاستهلاك)، traffic (السرعة الحية)، audit (فحص الشبكة)، plus (جدولة وأدوات إضافية)، vpn، undo (التراجع)، "
        + "safe (الوضع الآمن)، nas، export (نسخة احتياطية)، alerts (التنبيهات).\n"
        + "إذا ماكو أداة تكفي اكتب كل أمر بسطر مستقل: CMD: عنوان قصير | أمر RouterOS بسطر واحد. "
        + "القيم اللي يدخلها المستخدم اكتبها هيج {Name}. إذا ما متأكد كول ما متأكد ولا تخترع أوامر.";

    void ask(String q) {
        if (!q.equals(question)) { question = q; answer = ""; }
        a.open(this::screen);
        if (answer.isEmpty() && !key().isEmpty()) send();
    }

    private boolean gemini() { return a.prefs.getBoolean("ai:gemini", true); }
    private String name() { return gemini() ? "Gemini" : "Claude"; }
    private String key() { return a.prefs.getString("ai:key:" + name(), ""); }
    private String model() { return a.prefs.getString("ai:model:" + name(), gemini() ? "gemini-3.8-flash" : "claude-sonnet-5-6"); }

    private void screen() {
        a.screen("✨ اسأل " + name(), "سؤالك: " + question);
        if (key().isEmpty()) a.card("حط مفتاح API من الإعدادات جوه حتى يشتغل.", a.color(4), null);
        for (String line : answer.split("\n")) {
            String s = line.trim();
            if (s.startsWith("OPEN:")) {
                String k = s.substring(5).trim();
                a.button("افتح: " + k, a.color(2), () -> a.guide.go(k));
            } else if (s.startsWith("CMD:") && s.contains("|")) {
                String[] p = s.substring(4).split("\\|", 2);
                String title = p[0].trim(), script = p[1].trim();
                // دائماً يعامل كأمر يغير، حتى يطلع التحذير وتنحفظ نسخة احتياطية
                a.button("⚡ " + title, a.color(2), () -> a.open(() -> a.command(new ToolsHelper.Cmd(title, script, false))));
            } else if (!s.isEmpty()) a.card(s, a.color(3), null);
        }
        if (!key().isEmpty()) a.button("🔄 اسأل " + name(), a.color(2), this::send);
        a.button("⚙️ إعدادات الذكاء الاصطناعي", a.color(4), () -> a.open(this::settings));
    }

    private void settings() {
        a.screen("⚙️ الذكاء الاصطناعي", "المستعمل هسه: " + name());
        a.button("بدّل إلى " + (gemini() ? "Claude" : "Gemini"), a.color(4), () -> {
            a.prefs.edit().putBoolean("ai:gemini", !gemini()).apply();
            answer = "";
            a.refresh();
        });
        EditText k = a.field("مفتاح API", key());
        k.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        EditText m = a.field("اسم الموديل", model());
        a.button("حفظ", a.color(2), () -> {
            a.prefs.edit().putString("ai:key:" + name(), k.getText().toString().trim())
                .putString("ai:model:" + name(), m.getText().toString().trim()).apply();
            a.message("تم", "انحفظ. ارجع واضغط «اسأل».");
        });
    }

    private void send() {
        boolean g = gemini();
        String key = key(), model = model(), q = question;
        a.task(() -> call(g, key, model, q), r -> {
            if (!q.equals(question)) return;
            answer = r;
            a.refresh();
        });
    }

    private static String call(boolean g, String key, String model, String q) throws Exception {
        JSONObject body = new JSONObject();
        if (g) {
            body.put("system_instruction", new JSONObject().put("parts", parts(RULES)));
            body.put("contents", new JSONArray().put(new JSONObject().put("role", "user").put("parts", parts(q))));
        } else {
            body.put("model", model).put("max_tokens", 4000).put("system", RULES)
                .put("messages", new JSONArray().put(new JSONObject().put("role", "user").put("content", q)));
        }
        URL url = new URL(g ? "https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent"
            : "https://api.anthropic.com/v1/messages");
        HttpURLConnection c = (HttpURLConnection) url.openConnection();
        try {
            c.setConnectTimeout(10000);
            c.setReadTimeout(90000);
            c.setRequestMethod("POST");
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "application/json");
            if (g) c.setRequestProperty("x-goog-api-key", key);
            else { c.setRequestProperty("x-api-key", key); c.setRequestProperty("anthropic-version", "2023-06-01"); }
            try (OutputStream o = c.getOutputStream()) { o.write(body.toString().getBytes("UTF-8")); }
            int code = c.getResponseCode();
            String r = "";
            InputStream in = code < 300 ? c.getInputStream() : c.getErrorStream();
            if (in != null) try (Scanner s = new Scanner(in, "UTF-8").useDelimiter("\\A")) { if (s.hasNext()) r = s.next(); }
            if (code >= 300) throw new IOException("HTTP " + code + " " + r);
            JSONObject j = new JSONObject(r);
            JSONArray list = g ? j.getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts")
                : j.getJSONArray("content");
            StringBuilder out = new StringBuilder();
            for (int i = 0; i < list.length(); i++) out.append(list.getJSONObject(i).optString("text"));
            return out.toString();
        } finally {
            c.disconnect();
        }
    }

    private static JSONArray parts(String text) throws JSONException {
        return new JSONArray().put(new JSONObject().put("text", text));
    }
}
