package com.example.cadex;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.SharedPreferences;
import android.location.Location;
import android.os.Bundle;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.MotionEvent;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import android.widget.TextView;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class PatientDashboard extends AppCompatActivity {

    private String currentAlertId = null;

    android.widget.Button emergencyBtn;
    Handler holdHandler = new Handler(Looper.getMainLooper());
    boolean holdTriggered = false;
    Vibrator vibrator;

    FusedLocationProviderClient fusedLocationClient;
    DatabaseReference databaseReference;
    FirebaseAuth auth;
    FirebaseFirestore firestore;
    TextView welcomeText;
    TextView txtHelperStatus, txtHelperName, txtHelperDistance;
    android.view.View helperStatusCard;
    android.widget.Button btnTrackHelper;
    android.widget.ScrollView mainScroll;

    private static final int LOCATION_REQUEST_CODE = 101;
    private static final String PREFS_NAME = "AppPrefs";
    private static final String KEY_BATTERY_OPT_SHOWN = "battery_opt_shown";

    @SuppressLint({"SetTextI18n", "ClickableViewAccessibility"})
    @Override
    protected void onCreate(Bundle savedInstanceState){
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_patient_dashboard);
        requestBatteryOptimizationDisable();
        checkUserRoleAndStartService();

        emergencyBtn = findViewById(R.id.emergencyBtn);
        welcomeText = findViewById(R.id.welcomeText);
        helperStatusCard = findViewById(R.id.helperStatusCard);
        txtHelperStatus = findViewById(R.id.txtHelperStatus);
        txtHelperName = findViewById(R.id.txtHelperName);
        txtHelperDistance = findViewById(R.id.txtHelperDistance);
        btnTrackHelper = findViewById(R.id.btnTrackHelper);
        mainScroll = findViewById(R.id.mainScroll);

        // Disable scrolling initially
        mainScroll.setOnTouchListener((v, event) -> true);
        btnTrackHelper.setOnClickListener(v -> {
            if (currentAlertId != null) {
                Intent intent = new Intent(PatientDashboard.this, TrackingActivity.class);
                intent.putExtra("alertId", currentAlertId);
                startActivity(intent);
            } else {
                Toast.makeText(this, "No active alert", Toast.LENGTH_SHORT).show();
            }
        });

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        databaseReference = FirebaseDatabase.getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference("EmergencyAlerts");
        auth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();
        loadWelcomeName();

        vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);

        emergencyBtn.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    holdTriggered = false;
                    Toast.makeText(this, "Hold for 5 seconds to send SOS", Toast.LENGTH_SHORT).show();
                    vibrate(120);
                    startCountdown();
                    holdHandler.postDelayed(() -> {
                        holdTriggered = true;
                        emergencyBtn.setText("Emergency");
                        vibrate(300);
                        showEmergencyConfirmDialog();
                    }, 5000);
                    return true;

                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.performClick();
                    if (!holdTriggered) {
                        emergencyBtn.setText("Emergency");
                        holdHandler.removeCallbacksAndMessages(null);
                        Toast.makeText(this, "Hold cancelled", Toast.LENGTH_SHORT).show();
                        vibrate(80);
                    }
                    return true;
            }
            return false;
        });

        // Bottom navigation setup
        BottomNavigationView nav = findViewById(R.id.bottomNav);

        nav.setOnItemSelectedListener(item -> {
            if(item.getItemId()==R.id.nav_home) {

                startActivity(new Intent(this, HistoryActivity.class));
                return true;

            } else if (item.getItemId()==R.id.nav_search) {
                startActivity(new Intent(this, SearchActivity.class));
                return true;

            } else if (item.getItemId()== R.id.nav_profile) {
                startActivity(new Intent(this, ProfileActivity.class));
                return true;
            }

            return false;
        });
    }

    private void startEmergencyService() {
        Intent serviceIntent = new Intent(this, EmergencyService.class);
        serviceIntent.putExtra("role", "patient");

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent);
        } else {
            startService(serviceIntent);
        }

        Toast.makeText(this, "Fall detection started", Toast.LENGTH_SHORT).show();
    }

    private void loadWelcomeName() {
        if (auth.getCurrentUser() == null) {
            welcomeText.setText("Welcome");
            return;
        }

        String uid = auth.getCurrentUser().getUid();

        firestore.collection("users")
                .document(uid)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    String name = documentSnapshot.getString("name");
                    if (name != null && !name.trim().isEmpty()) {
                        welcomeText.setText("Welcome, " + name);
                    } else {
                        welcomeText.setText("Welcome");
                    }
                })
                .addOnFailureListener(e -> welcomeText.setText("Welcome"));
    }

    private void startCountdown() {
        emergencyBtn.setText("5");

        holdHandler.postDelayed(() -> emergencyBtn.setText("4"), 1000);
        holdHandler.postDelayed(() -> emergencyBtn.setText("3"), 2000);
        holdHandler.postDelayed(() -> emergencyBtn.setText("2"), 3000);
        holdHandler.postDelayed(() -> emergencyBtn.setText("1"), 4000);
    }

    private void vibrate(long millis) {
        if (vibrator == null || !vibrator.hasVibrator()) return;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(millis, VibrationEffect.DEFAULT_AMPLITUDE));
        } else {
            vibrator.vibrate(millis);
        }
    }

    private void showEmergencyConfirmDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Send Emergency Alert?")
                .setMessage("Your live location will be shared with responders.")
                .setPositiveButton("Send", (dialog, which) -> {
                    Toast.makeText(this, "Sending emergency...", Toast.LENGTH_SHORT).show();
                    sendEmergencyAlert();
                })
                .setNegativeButton("Cancel", (dialog, which) -> emergencyBtn.setText("Emergency"))
                .show();
    }

    // 🔴 MAIN EMERGENCY FUNCTION
    private void sendEmergencyAlert(){
        Toast.makeText(this, "Emergency process started", Toast.LENGTH_SHORT).show();
        getLocationAndSend();
    }

    // 📍 GET LOCATION
    private void getLocationAndSend(){
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {

            Toast.makeText(this, "Requesting location permission", Toast.LENGTH_SHORT).show();
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, LOCATION_REQUEST_CODE);
            return;
        }

        Toast.makeText(this, "Getting live location...", Toast.LENGTH_SHORT).show();

        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener(location -> {

                    if (location != null &&
                            location.getLatitude() != 0.0 &&
                            location.getLongitude() != 0.0) {

                        // ✅ send ONLY valid location
                        sendToFirebase(location);

                    } else {
                        fusedLocationClient.getLastLocation()
                                .addOnSuccessListener(lastLocation -> {
                                    if (lastLocation != null &&
                                            lastLocation.getLatitude() != 0.0 &&
                                            lastLocation.getLongitude() != 0.0) {

                                        Toast.makeText(this, "Using last known location", Toast.LENGTH_SHORT).show();
                                        sendToFirebase(lastLocation);

                                    } else {
                                        Toast.makeText(this,
                                                "Unable to get valid location. Try again.",
                                                Toast.LENGTH_LONG).show();
                                    }
                                });
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this,
                                "Location failed: " + e.getMessage(),
                                Toast.LENGTH_LONG).show()
                );
    }

    // 🔥 SEND TO FIREBASE
    private void sendToFirebase(Location location){
        String id = databaseReference.push().getKey();
        currentAlertId = id;
        if (id == null) {
            Toast.makeText(this, "Failed: Could not create alert ID", Toast.LENGTH_LONG).show();
            return;
        }

        Map<String, Object> data = new HashMap<>();
        String patientId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : "unknown";
        data.put("patientId", patientId);
        data.put("lat", location.getLatitude());
        data.put("lng", location.getLongitude());
        data.put("timestamp", System.currentTimeMillis());
        data.put("status", "ACTIVE");
        data.put("source", "PatientDashboard");

        databaseReference.child(id).setValue(data)
                .addOnSuccessListener(aVoid -> {
                    HistoryLogger.logEmergency(this, "Emergency SOS Triggered", location.getLatitude(), location.getLongitude());
                    Toast.makeText(this, "Emergency Sent & Saved!", Toast.LENGTH_LONG).show();
                })
                .addOnFailureListener(e -> Toast.makeText(this,
                        "Failed to save alert: " + e.getMessage(),
                        Toast.LENGTH_LONG).show());

        databaseReference.child(currentAlertId)
                .addValueEventListener(new com.google.firebase.database.ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull com.google.firebase.database.DataSnapshot snapshot) {

                        String status = snapshot.child("status").getValue(String.class);

                        if ("ACCEPTED".equalsIgnoreCase(status)) {

                            String helperId = snapshot.child("acceptedBy").getValue(String.class);

                            // Fetch helper name and phone from Firestore
                            if (helperId != null) {
                                firestore.collection("users")
                                        .document(helperId)
                                        .get()
                                        .addOnSuccessListener(doc -> {
                                            String helperName = doc.getString("name");
                                            String phone = doc.getString("phone");

                                            if (helperName != null) {
                                                txtHelperName.setText("Helper: " + helperName);
                                            }

                                            if (phone != null) {
                                                txtHelperName.append(" (" + phone + ")");
                                            }
                                        });
                            }

                            if (helperStatusCard.getVisibility() != android.view.View.VISIBLE) {
                                helperStatusCard.setVisibility(android.view.View.VISIBLE);
                                // Enable scrolling when helper accepts
                                mainScroll.setOnTouchListener(null);

                                Intent intent = new Intent(PatientDashboard.this, TrackingActivity.class);
                                intent.putExtra("alertId", currentAlertId);
                                startActivity(intent);
                            }

                            txtHelperStatus.setText("Helper on the way 🚑");

                            // 🔥 Distance + live tracking (basic for now)
                            Double helperLat = snapshot.child("helperLat").getValue(Double.class);
                            Double helperLng = snapshot.child("helperLng").getValue(Double.class);

                            if (helperLat != null && helperLng != null) {
                                float[] results = new float[1];
                                Location.distanceBetween(
                                        snapshot.child("lat").getValue(Double.class),
                                        snapshot.child("lng").getValue(Double.class),
                                        helperLat,
                                        helperLng,
                                        results
                                );

                                float distanceKm = results[0] / 1000f;
                                txtHelperDistance.setText(String.format("Distance: %.2f km", distanceKm));

                                // 🚀 Simple ETA (assuming 40 km/h avg speed)
                                float etaMinutes = (distanceKm / 40f) * 60f;
                                txtHelperDistance.append(String.format(" • ETA: %.0f min", etaMinutes));
                            } else {
                                txtHelperDistance.setText("Distance: updating...");
                            }
                        }
                        else if ("COMPLETED".equalsIgnoreCase(status)) {

                            // Hide helper UI when task is completed
                            helperStatusCard.setVisibility(android.view.View.GONE);

                            // Disable scrolling again
                            mainScroll.setOnTouchListener((v, event) -> true);

                            // Reset helper info
                            txtHelperStatus.setText("");
                            txtHelperName.setText("");
                            txtHelperDistance.setText("");

                            Toast.makeText(PatientDashboard.this,
                                    "Helper has completed the request",
                                    Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull com.google.firebase.database.DatabaseError error) {
                    }
                });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == LOCATION_REQUEST_CODE || requestCode == 2001) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                if (requestCode == 2001) {
                    startEmergencyService();
                    return;
                }
                sendEmergencyAlert();
            } else {
                Toast.makeText(this, "Location permission required", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    protected void onDestroy() {
        holdHandler.removeCallbacksAndMessages(null);

        super.onDestroy();
    }
    private void requestBatteryOptimizationDisable() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
            boolean alreadyShown = prefs.getBoolean(KEY_BATTERY_OPT_SHOWN, false);

            if (alreadyShown) return; // ✅ show only once

            android.os.PowerManager pm = (android.os.PowerManager) getSystemService(POWER_SERVICE);

            if (pm != null && !pm.isIgnoringBatteryOptimizations(getPackageName())) {
                try {
                    Intent intent = new Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                    intent.setData(android.net.Uri.parse("package:" + getPackageName()));
                    startActivity(intent);

                    // ✅ mark as shown
                    prefs.edit().putBoolean(KEY_BATTERY_OPT_SHOWN, true).apply();

                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
    }

    private void checkUserRoleAndStartService() {

        if (auth == null) {
            auth = FirebaseAuth.getInstance();
        }

        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
            return;
        }

        String uid = auth.getCurrentUser().getUid();

        FirebaseFirestore.getInstance()
                .collection("users")
                .document(uid)
                .get()
                .addOnSuccessListener(document -> {

                    String role = document.getString("role");

                    if ("patient".equalsIgnoreCase(role)) {

                        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                                != PackageManager.PERMISSION_GRANTED) {

                            ActivityCompat.requestPermissions(this,
                                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                                    2001);

                        } else {
                            startEmergencyService();
                        }

                    } else {
                        Toast.makeText(this, "Fall detection disabled for non-patient", Toast.LENGTH_SHORT).show();
                    }

                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Failed to get user role", Toast.LENGTH_SHORT).show();
                });
    }
}
