package iq.home.commander;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.text.method.PasswordTransformationMethod;
import android.view.MotionEvent;
import android.view.View;
import android.widget.EditText;

/** زر العين داخل حقل كلمة المرور: يظهرها ويخفيها. */
final class Eye extends Drawable {
    private final int size;
    private boolean shown;
    private Eye(int size) { this.size = size; }

    static void add(EditText e) {
        int size = (int) (28 * e.getResources().getDisplayMetrics().density);
        Eye eye = new Eye(size);
        eye.setBounds(0, 0, size, size);
        e.setTransformationMethod(PasswordTransformationMethod.getInstance());
        e.setTextDirection(View.TEXT_DIRECTION_LTR);
        e.setCompoundDrawables(null, null, eye, null);
        e.setCompoundDrawablePadding(size / 3);
        e.setOnTouchListener((v, event) -> {
            if (event.getX() < e.getWidth() - e.getPaddingRight() - size * 1.5f) return false;
            if (event.getAction() == MotionEvent.ACTION_UP) {
                int at = e.getSelectionEnd();
                eye.shown = !eye.shown;
                e.setTransformationMethod(eye.shown ? null : PasswordTransformationMethod.getInstance());
                if (at >= 0) e.setSelection(at);
                eye.invalidateSelf();
                e.invalidate();
            }
            return true;
        });
    }

    @Override public void draw(Canvas c) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        RectF b = new RectF(getBounds());
        float w = b.width(), x = b.centerX(), y = b.centerY();
        p.setColor(0xff8a96ad);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(w * 0.08f);
        p.setStrokeCap(Paint.Cap.ROUND);
        android.graphics.Path path = new android.graphics.Path();
        path.moveTo(b.left + w * 0.05f, y);
        path.quadTo(x, y - w * 0.55f, b.right - w * 0.05f, y);
        path.quadTo(x, y + w * 0.55f, b.left + w * 0.05f, y);
        c.drawPath(path, p);
        c.drawCircle(x, y, w * 0.13f, p);
        // الخط المائل يعني أن الكلمة مخفية
        if (!shown) c.drawLine(b.left + w * 0.15f, b.bottom - w * 0.15f, b.right - w * 0.15f, b.top + w * 0.15f, p);
    }

    @Override public int getIntrinsicWidth() { return size; }
    @Override public int getIntrinsicHeight() { return size; }
    @Override public void setAlpha(int alpha) { }
    @Override public void setColorFilter(ColorFilter f) { }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
