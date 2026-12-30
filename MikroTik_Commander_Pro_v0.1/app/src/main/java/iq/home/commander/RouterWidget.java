package iq.home.commander;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

/** ويدجت: آخر نتيجة للفحص الدوري. */
public class RouterWidget extends AppWidgetProvider {
    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) { draw(c); }

    static void draw(Context c) {
        RemoteViews v = new RemoteViews(c.getPackageName(), android.R.layout.simple_list_item_1);
        v.setTextViewText(android.R.id.text1, c.getSharedPreferences("MainActivity", 0)
            .getString("bg-line", "فعّل التنبيهات من داخل التطبيق"));
        v.setTextColor(android.R.id.text1, 0xffffffff);
        v.setInt(android.R.id.text1, "setBackgroundColor", 0xff161c2b);
        v.setOnClickPendingIntent(android.R.id.text1, PendingIntent.getActivity(c, 0,
            new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE));
        AppWidgetManager.getInstance(c).updateAppWidget(new ComponentName(c, RouterWidget.class), v);
    }
}
