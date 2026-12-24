package com.iniexe.rollcall;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;

import org.junit.Test;

public class ReleaseUpdateNotifierTest {
    @Test public void updatePolicyDefaultsToOptionalAndRecognizesPublishedMetadata() {
        assertEquals("optional", ReleaseUpdateNotifier.parsePolicy(null));
        assertEquals("optional", ReleaseUpdateNotifier.parsePolicy("A release without a policy"));
        assertEquals("recommended", ReleaseUpdateNotifier.parsePolicy(
                "<!-- rollcall-update-policy: recommended -->\n\nChanges"));
        assertEquals("required", ReleaseUpdateNotifier.parsePolicy(
                "<!-- rollcall-update-policy: required -->\n\nSecurity update"));
    }
    @Test public void reminderExpiresAfter24HoursAndDoesNotHideANewerRelease() {
        long now = 1000L;
        long until = now + ReleaseUpdateNotifier.REMINDER_DELAY;
        assertEquals(86_400_000L, ReleaseUpdateNotifier.REMINDER_DELAY);
        assertTrue(ReleaseUpdateNotifier.isDeferred("1.0.33", "1.0.33", until, until - 1));
        assertFalse(ReleaseUpdateNotifier.isDeferred("1.0.33", "1.0.33", until, until));
        assertFalse(ReleaseUpdateNotifier.isDeferred("1.0.34", "1.0.33", until, now));
    }

    @Test public void releaseAssetsStayOnTheirInstalledPackageChannel() {
        assertTrue(ReleaseUpdateNotifier.matchesApk("Rollcall-v1.0.33.apk", false));
        assertFalse(ReleaseUpdateNotifier.matchesApk("app-debug.apk", false));
        assertFalse(ReleaseUpdateNotifier.matchesApk("app-emergency.apk", false));
        assertTrue(ReleaseUpdateNotifier.matchesApk("app-emergency.apk", true));
        assertFalse(ReleaseUpdateNotifier.matchesApk("app-release.apk", true));
        assertFalse(ReleaseUpdateNotifier.matchesApk("app-release.apk.sha256", false));
    }
}
