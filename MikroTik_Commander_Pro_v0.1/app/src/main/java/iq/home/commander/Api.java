package iq.home.commander;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.util.Scanner;
import javax.net.ssl.HostnameVerifier;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSession;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

/** اتصال REST مع الراوتر. في HTTPS نثبّت بصمة الشهادة التي وافق عليها المستخدم. */
final class Api {
    String host = "", user = "", pass = "", pin = "";
    boolean https = false;
    /** بصمة آخر شهادة غير معروفة، لعرضها على المستخدم. */
    volatile String seen;

    String call(String method, String path, String json) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL((https ? "https://" : "http://") + host + "/rest/" + path).openConnection();
        if (https) pinned((HttpsURLConnection) c);
        c.setConnectTimeout(6000);
        c.setReadTimeout(60000);
        c.setInstanceFollowRedirects(false);
        c.setRequestMethod(method); // أندرويد يدعم PATCH
        String auth = android.util.Base64.encodeToString((user + ":" + pass).getBytes("UTF-8"), 2);
        c.setRequestProperty("Authorization", "Basic " + auth);
        try {
            if (json != null) {
                c.setDoOutput(true);
                c.setRequestProperty("Content-Type", "application/json");
                try (OutputStream o = c.getOutputStream()) { o.write(json.getBytes("UTF-8")); }
            }
            int code = c.getResponseCode();
            InputStream in = code < 300 ? c.getInputStream() : c.getErrorStream();
            String r = "";
            if (in != null) try (Scanner s = new Scanner(in, "UTF-8").useDelimiter("\\A")) { if (s.hasNext()) r = s.next(); }
            if (code >= 300) throw new IOException("HTTP " + code + " " + r);
            return r;
        } finally {
            c.disconnect();
        }
    }

    private void pinned(HttpsURLConnection c) throws Exception {
        seen = null;
        X509TrustManager tm = new X509TrustManager() {
            public void checkClientTrusted(X509Certificate[] chain, String type) throws CertificateException {
                throw new CertificateException();
            }
            public void checkServerTrusted(X509Certificate[] chain, String type) throws CertificateException {
                try {
                    StringBuilder f = new StringBuilder();
                    for (byte b : MessageDigest.getInstance("SHA-256").digest(chain[0].getEncoded())) f.append(String.format("%02X", b));
                    if (!f.toString().equals(pin)) {
                        seen = f.toString();
                        throw new CertificateException("unknown certificate");
                    }
                } catch (java.security.NoSuchAlgorithmException e) {
                    throw new CertificateException(e);
                }
            }
            public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; }
        };
        SSLContext ctx = SSLContext.getInstance("TLS");
        ctx.init(null, new TrustManager[]{tm}, null);
        c.setSSLSocketFactory(ctx.getSocketFactory());
        // الشهادة نفسها مطابقة للبصمة المثبتة، لذلك لا نحتاج مطابقة الاسم.
        c.setHostnameVerifier(new HostnameVerifier() {
            public boolean verify(String h, SSLSession s) { return true; }
        });
    }
}
