package com.iniexe.rollcall;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.util.concurrent.TimeUnit;

public final class ReleaseUpdateWorker extends Worker {
    static final int NOTIFICATION_ID = 0x524f4c4c;
    private static final String CHANNEL = "github_release_updates";
    private static final Constraints ONLINE = new Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED).build();

    public ReleaseUpdateWorker(Context context, WorkerParameters parameters) { super(context, parameters); }

    static void schedule(Context context) {
        WorkManager.getInstance(context).enqueueUniquePeriodicWork("github_release_checks",
                ExistingPeriodicWorkPolicy.KEEP, new PeriodicWorkRequest.Builder(
                        ReleaseUpdateWorker.class, 6, TimeUnit.HOURS).setConstraints(ONLINE).build());
    }

    static void remind(Context context) {
        WorkManager.getInstance(context).enqueueUniqueWork("github_release_reminder",
                ExistingWorkPolicy.REPLACE, new OneTimeWorkRequest.Builder(ReleaseUpdateWorker.class)
                        .setInitialDelay(ReleaseUpdateNotifier.REMINDER_DELAY, TimeUnit.MILLISECONDS)
                        .setConstraints(ONLINE).build());
    }

    @Override public Result doWork() {
        try {
            ReleaseUpdateNotifier.Release release = ReleaseUpdateNotifier.fetchLatest(getApplicationContext());
            if (release != null && ReleaseUpdateNotifier.isNewer(release, getApplicationContext()))
                notifyUpdate(getApplicationContext(), release);
            return Result.success();
        } catch (Exception ignored) { return Result.retry(); }
    }

    static void notifyUpdate(Context context, ReleaseUpdateNotifier.Release release) {
        SharedPreferences prefs = context.getSharedPreferences("release_updates", Context.MODE_PRIVATE);
        long now = System.currentTimeMillis();
        if (ReleaseUpdateNotifier.isDeferred(release.tag, prefs.getString("snoozed_tag", ""),
                prefs.getLong("snoozed_until", 0), now)) return;
        if (release.tag.equals(prefs.getString("notified_tag", ""))
                && now - prefs.getLong("notified_at", 0) < ReleaseUpdateNotifier.REMINDER_DELAY
                && prefs.getLong("snoozed_until", 0) == 0) return;
        if (!context.getSharedPreferences("rollcall_notification_state", Context.MODE_PRIVATE)
                .getBoolean("enabled", false)) return;
        if (!ClassReminderScheduler.canNotify(context)) return;
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null || (Build.VERSION.SDK_INT >= 24 && !manager.areNotificationsEnabled())) return;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL, "GitHub app updates",
                    NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription("New Rollcall releases and 24-hour update reminders");
            channel.enableVibration(true);
            manager.createNotificationChannel(channel);
        }
        PendingIntent open = PendingIntent.getActivity(context, release.tag.hashCode(),
                ReleaseUpdateNotifier.updateIntent(context, release),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Intent reminder = new Intent(context, ReleaseUpdateReminderReceiver.class)
                .putExtra(UpdateActivity.EXTRA_TAG, release.tag);
        PendingIntent later = PendingIntent.getBroadcast(context, release.tag.hashCode(), reminder,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(context, CHANNEL) : new Notification.Builder(context);
        builder.setSmallIcon(R.drawable.ic_notification_bell)
                .setContentTitle(release.title.isEmpty() ? "Rollcall update · " + release.tag : release.title)
                .setContentText("Version " + release.tag + " is ready to install")
                .setStyle(new Notification.BigTextStyle().bigText(release.notes.isEmpty()
                        ? "A new Rollcall update is available." : release.notes))
                .setContentIntent(open).setAutoCancel(true)
                .setPriority(Notification.PRIORITY_HIGH).setDefaults(Notification.DEFAULT_ALL)
                .setCategory(Notification.CATEGORY_RECOMMENDATION)
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .addAction(new Notification.Action.Builder(null, "Update", open).build())
                .addAction(new Notification.Action.Builder(null, "Remind me in 24 hours", later).build());
        manager.notify(NOTIFICATION_ID, builder.build());
        prefs.edit().putString("notified_tag", release.tag).putLong("notified_at", now)
                .remove("snoozed_until").apply();
    }
}
