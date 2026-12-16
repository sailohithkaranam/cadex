package com.example.cadex;

import android.os.Bundle;
import android.widget.TextView;

import android.content.Intent;
import android.net.Uri;
import android.widget.Button;
import com.google.firebase.firestore.FirebaseFirestore;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.*;
import android.graphics.Color;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class TrackingActivity extends AppCompatActivity {

    private DatabaseReference db;
    private String alertId;

    TextView txtStatus, txtHelperInfo;
    Button btnCallHelper;
    FirebaseFirestore firestore;
    String helperPhone = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tracking);

        txtStatus = findViewById(R.id.txtTrackingStatus);
        txtHelperInfo = findViewById(R.id.txtHelperInfo);
        btnCallHelper = findViewById(R.id.btnCallHelper);
        firestore = FirebaseFirestore.getInstance();

        btnCallHelper.setOnClickListener(v -> {
            if (helperPhone != null) {
                Intent intent = new Intent(Intent.ACTION_DIAL);
                intent.setData(Uri.parse("tel:" + helperPhone));
                startActivity(intent);
            }
        });

        alertId = getIntent().getStringExtra("alertId");

        db = FirebaseDatabase.getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference("EmergencyAlerts");

        if (alertId == null) return;

        db.child(alertId).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {

                Double patientLat = snapshot.child("lat").getValue(Double.class);
                Double patientLng = snapshot.child("lng").getValue(Double.class);

                Double helperLat = snapshot.child("helperLat").getValue(Double.class);
                Double helperLng = snapshot.child("helperLng").getValue(Double.class);

                String status = snapshot.child("status").getValue(String.class);

                String helperId = snapshot.child("acceptedBy").getValue(String.class);

                if (helperId != null) {
                    firestore.collection("users")
                            .document(helperId)
                            .get()
                            .addOnSuccessListener(doc -> {
                                String name = doc.getString("name");
                                String phone = doc.getString("phone");

                                if (name != null) {
                                    txtHelperInfo.setText("Helper: " + name);
                                }

                                if (phone != null) {
                                    helperPhone = phone;
                                    txtHelperInfo.append(" (" + phone + ")");
                                }
                            });
                }

                if (helperLat != null && helperLng != null && patientLat != null && patientLng != null) {
                    updateETA(patientLat, patientLng, helperLat, helperLng);
                }

                if (status != null) {
                    txtStatus.setText("Status: " + status);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                txtStatus.setText("Error loading tracking");
            }
        });
    }

    private void updateETA(Double pLat, Double pLng, Double hLat, Double hLng) {
        if (pLat == null || pLng == null || hLat == null || hLng == null) return;

        float[] results = new float[1];
        android.location.Location.distanceBetween(pLat, pLng, hLat, hLng, results);

        float distanceKm = results[0] / 1000f;
        float eta = (distanceKm / 40f) * 60f;

        txtStatus.setText(String.format("Helper arriving • %.2f km • ETA %.0f min", distanceKm, eta));
    }
}