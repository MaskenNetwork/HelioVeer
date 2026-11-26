package it.helioveer.app;

import java.time.*;
import java.util.*;

/** Solar geometry using NOAA's Julian-century equations; apparent horizon -0.833 degrees. */
public final class SolarSchedule {
    public static final class Plan {
        public final String target, slot;
        public final long next;
        public final Long sunrise, sunset;
        Plan(String target, String slot, long next, Long sunrise, Long sunset) {
            this.target = target; this.slot = slot; this.next = next;
            this.sunrise = sunrise; this.sunset = sunset;
        }
    }
    private static final class Event {
        final long time; final String target, slot;
        Event(long time, String target, String slot) { this.time = time; this.target = target; this.slot = slot; }
    }
    public static Plan plan(long now, ZoneId zone, double lat, double lon, int riseOffset, int setOffset) {
        if (!Double.isFinite(lat) || !Double.isFinite(lon) || Math.abs(lat) > 90 || Math.abs(lon) > 180
                || riseOffset < -180 || riseOffset > 180 || setOffset < -180 || setOffset > 180) throw new IllegalArgumentException("Posizione o anticipo non valido");
        LocalDate today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate();
        List<Event> events = new ArrayList<>();
        Long riseToday = null, setToday = null;
        for (int day = -4; day <= 4; day++) {
            LocalDate date = today.plusDays(day);
            Long rise = event(date, zone, lat, lon, true), set = event(date, zone, lat, lon, false);
            if (day == 0) { riseToday = rise; setToday = set; }
            if (rise != null) events.add(new Event(rise + riseOffset * 60000L, "day", date + ":rise"));
            if (set != null) events.add(new Event(set + setOffset * 60000L, "night", date + ":set"));
        }
        events.sort(Comparator.comparingLong(e -> e.time));
        Event previous = null, next = null;
        for (Event e : events) { if (e.time <= now) previous = e; else { next = e; break; } }
        String fallback = daylight(now, lat, lon) ? "day" : "night";
        return new Plan(previous == null ? fallback : previous.target,
                previous == null ? "polar:" + fallback : previous.slot,
                next == null ? now + 6 * 3600000L : next.time, riseToday, setToday);
    }
    public static Long event(LocalDate date, ZoneId zone, double lat, double lon, boolean rise) {
        for (int shift = -1; shift <= 1; shift++) {
            long anchor = date.plusDays(shift).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
            double minutes = 720 - 4 * lon + (rise ? -360 : 360);
            boolean valid = true;
            for (int iteration = 0; iteration < 5; iteration++) {
                double[] solar = solar(anchor + (long) (minutes * 60000));
                double cosHour = (Math.cos(rad(90.833)) / (Math.cos(rad(lat)) * Math.cos(rad(solar[1]))))
                        - Math.tan(rad(lat)) * Math.tan(rad(solar[1]));
                if (cosHour < -1 || cosHour > 1) { valid = false; break; }
                double hour = Math.toDegrees(Math.acos(cosHour));
                minutes = 720 - 4 * lon - solar[0] + (rise ? -4 : 4) * hour;
            }
            if (valid) {
                long instant = anchor + Math.round(minutes * 60000);
                if (Instant.ofEpochMilli(instant).atZone(zone).toLocalDate().equals(date)) return instant;
            }
        }
        return null;
    }
    private static boolean daylight(long now, double lat, double lon) {
        double[] s = solar(now);
        double utcMinutes = Math.floorMod(now, 86400000L) / 60000.0;
        double hourAngle = (utcMinutes + s[0] + 4 * lon) / 4 - 180;
        double altitude = Math.toDegrees(Math.asin(Math.sin(rad(lat)) * Math.sin(rad(s[1]))
                + Math.cos(rad(lat)) * Math.cos(rad(s[1])) * Math.cos(rad(hourAngle))));
        return altitude > -0.833;
    }
    private static double rad(double d) { return Math.toRadians(d); }
    private static double[] solar(long millis) {
        double t = (millis / 86400000.0 + 2440587.5 - 2451545.0) / 36525;
        double l = (280.46646 + t * (36000.76983 + t * 0.0003032)) % 360;
        double m = 357.52911 + t * (35999.05029 - 0.0001537 * t);
        double ecc = 0.016708634 - t * (0.000042037 + 0.0000001267 * t);
        double center = Math.sin(rad(m)) * (1.914602 - t * (0.004817 + 0.000014 * t))
                + Math.sin(rad(2*m)) * (0.019993 - 0.000101 * t) + Math.sin(rad(3*m)) * 0.000289;
        double apparent = l + center - 0.00569 - 0.00478 * Math.sin(rad(125.04 - 1934.136 * t));
        double obliq = 23 + (26 + (21.448 - t * (46.815 + t * (0.00059 - t * 0.001813))) / 60) / 60;
        obliq += 0.00256 * Math.cos(rad(125.04 - 1934.136 * t));
        double decl = Math.toDegrees(Math.asin(Math.sin(rad(obliq)) * Math.sin(rad(apparent))));
        double y = Math.pow(Math.tan(rad(obliq/2)), 2);
        double eq = 4 * Math.toDegrees(y * Math.sin(2*rad(l)) - 2*ecc*Math.sin(rad(m))
                + 4*ecc*y*Math.sin(rad(m))*Math.cos(2*rad(l)) - 0.5*y*y*Math.sin(4*rad(l))
                - 1.25*ecc*ecc*Math.sin(2*rad(m)));
        return new double[]{eq, decl};
    }
}
