package iq.home.commander;

import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.view.View;
import android.widget.TextView;

/** أشكال التصميم: أيقونات ملونة، بطاقات، تدرجات وشعار. */
final class Ui {
    private static final int[] TINTS = {0xff2563eb, 0xff0d9488, 0xff7c3aed, 0xffea580c, 0xff16a34a, 0xff0891b2, 0xffdb2777};

    static GradientDrawable box(int fill, int stroke, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(radius);
        if (stroke != 0) d.setStroke(2, stroke);
        return d;
    }

    static GradientDrawable gradient(int from, int to, int radius) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{from, to});
        d.setCornerRadius(radius);
        return d;
    }

    static Drawable ripple(Drawable content) {
        return new RippleDrawable(ColorStateList.valueOf(0x333b9dff), content, null);
    }

    /** يفصل الرمز التعبيري عن أول النص. */
    static String[] split(String s) {
        int i = s.indexOf(' ');
        if (i > 0 && i <= 8 && s.charAt(0) >= 0x2000) return new String[]{s.substring(0, i), s.substring(i).trim()};
        return new String[]{null, s};
    }

    /** مربع دائري الحواف وفيه رمز. */
    static Drawable badge(String icon, int size) {
        int tint = TINTS[Math.abs(icon.hashCode() % TINTS.length)];
        Drawable d = new Drawing(size) {
            public void draw(Canvas c) {
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                p.setColor(tint);
                RectF r = new RectF(getBounds());
                c.drawRoundRect(r, size * 0.28f, size * 0.28f, p);
                p.setColor(0xffffffff);
                p.setTextAlign(Paint.Align.CENTER);
                p.setTextSize(size * 0.5f);
                c.drawText(icon, r.centerX(), r.centerY() - (p.ascent() + p.descent()) / 2, p);
            }
        };
        d.setBounds(0, 0, size, size);
        return d;
    }

    static Drawable logo(int size) {
        Drawable d = new Drawing(size) {
            public void draw(Canvas c) {
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                p.setColor(0xff1565d8);
                float s = size;
                c.translate(getBounds().left, getBounds().top);
                c.drawRoundRect(new RectF(0, 0, s, s), s * 0.24f, s * 0.24f, p);
                p.setColor(0xffffffff);
                p.setTextAlign(Paint.Align.CENTER);
                p.setFakeBoldText(true);
                p.setTextSize(s * 0.5f);
                c.drawText("M", s * 0.45f, s * 0.75f, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(s * 0.05f);
                for (float r : new float[]{0.13f, 0.24f})
                    c.drawArc(new RectF(s * (0.62f - r), s * (0.36f - r), s * (0.62f + r), s * (0.36f + r)), -90, 90, false, p);
            }
        };
        d.setBounds(0, 0, size, size);
        return d;
    }

    /** يحول أي TextView إلى بطاقة: أيقونة، عنوان عريض، وصف صغير وسهم. */
    static void decorate(TextView t, String s, int title, int sub, int px, boolean arrow) {
        String[] parts = split(s);
        String text = parts[1];
        SpannableString styled = new SpannableString(text);
        int end = text.indexOf('\n');
        if (end > 0) {
            styled.setSpan(new StyleSpan(1), 0, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            styled.setSpan(new RelativeSizeSpan(1.1f), 0, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            styled.setSpan(new RelativeSizeSpan(0.85f), end, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            styled.setSpan(new ForegroundColorSpan(sub), end, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        t.setText(styled);
        t.setTextColor(title);
        t.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        t.setGravity(android.view.Gravity.CENTER_VERTICAL | android.view.Gravity.START);
        t.setCompoundDrawablePadding(px / 3);
        Drawable icon = parts[0] == null ? null : badge(parts[0], px);
        Drawable chevron = null;
        if (arrow) {
            chevron = new Drawing(px / 3) {
                public void draw(Canvas c) {
                    Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                    p.setColor(sub);
                    p.setTextSize(px * 0.55f);
                    c.drawText("‹", getBounds().left, getBounds().bottom, p);
                }
            };
            chevron.setBounds(0, 0, px / 3, px / 2);
        }
        t.setCompoundDrawablesRelative(icon, null, chevron, null);
    }

    private abstract static class Drawing extends Drawable {
        private final int dim;
        Drawing(int d) { dim = d; }
        public int getIntrinsicWidth() { return dim; }
        public int getIntrinsicHeight() { return dim; }
        public void setAlpha(int a) { }
        public void setColorFilter(ColorFilter f) { }
        public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}
