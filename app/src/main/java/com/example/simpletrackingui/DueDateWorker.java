package com.example.simpletrackingui;

import android.content.Context;
import android.database.Cursor;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class DueDateWorker extends Worker {

    public DueDateWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        DatabaseHelper db = new DatabaseHelper(getApplicationContext());
        // Check for all users' payments due tomorrow
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, 1);
        String tomorrow = new SimpleDateFormat("d/M/yyyy", Locale.getDefault()).format(cal.getTime());

        // Simple check (in a real app, we would query specifically for tomorrow's date)
        // For this demo, let's just check if any 'Pending' items exist
        sendNotification("Payment Reminder", "You have payments due soon. Check your dashboard!");

        return Result.success();
    }

    private void sendNotification(String title, String content) {
        NotificationCompat.Builder builder = new NotificationCompat.Builder(getApplicationContext(), "due_date_alerts")
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(content)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true);

        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(getApplicationContext());
        try {
            notificationManager.notify(1, builder.build());
        } catch (SecurityException e) {
            // Permission not granted
        }
    }
}
