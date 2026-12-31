package iq.home.commander;

import android.hardware.biometrics.BiometricPrompt;
import android.os.Build;
import android.os.CancellationSignal;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** كلمات مرور مشفرة بمفتاح داخل Android Keystore لا يُستعمل إلا بعد البصمة. */
final class Vault {
    private static final String KEY = "vault";
    private final MainActivity a;
    Vault(MainActivity a) { this.a = a; }

    static boolean available() { return Build.VERSION.SDK_INT >= 28; }
    boolean has(String name) { return available() && a.prefs.contains("v:" + name); }

    private SecretKey key() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        if (ks.containsAlias(KEY)) return (SecretKey) ks.getKey(KEY, null);
        KeyGenerator g = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        g.init(new KeyGenParameterSpec.Builder(KEY, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setUserAuthenticationRequired(true).build());
        return g.generateKey();
    }

    void save(String name, String secret) {
        if (!available() || secret.isEmpty()) return;
        try {
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.ENCRYPT_MODE, key());
            prompt(c, ok -> {
                String data = b64(ok.getIV()) + ":" + b64(ok.doFinal(secret.getBytes("UTF-8")));
                a.prefs.edit().putString("v:" + name, data).apply();
            });
        } catch (Exception e) { fail(e); }
    }

    void load(String name, MainActivity.Typed done) {
        try {
            String[] p = a.prefs.getString("v:" + name, "").split(":");
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(128, Base64.decode(p[0], Base64.NO_WRAP)));
            prompt(c, ok -> done.on(new String(ok.doFinal(Base64.decode(p[1], Base64.NO_WRAP)), "UTF-8")));
        } catch (Exception e) { fail(e); }
    }

    private interface Use { void run(Cipher c) throws Exception; }

    private void prompt(Cipher c, Use use) {
        new BiometricPrompt.Builder(a).setTitle("تأكيد البصمة")
            .setNegativeButton("إلغاء", a.getMainExecutor(), (d, w) -> { }).build()
            .authenticate(new BiometricPrompt.CryptoObject(c), new CancellationSignal(), a.getMainExecutor(),
                new BiometricPrompt.AuthenticationCallback() {
                    @Override public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult r) {
                        try { use.run(r.getCryptoObject().getCipher()); } catch (Exception e) { fail(e); }
                    }
                    @Override public void onAuthenticationError(int code, CharSequence m) { a.message("البصمة", String.valueOf(m)); }
                });
    }

    private static String b64(byte[] b) { return Base64.encodeToString(b, Base64.NO_WRAP); }

    /** تغيير البصمات يبطل المفتاح، فنحذفه ونطلب الحفظ من جديد. */
    private void fail(Exception e) {
        if (e instanceof android.security.keystore.KeyPermanentlyInvalidatedException) {
            try { KeyStore ks = KeyStore.getInstance("AndroidKeyStore"); ks.load(null); ks.deleteEntry(KEY); } catch (Exception ignored) { }
            android.content.SharedPreferences.Editor ed = a.prefs.edit();
            for (String k : a.prefs.getAll().keySet()) if (k.startsWith("v:") && !k.equals("v:bg")) ed.remove(k);
            ed.apply();
        }
        a.message("تعذر استعمال البصمة", "تأكد من تسجيل بصمة بالموبايل ثم احفظ كلمة المرور من جديد.\n" + e.getMessage());
    }
}
