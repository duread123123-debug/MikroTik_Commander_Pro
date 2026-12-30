package iq.home.commander;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** لوحة الرئيسية: ضغطة مطولة تحدد، سحب بكل الاتجاهات، تكبير من الزوايا، وتأكيد بعد رفع الإصبع. */
final class Arrange {
    private static final int COLS = 4;
    private final MainActivity a;
    private String[] labels;
    private Runnable[] targets;
    private String selected;
    /** زر محدد يُسحب، فلا يعمل تقليب الصفحات. */
    boolean busy() { return selected != null && board != null && board.isShown(); }
    private final List<String> history = new ArrayList<>();
    private final java.util.Map<String, String> values = new java.util.HashMap<>();
    private Board board;
    Arrange(MainActivity a) { this.a = a; }

    private static final class Item {
        String key, label;
        int index, x, y, w, h;
        boolean hidden;
    }

    private static String key(String label) { return Ui.split(label.split("\n")[0])[1]; }
    private String store() { return "ui3board" + a.pref("layout"); }

    private List<Item> load() {
        List<Item> items = new ArrayList<>(), fresh = new ArrayList<>();
        String saved = a.prefs.getString(store(), "");
        for (int i = 0; i < labels.length; i++) {
            Item it = new Item();
            it.index = i;
            it.label = labels[i];
            it.key = key(labels[i]);
            boolean found = false;
            for (String line : saved.split("\n")) {
                String[] p = line.split("\t");
                if (p.length != 6 || !p[0].equals(it.key)) continue;
                it.x = Integer.parseInt(p[1]);
                it.y = Integer.parseInt(p[2]);
                it.w = Integer.parseInt(p[3]);
                it.h = Integer.parseInt(p[4]);
                it.hidden = p[5].equals("1");
                found = true;
            }
            (found ? items : fresh).add(it);
        }
        // الأزرار الجديدة تنزل بالأسفل، وتبدأ من اليمين
        int bottom = 0;
        for (Item it : items) bottom = Math.max(bottom, it.y + it.h);
        int w = a.pref("layout") == 1 ? COLS : 2, n = 0;
        for (Item it : fresh) {
            it.w = w;
            it.h = 1;
            it.x = COLS - w - (n % (COLS / w)) * w;
            it.y = bottom + n / (COLS / w);
            n++;
            items.add(it);
        }
        return items;
    }

    private String encode(List<Item> items) {
        StringBuilder s = new StringBuilder();
        for (Item i : items)
            s.append(i.key).append('\t').append(i.x).append('\t').append(i.y).append('\t').append(i.w).append('\t')
                .append(i.h).append('\t').append(i.hidden ? 1 : 0).append('\n');
        return s.toString();
    }

    private void commit(String before, List<Item> items) {
        history.add(store() + "\f" + before);
        a.prefs.edit().putString(store(), encode(items)).apply();
    }

    private static boolean overlap(Item p, Item q) {
        return p.x < q.x + q.w && q.x < p.x + p.w && p.y < q.y + q.h && q.y < p.y + p.h;
    }

    /** الزر المحرك يبقى بمكانه، وما تحته ينزل. ثم تُحذف الأسطر الفارغة. */
    private static void settle(List<Item> items, Item moved) {
        List<Item> placed = new ArrayList<>(), rest = new ArrayList<>();
        for (Item i : items) if (!i.hidden && i != moved) rest.add(i);
        Collections.sort(rest, (p, q) -> p.y != q.y ? p.y - q.y : q.x - p.x);
        if (moved != null) placed.add(moved);
        for (Item i : rest) {
            boolean clash = true;
            while (clash) {
                clash = false;
                for (Item p : placed) if (overlap(i, p)) { i.y = p.y + p.h; clash = true; }
            }
            placed.add(i);
        }
        for (int row = 0, max = 200; row < max; row++) {
            boolean used = false, below = false;
            for (Item i : placed) {
                if (i.y <= row && row < i.y + i.h) used = true;
                if (i.y > row) below = true;
            }
            if (!below) break;
            if (!used) { for (Item i : placed) if (i.y > row) i.y--; row--; max--; }
        }
    }

