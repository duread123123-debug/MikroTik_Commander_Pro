package iq.home.commander;

import android.widget.EditText;
import java.util.*;

/** المساعد الذكي: تسأله شلون تسوي شي فيعطيك الخطوات بالترتيب. يشتغل بدون إنترنت. */
final class Guide {
    private final MainActivity a;
    private String question = "";
    Guide(MainActivity a) { this.a = a; }

    void screen() {
        a.screen("🤖 المساعد الذكي", "گلي شتريد تسوي، وأنطيك الخطوات بالترتيب");
        EditText q = a.field("مثلاً: شلون أغير رمز الواي فاي؟", question);
        a.button("اسأل", a.color(2), () -> {
            question = q.getText().toString().trim();
            a.refresh();
            // ماكو خطوات محلية: نسأل الذكاء الاصطناعي مباشرة
            if (!question.isEmpty() && GuideData.find(question).isEmpty()
                    && a.coach.find(question).isEmpty()) a.ai.ask(question);
        });
        if (question.isEmpty()) {
            a.button("💡 أفكار جاهزة وكل الأدوات", a.color(2), () -> a.open(a.coach::ideas));
            a.text("أو اختر من هاي", 17, a.color(3));
            for (GuideData.Task t : GuideData.ALL) a.card(t.title, a.color(3), () -> a.open(() -> task(t)));
            return;
        }
        List<GuideData.Task> found = GuideData.find(question);
        if (!found.isEmpty()) {
            a.text("الأقرب لسؤالك", 17, a.color(3));
            for (GuideData.Task t : found)
                a.card("📋 " + t.title + "\n" + t.steps.length + " خطوات", a.color(3), () -> a.open(() -> task(t)));
        }
        List<List<String>> words = GuideData.words(question);
        List<SmartSearch.Found> commands = a.smart.commands(words, 5);
        if (!commands.isEmpty()) {
            a.text("أوامر جاهزة إلها علاقة", 17, a.color(3));
            for (SmartSearch.Found f : commands)
                a.card((f.cmd.readOnly ? "🔍 " : "⚡ ") + f.cmd.title, a.color(2), () -> a.open(() -> command(f)));
        }
        List<SmartSearch.Item> guides = a.coach.find(question);
        if (!guides.isEmpty()) a.text("شرح الأدوات والأوامر", 17, a.color(3));
        for (SmartSearch.Item i : guides) a.coach.card(i);
        if (found.isEmpty() && commands.isEmpty() && guides.isEmpty())
            a.card("ما عرفت المطلوب. اكتبها بكلمات أبسط، مثل: حجب جهاز، نسخة احتياطية، النت بطيء.", a.color(4), null);
        a.button("✨ ما فادك؟ اسأل Claude / Gemini", a.color(2), () -> a.ai.ask(question));
        a.button("🔎 دور بكل أدوات التطبيق", a.color(4), () -> a.open(a::search));
        a.button("✖ سؤال جديد", a.color(4), () -> { question = ""; a.refresh(); });
    }

    /** خطوات مهمة جاهزة، وتحت كل خطوة زرها. */
    private void task(GuideData.Task t) {
        a.screen("📋 " + t.title, "اتبع الخطوات بالترتيب");
        for (int i = 0; i < t.steps.length; i++) {
            String[] cmd = t.steps[i].split("\\$", 3);
            String[] step = cmd[0].split("@", 2);
            a.card((i + 1) + ". " + step[0], a.color(3), null);
            if (cmd.length == 3) {
                boolean read = cmd[1].startsWith("?");
                String title = read ? cmd[1].substring(1) : cmd[1];
                a.button((read ? "🔍 " : "⚡ ") + title, a.color(2),
                    () -> a.open(() -> a.command(new ToolsHelper.Cmd(title, cmd[2], read))));
            } else if (step.length == 2) {
                a.button("افتح ← الخطوة " + (i + 1), a.color(2), () -> go(step[1]));
            }
        }
    }

    /** خطوات أمر من مكتبة التطبيق، لما ماكو مهمة جاهزة. */
    private void command(SmartSearch.Found f) {
        a.screen("📋 " + f.cmd.title, "خطوات تنفيذ الأمر");
        if (!f.why.isEmpty()) a.card("💡 " + f.why, a.color(3), null);
        a.card("1. اضغط «افتح الأمر» جوه.", a.color(3), null);
        a.card("2. اقرأ الشرح، واملأ الخانات إذا أكو.", a.color(3), null);
        a.card("3. اضغط «تنفيذ»، واقرأ التحذير قبل ما توافق.", a.color(3), null);
        a.card(f.cmd.readOnly ? "4. شوف النتيجة. هذا فحص وما يغير شي."
            : "4. تأكد من النتيجة. إذا صار شي غلط افتح «سجل التراجع» (بعض الأوامر ما تنرجع).", a.color(3), null);
        a.button("افتح الأمر", a.color(2), () -> a.open(() -> a.command(f.cmd)));
    }

    void go(String key) {
        switch (key) {
            case "alerts": RouterWatch.setup(a); return;
            case "export": a.insights.backup(); return;
            case "wifi": a.open(a.wifi::screen); return;
            case "devices": a.open(a.extras::devices); return;
            case "diagnose": a.open(a.assistant::diagnose); return;
            case "problems": a.open(a.problems::screen); return;
            case "usage": a.open(a.insights::usage); return;
            case "traffic": a.open(a.extras::traffic); return;
            case "audit": a.open(a.extras::audit); return;
            case "plus": a.open(a.plus::screen); return;
            case "vpn": a.open(a.vpn::screen); return;
            case "undo": a.open(a.undo::screen); return;
            case "safe": a.open(a.safe::screen); return;
            case "nas": a.open(a.nas::screen); return;
            case "look": a.open(a.look::screen); return;
            default: a.message("خطأ", "شاشة غير معروفة: " + key);
        }
    }
}
