package iq.home.commander;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Scanner;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

/** حفظ إعدادات التطبيق بملف على الموبايل واسترجاعها بعد إعادة التنصيب. */
final class Backup {
    static final int SAVE = 44, LOAD = 45;
    private final MainActivity a;
    Backup(MainActivity a) { this.a = a; }

    /** لا تُنقل: كلمات المرور المشفرة (مفتاحها يُمسح مع التطبيق)، القفل، وبصمات الثقة. */
    private static boolean skip(String key) {
        return key.startsWith("v:") || key.startsWith("ai:key:") || key.equals("lock") || key.startsWith("pin:") || key.startsWith("rkey:") || key.startsWith("nas-key:") || key.equals("nas-secret");
    }

    void card() {
        a.card("📤 حفظ إعدادات التطبيق\nالراوترات والألوان والأوامر بملف. بدون كلمات المرور", a.color(3), () ->
            a.startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType("application/json").putExtra(Intent.EXTRA_TITLE, "commander-settings.json"), SAVE));
        restoreCard();
    }

    void restoreCard() {
        a.card("📥 استرجاع إعدادات التطبيق\nمن ملف محفوظ سابقاً", a.color(3), () ->
            a.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), LOAD));
    }

    void result(int code, Uri uri) {
        try {
            if (code == SAVE) {
                JSONObject prefs = new JSONObject();
                for (Map.Entry<String, ?> e : a.prefs.getAll().entrySet()) {
                    if (skip(e.getKey())) continue;
                    Object v = e.getValue();
                    prefs.put(e.getKey(), v instanceof Set ? new JSONArray((Set<?>) v) : v);
                }
                try (OutputStream o = a.getContentResolver().openOutputStream(uri)) {
                    o.write(new JSONObject().put("app", "commander").put("prefs", prefs).toString(2).getBytes("UTF-8"));
                }
                a.message("تم الحفظ ✅", "احتفظ بالملف في Download أو Drive. يبقى حتى لو مسحت التطبيق.");
                return;
            }
            String text = "";
            try (InputStream in = a.getContentResolver().openInputStream(uri); Scanner s = new Scanner(in, "UTF-8").useDelimiter("\\A")) {
                if (s.hasNext()) text = s.next();
            }
            JSONObject file = new JSONObject(text);
            if (!file.optString("app").equals("commander")) throw new Exception("هذا ليس ملف إعدادات التطبيق");
            JSONObject prefs = file.getJSONObject("prefs");
            new Sheet(a).setTitle("استرجاع الإعدادات").setMessage("تحل محل الألوان والأوامر والراوترات الحالية.")
                .setNegativeButton("إلغاء", null).setPositiveButton("استرجع", (d, w) -> restore(prefs)).show();
        } catch (Exception e) {
            a.message("خطأ", String.valueOf(e.getMessage()));
        }
    }

    private void restore(JSONObject prefs) {
        SharedPreferences.Editor ed = a.prefs.edit();
        for (Iterator<String> it = prefs.keys(); it.hasNext(); ) {
            String k = it.next();
            if (skip(k)) continue;
            Object v = prefs.opt(k);
            if (v instanceof String) ed.putString(k, (String) v);
            else if (v instanceof Boolean) ed.putBoolean(k, (Boolean) v);
            else if (v instanceof Integer) ed.putInt(k, (Integer) v);
            else if (v instanceof Long) ed.putLong(k, (Long) v);
            else if (v instanceof JSONArray) {
                Set<String> set = new HashSet<>();
                for (int i = 0; i < ((JSONArray) v).length(); i++) set.add(((JSONArray) v).optString(i));
                ed.putStringSet(k, set);
            }
        }
        ed.apply();
        a.stack.clear();
        a.logged = false;
        a.api.pass = "";
        a.recreate();
    }
}
