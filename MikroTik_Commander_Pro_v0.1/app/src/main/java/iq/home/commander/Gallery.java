package iq.home.commander;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.media.ExifInterface;
import android.media.MediaDataSource;
import android.media.MediaMetadataRetriever;
import android.util.LruCache;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import com.jcraft.jsch.ChannelSftp;
import com.jcraft.jsch.Session;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** عرض ملفات NAS كمصغرات: صور، ولقطات من الأفلام، ومعاينة متحركة. */
final class Gallery {
    private static final int VIDEO = 0xfff97316, PHOTO = 0xff22c55e, WORKERS = 2, WIDE = 480;
    private static final String[] FILTERS = {"🗂 الكل", "🎬 الفيديو", "🖼 الصور"};

    private final MainActivity a;
    private final int gen;
    private final List<Tile> tiles = new ArrayList<>();
    private final ExecutorService pool = Executors.newFixedThreadPool(WORKERS);
    private final List<Session> sessions = new ArrayList<>();
    private final ThreadLocal<ChannelSftp> channel = new ThreadLocal<>();
    private final LruCache<String, Bitmap> memory =
        new LruCache<String, Bitmap>((int) (Runtime.getRuntime().maxMemory() / 6)) {
            @Override protected int sizeOf(String k, Bitmap b) { return b.getByteCount(); }
        };
    private final File cache;
    private Flow flow;
    private String want = "";
    private int running;
    private long ticks;
    private boolean playing, closed;

    Gallery(MainActivity a) {
        this.a = a;
        gen = a.gen;
        cache = new File(a.getCacheDir(), "thumbs");
        cache.mkdirs();
    }

    private int pref(String k, int d) { return a.prefs.getInt(k, d); }
    private void keep(String k, int v) { a.prefs.edit().putInt(k, v).apply(); }

    // ───── أزرار التحكم ─────
    void controls() {
        android.widget.Button play = a.button("▶ معاينة الكل", a.color(4), () -> { });
        play.setOnClickListener(v -> {
            playing = !playing;
            relabel(play, playing ? "⏸ إيقاف المعاينة" : "▶ معاينة الكل");
        });
        android.widget.Button filter = a.button("العرض: " + FILTERS[pref("g_filter", 0)], a.color(4), () -> { });
        filter.setOnClickListener(v -> {
            keep("g_filter", (pref("g_filter", 0) + 1) % FILTERS.length);
            filter.setText("العرض: " + FILTERS[pref("g_filter", 0)]); // يبدأ بكلمة، فهو زر نصي
            apply();
        });
        slider("⏱ القفز كل ", " ثانية", "g_jump", 5, 600, 30);
        slider("📐 حجم المعاينة ", "%", "g_size", 25, 100, 50);
        android.widget.Button info = a.button(pref("g_info", 1) == 1 ? "🙈 إخفاء التفاصيل" : "👁 إظهار التفاصيل", a.color(4), () -> { });
        info.setOnClickListener(v -> {
            keep("g_info", 1 - pref("g_info", 1));
            relabel(info, pref("g_info", 1) == 1 ? "🙈 إخفاء التفاصيل" : "👁 إظهار التفاصيل");
            apply();
        });
        slider("🔠 حجم التفاصيل ", "%", "g_det", 60, 200, 100);
        a.button("🧹 مسح المعاينات المحفوظة على الموبايل", a.color(4), () -> {
            File[] all = cache.listFiles();
            if (all != null) for (File f : all) f.delete();
            memory.evictAll();
            a.refresh();
        });
    }

    private void relabel(TextView b, String s) {
        Ui.decorate(b, s, a.color(3), a.color(4), a.dp(46), true);
    }

