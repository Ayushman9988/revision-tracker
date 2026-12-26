package com.study.revisiontracker;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import java.util.Calendar;

public class ReminderReceiver extends BroadcastReceiver {

    private static final String CHANNEL_ID = "revision_reminder_channel";
    private static final int NOTIF_ID = 3001;
    private static final int ALARM_REQ_CODE = 4001;

    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            scheduleDailyReminder(context);
            return;
        }

        int dueCount = TopicStore.getDueCount(context);
        if (dueCount > 0) {
            showNotification(context, dueCount);
        }
        // Schedule again for tomorrow
        scheduleDailyReminder(context);
    }

    public static void scheduleDailyReminder(Context context) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;

        int hour = TopicStore.getReminderHour(context);
        int minute = TopicStore.getReminderMinute(context);

        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, hour);
        cal.set(Calendar.MINUTE, minute);
        cal.set(Calendar.SECOND, 0);
        if (cal.getTimeInMillis() <= System.currentTimeMillis()) {
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }

        Intent intent = new Intent(context, ReminderReceiver.class);
        PendingIntent pi = PendingIntent.getBroadcast(
                context,
                ALARM_REQ_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), pi);
    }

    private void showNotification(Context context, int dueCount) {
        NotificationManager nm = context.getSystemService(NotificationManager.class);
        if (nm == null) return;

        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                "Daily Revision Reminders",
                NotificationManager.IMPORTANCE_HIGH
        );
        nm.createNotificationChannel(channel);

        Intent openIntent = new Intent(context, MainActivity.class);
        PendingIntent openPi = PendingIntent.getActivity(
                context,
                0,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        String text = "Aaj " + dueCount + " topic(s) ka scientific revision pending hai!";

        Notification notif = new Notification.Builder(context, CHANNEL_ID)
                .setContentTitle("Revision Time!")
                .setContentText(text)
                .setSmallIcon(android.R.drawable.ic_menu_agenda)
                .setAutoCancel(true)
                .setContentIntent(openPi)
                .build();

        nm.notify(NOTIF_ID, notif);
    }
}
