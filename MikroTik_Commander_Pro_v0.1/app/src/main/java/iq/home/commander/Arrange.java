package iq.home.commander;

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
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * لوحة الرئيسية: كل ما فيها يتحرك ويتغير حجمه.
 * ضغطة مطولة تحدد (ويمكن تحديد أكثر من عنصر)، ضغطة أطول تفتح التمييز،
 * سحب المحدد ينقله، وسحب زاويته يغير حجمه.
 */
final class Arrange {
    /** الصف القديم مقسوم على U، حتى يتغير الارتفاع بخطوات صغيرة. */
    private static final int COLS = 4, U = 3, MIN_H = 2, MAX_H = 6 * U;
    /** المدة الإضافية بعد الضغطة المطولة حتى تُحسب «أطول». */
    static final int LONGER = 700;
    private final MainActivity a;
    private String[] labels;
    private Runnable[] targets;
    private final Set<String> selected = new LinkedHashSet<>();
    private final List<Item> extras = new ArrayList<>();
    private final java.util.Map<String, String> values = new java.util.HashMap<>();
    private List<Item> current = new ArrayList<>();
    private Board board;
    Arrange(MainActivity a) { this.a = a; }

    /** عنصر محدد يُسحب، فلا يعمل تقليب الصفحات. */
    boolean busy() { return !selected.isEmpty() && board != null && board.isShown(); }
    int count() { return selected.size(); }
    void clear() { selected.clear(); }

    /** مفاتيح التمييز للعناصر المحددة. */
    List<String> markKeys() {
        List<String> keys = new ArrayList<>();
        for (Item i : current) if (selected.contains(i.key)) keys.add(i.mark);
        return keys;
    }

    private static final class Item {
        String key, mark, label;
        int index = -1, x, y, w, h;
        boolean hidden, custom;
        View view;
    }

    private static String key(String label) { return Ui.split(label.split("\n")[0])[1]; }
    private String store() { return "ui4board" + a.pref("layout"); }

    /** تبدأ الرئيسية من جديد: تُنسى عناصر الرسم السابق. */
    void reset() { extras.clear(); }

    /** عنصر من الرئيسية غير الأزرار (حالة الراوتر، العدادات...) يدخل اللوحة ويتحرك مثلها. */
    void extra(String key, String mark, View v, int w, int h) {
        if (v.getParent() instanceof ViewGroup) ((ViewGroup) v.getParent()).removeView(v);
        Item it = new Item();
        it.key = key; it.mark = mark; it.label = key; it.view = v; it.custom = true; it.w = w; it.h = h;
        extras.add(it);
    }

    void extraFirst(String key, String mark, View v, int w, int h) {
        extra(key, mark, v, w, h);
        extras.add(0, extras.remove(extras.size() - 1));
    }