    private void slider(String before, String after, String key, int min, int max, int def) {
        TextView t = a.text(before + pref(key, def) + after, 14, a.color(3));
        SeekBar s = new SeekBar(a);
        s.setMax(max - min);
        s.setProgress(pref(key, def) - min);
        s.setPadding(a.dp(16), a.dp(10), a.dp(16), a.dp(10));
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar b, int p, boolean user) {
                if (!user) return;
                keep(key, min + p);
                t.setText(before + (min + p) + after);
                if (!key.equals("g_jump")) apply();
            }
            public void onStartTrackingTouch(SeekBar b) { }
            public void onStopTrackingTouch(SeekBar b) {
                if (key.equals("g_jump")) for (Tile x : tiles) x.step = 0;
            }
        });
        a.body.addView(s);
    }

    // ───── البلاطات ─────
    void begin() {
        flow = new Flow();
        a.body.addView(flow, new LinearLayout.LayoutParams(-1, -2));
        pool.execute(this::trim);
        tick();
    }

    void add(String name, String path, long size, int time, String details, Runnable click) {
        Tile t = new Tile();
        String type = FileShare.mime(name);
        t.video = type.startsWith("video/");
        t.image = type.startsWith("image/");
        t.path = path;
        t.name = name;
        t.size = size;
        t.key = hash(path + "|" + size + "|" + time);
        t.box = new LinearLayout(a);
        t.box.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable frame = new GradientDrawable();
        frame.setColor(a.color(1));
        frame.setCornerRadius(a.dp(14));
        // الفيديو: إطار برتقالي سميك. الصورة: أخضر رفيع.
        frame.setStroke(a.dp(t.video ? 4 : 2), t.video ? VIDEO : t.image ? PHOTO : a.color(4));
        t.box.setBackground(Ui.ripple(frame));
        t.box.setPadding(a.dp(6), a.dp(6), a.dp(6), a.dp(6));
        t.pic = new Picture(t);
        t.box.addView(t.pic, new LinearLayout.LayoutParams(-1, -2));
        t.text = new TextView(a);
        t.text.setText(name + "\n" + details);
        t.text.setTextColor(a.color(3));
        t.text.setPadding(a.dp(4), a.dp(4), a.dp(4), a.dp(2));
        t.box.addView(t.text);
        t.box.setOnClickListener(v -> click.run());
        t.box.setOnLongClickListener(v -> { click.run(); return true; });
        tiles.add(t);
        flow.addView(t.box);
    }

    void filter(String text) {
        want = text;
        apply();
    }

    void apply() {
        if (flow == null) return;
        int f = pref("g_filter", 0);
        for (Tile t : tiles) {
            boolean show = (f == 0 || (f == 1 && t.video) || (f == 2 && t.image))
                && t.name.toLowerCase(Locale.ROOT).contains(want);
            t.box.setVisibility(show ? View.VISIBLE : View.GONE);
            t.text.setVisibility(pref("g_info", 1) == 1 ? View.VISIBLE : View.GONE);
            t.text.setTextSize(11 * pref("g_det", 100) / 100f * a.zoom());
        }
        flow.requestLayout();
    }

    private static final class Tile {
        String path, name, key, shown;
        long size;
        boolean video, image, busy, failed;
        int step, duration;
        LinearLayout box;
        View pic;
        TextView text;
    }

    /** يحمّل الظاهر على الشاشة فقط، ويبدل لقطات الأفلام أثناء المعاينة. */
    private void tick() {
        if (a.gen != gen || a.isFinishing() || a.isDestroyed()) { close(); return; }
        flow.postDelayed(this::tick, 400);
        if (a.getWindow().getDecorView().getWindowVisibility() != View.VISIBLE) return;
        ticks++;
        Rect r = new Rect();
        for (Tile t : tiles) {
            if (t.box.getVisibility() != View.VISIBLE || !t.pic.getGlobalVisibleRect(r)) continue;
            if (!t.video && !t.image) continue;
            // لقطة جديدة كل 1.2 ثانية، بشرط أن السابقة ظهرت
            if (playing && t.video && ticks % 3 == 0 && !t.busy && t.shown != null && t.shown.equals(wanted(t))) t.step++;
            String key = wanted(t);
            if (memory.get(key) != null) {
                if (!key.equals(t.shown)) { t.shown = key; t.pic.invalidate(); }
            } else if (!t.busy && !t.failed && running < WORKERS) load(t, key);
        }
    }

    private int jump() { return pref("g_jump", 30); }

    /** ثانية اللقطة: تبدأ من عُشر الفيلم ثم تقفز حسب اختيارك، وترجع من الأول. */
    private int second(Tile t) {
        if (!t.video) return -1;
        int start = t.duration / 10, at = start + t.step * jump();
        if (t.duration > 0 && at >= t.duration) { t.step = 0; at = start; }
        return at;
    }

    private String wanted(Tile t) {
        if (t.video && t.duration == 0) t.duration = readDuration(t.key);
        return t.key + "_" + second(t);
    }

    private void load(Tile t, String key) {
        t.busy = true;
        running++;
        int step = t.step, gap = jump(), known = t.duration;
        pool.execute(() -> {
            Bitmap b = null;
            int[] length = {known};
            String saveAs = key;
            try {
                File f = new File(cache, key + ".jpg");
                if (known > 0 || !t.video) b = BitmapFactory.decodeFile(f.getPath());
                if (b == null && !closed) {
                    if (t.video) {
                        Remote source = new Remote(sftp(), t.path, t.size);
                        MediaMetadataRetriever m = new MediaMetadataRetriever();
                        try {
                            m.setDataSource(source);
                            String d = m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
                            if (d != null) length[0] = (int) Math.max(1, Long.parseLong(d) / 1000);
                            int at = length[0] / 10 + step * gap;
                            if (at >= length[0]) at = length[0] / 10;
                            saveAs = t.key + "_" + at;
                            b = small(m.getFrameAtTime(at * 1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC));
                        } finally {
                            m.release();
                        }
                        try (FileOutputStream o = new FileOutputStream(new File(cache, t.key + ".d"))) {
                            o.write(String.valueOf(length[0]).getBytes());
                        }
                    } else b = photo(t);
                    if (b != null) try (FileOutputStream o = new FileOutputStream(new File(cache, saveAs + ".jpg"))) {
                        b.compress(Bitmap.CompressFormat.JPEG, 80, o);
                    }
                }
            } catch (Exception | OutOfMemoryError e) {
                channel.remove();
                b = null;
            }
            Bitmap done = b;
            String at = saveAs;
            a.runOnUiThread(() -> {
                running--;
                t.busy = false;
                t.duration = length[0];
                if (done == null) t.failed = true;
                else memory.put(at, done);
                t.pic.invalidate();
            });
        });
    }

    private ChannelSftp sftp() throws Exception {
        ChannelSftp c = channel.get();
        if (c != null && c.isConnected()) return c;
        Session s = a.nas.session();
        synchronized (sessions) {
            if (closed) throw new IOException("closed");
            sessions.add(s);
        }
        s.connect(10000);
        s.setTimeout(30000);
        c = (ChannelSftp) s.openChannel("sftp");
        c.connect(10000);
        c.setBulkRequests(8);
        channel.set(c);
        return c;
    }

    private Bitmap photo(Tile t) throws Exception {
        if (t.size > 30L << 20) return null;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        sftp().get(NasFiles.q(t.path), out);
        byte[] data = out.toByteArray();
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(data, 0, data.length, o);
        o.inJustDecodeBounds = false;
        o.inSampleSize = 1;
        while (o.outWidth / (o.inSampleSize * 2) >= WIDE) o.inSampleSize *= 2;
        Bitmap b = small(BitmapFactory.decodeByteArray(data, 0, data.length, o));
        if (b == null) return null;
        int turn = 0;
        if (android.os.Build.VERSION.SDK_INT >= 24) {
            int way = new ExifInterface(new ByteArrayInputStream(data)).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1);
            turn = way == 6 ? 90 : way == 3 ? 180 : way == 8 ? 270 : 0;
        }
        if (turn == 0) return b;
        Matrix m = new Matrix();
        m.postRotate(turn);
        return Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
    }

    private static Bitmap small(Bitmap b) {
        if (b == null || b.getWidth() <= WIDE) return b;
        return Bitmap.createScaledBitmap(b, WIDE, Math.max(1, b.getHeight() * WIDE / b.getWidth()), true);
    }

    private int readDuration(String key) {
        File f = new File(cache, key + ".d");
        if (!f.exists()) return 0;
        try (java.util.Scanner s = new java.util.Scanner(f)) { return s.nextInt(); }
        catch (Exception e) { return 0; }
    }

    /** لا نترك المصغرات تكبر أكثر من 200MB. */
    private void trim() {
        File[] all = cache.listFiles();
        if (all == null) return;
        java.util.Arrays.sort(all, (x, y) -> Long.compare(y.lastModified(), x.lastModified()));
        long total = 0;
        for (File f : all) if ((total += f.length()) > 200L << 20) f.delete();
    }

    private void close() {
        synchronized (sessions) {
            closed = true;
            for (Session s : sessions) s.disconnect();
        }
        pool.shutdownNow();
        memory.evictAll();
    }

    private static String hash(String s) {
        try {
            StringBuilder b = new StringBuilder();
            for (byte x : MessageDigest.getInstance("MD5").digest(s.getBytes("UTF-8"))) b.append(String.format("%02x", x));
            return b.toString();
        } catch (Exception e) {
            return String.valueOf(s.hashCode());
        }
    }

    /** يقرأ من الفيلم الأجزاء المطلوبة فقط، بدون تنزيله كله. */
    private static final class Remote extends MediaDataSource {
        private static final int BLOCK = 256 * 1024;
        private final ChannelSftp s;
        private final String path;
        private final long size;
        private final Map<Long, byte[]> blocks = new LinkedHashMap<Long, byte[]>(16, 0.75f, true) {
            @Override protected boolean removeEldestEntry(Map.Entry<Long, byte[]> e) { return size() > 12; }
        };

        Remote(ChannelSftp s, String path, long size) {
            this.s = s;
            this.path = path;
            this.size = size;
        }

        @Override public synchronized int readAt(long position, byte[] buffer, int offset, int length) throws IOException {
            if (position >= size) return -1;
            int copied = 0;
            while (copied < length && position < size) {
                long n = position / BLOCK;
                byte[] block = blocks.get(n);
                if (block == null) blocks.put(n, block = read(n * BLOCK));
                int from = (int) (position % BLOCK), count = Math.min(length - copied, block.length - from);
                if (count <= 0) break;
                System.arraycopy(block, from, buffer, offset + copied, count);
                copied += count;
                position += count;
            }
            return copied == 0 ? -1 : copied;
        }

        private byte[] read(long start) throws IOException {
            byte[] b = new byte[(int) Math.min(BLOCK, size - start)];
            try (InputStream in = s.get(NasFiles.q(path), null, start)) {
                int have = 0, n;
                while (have < b.length && (n = in.read(b, have, b.length - have)) > 0) have += n;
                if (have < b.length) throw new IOException("short read");
            } catch (com.jcraft.jsch.SftpException e) {
                throw new IOException(e);
            }
            return b;
        }

        @Override public long getSize() { return size; }
        @Override public void close() { blocks.clear(); }
    }

    /** يرصف البلاطات من اليمين حسب نسبة الحجم المختارة. */
    private final class Flow extends ViewGroup {
        Flow() { super(a); }

        @Override protected void onMeasure(int w, int h) {
            int full = MeasureSpec.getSize(w), gap = a.dp(6);
            int wide = Math.max(1, full * pref("g_size", 50) / 100);
            int columns = Math.max(1, full / wide);
            if (columns == 1) wide = full * Math.max(pref("g_size", 50), 60) / 100;
            int used = 0, row = 0, total = 0;
            for (int i = 0; i < getChildCount(); i++) {
                View c = getChildAt(i);
                if (c.getVisibility() == GONE) continue;
                c.measure(MeasureSpec.makeMeasureSpec(wide - gap, MeasureSpec.EXACTLY), MeasureSpec.UNSPECIFIED);
                if (used + wide > full && used > 0) { total += row + gap; used = 0; row = 0; }
                used += wide;
                row = Math.max(row, c.getMeasuredHeight());
            }
            setMeasuredDimension(full, total + row);
        }

        @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
            int full = r - l, gap = a.dp(6), right = full, top = 0, row = 0;
            for (int i = 0; i < getChildCount(); i++) {
                View c = getChildAt(i);
                if (c.getVisibility() == GONE) continue;
                int wide = c.getMeasuredWidth() + gap;
                if (right - wide < 0 && right < full) { top += row + gap; right = full; row = 0; }
                c.layout(right - wide + gap / 2, top, right - gap / 2, top + c.getMeasuredHeight());
                right -= wide;
                row = Math.max(row, c.getMeasuredHeight());
            }
        }
    }

    /** الصورة نفسها مع علامة التشغيل ومدة الفيلم. */
    private final class Picture extends View {
        private final Tile t;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

        Picture(Tile t) {
            super(a);
            this.t = t;
        }

        @Override protected void onMeasure(int w, int h) {
            int wide = MeasureSpec.getSize(w);
            setMeasuredDimension(wide, wide * 3 / 4);
        }

        @Override protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            Bitmap b = t.shown == null ? null : memory.get(t.shown);
            if (b == null && t.shown != null) b = BitmapFactory.decodeFile(new File(cache, t.shown + ".jpg").getPath());
            p.setTextAlign(Paint.Align.CENTER);
            if (b == null) {
                p.setTextSize(h / 3f);
                p.setColor(0xffffffff);
                String icon = t.video ? "🎬" : t.image ? "🖼" : "📄";
                c.drawText(!t.failed && t.busy ? "⏳" : icon, w / 2f, h * 0.62f, p);
            } else {
                // نملأ المربع ونقص الزائد
                float scale = Math.max(w / (float) b.getWidth(), h / (float) b.getHeight());
                float bw = b.getWidth() * scale, bh = b.getHeight() * scale;
                c.save();
                c.clipRect(0, 0, w, h);
                c.drawBitmap(b, null, new RectF((w - bw) / 2, (h - bh) / 2, (w + bw) / 2, (h + bh) / 2), p);
                c.restore();
            }
            if (!t.video) return;
            String label = "▶";
            if (t.duration > 0) label += String.format(Locale.US, " %d:%02d", t.duration / 60, t.duration % 60);
            p.setTextSize(Math.max(a.dp(9), w / 13f));
            float width = p.measureText(label) + a.dp(10), high = p.getTextSize() + a.dp(6);
            p.setColor(VIDEO);
            c.drawRoundRect(new RectF(a.dp(4), h - high - a.dp(4), a.dp(4) + width, h - a.dp(4)), a.dp(6), a.dp(6), p);
            p.setColor(0xffffffff);
            c.drawText(label, a.dp(4) + width / 2, h - a.dp(4) - high * 0.28f, p);
        }
    }
}
