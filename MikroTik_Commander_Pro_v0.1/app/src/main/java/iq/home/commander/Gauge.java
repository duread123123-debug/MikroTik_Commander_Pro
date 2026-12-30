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

    Gauge(Context c, String name, String english, int accent, int ink, int muted) {
        super(c);
        this.name = name;
        this.english = english;
        this.accent = accent;
        this.ink = ink;
        this.muted = muted;
    }

    void set(int percent) {
        value = Math.max(0, Math.min(100, percent));
        setContentDescription(name + " " + value + "%");
        invalidate();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        setMeasuredDimension(w, (int) (w * 1.16f));
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), cx = w / 2, radius = w * 0.31f, cy = radius + w * 0.09f, stroke = w * 0.055f;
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
        c.drawText(value < 0 ? "…" : value + "%", cx, cy + w * 0.06f, p);
        p.setTextSize(w * 0.1f);
        c.drawText(name, cx, cy + radius + w * 0.17f, p);
        p.setTypeface(Typeface.DEFAULT);
        p.setColor(muted);
        p.setTextSize(w * 0.075f);
        c.drawText(english, cx, cy + radius + w * 0.28f, p);
    }
}
