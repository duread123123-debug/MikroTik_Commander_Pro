package iq.home.commander;

import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.os.PowerManager;
import android.os.SystemClock;
import android.widget.TextView;

/** إطار حي للبطاقات. يتحرك فقط وهو ظاهر، ويوقف مع توفير الطاقة. */
final class LiveFrame extends Drawable {
    private static final String[] NAMES = {"إيقاف", "ضوء يدور", "نبض", "ألوان متدرجة", "خط منقط يمشي", "لمعة تمر"};
    private static final String[] KEYS = {"lf:type", "lf:color", "lf:width", "lf:speed", "lf:glow"};
    private static int[] draft;

    private final MainActivity a;
    private final int[] v; // النوع، اللون، السمك، السرعة، التوهج
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final boolean saver;
    private final Runnable tick = this::invalidateSelf;

    private LiveFrame(MainActivity a, int[] v) {
        this.a = a;
        this.v = v;
        saver = a.getSystemService(PowerManager.class).isPowerSaveMode();
    }

    private static int[] saved(MainActivity a) {
        int[] v = {0, 0xff38bdf8, 30, 50, 40};
        for (int i = 0; i < v.length; i++)
            try { v[i] = Integer.parseInt(a.prefs.getString(KEYS[i], "" + v[i])); } catch (NumberFormatException ignored) { }
        return v;
    }

    static void attach(MainActivity a, TextView card) {
        int[] v = saved(a);
        card.setForeground(v[0] == 0 ? null : new LiveFrame(a, v));
    }

    /** المعاينة تتغير هنا، وباقي التطبيق ما يتغير إلا بعد «طبّق». */
    static void screen(MainActivity a) {
        a.screen("🎞 الإطار الحي", "جرّب بالمعاينة وبعدين طبّق");
        if (draft == null) draft = saved(a);
        TextView preview = a.card("معاينة الإطار\n" + NAMES[draft[0]], a.color(3), null);
        Runnable show = () -> preview.setForeground(draft[0] == 0 ? null : new LiveFrame(a, draft));
        show.run();
        a.button("نوع الحركة: " + NAMES[draft[0]] + " ▾", a.color(2), () ->
            new Sheet(a).setTitle("نوع الحركة").setItems(NAMES, (d, w) -> { draft[0] = w; a.refresh(); }).show());
        a.button("🎨 لون الإطار", a.color(2), () -> a.look.pick("لون الإطار", draft[1], c -> { draft[1] = c; a.refresh(); }));
        String[] labels = {"السمك", "السرعة", "قوة التوهج"};
        for (int i = 0; i < 3; i++) {
            int k = i + 2;
            a.look.slider(labels[i], "%", 0, 100, draft[k], x -> draft[k] = x, x -> { draft[k] = x; show.run(); });
        }
        a.button("✅ طبّق على كل البطاقات", a.color(3), () -> {
            a.undo.prefs("الإطار الحي", () -> {
                android.content.SharedPreferences.Editor e = a.prefs.edit();
                for (int i = 0; i < KEYS.length; i++) e.putString(KEYS[i], "" + draft[i]);
                e.apply();
                draft = null;
            });
            a.refresh();
        });
        a.button("✖ إلغاء التغييرات", a.color(4), () -> { draft = null; a.refresh(); });
    }

    @Override public void draw(Canvas c) {
        float w = a.dp(1) + a.dp(6) * v[2] / 100f;
        long period = 6000 - v[3] * 50;
        float phase = saver ? 0 : (SystemClock.uptimeMillis() % period) / (float) period;
        RectF r = new RectF(getBounds());
        r.inset(w * 1.5f, w * 1.5f);
        float radius = a.dp(20), cx = r.centerX(), cy = r.centerY();
        p.reset();
        p.setAntiAlias(true);
        p.setStyle(Paint.Style.STROKE);
        p.setColor(v[1]);
        float strength = v[0] == 2 ? 0.3f + 0.7f * (float) (0.5 + 0.5 * Math.sin(phase * 2 * Math.PI)) : 1;
        // التوهج: طبقتين شفافتين أعرض من الخط
        for (int k = 2; k >= 1; k--) {
            p.setStrokeWidth(w * (1 + k));
            p.setAlpha((int) (v[4] * strength / k));
            c.drawRoundRect(r, radius, radius, p);
        }
        p.setStrokeWidth(w);
        p.setAlpha((int) (255 * strength));
        if (v[0] == 1 || v[0] == 3) {
            float[] h = new float[3];
            Color.colorToHSV(v[1], h);
            int second = Color.HSVToColor(new float[]{(h[0] + 120) % 360, h[1], h[2]});
            int third = Color.HSVToColor(new float[]{(h[0] + 240) % 360, h[1], h[2]});
            SweepGradient g = new SweepGradient(cx, cy, v[0] == 1
                ? new int[]{v[1] & 0x00ffffff, v[1] & 0x00ffffff, v[1], v[1] & 0x00ffffff}
                : new int[]{v[1], second, third, v[1]}, null);
            Matrix m = new Matrix();
            m.setRotate(phase * 360, cx, cy);
            g.setLocalMatrix(m);
            p.setShader(g);
        } else if (v[0] == 4) {
            p.setPathEffect(new DashPathEffect(new float[]{a.dp(10), a.dp(6)}, -phase * a.dp(48)));
        }
        c.drawRoundRect(r, radius, radius, p);
        if (v[0] == 5) {
            float x = r.left + (r.width() * 2) * phase - r.width() / 2;
            p.setShader(new LinearGradient(x - a.dp(40), 0, x + a.dp(40), 0,
                new int[]{0x00ffffff, 0xffffffff, 0x00ffffff}, null, Shader.TileMode.CLAMP));
            c.drawRoundRect(r, radius, radius, p);
        }
        if (!saver && isVisible()) scheduleSelf(tick, SystemClock.uptimeMillis() + 33);
    }

    @Override public void setAlpha(int alpha) { }
    @Override public void setColorFilter(ColorFilter f) { }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