    private List<Item> load() {
        List<Item> items = new ArrayList<>(), top = new ArrayList<>(), fresh = new ArrayList<>(), all = new ArrayList<>(extras);
        String saved = a.prefs.getString(store(), null);
        int scale = 1;
        if (saved == null) {
            // ترتيب الإصدار السابق: نفس الأماكن، والارتفاع بالوحدة الجديدة
            saved = a.prefs.getString("ui3board" + a.pref("layout"), "");
            scale = U;
        }
        for (int i = 0; i < labels.length; i++) {
            Item it = new Item();
            it.index = i;
            it.label = labels[i];
            it.key = it.mark = key(labels[i]);
            all.add(it);
        }
        for (Item it : all) {
            boolean found = false;
            for (String line : saved.split("\n")) {
                String[] p = line.split("\t");
                if (p.length != 6 || !p[0].equals(it.key)) continue;
                try {
                    it.x = Integer.parseInt(p[1]);
                    it.y = Integer.parseInt(p[2]) * scale;
                    it.w = Integer.parseInt(p[3]);
                    it.h = Integer.parseInt(p[4]) * scale;
                    it.hidden = p[5].equals("1");
                    found = true;
                } catch (NumberFormatException ignored) { }
            }
            (found ? items : it.custom ? top : fresh).add(it);
        }
        // عناصر أعلى الرئيسية تبقى بالأعلى وتبدأ من اليمين، وما حُفظ سابقاً ينزل تحتها
        int cx = COLS, cy = 0, tall = 0;
        for (Item it : top) {
            if (cx - it.w < 0) { cy += tall; cx = COLS; tall = 0; }
            it.x = cx - it.w;
            it.y = cy;
            cx -= it.w;
            tall = Math.max(tall, it.h);
        }
        int shift = cy + tall, bottom = shift;
        for (Item it : items) {
            it.y += shift;
            bottom = Math.max(bottom, it.y + it.h);
        }
        items.addAll(0, top);
        // الأزرار الجديدة تنزل بالأسفل، وتبدأ من اليمين
        int w = a.pref("layout") == 1 ? COLS : 2, n = 0;
        for (Item it : fresh) {
            it.w = w;
            it.h = U;
            it.x = COLS - w - (n % (COLS / w)) * w;
            it.y = bottom + n / (COLS / w) * U;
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

    /** الحفظ يمر من سجل التراجع، فيرجع الترتيب السابق بضغطة. */
    private void commit(String what, List<Item> items) {
        a.undo.prefs(what, () -> a.prefs.edit().putString(store(), encode(items)).apply());
    }

    private static boolean overlap(Item p, Item q) {
        return p.x < q.x + q.w && q.x < p.x + p.w && p.y < q.y + q.h && q.y < p.y + p.h;
    }

    /** العناصر المحركة تبقى بمكانها، وما تحتها ينزل. ثم تُحذف الأسطر الفارغة. */
    private static void settle(List<Item> items, List<Item> moved) {
        List<Item> placed = new ArrayList<>(), rest = new ArrayList<>();
        for (Item i : items) if (!i.hidden && !moved.contains(i)) rest.add(i);
        Collections.sort(rest, (p, q) -> p.y != q.y ? p.y - q.y : q.x - p.x);
        for (Item i : moved) if (!i.hidden) placed.add(i);
        for (Item i : rest) {
            boolean clash = true;
            while (clash) {
                clash = false;
                for (Item p : placed) if (overlap(i, p)) { i.y = p.y + p.h; clash = true; }
            }
            placed.add(i);
        }
        for (int row = 0, max = 900; row < max; row++) {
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
        current = items;
        // ما اختفى من اللوحة لا يبقى محدداً
        Set<String> keys = new java.util.HashSet<>();
        for (Item i : items) if (!i.hidden) keys.add(i.key);
        selected.retainAll(keys);
        board = new Board(a, items);
        a.body.addView(board, new LinearLayout.LayoutParams(-1, -2));
        int hidden = 0;
        for (Item i : items) if (i.hidden) hidden++;
        a.text("ضغطة مطولة تحدد أي عنصر، وكرّرها أو المس غيره لتحديد أكثر من واحد. اسحب المحدد لنقله، واسحب زاويته لتغيير حجمه. استمر بالضغط أطول ليفتح «تمييز المحدد».", 12, a.color(4));
        a.button("👑 تمييز المحدد", a.color(4), a::markSelected);
        a.button("🙈 إخفاء المحدد", a.color(4), this::hideSelected);
        if (hidden > 0) a.button("👁 إظهار المخفية (" + hidden + ")", a.color(4), this::unhide);
        a.button("↩️ تراجع عن آخر تغيير", a.color(4), a.undo::askLast);
        a.button("↺ إرجاع الترتيب الأصلي", a.color(4), () -> confirm("يرجع كل شيء بالرئيسية لمكانه وحجمه الأصلي ويظهر المخفي.", () -> {
            a.prefs.edit().putString(store(), "").apply();
            selected.clear();
        }));
        a.selChanged();
    }

    /** يحدث قيمة مربع حي بدون إعادة بناء الشاشة. */
    void update(String k, String value) {
        values.put(k, value);
        if (board != null) board.restyle(k);
    }

    private void hideSelected() {
        if (selected.isEmpty()) { Toast.makeText(a, "حدد عنصراً أولاً بضغطة مطولة", Toast.LENGTH_SHORT).show(); return; }
        List<Item> items = load();
        confirm(selected.size() == 1 ? "يختفي «" + selected.iterator().next() + "» من الرئيسية." : "تختفي " + selected.size() + " عناصر من الرئيسية.", () -> {
            for (Item i : items) if (selected.contains(i.key)) i.hidden = true;
            settle(items, new ArrayList<>());
            a.prefs.edit().putString(store(), encode(items)).apply();
            selected.clear();
        });
    }

    private void unhide() {
        List<Item> items = load(), off = new ArrayList<>();
        for (Item i : items) if (i.hidden) off.add(i);
        String[] names = new String[off.size()];
        for (int n = 0; n < names.length; n++) names[n] = off.get(n).key;
        new Sheet(a).setTitle("اختر عنصراً لإظهاره").setItems(names, (d, w) -> {
            Item i = off.get(w);
            int bottom = 0;
            for (Item x : items) if (!x.hidden) bottom = Math.max(bottom, x.y + x.h);
            i.hidden = false;
            i.y = bottom;
            commit("إظهار «" + i.key + "»", items);
            a.refresh();
        }).show();
    }

    /** رسالة تشرح التغيير، ولا يُطبق إلا بالموافقة. يُسجل للتراجع. */
    void confirm(String why, Runnable yes) {
        new Sheet(a).setTitle("تأكيد التغيير").setMessage(why)
            .setNegativeButton("إلغاء", null)
            .setPositiveButton("طبّق", (d, w) -> {
                a.undo.prefs(why, yes);
                a.refresh();
                Toast.makeText(a, "تم تطبيق التغيير ✅", Toast.LENGTH_SHORT).show();
            }).show();
    }

    private final class Board extends ViewGroup {
        private final List<Item> items;
        private final List<Item> visible = new ArrayList<>();
        private final List<Item> group = new ArrayList<>();
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int unit = (int) (a.dp(118) * Math.max(1f, a.zoom())) / U, gap = a.look.spread() > 0 ? a.dp(1) : a.dp(4), corner = a.dp(30), slop;
        private float downX, downY;
        private int mode, startScroll; // 0 لا شيء، 1 نقل، 2 تغيير حجم
        private boolean left, top, moved, cancelled, fresh, held;
        private int[][] from = new int[0][];
        private int lastCols, lastRows;
        private Runnable press, longer;

        Board(Context c, List<Item> items) {
            super(c);
            this.items = items;
            slop = ViewConfiguration.get(c).getScaledTouchSlop();
            setWillNotDraw(false);
            setClipChildren(false);
            for (Item i : items) {
                if (i.hidden) continue;
                visible.add(i);
                if (!i.custom) {
                    TextView v = new TextView(c);
                    i.view = v;
                    style(v, i);
                    v.setOnClickListener(view -> { a.picked = i.key; a.open(targets[i.index]); }); // لقارئ الشاشة
                    a.highlight(v, i.key);
                }
                i.view.setOnTouchListener((view, e) -> touch(view, i, e));
                addView(i.view);
            }
        }

        void restyle(String k) {
            for (Item i : visible) if (!i.custom && i.key.equals(k)) style((TextView) i.view, i);
        }

        private void style(TextView v, Item i) {
            String value = values.containsKey(i.key) ? values.get(i.key) : "…";
            String label = Widgets.live(i.key) ? i.label.split("\n")[0] + "\n" + value : i.label;
            boolean wide = i.w >= 3 && i.h <= U;
            v.setCompoundDrawablesRelative(null, null, null, null);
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
                // الأيقونة تختفي إذا صار الزر أقصر من أن يحملها مع الاسم
                v.setCompoundDrawablesRelativeWithIntrinsicBounds(null, i.h < U ? null : Ui.badge(p[0], a.dp(i.w > 1 && i.h > U ? 64 : 40)), null, null);
                v.setCompoundDrawablePadding(a.dp(4));
            }
            int in = a.look.spread();
            v.setPadding(a.dp(6) + in, a.dp(8) + in / 2, a.dp(6) + in, a.dp(8) + in / 2);
            // إطار التحديد ترسمه dispatchDraw، وهنا إطار المستخدم وتمييزه
            v.setBackground(Ui.ripple(a.look.box(a.color(1), i.mark, a.dp(24))));
        }

        private int cell() { return Math.max(1, getWidth() / COLS); }

        @Override
        protected void onMeasure(int ws, int hs) {
            int width = MeasureSpec.getSize(ws), cw = width / COLS, bottom = 0;
            for (Item i : visible) {
                bottom = Math.max(bottom, i.y + i.h);
                i.view.measure(MeasureSpec.makeMeasureSpec(Math.max(0, i.w * cw - gap * 2), MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(Math.max(0, i.h * unit - gap * 2), MeasureSpec.EXACTLY));
            }
            setMeasuredDimension(width, (bottom + (mode != 0 ? U : 0)) * unit);
        }

        @Override
        protected void onLayout(boolean changed, int l, int t, int r, int b) {
            int cw = (r - l) / COLS;
            for (Item i : visible) {
                View v = i.view;
                v.layout(i.x * cw + gap, i.y * unit + gap, i.x * cw + gap + v.getMeasuredWidth(), i.y * unit + gap + v.getMeasuredHeight());
            }
        }

        @Override
        protected void dispatchDraw(Canvas c) {
            super.dispatchDraw(c);
            for (Item i : visible) {
                if (!selected.contains(i.key)) continue;
                View v = i.view;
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

        /** يبدأ نقل أو تغيير حجم كل المحدد معاً. */
        private void begin(View v, float x, float y) {
            group.clear();
            for (Item i : visible) if (selected.contains(i.key)) group.add(i);
            from = new int[group.size()][];
            for (int n = 0; n < from.length; n++) {
                Item g = group.get(n);
                from[n] = new int[]{g.x, g.y, g.w, g.h};
                g.view.bringToFront();
            }
            // الزاوية: ثلث العنصر على الأكثر، حتى يبقى الوسط للنقل
            float cx = Math.min(corner, v.getWidth() / 3f), cy = Math.min(corner, v.getHeight() / 3f);
            left = x < cx;
            top = y < cy;
            mode = (left || x > v.getWidth() - cx) && (top || y > v.getHeight() - cy) ? 2 : 1;
            ViewParent p = getParent();
            if (p != null) p.requestDisallowInterceptTouchEvent(true);
            lastCols = lastRows = 0;
            requestLayout();
        }

        private void putBack() {
            for (int n = 0; n < from.length; n++) {
                Item g = group.get(n);
                g.x = from[n][0]; g.y = from[n][1]; g.w = from[n][2]; g.h = from[n][3];
                if (!g.custom) style((TextView) g.view, g);
            }
        }

        private boolean changed() {
            for (int n = 0; n < from.length; n++) {
                Item g = group.get(n);
                if (g.x != from[n][0] || g.y != from[n][1] || g.w != from[n][2] || g.h != from[n][3]) return true;
            }
            return false;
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
                    moved = cancelled = fresh = held = false;
                    mode = 0;
                    startScroll = s == null ? 0 : s.getScrollY();
                    // الضغطة الأطول: يبقى الإصبع ثابتاً بعد التحديد، فيفتح مربع التمييز
                    longer = () -> {
                        if (mode == 0 || moved) return;
                        held = true;
                        v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                        mode = 0;
                        requestLayout();
                        a.markSelected();
                    };
                    if (selected.contains(i.key)) {
                        begin(v, e.getX(), e.getY());
                        v.postDelayed(longer, ViewConfiguration.getLongPressTimeout() + LONGER);
                    } else {
                        press = () -> {
                            selected.add(i.key);
                            fresh = true;
                            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                            a.selChanged();
                            begin(v, v.getWidth() / 2f, v.getHeight() / 2f);
                            invalidate();
                            v.postDelayed(longer, LONGER);
                        };
                        v.postDelayed(press, ViewConfiguration.getLongPressTimeout());
                    }
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float dx = e.getRawX() - downX, dy = e.getRawY() - downY;
                    if (!moved && Math.hypot(dx, dy) <= slop) return true;
                    moved = true;
                    v.removeCallbacks(press);
                    v.removeCallbacks(longer);
                    if (mode == 0) return true;
                    if (s != null) {
                        int[] at = new int[2];
                        s.getLocationOnScreen(at);
                        if (e.getRawY() > at[1] + s.getHeight() - a.dp(60)) s.scrollBy(0, a.dp(10));
                        else if (e.getRawY() < at[1] + a.dp(60)) s.scrollBy(0, -a.dp(10));
                        dy += s.getScrollY() - startScroll;
                    }
                    int cols = Math.round(dx / cell()), rows = Math.round(dy / unit);
                    if (mode == 1) {
                        // البطاقة تتبع الإصبع بسلاسة، وتستقر على الشبكة عند الرفع
                        for (int[] f : from) {
                            cols = Math.max(-f[0], Math.min(COLS - f[2] - f[0], cols));
                            rows = Math.max(-f[1], rows);
                        }
                        lastCols = cols;
                        lastRows = rows;
                        for (Item g : group) {
                            g.view.setTranslationX(dx);
                            g.view.setTranslationY(dy);
                        }
                        invalidate();
                        return true;
                    }
                    // تغيير الحجم: نعيد الرسم فقط إذا تغير عدد المربعات
                    if (cols == lastCols && rows == lastRows) return true;
                    lastCols = cols;
                    lastRows = rows;
                    for (int n = 0; n < from.length; n++) {
                        Item g = group.get(n);
                        int ox = from[n][0], oy = from[n][1], ow = from[n][2], oh = from[n][3];
                        if (left) {
                            g.x = Math.max(0, Math.min(ox + ow - 1, ox + cols));
                            g.w = ox + ow - g.x;
                        } else g.w = Math.max(1, Math.min(COLS - ox, ow + cols));
                        if (top) {
                            g.y = Math.max(0, Math.max(oy + oh - MAX_H, Math.min(oy + oh - MIN_H, oy + rows)));
                            g.h = oy + oh - g.y;
                        } else g.h = Math.max(MIN_H, Math.min(MAX_H, oh + rows));
                        if (!g.custom) style((TextView) g.view, g);
                    }
                    requestLayout();
                    invalidate();
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    cancelled = true;
                    // fall through
                case MotionEvent.ACTION_UP:
                    v.removeCallbacks(press);
                    v.removeCallbacks(longer);
                    if (mode == 1) for (int n = 0; n < from.length; n++) {
                        Item g = group.get(n);
                        g.view.setTranslationX(0);
                        g.view.setTranslationY(0);
                        if (moved && !cancelled) {
                            g.x = from[n][0] + lastCols;
                            g.y = from[n][1] + lastRows;
                        }
                    }
                    boolean changed = mode != 0 && changed();
                    if (held) {
                        // فُتح مربع التمييز، فلا نقل ولا إلغاء تحديد
                    } else if (mode == 0 && !moved && !cancelled) {
                        // لمسة عادية: تفتح الزر، أو تضيفه للتحديد إذا كان هناك تحديد
                        if (selected.isEmpty()) v.performClick();
                        else { selected.add(i.key); a.selChanged(); }
                    } else if (mode != 0 && !moved && !cancelled && !fresh) {
                        // لمسة على عنصر محدد تلغي تحديده
                        selected.remove(i.key);
                        a.selChanged();
                    } else if (changed && !cancelled) ask();
                    else if (changed) { putBack(); }
                    mode = 0;
                    requestLayout();
                    invalidate();
                    return true;
                default:
                    return true;
            }
        }

        private void ask() {
            settle(items, group);
            commit("مكان وحجم البطاقات", items);
            selected.clear();
            a.selChanged();
            requestLayout();
        }
    }
}
