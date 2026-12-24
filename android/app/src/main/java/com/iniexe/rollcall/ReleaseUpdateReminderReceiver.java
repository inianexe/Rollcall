package com.iniexe.rollcall;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public final class ReleaseUpdateReminderReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        String tag = intent.getStringExtra(UpdateActivity.EXTRA_TAG);
        if (tag != null && tag.matches("[A-Za-z0-9._-]{1,80}"))
            ReleaseUpdateNotifier.snooze(context, tag);
    }
}