    void show(String[] l, Runnable[] t) {
        labels = l;
        targets = t;
        List<Item> items = load();
        board = new Board(a, items);
        a.body.addView(board, new LinearLayout.LayoutParams(-1, -2));
        int hidden = 0;
        for (Item i : items) if (i.hidden) hidden++;
        a.text("اضغط مطولاً على زر: اسحبه لأي مكان، أو اسحب زواياه لتغيير حجمه. اضغطه مرة ثانية لإلغاء التحديد.", 12, a.color(4));
        a.button("👑 تمييز المحدد", a.color(4), () -> {
            if (selected != null) a.look.mark(selected);
            else Toast.makeText(a, "حدد زراً أولاً بضغطة مطولة", Toast.LENGTH_SHORT).show();
        });
        a.button("🙈 إخفاء المحدد", a.color(4), () -> hideSelected());
        if (hidden > 0) a.button("👁 إظهار المخفية (" + hidden + ")", a.color(4), this::unhide);
        a.button("↩️ تراجع عن آخر تغيير", a.color(4), this::undo);
        a.button("↺ إرجاع الترتيب الأصلي", a.color(4), () -> confirm("يرجع كل الأزرار لمكانها وحجمها الأصلي ويظهر المخفية.", () -> {
            history.add(store() + "\f" + a.prefs.getString(store(), ""));
            a.prefs.edit().remove(store()).apply();
            selected = null;
        }));
    }

    /** يحدث قيمة مربع حي بدون إعادة بناء الشاشة. */
    void update(String k, String value) {
        values.put(k, value);
        if (board != null) board.restyle(k);
    }

    void editor(String[] l, Runnable[] t) {
        a.screen("تخصيص الرئيسية", "اضغط مطولاً ثم اسحب");
        show(l, t);
    }

    private void hideSelected() {
        List<Item> items = load();
        String before = encode(items);
        for (Item i : items)
            if (i.key.equals(selected)) {
                confirm("يختفي زر «" + i.key + "» من الرئيسية.", () -> {
                    i.hidden = true;
                    settle(items, null);
                    commit(before, items);
                    selected = null;
                });
                return;
            }
        Toast.makeText(a, "حدد زراً أولاً بضغطة مطولة", Toast.LENGTH_SHORT).show();
    }

    private void unhide() {
        List<Item> items = load(), off = new ArrayList<>();
        for (Item i : items) if (i.hidden) off.add(i);
        String[] names = new String[off.size()];
        for (int n = 0; n < names.length; n++) names[n] = off.get(n).key;
        new Sheet(a).setTitle("اختر زراً لإظهاره").setItems(names, (d, w) -> {
            String before = encode(items);
            Item i = off.get(w);
            int bottom = 0;
            for (Item x : items) if (!x.hidden) bottom = Math.max(bottom, x.y + x.h);
            i.hidden = false;
            i.y = bottom;
            commit(before, items);
            a.refresh();
        }).show();
    }

    private void undo() {
        if (history.isEmpty()) { Toast.makeText(a, "لا يوجد تغيير للتراجع عنه", Toast.LENGTH_SHORT).show(); return; }
        String[] p = history.remove(history.size() - 1).split("\f", 2);
        a.prefs.edit().putString(p[0], p[1]).apply();
        a.refresh();
    }

    /** رسالة تشرح التغيير، ولا يُطبق إلا بالموافقة. */
    void confirm(String why, Runnable yes) {
        new Sheet(a).setTitle("تأكيد التغيير").setMessage(why)
            .setNegativeButton("إلغاء", null)
            .setPositiveButton("طبّق", (d, w) -> {
                yes.run();
                a.refresh();
                Toast.makeText(a, "تم تطبيق التغيير ✅", Toast.LENGTH_SHORT).show();
            }).show();
    }

    private final class Board extends ViewGroup {
        private final List<Item> items;
        private final List<Item> visible = new ArrayList<>();
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int row = (int) (a.dp(118) * Math.max(1f, a.zoom())), gap = a.look.spread() > 0 ? a.dp(1) : a.dp(4), corner = a.dp(30), slop;
        private float downX, downY;
        private int mode, startScroll; // 0 لا شيء، 1 نقل، 2 تكبير
        private boolean left, top, moved, cancelled;
        private Item active;
        private int ox, oy, ow, oh;
        private String before;
        private Runnable press;

        Board(Context c, List<Item> items) {
            super(c);
            this.items = items;
            slop = ViewConfiguration.get(c).getScaledTouchSlop();
            setWillNotDraw(false);
            setClipChildren(false);
            for (Item i : items) {
                if (i.hidden) continue;
                visible.add(i);
                TextView v = new TextView(c);
                style(v, i);
                v.setOnTouchListener((view, e) -> touch(view, i, e));
                v.setOnClickListener(view -> { a.picked = i.key; a.open(targets[i.index]); }); // لقارئ الشاشة
                a.highlight(v, i.key);
                v.setActivated(i.key.equals(selected));
                addView(v);
            }
        }

