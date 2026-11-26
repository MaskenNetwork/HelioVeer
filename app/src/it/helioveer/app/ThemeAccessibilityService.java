package it.helioveer.app;
import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
public final class ThemeAccessibilityService extends AccessibilityService {
    @Override protected void onServiceConnected() { Coordinator.get(this).attach(this); }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) { Coordinator.get(this).event(e); }
    @Override public void onInterrupt() { Coordinator.get(this).stopAttempt("Servizio interrotto"); }
    @Override public void onDestroy() { Coordinator.get(this).detach(this);super.onDestroy(); }
}
