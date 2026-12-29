package iq.home.commander;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import java.net.ConnectException;
import java.net.InetSocketAddress;
import java.net.Socket;

/** فحص دوري لـ NAS (كل 15 دقيقة تقريباً) بدون أي كلمة مرور. */
public class Watch extends JobService {
    private static final int ID = 7;

    static boolean enabled(Context c) { return c.getSystemService(JobScheduler.class).getPendingJob(ID) != null; }

    static void toggle(Context c) {
        JobScheduler s = c.getSystemService(JobScheduler.class);
        if (enabled(c)) { s.cancel(ID); return; }
        channel(c);
        s.schedule(new JobInfo.Builder(ID, new ComponentName(c, Watch.class))
            .setPeriodic(15 * 60 * 1000).setRequiredNetworkType(JobInfo.NETWORK_TYPE_UNMETERED).setPersisted(true).build());
    }

    private static void channel(Context c) {
        c.getSystemService(NotificationManager.class).createNotificationChannel(
            new NotificationChannel("nas", "تنبيهات NAS", NotificationManager.IMPORTANCE_HIGH));
    }

    /** رفض الاتصال يعني أن الجهاز شغال. */
    private static boolean alive(String host, int... ports) {
        for (int port : ports)
            try (Socket k = new Socket()) {
                k.connect(new InetSocketAddress(host, port), 2000);
                return true;
            } catch (ConnectException e) {
                if (String.valueOf(e.getMessage()).contains("ECONNREFUSED")) return true;
            } catch (Exception ignored) { }
        return false;
    }

    @Override
    public boolean onStartJob(JobParameters job) {
        new Thread(() -> {
            SharedPreferences p = getSharedPreferences("MainActivity", 0);
            String nas = p.getString("nas-ip", ""), router = p.getString("h", "192.168.88.1");
            // إذا الراوتر لا يجيب فنحن غالباً خارج البيت، فلا ننبه
            if (!nas.isEmpty() && alive(router, 80, 443, 8291, 22)) {
                boolean up = alive(nas, 8443, 445, 22);
                if (up != p.getBoolean("nas-up", true)) {
                    p.edit().putBoolean("nas-up", up).apply();
                    channel(this);
                    getSystemService(NotificationManager.class).notify(ID, new Notification.Builder(this, "nas")
                        .setSmallIcon(R.drawable.ic_launcher).setContentTitle(up ? "✅ NAS رجع يشتغل" : "⚠️ NAS لا يستجيب")
                        .setContentText(nas).build());
                }
            }
            jobFinished(job, false);
        }).start();
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters job) { return true; }
}