        void restyle(String k) {
            for (int n = 0; n < visible.size(); n++)
                if (visible.get(n).key.equals(k)) style((TextView) getChildAt(n), visible.get(n));
        }

        private void style(TextView v, Item i) {
            String value = values.containsKey(i.key) ? values.get(i.key) : "…";
            String label = Widgets.live(i.key) ? i.label.split("\n")[0] + "\n" + value : i.label;
            boolean wide = i.w >= 3 && i.h == 1;
            if (wide) {
                Ui.decorate(v, label, a.color(3), a.color(4), a.dp(44), true);
                v.setTextSize(14 * a.zoom());
            } else {
                String[] p = Ui.split(i.label.split("\n")[0]);
                String[] lines = label.split("\n");
                String sec = lines.length > 1 && i.w > 1 ? lines[1] : "";
                android.text.SpannableString st = new android.text.SpannableString(sec.isEmpty() ? p[1] : p[1] + "\n" + sec);
                st.setSpan(new android.text.style.StyleSpan(1), 0, p[1].length(), 0);
                if (!sec.isEmpty()) {
                    st.setSpan(new android.text.style.ForegroundColorSpan(a.color(4)), p[1].length(), st.length(), 0);
                    st.setSpan(new android.text.style.RelativeSizeSpan(0.82f), p[1].length(), st.length(), 0);
                }
                v.setText(st);
                v.setTextColor(a.color(3));
                v.setMaxLines(3);
                v.setEllipsize(android.text.TextUtils.TruncateAt.END);
                v.setGravity(android.view.Gravity.CENTER);
                v.setTextSize((i.w == 1 ? 11 : 14) * a.zoom());
                v.setCompoundDrawablesRelativeWithIntrinsicBounds(null, Ui.badge(p[0], a.dp(i.w > 1 && i.h > 1 ? 64 : 40)), null, null);
                v.setCompoundDrawablePadding(a.dp(4));
            }
            int in = a.look.spread();
            v.setPadding(a.dp(6) + in, a.dp(8) + in / 2, a.dp(6) + in, a.dp(8) + in / 2);
            // إطار التحديد ترسمه dispatchDraw، وهنا إطار المستخدم وتمييزه
            v.setBackground(Ui.ripple(a.look.box(a.color(1), i.key, a.dp(24))));
        }

        private int cell() { return Math.max(1, getWidth() / COLS); }

