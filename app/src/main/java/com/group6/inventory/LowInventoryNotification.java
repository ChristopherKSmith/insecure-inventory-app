package com.group6.inventory;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import androidx.appcompat.app.AlertDialog;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import android.content.pm.PackageManager;

import java.util.List;

/**
 * Configures and displays local device notifications for out-of-stock items.
 */
public final class LowInventoryNotification {
    private static final String CHANNEL_ID = "low_inventory";
    private static final String PREFERENCES = "inventory_notification_preferences";
    private static final String ENABLED_KEY = "low_inventory_enabled";
    private static final int NOTIFICATION_ID = 1001;

    private LowInventoryNotification() {
    }

    public static AlertDialog configurationDialog(ItemsListActivity activity) {
        return new AlertDialog.Builder(activity)
                .setTitle(R.string.ad_notification_title)
                .setIcon(R.drawable.sms_notification)
                .setMessage(R.string.ad_notification_msg)
                .setPositiveButton(R.string.ad_notification_enable_button, (dialog, which) ->
                        activity.enableLowInventoryNotifications())
                .setNegativeButton(R.string.ad_notification_disable_button, (dialog, which) -> {
                    setEnabled(activity, false);
                    NotificationManagerCompat.from(activity).cancel(NOTIFICATION_ID);
                })
                .create();
    }

    public static boolean isEnabled(Context context) {
        return preferences(context).getBoolean(ENABLED_KEY, false);
    }

    public static void setEnabled(Context context, boolean enabled) {
        preferences(context).edit().putBoolean(ENABLED_KEY, enabled).apply();
    }

    public static void createChannel(Context context) {
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.low_inventory_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
        );
        context.getSystemService(NotificationManager.class).createNotificationChannel(channel);
    }

    public static void show(Context context, List<Item> lowItems) {
        if (!isEnabled(context) || lowItems.isEmpty()
                || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        String message = lowItems.size() == 1
                ? context.getString(R.string.low_inventory_notification_single, lowItems.get(0).getDesc())
                : context.getString(R.string.low_inventory_notification_multiple, lowItems.size());
        Intent intent = new Intent(context, ItemsListActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder notification = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.sms_notification)
                .setContentTitle(context.getString(R.string.low_inventory_notification_title))
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT);

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification.build());
    }

    private static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
    }
}
