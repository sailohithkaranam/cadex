package com.example.cadex;

import android.os.Bundle;
import android.widget.Toast;
import android.content.Intent;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;

public class AssignHospitalActivity extends AppCompatActivity {

    private RecyclerView rvHospitals;
    private final ArrayList<String> hospitalNames = new ArrayList<>();
    private final ArrayList<String> hospitalIds = new ArrayList<>();
    private final ArrayList<String> hospitalAddresses = new ArrayList<>();
    private String sosId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_assign_hospital);
        sosId = getIntent().getStringExtra("sosId");
        rvHospitals = findViewById(R.id.rvHospitals);
        rvHospitals.setLayoutManager(new LinearLayoutManager(this));

        loadHospitals();
    }

    private void loadHospitals() {

        DatabaseReference hospitalsRef = FirebaseDatabase
                .getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference("hospitals");

        hospitalsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {

                hospitalNames.clear();
                hospitalIds.clear();
                hospitalAddresses.clear();

                for (DataSnapshot hospitalSnap : snapshot.getChildren()) {

                    String hospitalId = hospitalSnap.getKey();
                    String hospitalName = hospitalSnap.child("name")
                            .getValue(String.class);
                    String address = hospitalSnap.child("address")
                            .getValue(String.class);
                    String city = hospitalSnap.child("city")
                            .getValue(String.class);

                    if (address == null) address = "";
                    if (city == null) city = "";

                    if (hospitalId != null && hospitalName != null) {
                        hospitalIds.add(hospitalId);
                        hospitalNames.add(hospitalName);
                        hospitalAddresses.add(address + ", " + city);
                    }
                }

                Toast.makeText(
                        AssignHospitalActivity.this,
                        hospitalNames.size() + " hospitals loaded",
                        Toast.LENGTH_SHORT
                ).show();

                HospitalAdapter adapter = new HospitalAdapter(
                        AssignHospitalActivity.this,
                        hospitalIds,
                        hospitalNames,
                        hospitalAddresses,
                        (hospitalId, hospitalName) -> {

                            if (sosId == null || sosId.trim().isEmpty()) {
                                Toast.makeText(
                                        AssignHospitalActivity.this,
                                        "Invalid SOS record",
                                        Toast.LENGTH_SHORT
                                ).show();
                                return;
                            }

                            DatabaseReference emergencyRef = FirebaseDatabase
                                    .getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/")
                                    .getReference("EmergencyAlerts")
                                    .child(sosId);

                            java.util.HashMap<String, Object> updates = new java.util.HashMap<>();
                            updates.put("assignedHospitalId", hospitalId);
                            updates.put("assignedHospitalName", hospitalName);
                            updates.put("status", "assigned_to_hospital");

                            emergencyRef.updateChildren(updates)
                                    .addOnSuccessListener(unused -> {

                                        Toast.makeText(
                                                AssignHospitalActivity.this,
                                                "Assigned to " + hospitalName,
                                                Toast.LENGTH_SHORT
                                        ).show();

                                        finish();
                                    })
                                    .addOnFailureListener(e -> Toast.makeText(
                                            AssignHospitalActivity.this,
                                            "Failed to assign hospital",
                                            Toast.LENGTH_SHORT
                                    ).show());
                        }
                );

                rvHospitals.setAdapter(adapter);
            }

            @Override
            public void onCancelled(DatabaseError error) {
                Toast.makeText(
                        AssignHospitalActivity.this,
                        "Failed to load hospitals",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });
    }
}