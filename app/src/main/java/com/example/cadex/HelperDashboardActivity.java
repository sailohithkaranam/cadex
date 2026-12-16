package com.example.cadex;

import android.util.Log;

import android.os.Bundle;
import android.widget.Toast;
import android.content.Intent;
import android.widget.TextView;
import com.google.firebase.auth.FirebaseAuth;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class HelperDashboardActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private SOSAdapter adapter;
    private List<SOSModel> sosList;

    private DatabaseReference sosRef;

    private android.media.MediaPlayer mediaPlayer;
    private int lastAlertCount = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_helper_dashboard);

        mediaPlayer = android.media.MediaPlayer.create(this, R.raw.ambulance_sound);

        TextView tvWelcome = findViewById(R.id.tvWelcome);

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();

        FirebaseFirestore.getInstance()
                .collection("users")
                .document(userId)
                .get()
                .addOnSuccessListener(document -> {
                    if (document.exists()) {
                        String name = document.getString("name");

                        if (name != null && !name.isEmpty()) {
                            tvWelcome.setText("Welcome " + name);
                        } else {
                            tvWelcome.setText("Welcome Helper");
                        }
                    } else {
                        tvWelcome.setText("Welcome Helper");
                    }
                })
                .addOnFailureListener(e -> {
                    tvWelcome.setText("Welcome Helper");
                });


        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // 🔹 Initialize RecyclerView
        recyclerView = findViewById(R.id.recyclerViewSOS);
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setReverseLayout(true);
        layoutManager.setStackFromEnd(true);
        recyclerView.setLayoutManager(layoutManager);

        sosList = new ArrayList<>();
        adapter = new SOSAdapter(this, sosList);
        recyclerView.setAdapter(adapter);

        // 🔹 Firebase reference
        sosRef = FirebaseDatabase
                .getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference("EmergencyAlerts");

        listenForSOS();
        // 🔹 Bottom Navigation
        BottomNavigationView bottomNav = findViewById(R.id.bottomNavigation);
        bottomNav.setSelectedItemId(-1); // no tab selected on dashboard
        // 🔹 Disable hover/ripple effect (match doctor UI)
        bottomNav.setItemRippleColor(null);
        bottomNav.setLabelVisibilityMode(com.google.android.material.navigation.NavigationBarView.LABEL_VISIBILITY_LABELED);

        bottomNav.setOnItemSelectedListener(item -> {
            if (item.getItemId() == R.id.nav_history) {
                Intent intent = new Intent(this, HelperHistoryActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(intent);
                overridePendingTransition(0, 0);
                return true;
            } else if (item.getItemId() == R.id.nav_profile) {
                Intent intent = new Intent(this, HelperProfileActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(intent);
                overridePendingTransition(0, 0);
                return true;
            }
            return false;
        });
    }

    private void listenForSOS() {
        sosRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {

                LocationHelper.getCurrentLocation(HelperDashboardActivity.this, new LocationHelper.LocationCallback() {
                    @Override
                    public void onLocationReceived(double helperLat, double helperLng) {

                        int previousCount = sosList.size();
                        sosList.clear();
                        boolean hasActiveAssignment = false;

                        String currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();

                        for (DataSnapshot data : snapshot.getChildren()) {
                            SOSModel sos = data.getValue(SOSModel.class);

                            if (sos != null && sos.status != null) {
                                boolean isAccepted = sos.status.equalsIgnoreCase("accepted");
                                boolean isAssignedHospital = sos.status.equalsIgnoreCase("assigned_to_hospital");
                                boolean isMine = sos.acceptedBy != null &&
                                                 sos.acceptedBy.equals(currentUserId);

                                if ((isAccepted || isAssignedHospital) && isMine) {
                                    hasActiveAssignment = true;
                                }
                            }
                        }

                        for (DataSnapshot data : snapshot.getChildren()) {
                            SOSModel sos = data.getValue(SOSModel.class);

                            if (sos == null) sos = new SOSModel();
                            // manual mapping (important)
                            // 🔥 Read correct keys (lat/lng) and fallback to old keys if needed
                            if (data.child("lat").exists()) {
                                sos.lat = data.child("lat").getValue(Double.class);
                            } else if (data.child("latitude").exists()) {
                                sos.lat = data.child("latitude").getValue(Double.class);
                            }

                            if (data.child("lng").exists()) {
                                sos.lng = data.child("lng").getValue(Double.class);
                            } else if (data.child("longitude").exists()) {
                                sos.lng = data.child("longitude").getValue(Double.class);
                            }
                            Log.d("SOS_DEBUG", "Loaded SOS: " + data.getValue());

                            if (sos != null && sos.status != null) {

                                boolean isPending = sos.status.equalsIgnoreCase("pending")
                                        || sos.status.equalsIgnoreCase("active");
                                boolean isAccepted = sos.status.equalsIgnoreCase("accepted");
                                boolean isAssignedHospital = sos.status.equalsIgnoreCase("assigned_to_hospital");
                                boolean isCompleted = sos.status.equalsIgnoreCase("completed");

                                boolean isMine = sos.acceptedBy != null &&
                                                 sos.acceptedBy.equals(currentUserId);

                                // Show only:
                                // 1. Pending alerts (for all helpers, only if no active assignment)
                                // 2. Accepted alerts ONLY if accepted by current helper
                                if (!isCompleted && (((isAccepted || isAssignedHospital) && isMine) || (!hasActiveAssignment && isPending))) {

                                    // Always show accepted case (your case)
                                    if ((isAccepted || isAssignedHospital) && isMine) {
                                        sos.sosId = data.getKey();
                                        sosList.add(sos);

                                    } else if (sos.lat != 0.0 && sos.lng != 0.0) {

                                        double distance = LocationHelper.calculateDistance(
                                                helperLat, helperLng,
                                                sos.lat, sos.lng
                                        );

                                        if (distance <= 5) { // 5 KM radius
                                            sos.sosId = data.getKey();
                                            sosList.add(sos);
                                        }
                                    }
                                }
                            }
                        }

                        adapter.notifyDataSetChanged();

                        // Check if there are any pending (active) alerts
                        boolean hasPendingAlert = false;
                        for (SOSModel s : sosList) {
                            if (s.status != null &&
                                (s.status.equalsIgnoreCase("pending") || s.status.equalsIgnoreCase("active"))) {
                                hasPendingAlert = true;
                                break;
                            }
                        }

                        // Play sound only if there is a pending alert
                        if (hasPendingAlert) {
                            if (mediaPlayer != null && !mediaPlayer.isPlaying()) {
                                mediaPlayer.setLooping(true);
                                mediaPlayer.start();
                            }
                        } else {
                            // Stop sound when no pending alerts (i.e., accepted/completed)
                            if (mediaPlayer != null && mediaPlayer.isPlaying()) {
                                mediaPlayer.stop();
                                mediaPlayer.release();
                                mediaPlayer = android.media.MediaPlayer.create(HelperDashboardActivity.this, R.raw.ambulance_sound);
                            }
                        }

                        if (sosList.isEmpty()) {
                            if (hasActiveAssignment) {
                                Toast.makeText(HelperDashboardActivity.this, "Complete current case to receive new alerts", Toast.LENGTH_SHORT).show();
                            } else {
                                Toast.makeText(HelperDashboardActivity.this, "No nearby emergencies", Toast.LENGTH_SHORT).show();
                            }
                        }
                    }

                    @Override
                    public void onError(String error) {
                        Toast.makeText(HelperDashboardActivity.this, error, Toast.LENGTH_SHORT).show();
                    }
                });
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(HelperDashboardActivity.this, "Failed to load data", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
        }
    }
}