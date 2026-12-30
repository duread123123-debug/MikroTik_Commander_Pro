package iq.home.commander;

import android.app.AlertDialog;
import android.content.Context;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;

/** نافذة تنغلق بالسحب لليمين أو اليسار، ومعها أدوات معرفة حركة السحب. */
final class Sheet extends AlertDialog.Builder {
    Sheet(Context c) { super(c); }

    @Override
    public AlertDialog show() {
        AlertDialog d = super.show();
        Window w = d.getWindow();
        if (w == null) return d;
        Window.Callback real = w.getCallback();
        Swipe swipe = new Swipe(w.getContext());
        w.setCallback((Window.Callback) Proxy.newProxyInstance(Window.Callback.class.getClassLoader(),
            new Class<?>[]{Window.Callback.class}, (proxy, method, args) -> {
                if (method.getName().equals("dispatchTouchEvent")) {
                    MotionEvent e = (MotionEvent) args[0];
                    if (swipe.feed(e, w.getDecorView()) != 0) {
                        cancel(real::dispatchTouchEvent, e);
                        d.cancel();
                        return true;
                    }
                }
                try { return method.invoke(real, args); }
                catch (InvocationTargetException x) { throw x.getCause(); }
            }));
        return d;
    }

    /** نلغي اللمسة حتى لا تُحسب ضغطة على عنصر. */
    static void cancel(java.util.function.Predicate<MotionEvent> to, MotionEvent e) {
        MotionEvent c = MotionEvent.obtain(e);
        c.setAction(MotionEvent.ACTION_CANCEL);
        to.test(c);
        c.recycle();
    }

    /** سحبة أفقية سريعة وواضحة. */
    static final class Swipe {
        private final float min;
        private float x, y;
        private long at;
        private boolean valid;
        Swipe(Context c) { min = 80 * c.getResources().getDisplayMetrics().density; }

        /** عند رفع الإصبع: -1 سحب لليسار، 1 لليمين، 0 ليس سحباً. */
        int feed(MotionEvent e, View root) {
            int action = e.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                x = e.getRawX();
                y = e.getRawY();
                at = e.getEventTime();
                valid = !blocked(root, x, y);
            } else if (action == MotionEvent.ACTION_POINTER_DOWN || action == MotionEvent.ACTION_CANCEL) {
                valid = false;
            } else if (action == MotionEvent.ACTION_UP && valid) {
                float dx = e.getRawX() - x, dy = e.getRawY() - y;
                if (e.getEventTime() - at < 450 && Math.abs(dx) > min && Math.abs(dx) > 2 * Math.abs(dy))
                    return dx < 0 ? -1 : 1;
            }
            return 0;
        }

        /** الكتابة والمنزلقات والمفاتيح تحتاج السحب لنفسها. */
        private static boolean blocked(View v, float x, float y) {
            if (v.getVisibility() != View.VISIBLE) return false;
            int[] p = new int[2];
            v.getLocationOnScreen(p);
            if (x < p[0] || x > p[0] + v.getWidth() || y < p[1] || y > p[1] + v.getHeight()) return false;
            if (v instanceof android.widget.EditText || v instanceof android.widget.SeekBar || v instanceof android.widget.Switch) return true;
            if (v instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) v;
                for (int i = 0; i < g.getChildCount(); i++) if (blocked(g.getChildAt(i), x, y)) return true;
            }
            return false;
        }
    }
}
