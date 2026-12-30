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
    private static final int[] TINTS = {0xff4f8cff, 0xff14b8a6, 0xff8b5cf6, 0xfff97316, 0xff22c55e, 0xff06b6d4, 0xffec4899};

    /** في الوضع الفاتح الأيقونات بلون كامل ورمز أبيض. */
    static boolean solid;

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

    /** أيقونات خطية على شبكة 24×24 بدل الرموز التعبيرية. */
    private static final String[][] ICONS = {
        {"📱", "M7 2L17 2Q19 2 19 4L19 20Q19 22 17 22L7 22Q5 22 5 20L5 4Q5 2 7 2Z M10 18L14 18"},
        {"📊", "M4 20L20 20 M7 17L7 11 M12 17L12 5 M17 17L17 8"},
        {"📈", "M3 17L9 11L13 15L21 6 M15 6L21 6L21 12"},
        {"👷", "M12 3L20 6L20 12Q19 19 12 22Q5 19 4 12L4 6Z M8 12L11 15L16 9"},
        {"🩺", "M2 12L7 12L10 5L14 19L17 12L22 12"},
        {"📶", "M3 9Q12 1 21 9 M6 13Q12 8 18 13 M9 17Q12 14 15 17 o12 20 1"},
        {"⌨", "M3 5L21 5L21 19L3 19Z M7 9L10 12L7 15 M13 15L17 15"},
        {"📚", "M4 4L9 4L9 20L4 20Z M9 4L14 4L14 20L9 20 M15 5L19 4L22 19L18 20Z"},
        {"🔎", "o11 11 7 M16 16L21 21"},
        {"⭐", "M12 3L15 9L21 10L16 14L18 21L12 17L6 21L8 14L3 10L9 9Z"},
        {"💾", "M5 3L17 3L21 7L21 21L3 21L3 5Q3 3 5 3Z M7 3L7 9L16 9 M7 21L7 14L17 14L17 21"},
        {"🛡", "M12 3L20 6L20 12Q19 19 12 22Q5 19 4 12L4 6Z"},
        {"🗄", "M4 4L20 4L20 10L4 10Z M4 14L20 14L20 20L4 20Z o8 7 1 o8 17 1"},
        {"🎓", "M2 9L12 4L22 9L12 14Z M6 12L6 17Q12 21 18 17L18 12"},
        {"🌐", "o12 12 9 M3 12L21 12 M12 3Q6 12 12 21 Q18 12 12 3"},
        {"🚀", "o12 13 8 M12 13L16 9 M9 2L15 2"},
        {"👥", "o9 8 4 M2 21Q2 14 9 14Q16 14 16 21 M16 4Q21 8 16 12 M18 15Q22 16 22 21"},
        {"🌡", "M10 4Q12 2 14 4L14 14Q17 17 15 20Q12 23 9 20Q7 17 10 14Z M12 9L12 17"},
        {"🕒", "o12 12 9 M12 7L12 12L16 14"},
        {"🛟", "o12 12 9 o12 12 4 M6 6L9 9 M18 6L15 9 M6 18L9 15 M18 18L15 15"},
        {"🏠", "M3 11L12 3L21 11 M5 10L5 21L19 21L19 10 M10 21L10 15L14 15L14 21"},
        {"🔲", "M4 4L10 4L10 10L4 10Z M14 4L20 4L20 10L14 10Z M4 14L10 14L10 20L4 20Z M14 14L20 14L20 20L14 20Z"},
        {"⚙", "M3 7L21 7 M3 17L21 17 o15 7 3 o9 17 3"},
        {"🛜", "M3 14L21 14L21 20L3 20Z o7 17 1 M17 14L17 8 M13 6Q17 2 21 6"},
        {"🔒", "M5 11L19 11L19 21L5 21Z M8 11L8 7Q8 3 12 3Q16 3 16 7L16 11"},
        {"🔄", "M20 12Q20 20 12 20Q4 20 4 12Q4 4 12 4Q17 4 19 8 M19 3L19 8L14 8"}};

    private static android.graphics.Path path(String d) {
        android.graphics.Path p = new android.graphics.Path();
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("([MLCQZo])([^MLCQZo]*)").matcher(d);
        while (m.find()) {
            String[] t = m.group(2).trim().split(" +");
            float[] n = new float[t[0].isEmpty() ? 0 : t.length];
            for (int i = 0; i < n.length; i++) n[i] = Float.parseFloat(t[i]);
            switch (m.group(1).charAt(0)) {
                case 'M': p.moveTo(n[0], n[1]); break;
                case 'L': p.lineTo(n[0], n[1]); break;
                case 'Q': p.quadTo(n[0], n[1], n[2], n[3]); break;
                case 'C': p.cubicTo(n[0], n[1], n[2], n[3], n[4], n[5]); break;
                case 'o': p.addCircle(n[0], n[1], n[2], android.graphics.Path.Direction.CW); break;
                default: p.close();
            }
        }
        return p;
    }

    /** خلفية شفافة بلون الأيقونة، والأيقونة خطية. الرمز غير المعروف يبقى كما هو. */
    static Drawable badge(String icon, int size) {
        String clean = icon.replace("\uFE0F", "");
        int tint = TINTS[Math.abs(clean.hashCode() % TINTS.length)];
        String data = null;
        for (String[] x : ICONS) if (x[0].equals(clean)) data = x[1];
        android.graphics.Path shape = data == null ? null : path(data);
        boolean full = solid;
        Drawable d = new Drawing(size) {
            public void draw(Canvas c) {
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                RectF r = new RectF(getBounds());
                p.setColor(full ? tint : (tint & 0x00ffffff) | 0x2e000000);
                c.drawRoundRect(r, r.width() * 0.34f, r.width() * 0.34f, p);
                p.setColor(full ? 0xffffffff : tint);
                if (shape == null) {
                    p.setColor(0xffffffff);
                    p.setTextAlign(Paint.Align.CENTER);
                    p.setTextSize(r.width() * 0.48f);
                    c.drawText(icon, r.centerX(), r.centerY() - (p.ascent() + p.descent()) / 2, p);
                    return;
                }
                c.save();
                c.translate(r.left + r.width() * 0.22f, r.top + r.height() * 0.22f);
                c.scale(r.width() * 0.56f / 24, r.height() * 0.56f / 24);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeJoin(Paint.Join.ROUND);
                c.drawPath(shape, p);
                c.restore();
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
