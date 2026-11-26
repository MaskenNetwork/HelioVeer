package it.helioveer.app;

/** Every application must produce a real preference transition, even when the UI is stale. */
public final class ThemeTransition {
    public static String firstSelection(String current, String target) {
        if (!("day".equals(target) || "night".equals(target))
                || !("day".equals(current) || "night".equals(current) || "car".equals(current))) {
            throw new IllegalArgumentException("Unknown theme selection");
        }
        return target.equals(current) ? ("day".equals(target) ? "night" : "day") : target;
    }
}
