package com.example.cadex;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;

import androidx.core.app.NotificationCompat;

public class EmergencyService extends Service {
    private FallDetectionHelper fallDetectionHelper;

    private static final String CHANNEL_ID = "cadex_service_channel";

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {

        createNotificationChannel();

        android.app.Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Cadex Running")
                .setContentText("Monitoring for emergencies...")
                .setSmallIcon(R.drawable.ic_notification)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setOngoing(true)
                .build();

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                        1,
                        notification,
                        android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                );
            } else {
                startForeground(1, notification);
            }
        } catch (Exception e) {
            e.printStackTrace();
            stopSelf();
        }

        if (fallDetectionHelper == null) {
            fallDetectionHelper = new FallDetectionHelper(this);
        }

        return START_STICKY;
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager == null) return;

            NotificationChannel serviceChannel = new NotificationChannel(
                    CHANNEL_ID,
                    "Cadex Background Service",
                    NotificationManager.IMPORTANCE_LOW
            );

            manager.createNotificationChannel(serviceChannel);
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (fallDetectionHelper != null) {
            fallDetectionHelper.stopListening();
        }
    }
}