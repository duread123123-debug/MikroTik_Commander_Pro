package iq.home.commander;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

/** عداد دائري مفتوح من الأسفل: النسبة بالوسط والاسم تحته. */
final class Gauge extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final String name, english;
    private final int accent, ink, muted;
    private int value = -1;
    /** 0 دائري، 1 شريط، 2 عداد بإبرة */
    int style;
    int valueColor;

    Gauge(Context c, String name, String english, int accent, int ink, int muted) {
        super(c);
        this.name = name;
        this.english = english;
        this.accent = accent;
        this.ink = ink;
        this.valueColor = ink;
        this.muted = muted;
    }

    private float thick() {
        int v = getContext() instanceof MainActivity ? ((MainActivity) getContext()).pref("gw") : 0;
        return v <= 0 ? 1f : v / 100f;
    }

    void set(int percent) {
        value = Math.max(0, Math.min(100, percent));
        setContentDescription(name + " " + value + "%");
        invalidate();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        float ratio = style == 1 ? 0.19f : style == 2 ? 0.88f : 1.16f;
        setMeasuredDimension(w, (int) (w * ratio));
    }

    @Override
    protected void onDraw(Canvas c) {
        if (style == 1) { bar(c); return; }
        if (style == 2) { needle(c); return; }
        float w = getWidth(), cx = w / 2, radius = w * 0.31f, cy = radius + w * 0.09f, stroke = w * 0.055f * thick();
        RectF oval = new RectF(cx - radius, cy - radius, cx + radius, cy + radius);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(stroke);
        p.setColor((muted & 0x00ffffff) | 0x44000000);
        c.drawArc(oval, 135, 270, false, p);
        float sweep = Math.max(value, 1) * 2.7f;
        if (value >= 0) {
            // توهج ثم القوس ثم رأس مضيء
            p.setColor((accent & 0x00ffffff) | 0x33000000);
            p.setStrokeWidth(stroke * 2);
            c.drawArc(oval, 135, sweep, false, p);
            p.setColor(accent);
            p.setStrokeWidth(stroke);
            c.drawArc(oval, 135, sweep, false, p);
            double end = Math.toRadians(135 + sweep);
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(cx + radius * (float) Math.cos(end), cy + radius * (float) Math.sin(end), stroke * 0.8f, p);
        }
        p.setStyle(Paint.Style.FILL);
        p.setTextAlign(Paint.Align.CENTER);
        p.setColor(ink);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setTextSize(w * 0.17f);
        p.setColor(valueColor);
        c.drawText(value < 0 ? "…" : value + "%", cx, cy + w * 0.06f, p);
        p.setColor(ink);
        p.setTextSize(w * 0.1f);
        c.drawText(name, cx, cy + radius + w * 0.17f, p);
        p.setTypeface(Typeface.DEFAULT);
        p.setColor(muted);
        p.setTextSize(w * 0.075f);
        c.drawText(english, cx, cy + radius + w * 0.28f, p);
    }

    private void label(Canvas c, String s, float x, float y, float size, int color, Paint.Align align) {
        p.setStyle(Paint.Style.FILL);
        p.setTextAlign(align);
        p.setColor(color);
        p.setTextSize(size);
        c.drawText(s, x, y, p);
    }

    private void line(Canvas c, float x1, float x2, float y, float width, int color) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(width * thick());
        p.setColor(color);
        c.drawLine(x1, y, x2, y, p);
    }

    private void bar(Canvas c) {
        float w = getWidth(), pad = w * 0.04f, size = w * 0.05f, y = w * 0.13f;
        label(c, name + "  " + english, w - pad, w * 0.07f, size, ink, Paint.Align.RIGHT);
        label(c, value < 0 ? "…" : value + "%", pad, w * 0.07f, size, valueColor, Paint.Align.LEFT);
        line(c, pad, w - pad, y, w * 0.035f, (muted & 0x00ffffff) | 0x44000000);
        // يمتلئ من اليمين
        if (value > 0) line(c, w - pad, w - pad - (w - 2 * pad) * value / 100f, y, w * 0.035f, accent);
    }

    private void needle(Canvas c) {
        float w = getWidth(), cx = w / 2, radius = w * 0.36f, cy = radius + w * 0.08f;
        RectF oval = new RectF(cx - radius, cy - radius, cx + radius, cy + radius);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.BUTT);
        p.setStrokeWidth(w * 0.07f * thick());
        int[] zones = {0xff22c55e, 0xfff59e0b, 0xffef4444};
        float[] start = {180, 288, 333}, sweep = {108, 45, 27};
        for (int i = 0; i < 3; i++) {
            p.setColor(zones[i]);
            c.drawArc(oval, start[i], sweep[i], false, p);
        }
        double angle = Math.toRadians(180 + Math.max(value, 0) * 1.8);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(w * 0.025f * thick());
        p.setColor(accent);
        c.drawLine(cx, cy, cx + radius * 0.8f * (float) Math.cos(angle), cy + radius * 0.8f * (float) Math.sin(angle), p);
        p.setStyle(Paint.Style.FILL);
        c.drawCircle(cx, cy, w * 0.04f, p);
        label(c, value < 0 ? "…" : value + "%", cx, cy + w * 0.19f, w * 0.15f, valueColor, Paint.Align.CENTER);
        label(c, name + " " + english, cx, cy + w * 0.32f, w * 0.085f, muted, Paint.Align.CENTER);
    }
}
