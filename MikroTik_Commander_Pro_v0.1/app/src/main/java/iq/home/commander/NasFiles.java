package iq.home.commander;

import android.content.ClipData;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import com.jcraft.jsch.ChannelSftp;
import com.jcraft.jsch.Session;
import com.jcraft.jsch.SftpProgressMonitor;
import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** مدير ملفات NAS عبر SFTP، ويتعامل مع تطبيقات الموبايل (فتح، مشاركة، تنزيل، رفع). */
final class NasFiles {
    static final int DOWN = 42, UP = 43;
    private static final String[] SORTS = {"الاسم", "الأحدث", "الأكبر"};
    private final MainActivity a;
    private String path = "/volume1", file = "";
    /** مجلدات التخزين الموجودة على الجهاز، تُقرأ منه عند فتح الملفات. */
    private List<String> volumes = new ArrayList<>(java.util.Arrays.asList("volume1"));
    private int sort;
    private TextView status;
    NasFiles(MainActivity a) { this.a = a; }

    private interface Work<T> { T run(ChannelSftp s) throws Exception; }
    private interface Got<T> { void on(T value); }

    private static final class Item {
        String name;
        boolean folder;
        long size;
        int time;
    }

    private <T> void sftp(Work<T> w, Got<T> done) {
        List<T> out = new ArrayList<>(1);
        a.task(() -> {
            Session session = a.nas.session();
            try {
                session.connect(10000);
                ChannelSftp s = (ChannelSftp) session.openChannel("sftp");
                s.connect(10000);
                out.add(w.run(s));
                return "";
            } finally {
                session.disconnect();
            }
        }, r -> done.on(out.get(0)), error -> {
            if (status != null) status.setText("⚠️ تعذر التنفيذ");
            a.message("الملفات", error);
        });
    }

    /** مكتبة SFTP تعامل * و ? كنمط، فنلغي ذلك حتى لا يتأثر أكثر من ملف. */
    static String q(String p) {
        return p.replace("\\", "\\\\").replace("*", "\\*").replace("?", "\\?");
    }

    private static String join(String dir, String name) {
        return (dir.equals("/") ? "" : dir) + "/" + name;
    }

    private void go(String to) {
        String from = path;
        a.dive(() -> path = from, () -> { path = to; screen(); });
    }

    void screen() {
        a.screen("📁 ملفات NAS", path);
        for (int i = 0; i < volumes.size(); i += 2) {
            String x = volumes.get(i);
            if (i + 1 < volumes.size()) {
                String y = volumes.get(i + 1);
                a.tiles("💽 " + x, () -> go("/" + x), "💽 " + y, () -> go("/" + y));
            } else a.button("💽 " + x, a.color(4), () -> go("/" + x));
        }
        a.tiles("⬆ للأعلى", () -> go(path.substring(0, Math.max(1, path.lastIndexOf('/')))), "🔄 تحديث", a::refresh);
        a.tiles("📤 رفع ملفات", this::pick, "📁 مجلد جديد", this::newFolder);
        a.button("↕ الترتيب: " + SORTS[sort], a.color(4), () -> { sort = (sort + 1) % SORTS.length; a.refresh(); });
        Gallery gallery = new Gallery(a);
        gallery.controls();
        EditText search = a.field("🔎 بحث بهذا المجلد", "");
        status = a.text("جارٍ التحميل...", 14, a.color(4));
        TextView note = status;
        String dir = path;
        List<String> found = new ArrayList<>();
        sftp(s -> {
            for (Object x : s.ls("/")) {
                String n = ((ChannelSftp.LsEntry) x).getFilename();
                if (n.matches("volume[0-9]+")) found.add(n);
            }
            Collections.sort(found);
            List<Item> list = new ArrayList<>();
            for (Object x : s.ls(q(dir))) {
                ChannelSftp.LsEntry e = (ChannelSftp.LsEntry) x;
                if (e.getFilename().startsWith(".")) continue;
                Item it = new Item();
                it.name = e.getFilename();
                it.folder = e.getAttrs().isDir();
                it.size = e.getAttrs().getSize();
                it.time = e.getAttrs().getMTime();
                list.add(it);
            }
            return list;
        }, list -> {
            if (!found.isEmpty() && !found.equals(volumes)) {
                volumes = found;
                a.refresh();
                return;
            }
            // المجلدات أولاً ثم حسب الترتيب المختار
            Collections.sort(list, (x, y) -> {
                if (x.folder != y.folder) return x.folder ? -1 : 1;
                if (sort == 1) return Integer.compare(y.time, x.time);
                if (sort == 2 && x.size != y.size) return Long.compare(y.size, x.size);
                return x.name.compareToIgnoreCase(y.name);
            });
            note.setText(list.isEmpty() ? "📭 المجلد فارغ" : list.size() + " عنصر — اضغط مطولاً على المجلد للخيارات");
            List<View> cards = new ArrayList<>();
            List<String> names = new ArrayList<>();
            // المجلدات كأزرار بعرض الشاشة، والملفات كمصغرات تحتها
            for (Item it : list) {
                if (!it.folder) continue;
                String full = join(dir, it.name);
                TextView c = a.card("📁 " + it.name + "\nمجلد • " + date(it.time), a.color(3), () -> go(full));
                c.setOnLongClickListener(v -> { folderMenu(it, full); return true; });
                cards.add(c);
                names.add(it.name.toLowerCase(Locale.ROOT));
            }
            gallery.begin();
            for (Item it : list) {
                if (it.folder) continue;
                String full = join(dir, it.name);
                gallery.add(it.name, full, it.size, it.time, size(it.size) + " • " + date(it.time), () -> fileMenu(it, full));
            }
            gallery.apply();
            search.addTextChangedListener(new TextWatcher() {
                public void beforeTextChanged(CharSequence s, int i, int c, int n) { }
                public void onTextChanged(CharSequence s, int i, int b, int c) { }
                public void afterTextChanged(Editable s) {
                    String want = s.toString().trim().toLowerCase(Locale.ROOT);
                    for (int i = 0; i < cards.size(); i++)
                        cards.get(i).setVisibility(names.get(i).contains(want) ? View.VISIBLE : View.GONE);
                    gallery.filter(want);
                }
            });
        });
    }