        @Override
        protected void onMeasure(int ws, int hs) {
            int width = MeasureSpec.getSize(ws), cw = width / COLS, bottom = 0;
            for (int n = 0; n < visible.size(); n++) {
                Item i = visible.get(n);
                bottom = Math.max(bottom, i.y + i.h);
                getChildAt(n).measure(MeasureSpec.makeMeasureSpec(i.w * cw - gap * 2, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(i.h * row - gap * 2, MeasureSpec.EXACTLY));
            }
            setMeasuredDimension(width, (bottom + (mode != 0 ? 1 : 0)) * row);
        }

        @Override
        protected void onLayout(boolean changed, int l, int t, int r, int b) {
            int cw = (r - l) / COLS;
            for (int n = 0; n < visible.size(); n++) {
                Item i = visible.get(n);
                View v = getChildAt(n);
                v.layout(i.x * cw + gap, i.y * row + gap, i.x * cw + gap + v.getMeasuredWidth(), i.y * row + gap + v.getMeasuredHeight());
            }
        }

        @Override
        protected void dispatchDraw(Canvas c) {
            super.dispatchDraw(c);
            for (int n = 0; n < visible.size(); n++) {
                if (!visible.get(n).key.equals(selected)) continue;
                View v = getChildAt(n);
                float x = v.getLeft() + v.getTranslationX(), y = v.getTop() + v.getTranslationY();
                paint.setColor(a.color(2));
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(a.dp(3));
                c.drawRoundRect(new RectF(x, y, x + v.getWidth(), y + v.getHeight()), a.dp(16), a.dp(16), paint);
                paint.setStyle(Paint.Style.FILL);
                for (int k = 0; k < 4; k++)
                    c.drawCircle(x + (k % 2 == 0 ? a.dp(7) : v.getWidth() - a.dp(7)), y + (k < 2 ? a.dp(7) : v.getHeight() - a.dp(7)), a.dp(7), paint);
            }
        }

        private void begin(View v, Item i, float x, float y) {
            active = i;
            ox = i.x; oy = i.y; ow = i.w; oh = i.h;
            before = encode(items);
            // الزاوية: ثلث الزر على الأكثر، حتى يبقى الوسط للنقل
            float cx = Math.min(corner, v.getWidth() / 3f), cy = Math.min(corner, v.getHeight() / 3f);
            left = x < cx;
            top = y < cy;
            mode = (left || x > v.getWidth() - cx) && (top || y > v.getHeight() - cy) ? 2 : 1;
            ViewParent p = getParent();
            if (p != null) p.requestDisallowInterceptTouchEvent(true);
            v.bringToFront();
            // ترتيب الأبناء يطابق ترتيب visible
            visible.remove(i);
            visible.add(i);
            requestLayout();
        }

        private ScrollView scroller() {
            for (ViewParent p = getParent(); p != null; p = p.getParent()) if (p instanceof ScrollView) return (ScrollView) p;
            return null;
        }

        private boolean touch(View v, Item i, MotionEvent e) {
            ScrollView s = scroller();
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = e.getRawX();
                    downY = e.getRawY();
                    moved = cancelled = false;
                    mode = 0;
                    startScroll = s == null ? 0 : s.getScrollY();
                    float x = e.getX(), y = e.getY();
                    if (i.key.equals(selected)) begin(v, i, x, y);
                    else {
                        press = () -> {
                            selected = i.key;
                            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                            for (int n = 0; n < getChildCount(); n++) style((TextView) getChildAt(n), visible.get(n));
                            begin(v, i, v.getWidth() / 2f, v.getHeight() / 2f);
                            invalidate();
                        };
                        v.postDelayed(press, ViewConfiguration.getLongPressTimeout());
                    }
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float dx = e.getRawX() - downX, dy = e.getRawY() - downY;
                    if (!moved && Math.hypot(dx, dy) <= slop) return true;
                    moved = true;
                    if (mode == 0) { v.removeCallbacks(press); return true; }
                    if (s != null) {
                        int[] at = new int[2];
                        s.getLocationOnScreen(at);
                        if (e.getRawY() > at[1] + s.getHeight() - a.dp(60)) s.scrollBy(0, a.dp(10));
                        else if (e.getRawY() < at[1] + a.dp(60)) s.scrollBy(0, -a.dp(10));
                        dy += s.getScrollY() - startScroll;
                    }
                    int cols = Math.round(dx / cell()), rows = Math.round(dy / row);
                    if (mode == 1) {
                        active.x = Math.max(0, Math.min(COLS - ow, ox + cols));
                        active.y = Math.max(0, oy + rows);
                    } else {
                        if (left) {
                            active.x = Math.max(0, Math.min(ox + ow - 1, ox + cols));
                            active.w = ox + ow - active.x;
                        } else active.w = Math.max(1, Math.min(COLS - ox, ow + cols));
                        if (top) {
                            active.y = Math.max(0, Math.max(oy + oh - 4, Math.min(oy + oh - 1, oy + rows)));
                            active.h = oy + oh - active.y;
                        } else active.h = Math.max(1, Math.min(4, oh + rows));
                        style((TextView) v, active);
                    }
                    requestLayout();
                    invalidate();
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    cancelled = true;
                    // fall through
                case MotionEvent.ACTION_UP:
                    v.removeCallbacks(press);
                    boolean changed = mode != 0 && (active.x != ox || active.y != oy || active.w != ow || active.h != oh);
                    if (mode == 0 && !moved && !cancelled) {
                        if (selected == null) v.performClick();
                        else { selected = null; a.refresh(); }
                    } else if (mode == 1 && !moved && !cancelled && v.isActivated()) {
                        selected = null;
                        a.refresh();
                    } else if (changed && !cancelled) ask();
                    else if (changed) a.refresh();
                    // أول رفع بعد الضغطة المطولة يبقي التحديد، واللمسة التالية تلغيه
                    v.setActivated(i.key.equals(selected));
                    mode = 0;
                    requestLayout();
                    return true;
                default:
                    return true;
            }
        }

        private void ask() {
            settle(items, active);
            requestLayout();
            String snapshot = before;
            new Sheet(a).setTitle("تأكيد التغيير")
                .setMessage("«" + active.key + "»: المكان والحجم الجديد (" + active.w + "×" + active.h + "). تثبته؟")
                .setPositiveButton("طبّق", (d, w) -> { commit(snapshot, items); a.refresh(); })
                .setNegativeButton("إلغاء", (d, w) -> a.refresh())
                .setOnCancelListener(d -> a.refresh())
                .show();
        }
    }
}
