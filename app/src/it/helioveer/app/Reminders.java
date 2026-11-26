package it.helioveer.app;
import android.app.NotificationManager;
import android.content.Context;
/** Removes legacy phone-only reminders. No notification publication. */
final class Reminders {
    static final String DISMISS="it.helioveer.app.DISMISS";
    private final NotificationManager manager;
    Reminders(Context c){manager=c.getSystemService(NotificationManager.class);cancel();manager.deleteNotificationChannel("theme_changes_v1");}
    void cancel(){manager.cancel(4101);}
}
