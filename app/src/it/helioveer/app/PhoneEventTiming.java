package it.helioveer.app;

/** Accessibility event timestamps and issued actions must both use uptimeMillis. */
public final class PhoneEventTiming {
    private PhoneEventTiming(){}
    public static boolean inActionWindow(long eventUptime,long actionUptime){
        long age=eventUptime-actionUptime;
        return age>=-30 && age<900;
    }
    public static boolean viewportUpdate(long eventUptime,long deliveredUptime,long attemptUptime,long viewportActionUptime){
        return viewportActionUptime>0 && eventUptime>=attemptUptime
            && deliveredUptime>=viewportActionUptime && deliveredUptime-viewportActionUptime<900;
    }
}
