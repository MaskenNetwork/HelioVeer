package it.helioveer.app;
import android.content.*;
public final class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c,Intent i) { EventReceiver.evaluate(Coordinator.get(c),goAsync()); }
}