    private void fileMenu(Item it, String full) {
        new Sheet(a).setTitle(it.name).setItems(new String[]{
            "📂 فتح بتطبيق على الموبايل", "🔗 مشاركة (واتساب، تيليغرام...)", "📥 حفظ على الموبايل", "✏️ تغيير الاسم", "🗑 حذف"}, (d, w) -> {
            if (w == 0) fetch(it, full, false);
            else if (w == 1) fetch(it, full, true);
            else if (w == 2) {
                file = full;
                start(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                    .setType(FileShare.mime(it.name)).putExtra(Intent.EXTRA_TITLE, it.name), DOWN);
            } else if (w == 3) rename(it, full);
            else delete(it, full);
        }).show();
    }

    private void folderMenu(Item it, String full) {
        new Sheet(a).setTitle(it.name).setItems(new String[]{"✏️ تغيير الاسم", "🗑 حذف (إذا كان فارغاً)"}, (d, w) -> {
            if (w == 0) rename(it, full); else delete(it, full);
        }).show();
    }

    private void ask(String title, String value, Got<String> done) {
        EditText e = new EditText(a);
        e.setSingleLine(true);
        e.setText(value);
        new Sheet(a).setTitle(title).setView(e).setNegativeButton("إلغاء", null)
            .setPositiveButton("حفظ", (d, w) -> {
                String n = e.getText().toString().trim();
                if (n.isEmpty() || n.contains("/") || n.equals(".") || n.equals("..")) a.message("تنبيه", "الاسم غير صالح");
                else done.on(n);
            }).show();
    }

    private void newFolder() {
        String dir = path;
        ask("اسم المجلد الجديد", "", n -> sftp(s -> { s.mkdir(q(join(dir, n))); return ""; }, x -> a.refresh()));
    }

    private void rename(Item it, String full) {
        String dir = path;
        ask("الاسم الجديد", it.name, n -> {
            if (n.equals(it.name)) return;
            sftp(s -> {
                // لا نكتب فوق عنصر موجود
                if (exists(s, dir, n)) throw new Exception("يوجد عنصر بهذا الاسم");
                s.rename(q(full), q(join(dir, n)));
                return "";
            }, x -> a.refresh());
        });
    }

    private void delete(Item it, String full) {
        new Sheet(a).setTitle("⚠️ حذف نهائي")
            .setMessage("حذف «" + it.name + "»؟\nقد لا يذهب إلى سلة المحذوفات، ولا يمكن التراجع.")
            .setNegativeButton("إلغاء", null)
            .setPositiveButton("احذف", (d, w) -> sftp(s -> {
                if (it.folder) s.rmdir(q(full)); else s.rm(q(full));
                return "";
            }, x -> a.refresh())).show();
    }

    private static boolean exists(ChannelSftp s, String dir, String name) throws Exception {
        for (Object x : s.ls(q(dir)))
            if (((ChannelSftp.LsEntry) x).getFilename().equals(name)) return true;
        return false;
    }

