package it.helioveer.app;

/** User settings, independent from Android. SolarSchedule retains support for legacy offsets. */
public final class ScheduleSettings {
    public static int sliderOffset(int value) {
        int bounded=Math.max(-120,Math.min(120,value));
        return (bounded<0?-1:1)*((Math.abs(bounded)+2)/5)*5;
    }
    public static boolean valid(int value) { return value>=-120 && value<=120 && value%5==0; }
}
