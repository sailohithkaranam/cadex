package com.example.cadex;

import android.os.Bundle;
import android.widget.TextView;
import android.location.Geocoder;
import android.location.Address;
import android.location.Location;
import java.util.List;
import java.util.Locale;
import android.os.Handler;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import androidx.annotation.NonNull;
import com.google.firebase.firestore.FirebaseFirestore;

public class SOSDetailActivity extends AppCompatActivity {

    TextView txtPatientName, txtFrom, txtTo, txtDuration;
    DatabaseReference db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_sosdetail);

        db = FirebaseDatabase.getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference("EmergencyAlerts");

        txtPatientName = findViewById(R.id.txtPatientName);
        txtFrom = findViewById(R.id.txtFromLocation);
        txtTo = findViewById(R.id.txtToLocation);
        txtDuration = findViewById(R.id.txtDuration);

        String sosId = getIntent().getStringExtra("sosId");

        if (sosId != null) {

            db.child(sosId).addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {

                    if (!snapshot.exists()) return;

                    String patientId = snapshot.child("patientId").getValue(String.class);

                    // Default value
                    txtPatientName.setText("Patient: Loading...");

                    if (patientId != null) {
                        FirebaseFirestore.getInstance()
                                .collection("users")
                                .document(patientId)
                                .get()
                                .addOnSuccessListener(documentSnapshot -> {
                                    if (documentSnapshot.exists()) {
                                        String name = documentSnapshot.getString("name");
                                        if (name != null) {
                                            txtPatientName.setText("Patient: " + name);
                                        } else {
                                            txtPatientName.setText("Patient: Unknown");
                                        }
                                    } else {
                                        txtPatientName.setText("Patient: Unknown");
                                    }
                                })
                                .addOnFailureListener(e -> {
                                    txtPatientName.setText("Patient: Unknown");
                                });
                    } else {
                        txtPatientName.setText("Patient: Unknown");
                    }

                    Double tempPatientLat = snapshot.child("lat").getValue(Double.class);
                    Double tempPatientLng = snapshot.child("lng").getValue(Double.class);

                    // fallback if patient location not stored separately
                    if (tempPatientLat == null || tempPatientLng == null) {
                        tempPatientLat = snapshot.child("helperLat").getValue(Double.class);
                        tempPatientLng = snapshot.child("helperLng").getValue(Double.class);
                    }

                    // make final copies for lambda
                    final Double patientLat = tempPatientLat;
                    final Double patientLng = tempPatientLng;

                    final Double helperLat = snapshot.child("helperLat").getValue(Double.class);
                    final Double helperLng = snapshot.child("helperLng").getValue(Double.class);
                    Long acceptedAt = snapshot.child("acceptedAt").getValue(Long.class);
                    Long completedAt = snapshot.child("completedAt").getValue(Long.class);


                    if (patientLat != null && patientLng != null && helperLat != null && helperLng != null) {

                        float[] results = new float[1];
                        Location.distanceBetween(helperLat, helperLng, patientLat, patientLng, results);
                        float distanceKm = results[0] / 1000f;

                        String durationText = "N/A";
                        if (acceptedAt != null && completedAt != null && completedAt > acceptedAt) {
                            long minutes = (completedAt - acceptedAt) / (1000 * 60);
                            durationText = minutes + " min";
                        }

                        txtDuration.setText(String.format("%.2f km • %s", distanceKm, durationText));

                        Geocoder geocoder = new Geocoder(SOSDetailActivity.this, Locale.getDefault());

                        new Thread(() -> {
                            try {
                                List<Address> fromList = geocoder.getFromLocation(helperLat, helperLng, 1);
                                List<Address> toList = geocoder.getFromLocation(patientLat, patientLng, 1);

                                String fromLocation = (fromList != null && !fromList.isEmpty())
                                        ? fromList.get(0).getLocality()
                                        : helperLat + ", " + helperLng;

                                String toLocation = (toList != null && !toList.isEmpty())
                                        ? toList.get(0).getLocality()
                                        : patientLat + ", " + patientLng;

                                runOnUiThread(() -> {
                                    txtFrom.setText("From: " + fromLocation);
                                    txtTo.setText("To: " + toLocation);
                                });

                            } catch (Exception e) {
                                runOnUiThread(() -> {
                                    txtFrom.setText("From: " + helperLat + ", " + helperLng);
                                    txtTo.setText("To: " + patientLat + ", " + patientLng);
                                });
                            }
                        }).start();
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    txtDuration.setText("Error loading data");
                }
            });
        }

        View routeContainer = findViewById(R.id.routeContainer);

        // fade + scale animation
        routeContainer.setScaleX(0f);
        routeContainer.setAlpha(0f);

        new Handler().postDelayed(() -> {
            routeContainer.animate()
                    .scaleX(1f)
                    .alpha(1f)
                    .setDuration(600)
                    .start();
        }, 200);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }
}