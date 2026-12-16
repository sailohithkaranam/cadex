package com.example.cadex;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;
import java.util.Map;

public class FallDetectionHelper implements SensorEventListener {

    private static final String CHANNEL_ID = "cadex_service_channel";
    private static final int NOTIFICATION_ID = 3001;
    private static final String ACTION_CANCEL_FALL_ALERT = "com.example.cadex.CANCEL_FALL_ALERT";

    private static final float FREE_FALL_THRESHOLD = 6.5f;
    private static final float IMPACT_THRESHOLD = 16f;
    private static final long FREE_FALL_MIN_TIME = 200;
    private static final long MOTIONLESS_TIME = 2000;
    private static final float GYRO_THRESHOLD = 2.0f;

    private SensorManager sensorManager;
    private Handler handler;
    private boolean countdownActive = false;
    private long impactTime = 0L;
    private boolean impactDetected = false;
    private long motionlessStart = 0L;
    private float lastPitch = 0f;
    private float lastRoll = 0f;
    private float gyroMagnitude = 0f;
    private long freeFallStart = 0L;
    private boolean freeFallDetected = false;
    private float prevPitch = 0f;
    private float prevRoll = 0f;
    private long lastAlertTime = 0L;

    private FusedLocationProviderClient fusedLocationClient;
    private DatabaseReference databaseReference;
    private FirebaseAuth auth;

    private Context context;

    private boolean isInitialized = false;
    private static final int ALERT_NOTIFICATION_ID = 3002;

    public FallDetectionHelper(Context context) {
        this.context = context;
        init();
    }

