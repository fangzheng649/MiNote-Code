package net.micode.notes.ui;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.util.Log;

import net.micode.notes.R;

public class NoteAlarmReceiver extends BroadcastReceiver {
    private static final String TAG = "NoteAlarmReceiver";
    public static final String ACTION_ALARM_TRIGGER = "net.micode.notes.action.ALARM_TRIGGER";
    public static final String EXTRA_NOTE_ID = "note_id";
    public static final String EXTRA_NOTE_CONTENT = "note_content";
    
    private static final String CHANNEL_ID = "note_alarm_channel_v2";
    private static final int NOTIFICATION_ID_BASE = 1000;

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (ACTION_ALARM_TRIGGER.equals(action)) {
            // Log for debugging
            Log.d(TAG, "Alarm received!");
    
            long noteId = intent.getLongExtra(EXTRA_NOTE_ID, -1);
            String content = intent.getStringExtra(EXTRA_NOTE_CONTENT);
            
            if (noteId == -1) {
                Log.e(TAG, "Invalid note ID in alarm receiver");
                return;
            }
    
            showNotification(context, noteId, content);
        } else if ("net.micode.notes.action.ALARM_CLOSE".equals(action)) {
             long noteId = intent.getLongExtra(EXTRA_NOTE_ID, -1);
             if (noteId != -1) {
                 NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
                 nm.cancel((int) noteId);
             }
        } else if ("net.micode.notes.action.ALARM_SNOOZE".equals(action)) {
             long noteId = intent.getLongExtra(EXTRA_NOTE_ID, -1);
             String content = intent.getStringExtra(EXTRA_NOTE_CONTENT);
             if (noteId != -1) {
                 NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
                 nm.cancel((int) noteId);
                 
                 // Schedule 10 minutes later
                 long snoozeTime = System.currentTimeMillis() + 10 * 60 * 1000;
                 
                 Intent newIntent = new Intent(context, NoteAlarmReceiver.class);
                 newIntent.setAction(ACTION_ALARM_TRIGGER);
                 newIntent.putExtra(EXTRA_NOTE_ID, noteId);
                 newIntent.putExtra(EXTRA_NOTE_CONTENT, content);
                 
                 PendingIntent pendingIntent = PendingIntent.getBroadcast(context, (int) noteId, newIntent, 
                    PendingIntent.FLAG_UPDATE_CURRENT | (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S ? PendingIntent.FLAG_IMMUTABLE : 0));
                 
                 AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
                 
                 // For snooze, we can be less strict about exact alarms, but let's try to be consistent
                 if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                      alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, snoozeTime, pendingIntent);
                 } else {
                      alarmManager.set(AlarmManager.RTC_WAKEUP, snoozeTime, pendingIntent);
                 }
             }
        }
    }

    private void showNotification(Context context, long noteId, String content) {
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        
        // Create channel for Android O+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Note Reminders",
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Reminders for your notes");
            channel.enableVibration(true);
            channel.setVibrationPattern(new long[]{1000, 1000, 1000, 1000, 1000, 1000, 1000, 1000, 1000, 1000}); // Longer vibration
            
            Uri alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            AudioAttributes audioAttributes = new AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .build();
            channel.setSound(alarmSound, audioAttributes);
            
            nm.createNotificationChannel(channel);
        }

        // Intent to open note
        Intent viewIntent = new Intent(context, NoteEditActivity.class);
        viewIntent.setAction(Intent.ACTION_VIEW);
        viewIntent.putExtra(Intent.EXTRA_UID, noteId);
        viewIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        
        PendingIntent viewPendingIntent = PendingIntent.getActivity(
                context, 
                (int) noteId, 
                viewIntent, 
                PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ? PendingIntent.FLAG_IMMUTABLE : 0)
        );

        // Snooze action (10 minutes)
        // Since we can't easily schedule exact alarm from here without exact permission re-check in some versions context,
        // we'll point to a receiver action that handles scheduling.
        // Actually, we can reuse NoteAlarmReceiver for snooze action handling
        
        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder = new Notification.Builder(context, CHANNEL_ID);
        } else {
            builder = new Notification.Builder(context);
            builder.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM));
            builder.setPriority(Notification.PRIORITY_MAX);
        }

        builder.setSmallIcon(R.drawable.ic_menu_bell) // Use our bell icon
                .setContentTitle(context.getString(R.string.app_name))
                .setContentText(content)
                .setContentIntent(viewPendingIntent)
                .setAutoCancel(true)
                .setOngoing(true) // Make it persistent until user acts
                .setDefaults(Notification.DEFAULT_ALL); // Sound + Vibrate + Lights
        
        // Add Close Action (Just cancels notification)
        // PendingIntent for dismissing - we can just use a dummy intent or explicit dismiss intent if we want logic
        // But "Close" usually just means clicking it closes it or a button to dismiss.
        // Notification.Action is supported from API 19/20.
        
        // Add "Close" Action
        Intent closeIntent = new Intent(context, NoteAlarmReceiver.class);
        closeIntent.setAction("net.micode.notes.action.ALARM_CLOSE");
        closeIntent.putExtra(EXTRA_NOTE_ID, noteId);
        PendingIntent closePendingIntent = PendingIntent.getBroadcast(context, (int) noteId + 10000, closeIntent, 
                PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ? PendingIntent.FLAG_IMMUTABLE : 0));
        
        Notification.Action closeAction = new Notification.Action.Builder(
                0, // No icon
                "关闭",
                closePendingIntent).build();
        builder.addAction(closeAction);

        // Add "Snooze" Action
        Intent snoozeIntent = new Intent(context, NoteAlarmReceiver.class);
        snoozeIntent.setAction("net.micode.notes.action.ALARM_SNOOZE");
        snoozeIntent.putExtra(EXTRA_NOTE_ID, noteId);
        snoozeIntent.putExtra(EXTRA_NOTE_CONTENT, content);
        PendingIntent snoozePendingIntent = PendingIntent.getBroadcast(context, (int) noteId + 20000, snoozeIntent, 
                PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ? PendingIntent.FLAG_IMMUTABLE : 0));

        Notification.Action snoozeAction = new Notification.Action.Builder(
                0, // No icon
                "稍后提醒",
                snoozePendingIntent).build();
        builder.addAction(snoozeAction);
        
        // For head-up display duration, it's controlled by system, but high priority helps.
        // Setting fullScreenIntent can also force it to show longer or as activity.
        // But user asked for popup. Heads-up is standard.
        // To ensure sound plays longer, we rely on the channel sound setting. 
        // Default notification sound might be short. 
        // We set usage to USAGE_ALARM which usually loops or plays longer.
        
        Notification notification = builder.build();
        // Ensure sound loops or plays fully
        notification.flags |= Notification.FLAG_INSISTENT; // Loop sound until dismissed
        
        nm.notify((int) noteId, notification);
    }
}
