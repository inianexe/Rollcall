package com.iniexe.rollcall;

import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.Before;
import static org.junit.Assume.assumeTrue;
import java.io.File;
import java.io.FileOutputStream;

import static org.junit.Assert.*;

public class UpdateActivityTest {
    @Before public void requireIsolatedInstall() {
        Context context = ApplicationProvider.getApplicationContext();
        assumeTrue("Use an isolated V1 QA install", context.getPackageName().endsWith(".v1qa"));
        MainActivity.preferences(context).edit()
                .putInt("color_theme", AppPalette.VEYL).commit();
        context.getSharedPreferences("rollcall_notification_state", Context.MODE_PRIVATE).edit()
                .putBoolean("enabled", true).commit();
    }

    private ReleaseUpdateNotifier.Release release() {
        return new ReleaseUpdateNotifier.Release("1.0.33", "A smoother Rollcall",
                "Attendance fixes and a simpler update experience.",
                "https://github.com/inianexe/Rollcall/releases/tag/v1.0.33",
                "Rollcall-1.0.33.apk",
                "https://github.com/inianexe/Rollcall/releases/download/v1.0.33/Rollcall-1.0.33.apk",
                "", 34, "optional");
    }

    @Test public void titleAndNotesSitAboveBottomActionsAndReminderPersists() throws Exception {
        Context context = ApplicationProvider.getApplicationContext();
        Intent intent = ReleaseUpdateNotifier.updateIntent(context, release());
        try (ActivityScenario<UpdateActivity> scenario = ActivityScenario.launch(intent)) {
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            scenario.onActivity(activity -> {
                View root = activity.getWindow().getDecorView();
                TextView title = find(root, "A smoother Rollcall");
                TextView notes = find(root, "Attendance fixes and a simpler update experience.");
                TextView update = find(root, "Update");
                TextView later = find(root, "Remind me in 24 hours");
                assertNotNull(title); assertNotNull(notes); assertNotNull(update); assertNotNull(later);
                assertTrue(title.isShown()); assertTrue(notes.isShown());
                int[] notePosition = new int[2], updatePosition = new int[2], laterPosition = new int[2];
                notes.getLocationOnScreen(notePosition);
                update.getLocationOnScreen(updatePosition);
                later.getLocationOnScreen(laterPosition);
                assertTrue(notePosition[1] < updatePosition[1]);
                assertTrue(updatePosition[1] < laterPosition[1]);
            });
            Bitmap screenshot = InstrumentationRegistry.getInstrumentation().getUiAutomation().takeScreenshot();
            try (FileOutputStream output = new FileOutputStream(new File(context.getExternalFilesDir(null), "v1-update.png"))) {
                assertTrue(screenshot.compress(Bitmap.CompressFormat.PNG, 100, output));
            }
            long before = System.currentTimeMillis();
            scenario.onActivity(activity -> find(activity.getWindow().getDecorView(), "Remind me in 24 hours").performClick());
            long until = context.getSharedPreferences("release_updates", Context.MODE_PRIVATE).getLong("snoozed_until", 0);
            assertTrue(until >= before + ReleaseUpdateNotifier.REMINDER_DELAY);
            assertTrue(until <= System.currentTimeMillis() + ReleaseUpdateNotifier.REMINDER_DELAY);
        }
    }

    @Test public void notificationHasTitleNotesAndTwoActionsAndHonorsSnooze() {
        Context context = ApplicationProvider.getApplicationContext();
        context.getSharedPreferences("release_updates", Context.MODE_PRIVATE).edit().clear().commit();
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        ReleaseUpdateWorker.notifyUpdate(context, release());
        awaitNotificationCount(manager, 1);
        android.service.notification.StatusBarNotification[] notifications = manager.getActiveNotifications();
        assertEquals(1, notifications.length);
        android.app.Notification notification = notifications[0].getNotification();
        assertEquals("A smoother Rollcall", notification.extras.getString("android.title"));
        assertEquals(release().notes, notification.extras.getCharSequence("android.bigText").toString());
        assertEquals(2, notification.actions.length);
        assertEquals("Update", notification.actions[0].title.toString());
        assertEquals("Remind me in 24 hours", notification.actions[1].title.toString());
        assertEquals(NotificationManager.IMPORTANCE_HIGH, manager.getNotificationChannel(notification.getChannelId()).getImportance());
        new ReleaseUpdateReminderReceiver().onReceive(context,
                new Intent().putExtra(UpdateActivity.EXTRA_TAG, release().tag));
        awaitNotificationCount(manager, 0);
        assertEquals(0, manager.getActiveNotifications().length);
        ReleaseUpdateWorker.notifyUpdate(context, release());
        assertEquals(0, manager.getActiveNotifications().length);
    }

    @Test public void declinedNotificationsStaySilent() {
        Context context = ApplicationProvider.getApplicationContext();
        context.getSharedPreferences("release_updates", Context.MODE_PRIVATE).edit().clear().commit();
        context.getSharedPreferences("rollcall_notification_state", Context.MODE_PRIVATE).edit()
                .putBoolean("enabled", false).commit();
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        manager.cancelAll();
        awaitNotificationCount(manager, 0);
        ReleaseUpdateWorker.notifyUpdate(context, release());
        assertEquals(0, manager.getActiveNotifications().length);
    }

    private void awaitNotificationCount(NotificationManager manager, int expected) {
        for (int i = 0; i < 40 && manager.getActiveNotifications().length != expected; i++)
            android.os.SystemClock.sleep(50);
    }

    private TextView find(View view, String text) {
        if (view instanceof TextView && text.contentEquals(((TextView) view).getText())) return (TextView) view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                TextView found = find(group.getChildAt(i), text);
                if (found != null) return found;
            }
        }
        return null;
    }
}
