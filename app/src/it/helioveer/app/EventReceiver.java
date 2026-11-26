package it.helioveer.app;
import android.content.*;
public final class EventReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c,Intent i) {
        Coordinator co=Coordinator.get(c);
        if(Reminders.DISMISS.equals(i.getAction())) co.dismiss(i.getLongExtra("generation",-1));
        else evaluate(co,goAsync());
    }
    static void evaluate(Coordinator co,PendingResult pending){
        java.util.concurrent.atomic.AtomicBoolean finished=new java.util.concurrent.atomic.AtomicBoolean();
        Runnable done=()->{if(finished.compareAndSet(false,true))pending.finish();};
        co.handler.postDelayed(done,8000);co.requestConnection(done);
    }
}
