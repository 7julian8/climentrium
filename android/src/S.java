package com.climentrium.app;
import android.app.*; import android.content.Intent; import android.os.*;
/** Keeps the app alive while servers run. */
public class S extends Service {
  PowerManager.WakeLock lock;
  public IBinder onBind(Intent i) { return null; }
  public void onCreate() {
    startForeground(1, new Notification.Builder(this).setSmallIcon(android.R.drawable.stat_sys_upload_done).setContentTitle("Climentrium server running").setContentIntent(PendingIntent.getActivity(this, 0, new Intent(this, M.class), 0)).build());
    lock = ((PowerManager) getSystemService(POWER_SERVICE)).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "climentrium:server"); lock.acquire();
  }
  public void onDestroy() { lock.release(); }
}
