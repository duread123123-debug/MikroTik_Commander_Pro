package iq.home.commander;

import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import com.jcraft.jsch.ChannelSftp;
import com.jcraft.jsch.Session;
import java.io.InputStream;
import java.io.OutputStream;
import org.json.JSONArray;
import org.json.JSONObject;

/** متصفح ملفات NAS عبر SFTP: تصفح وتنزيل ورفع (بدون حذف). */
final class NasFiles {
    static final int DOWN = 42, UP = 43;
    private final MainActivity a;
    private String path = "/volume1", file = "";
    NasFiles(MainActivity a) { this.a = a; }

    private interface Work { String run(ChannelSftp s) throws Exception; }

    private void sftp(Work w, MainActivity.Done done) {
        a.task(() -> {
            Session session = a.nas.session();
            try {
                session.connect(10000);
                ChannelSftp s = (ChannelSftp) session.openChannel("sftp");
                s.connect(10000);
                return w.run(s);
            } finally {
                session.disconnect();
            }
        }, done);
    }

    void screen() {
        a.screen("📁 ملفات NAS", path);
        if (!path.equals("/")) a.button("⬆ المجلد الأعلى", a.color(4), () -> {
            path = path.substring(0, Math.max(1, path.lastIndexOf('/')));
            a.refresh();
        });
        a.button("📤 رفع ملف هنا", a.color(2), () -> a.startActivityForResult(
            new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), UP));
        String dir = path;
        sftp(s -> {
            JSONArray out = new JSONArray();
            for (Object x : s.ls(dir)) {
                ChannelSftp.LsEntry e = (ChannelSftp.LsEntry) x;
                if (e.getFilename().startsWith(".")) continue;
                out.put(new JSONObject().put("n", e.getFilename()).put("d", e.getAttrs().isDir()).put("s", e.getAttrs().getSize()));
            }
            return out.toString();
        }, r -> {
            JSONArray list = new JSONArray(r);
            for (int i = 0; i < list.length(); i++) {
                JSONObject o = list.getJSONObject(i);
                String n = o.getString("n"), full = (dir.equals("/") ? "" : dir) + "/" + n;
                boolean folder = o.getBoolean("d");
                a.card((folder ? "📁 " : "📄 ") + n + (folder ? "" : "\n" + o.getLong("s") / 1024 + " KB"), a.color(3), () -> {
                    if (folder) { path = full; a.refresh(); return; }
                    file = full;
                    a.startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                        .setType("application/octet-stream").putExtra(Intent.EXTRA_TITLE, n), DOWN);
                });
            }
        });
    }

    void result(int code, Uri uri) {
        String remote = file, dir = path;
        android.widget.Toast.makeText(a, "جارٍ النقل، ابقَ على هذه الشاشة", android.widget.Toast.LENGTH_LONG).show();
        sftp(s -> {
            if (code == DOWN) {
                try (OutputStream o = a.getContentResolver().openOutputStream(uri)) { s.get(remote, o); }
                return "اكتمل التنزيل";
            }
            String name = "upload";
            try (Cursor c = a.getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
                if (c != null && c.moveToFirst()) name = c.getString(0).replace('/', '_');
            }
            // لا نكتب فوق ملف موجود
            for (Object x : s.ls(dir))
                if (((ChannelSftp.LsEntry) x).getFilename().equals(name)) { name = System.currentTimeMillis() + "-" + name; break; }
            try (InputStream in = a.getContentResolver().openInputStream(uri)) { s.put(in, dir + "/" + name); }
            return "اكتمل الرفع: " + name;
        }, r -> { a.message("الملفات", r); a.refresh(); });
    }
}
