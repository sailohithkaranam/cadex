package com.example.cadex;

import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;

public class AssignedPatientsActivity extends AppCompatActivity {

    private RecyclerView rvAssignedPatients;
    private final ArrayList<AssignedPatientModel> assignedPatients = new ArrayList<>();
    private AssignedPatientsAdapter adapter;
    private String hospitalId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_assigned_patients);
        rvAssignedPatients = findViewById(R.id.rvAssignedPatients);
        rvAssignedPatients.setLayoutManager(new LinearLayoutManager(this));

        adapter = new AssignedPatientsAdapter(this, assignedPatients);
        rvAssignedPatients.setAdapter(adapter);

        loadManagerHospital();

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }

    private void loadManagerHospital() {

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            Toast.makeText(this, "Please login again", Toast.LENGTH_SHORT).show();
            return;
        }

        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();

        FirebaseFirestore.getInstance()
                .collection("users")
                .document(uid)
                .get()
                .addOnSuccessListener(document -> {
                    hospitalId = document.getString("hospitalId");

                    if (hospitalId == null || hospitalId.trim().isEmpty()) {
                        Toast.makeText(this,
                                "Hospital ID not configured",
                                Toast.LENGTH_LONG).show();
                        return;
                    }

                    loadAssignedPatients();
                })
                .addOnFailureListener(e -> Toast.makeText(this,
                        "Failed to load manager profile",
                        Toast.LENGTH_SHORT).show());
    }

    private void loadAssignedPatients() {

        DatabaseReference emergencyRef = FirebaseDatabase
                .getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference("EmergencyAlerts");

        emergencyRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {

                assignedPatients.clear();

                for (DataSnapshot alertSnap : snapshot.getChildren()) {

                    String assignedHospitalId = alertSnap.child("assignedHospitalId")
                            .getValue(String.class);

                    if (assignedHospitalId == null
                            || !assignedHospitalId.equals(hospitalId)) {
                        continue;
                    }

                    AssignedPatientModel patient = new AssignedPatientModel();

                    patient.sosId = alertSnap.getKey();
                    patient.patientId = alertSnap.child("patientId")
                            .getValue(String.class);

                    patient.assignedHospitalId = assignedHospitalId;
                    patient.assignedHospitalName = alertSnap
                            .child("assignedHospitalName")
                            .getValue(String.class);

                    patient.assignedDoctorId = alertSnap
                            .child("assignedDoctorId")
                            .getValue(String.class);

                    patient.assignedDoctorName = alertSnap
                            .child("assignedDoctorName")
                            .getValue(String.class);

                    patient.status = alertSnap.child("status")
                            .getValue(String.class);

                    String patientName = alertSnap.child("patientName")
                            .getValue(String.class);

                    patient.patientName = patientName != null
                            ? patientName
                            : "Unknown Patient";

                    assignedPatients.add(patient);
                }

                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(DatabaseError error) {
                Toast.makeText(
                        AssignedPatientsActivity.this,
                        "Failed to load assigned patients",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });
    }
}