    private final BroadcastReceiver cancelReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (ACTION_CANCEL_FALL_ALERT.equals(intent.getAction())) {
                countdownActive = false;
                handler.removeCallbacksAndMessages(null);
                NotificationManagerCompat.from(context).cancel(ALERT_NOTIFICATION_ID);
                Toast.makeText(context, "Fall alert cancelled", Toast.LENGTH_SHORT).show();
            }
        }
    };

    private void init() {
        if (isInitialized) return;
        isInitialized = true;

        handler = new Handler(Looper.getMainLooper());
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(context);
        databaseReference = FirebaseDatabase
                .getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference("EmergencyAlerts");
        auth = FirebaseAuth.getInstance();

        // Register receiver for cancel action
        IntentFilter filter = new IntentFilter(ACTION_CANCEL_FALL_ALERT);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(cancelReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            context.registerReceiver(cancelReceiver, filter);
        }

        sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);

        if (sensorManager != null) {
            Sensor accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            Sensor gyroscope = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE);

            if (accelerometer != null) {
                sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME);
            }
            if (gyroscope != null) {
                sensorManager.registerListener(this, gyroscope, SensorManager.SENSOR_DELAY_GAME);
            }
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {

        long now = System.currentTimeMillis();

        if (event.sensor.getType() == Sensor.TYPE_GYROSCOPE) {
            float gx = event.values[0];
            float gy = event.values[1];
            float gz = event.values[2];
            gyroMagnitude = (float) Math.sqrt(gx * gx + gy * gy + gz * gz);
            return;
        }

        if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            float x = event.values[0];
            float y = event.values[1];
            float z = event.values[2];

            double acceleration = Math.sqrt(x * x + y * y + z * z);
            lastPitch = (float) Math.toDegrees(Math.atan2(x, Math.sqrt(y * y + z * z)));
            lastRoll = (float) Math.toDegrees(Math.atan2(y, Math.sqrt(x * x + z * z)));

            // Free fall detection
            if (acceleration < FREE_FALL_THRESHOLD) {
                if (!freeFallDetected) {
                    freeFallDetected = true;
                    freeFallStart = now;
                }
            } else {
                freeFallDetected = false;
            }

            // Impact detection
            if ((acceleration > IMPACT_THRESHOLD || (freeFallDetected && now - freeFallStart > FREE_FALL_MIN_TIME))
                    && !countdownActive && (now - impactTime > 8000)) {
                impactDetected = true;
                impactTime = now;
                motionlessStart = now;
                Toast.makeText(context, "Impact detected", Toast.LENGTH_SHORT).show();
            }

            // If impact happened, require near-motionless period after impact
            if (impactDetected) {
                if (acceleration < 9.5) {

                    if (now - motionlessStart > MOTIONLESS_TIME) {

                        float orientationChange = Math.abs(lastPitch - prevPitch) + Math.abs(lastRoll - prevRoll);

                        double score = 0;

                        // Impact contribution
                        score += (acceleration > IMPACT_THRESHOLD ? 3 : 1);

                        // Gyro spike contribution
                        if (gyroMagnitude > GYRO_THRESHOLD) score += 2;

                        // Orientation change
                        score += (orientationChange / 20.0);

                        // Free fall contribution
                        if (freeFallDetected) score += 2;

                        if (score >= 5) {
                            Toast.makeText(context, "Fall confirmed (high confidence)", Toast.LENGTH_SHORT).show();
                            impactDetected = false;
                            startFallCountdown();
                        }
                    }

                } else {
                    motionlessStart = now;
                }
            }
            prevPitch = lastPitch;
            prevRoll = lastRoll;
        }
    }

    private void startFallCountdown() {
        if (countdownActive) return;
        long now = System.currentTimeMillis();
        if (now - lastAlertTime < 60000) return; // 60 sec cooldown
        countdownActive = true;

        Toast.makeText(context, "Possible fall detected. Sending help in 10 seconds.", Toast.LENGTH_LONG).show();

        Intent cancelIntent = new Intent(ACTION_CANCEL_FALL_ALERT);
        cancelIntent.setPackage(context.getPackageName());
        PendingIntent cancelPendingIntent = PendingIntent.getBroadcast(
                context,
                22,
                cancelIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.stat_notify_error)
                .setContentTitle("Possible Fall Detected")
                .setContentText("Emergency alert in 10 seconds")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Cancel", cancelPendingIntent)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setAutoCancel(true)
                .setOngoing(false)
                .setDefaults(Notification.DEFAULT_ALL);

        NotificationManagerCompat.from(context).notify(ALERT_NOTIFICATION_ID, builder.build());
        handler.postDelayed(() -> {
            if (countdownActive) triggerEmergencyAlert();
        }, 3000);
    }

    private void triggerEmergencyAlert() {
        Toast.makeText(context, "Sending emergency alert...", Toast.LENGTH_SHORT).show();
        lastAlertTime = System.currentTimeMillis();

        if (androidx.core.app.ActivityCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_FINE_LOCATION)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(context, "Location permission not granted", Toast.LENGTH_SHORT).show();
            countdownActive = false;
            return;
        }

        Toast.makeText(context, "Getting live location...", Toast.LENGTH_SHORT).show();

        fusedLocationClient.getCurrentLocation(
                com.google.android.gms.location.Priority.PRIORITY_HIGH_ACCURACY,
                null
        ).addOnSuccessListener(location -> {

            if (location != null &&
                    location.getLatitude() != 0.0 &&
                    location.getLongitude() != 0.0) {

                // ✅ send ONLY valid location
                saveAlert(location);

            } else {
                fusedLocationClient.getLastLocation()
                        .addOnSuccessListener(lastLocation -> {
                            if (lastLocation != null &&
                                    lastLocation.getLatitude() != 0.0 &&
                                    lastLocation.getLongitude() != 0.0) {

                                Toast.makeText(context, "Using last known location", Toast.LENGTH_SHORT).show();
                                saveAlert(lastLocation);

                            } else {
                                Toast.makeText(context,
                                        "Unable to get valid location. Try again.",
                                        Toast.LENGTH_LONG).show();
                                countdownActive = false;
                            }
                        });
            }
        }).addOnFailureListener(e -> {
            Toast.makeText(context,
                    "Location failed: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
            countdownActive = false;
        });
    }

    private void saveAlert(Location location) {
        String id = databaseReference.push().getKey();
        if (id == null) {
            countdownActive = false;
            return;
        }

        Map<String, Object> data = new HashMap<>();
        String uid = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : "unknown";

        data.put("patientId", uid);
        data.put("latitude", location.getLatitude());
        data.put("longitude", location.getLongitude());
        data.put("timestamp", System.currentTimeMillis());
        data.put("status", "ACTIVE");
        data.put("source", "FallDetectionHelper");
        data.put("type", "FALL_DETECTED");

        databaseReference.child(id).setValue(data)
                .addOnSuccessListener(unused -> {
                    Toast.makeText(context, "Saved to Firebase", Toast.LENGTH_SHORT).show();
                    HistoryLogger.logEmergency(context, "Auto Fall Detection SOS", location.getLatitude(), location.getLongitude());
                    Toast.makeText(context, "Emergency alert sent after fall detection", Toast.LENGTH_LONG).show();
                    countdownActive = false;
                    impactDetected = false;
                    freeFallDetected = false;
                })
                .addOnFailureListener(e -> countdownActive = false);
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) { }

    public void stopListening() {
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
        if (handler != null) {
            handler.removeCallbacksAndMessages(null);
        }
        try {
            context.unregisterReceiver(cancelReceiver);
        } catch (Exception ignored) {}
    }
}