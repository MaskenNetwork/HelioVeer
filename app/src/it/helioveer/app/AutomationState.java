package it.helioveer.app;

/** Android-independent policy. Times are elapsed realtime, never the adjustable wall clock. */
public final class AutomationState {
    public boolean connected, pending, inFlight, temporary;
    public long generation, notified = -1, dismissed = -1, retryAt;
    public String slot = "", target = "night";

    public boolean reconcile(int connection, String newSlot, String desired) {
        // An unavailable provider is not evidence of a disconnect/reconnect.
        if (connection < 0) return false;
        boolean wasConnected = connected;
        connected = connection == 2;
        if (!connected) {
            inFlight = false;
            pending = temporary;
            retryAt = 0;
            return false;
        }
        boolean newSession = !wasConnected;
        boolean newTime = !slot.isEmpty() && (!slot.equals(newSlot)||!target.equals(desired));
        target = desired;
        slot = newSlot;
        if (newSession || newTime) {
            generation++;
            pending = true;
            retryAt = 0;
            return true;
        }
        return false;
    }

    public boolean canStart(boolean enabled, boolean unlocked, long now) {
        return enabled && connected && pending && !inFlight && unlocked && now >= retryAt;
    }
    public boolean shouldNotify(boolean enabled) {
        return enabled && connected && pending && notified != generation && dismissed != generation;
    }
    public void markNotified() { notified = generation; }
    public void dismiss(long event) { if (event == generation) dismissed = event; }
    public void start() { inFlight = true; }
    public void interrupted(long now) { inFlight = false; pending = true; retryAt = now + 30000L; }
    public void completed(long event) {
        if (event != generation) return;
        inFlight = false;
        pending = false; temporary = false; retryAt = 0;
    }
    public void recoverAfterProcessDeath() { if (inFlight) { pending = true; inFlight = false; } }
}