    /** ينزل الملف مؤقتاً ثم يسلمه لتطبيق على الموبايل. */
    private void fetch(Item it, String full, boolean share) {
        File dir = new File(a.getCacheDir(), FileShare.DIR);
        if (it.size > dir.getParentFile().getUsableSpace() - 100_000_000L) {
            a.message("المساحة لا تكفي", "الملف " + size(it.size));
            return;
        }
        SftpProgressMonitor progress = progress("جارٍ التنزيل", it.size);
        sftp(s -> {
            dir.mkdirs();
            File[] old = dir.listFiles();
            if (old != null) for (File f : old) f.delete();
            File to = new File(dir, it.name);
            try (OutputStream o = new java.io.FileOutputStream(to)) { s.get(q(full), o, progress); }
            return to;
        }, to -> {
            status.setText("✅ اكتمل التنزيل");
            Uri uri = FileShare.uri(a, to);
            String type = FileShare.mime(to.getName());
            Intent i = share
                ? new Intent(Intent.ACTION_SEND).setType(type).putExtra(Intent.EXTRA_STREAM, uri)
                : new Intent(Intent.ACTION_VIEW).setDataAndType(uri, type);
            i.setClipData(ClipData.newRawUri("", uri));
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            start(Intent.createChooser(i, share ? "مشاركة" : "فتح بواسطة"), 0);
        });
    }

    private SftpProgressMonitor progress(String what, long total) {
        TextView t = status;
        return new SftpProgressMonitor() {
            long done;
            int last = -1;
            public void init(int op, String src, String dest, long max) { }
            public boolean count(long n) {
                done += n;
                int p = total > 0 ? (int) Math.min(100, done * 100 / total) : 0;
                if (p != last) {
                    last = p;
                    a.runOnUiThread(() -> t.setText(what + "... " + (total > 0 ? p + "%" : "")));
                }
                // مغادرة التطبيق نهائياً توقف النقل
                return !a.isDestroyed();
            }
            public void end() { }
        };
    }

    private void pick() {
        start(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
            .putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true), UP);
    }

    private void start(Intent i, int code) {
        try {
            a.startActivityForResult(i, code);
        } catch (android.content.ActivityNotFoundException e) {
            a.message("الملفات", "لا يوجد تطبيق مناسب على الموبايل");
        }
    }

    void result(int code, Intent data) {
        String remote = file, dir = path;
        if (status == null) return;
        if (code == DOWN) {
            Uri uri = data.getData();
            SftpProgressMonitor p = progress("جارٍ الحفظ", 0);
            sftp(s -> {
                try (OutputStream o = a.getContentResolver().openOutputStream(uri)) { s.get(q(remote), o, p); }
                return "";
            }, x -> { status.setText("✅ تم الحفظ"); a.message("الملفات", "اكتمل الحفظ على الموبايل"); });
            return;
        }
        List<Uri> uris = new ArrayList<>();
        ClipData many = data.getClipData();
        if (many != null) for (int i = 0; i < many.getItemCount(); i++) uris.add(many.getItemAt(i).getUri());
        else if (data.getData() != null) uris.add(data.getData());
        TextView t = status;
        t.setText("جارٍ الرفع... ابقَ على هذه الشاشة");
        sftp(s -> {
            int n = 0;
            for (Uri uri : uris) {
                String name = "upload";
                try (Cursor c = a.getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
                    if (c != null && c.moveToFirst()) name = c.getString(0).replace('/', '_');
                }
                // لا نكتب فوق ملف موجود
                if (exists(s, dir, name)) name = System.currentTimeMillis() + "-" + name;
                try (InputStream in = a.getContentResolver().openInputStream(uri)) { s.put(in, q(join(dir, name))); }
                String step = "تم رفع " + (++n) + " من " + uris.size();
                a.runOnUiThread(() -> t.setText(step));
            }
            return n;
        }, n -> { a.message("الملفات", "اكتمل رفع " + n + " ملف"); a.refresh(); });
    }

    private static String icon(String name) {
        String type = FileShare.mime(name);
        return type.startsWith("video/") ? "🎬" : type.startsWith("image/") ? "🖼" : type.startsWith("audio/") ? "🎵" : "📄";
    }

    private static String size(long b) {
        if (b < 1024) return b + " B";
        if (b < 1L << 20) return (b >> 10) + " KB";
        if (b < 1L << 30) return String.format(Locale.US, "%.1f MB", b / 1048576.0);
        return String.format(Locale.US, "%.2f GB", b / 1073741824.0);
    }

    private static String date(int seconds) {
        return new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new java.util.Date(seconds * 1000L));
    }
}
