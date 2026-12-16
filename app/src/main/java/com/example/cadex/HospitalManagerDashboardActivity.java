package com.example.cadex;

import android.os.Bundle;

import android.content.Intent;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.widget.Toast;
import android.util.Log;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.util.ArrayList;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

public class HospitalManagerDashboardActivity extends AppCompatActivity {

    private final ArrayList<String> hospitalDoctors = new ArrayList<>();
    private final ArrayList<String> hospitalDoctorIds = new ArrayList<>();
    private RecyclerView rvAssignedPatients;
    private final ArrayList<String> assignedPatients = new ArrayList<>();
    private final ArrayList<String> assignedPatientIds = new ArrayList<>();
    private AssignedPatientsPreviewAdapter previewAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_hospital_manager_dashboard);

        BottomNavigationView bottomNav = findViewById(R.id.bottomNavigation);

        if (bottomNav != null) {
            bottomNav.setSelectedItemId(R.id.nav_patients);

            bottomNav.setOnItemSelectedListener(item -> {

                if (item.getItemId() == R.id.nav_patients) {
                    return true;
                }

                if (item.getItemId() == R.id.nav_profile) {
                    startActivity(new Intent(
                            HospitalManagerDashboardActivity.this,
                            HospitalManagerProfileActivity.class
                    ));
                    overridePendingTransition(0, 0);
                    return true;
                }

                return false;
            });
        }

        rvAssignedPatients = findViewById(R.id.rvAssignedPatients);
        if (rvAssignedPatients != null) {
            rvAssignedPatients.setLayoutManager(new LinearLayoutManager(this));
            previewAdapter = new AssignedPatientsPreviewAdapter();
            rvAssignedPatients.setAdapter(previewAdapter);
        }

        String managerUid = FirebaseAuth.getInstance().getCurrentUser() != null
                ? FirebaseAuth.getInstance().getCurrentUser().getUid()
                : null;

        if (managerUid == null) {
            Toast.makeText(this, "Please login again", Toast.LENGTH_SHORT).show();
            return;
        }

        FirebaseFirestore.getInstance()
                .collection("users")
                .document(managerUid)
                .get()
                .addOnSuccessListener(document -> {
                    String hospitalId = document.getString("hospitalId");

                    if (hospitalId == null || hospitalId.trim().isEmpty()) {
                        Toast.makeText(
                                HospitalManagerDashboardActivity.this,
                                "Hospital ID not configured for this manager",
                                Toast.LENGTH_LONG
                        ).show();
                        return;
                    }

                    Log.d("HospitalManager", "Hospital ID: " + hospitalId);
                    loadDoctorsForHospital(hospitalId);
                    loadAssignedPatients(hospitalId);
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(
                            HospitalManagerDashboardActivity.this,
                            "Failed to load manager profile",
                            Toast.LENGTH_SHORT
                    ).show();
                });

        Toast.makeText(
                this,
                "Hospital Manager Dashboard Ready For Patient Assignment",
                Toast.LENGTH_SHORT
        ).show();

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }
    private void loadDoctorsForHospital(String hospitalId) {

        DatabaseReference doctorsRef = FirebaseDatabase
                .getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference("doctors");

        doctorsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                hospitalDoctors.clear();
                hospitalDoctorIds.clear();

                for (DataSnapshot doctorSnap : snapshot.getChildren()) {

                    String doctorHospitalId = doctorSnap.child("hospitalId")
                            .getValue(String.class);

                    String doctorName = doctorSnap.child("name")
                            .getValue(String.class);
                    String doctorUid = doctorSnap.getKey();

                    if (hospitalId.equals(doctorHospitalId)
                            && doctorName != null
                            && !doctorName.trim().isEmpty()) {

                        hospitalDoctors.add(doctorName);
                        hospitalDoctorIds.add(doctorUid);
                    }
                }

                Log.d("HospitalManager",
                        "Doctors loaded: " + hospitalDoctors.size());
            }

            @Override
            public void onCancelled(DatabaseError error) {
                Toast.makeText(
                        HospitalManagerDashboardActivity.this,
                        "Failed to load doctors",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });
    }
    private void loadAssignedPatients(String hospitalId) {

        DatabaseReference alertsRef = FirebaseDatabase
                .getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference("EmergencyAlerts");

        alertsRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {

                assignedPatients.clear();
                assignedPatientIds.clear();

                int count = 0;

                for (DataSnapshot alertSnap : snapshot.getChildren()) {

                    String assignedHospitalId = alertSnap
                            .child("assignedHospitalId")
                            .getValue(String.class);

                    String status = alertSnap
                            .child("status")
                            .getValue(String.class);

                    if (hospitalId.equals(assignedHospitalId)
                            && ("assigned_to_hospital".equalsIgnoreCase(status)
                            || "doctor_assigned".equalsIgnoreCase(status))) {

                        String patientId = alertSnap
                                .child("patientId")
                                .getValue(String.class);

                        assignedPatientIds.add(patientId);
                        assignedPatients.add("Loading...");

                        if (patientId != null && !patientId.trim().isEmpty()) {
                            final int index = assignedPatients.size() - 1;

                            FirebaseFirestore.getInstance()
                                    .collection("users")
                                    .document(patientId)
                                    .get()
                                    .addOnSuccessListener(document -> {
                                        String patientName = document.getString("name");

                                        if (patientName == null || patientName.trim().isEmpty()) {
                                            patientName = patientId;
                                        }

                                        assignedPatients.set(index, patientName);

                                        if (previewAdapter != null) {
                                            previewAdapter.notifyDataSetChanged();
                                        }
                                    });
                        }

                        count++;
                    }
                }

                Log.d("HospitalManager",
                        "Assigned patients found: " + count);

                if (previewAdapter != null) {
                    previewAdapter.notifyDataSetChanged();
                }

                if (count == 0) {
                    Toast.makeText(
                            HospitalManagerDashboardActivity.this,
                            "No patients assigned to this hospital",
                            Toast.LENGTH_SHORT
                    ).show();
                }
            }

            @Override
            public void onCancelled(DatabaseError error) {
                Toast.makeText(
                        HospitalManagerDashboardActivity.this,
                        "Failed to load assigned patients",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });
    }

    private class AssignedPatientsPreviewAdapter
            extends RecyclerView.Adapter<AssignedPatientsPreviewAdapter.VH> {

        class VH extends RecyclerView.ViewHolder {
            TextView textView;

            VH(View itemView) {
                super(itemView);
                textView = (TextView) itemView;
            }
        }

        @Override
        public VH onCreateViewHolder(ViewGroup parent, int viewType) {
            TextView tv = new TextView(parent.getContext());
            tv.setPadding(32, 32, 32, 32);
            tv.setTextSize(16);
            return new VH(tv);
        }

        @Override
        public void onBindViewHolder(VH holder, int position) {
            holder.textView.setText(assignedPatients.get(position));

            holder.itemView.setOnClickListener(v -> {
                String patientId = assignedPatientIds.get(position);

                FirebaseFirestore.getInstance()
                        .collection("users")
                        .document(patientId)
                        .get()
                        .addOnSuccessListener(document -> {

                            String name = document.getString("name");
                            String age = document.getString("dob");
                            String gender = document.getString("gender");
                            String cadexId = document.getString("cadexId");

                            String profile =
                                    "Name: " + (name == null ? "N/A" : name) + "\n" +
                                    "Age: " + (age == null ? "N/A" : age) + "\n" +
                                    "Gender: " + (gender == null ? "N/A" : gender) + "\n" +
                                    "Cadex ID: " + (cadexId == null ? "N/A" : cadexId);

                            new androidx.appcompat.app.AlertDialog.Builder(HospitalManagerDashboardActivity.this)
                                    .setTitle("Patient Profile")
                                    .setMessage(profile + "\n\nAssign this patient to a doctor.")
                                    .setPositiveButton("Assign Doctor", (dialog, which) -> {

                                        if (hospitalDoctors.isEmpty()) {
                                            Toast.makeText(
                                                    HospitalManagerDashboardActivity.this,
                                                    "No doctors available for this hospital",
                                                    Toast.LENGTH_SHORT
                                            ).show();
                                            return;
                                        }

                                        String[] doctorsArray = hospitalDoctors.toArray(new String[0]);

                                        new androidx.appcompat.app.AlertDialog.Builder(HospitalManagerDashboardActivity.this)
                                                .setTitle("Select Doctor")
                                                .setItems(doctorsArray, (d, index) -> {

                                                    String selectedDoctor = doctorsArray[index];
                                                    String selectedDoctorId = hospitalDoctorIds.get(index);

                                                    FirebaseDatabase
                                                            .getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/")
                                                            .getReference("doctorPatients")
                                                            .child(selectedDoctorId)
                                                            .child(patientId)
                                                            .child("id")
                                                            .setValue(patientId);

                                                    FirebaseDatabase
                                                            .getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/")
                                                            .getReference("doctorPatients")
                                                            .child(selectedDoctorId)
                                                            .child(patientId)
                                                            .child("name")
                                                            .setValue(name);

                                                    FirebaseDatabase
                                                            .getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/")
                                                            .getReference("EmergencyAlerts")
                                                            .addListenerForSingleValueEvent(new ValueEventListener() {
                                                                @Override
                                                                public void onDataChange(DataSnapshot snapshot) {
                                                                    for (DataSnapshot alertSnap : snapshot.getChildren()) {
                                                                        String pid = alertSnap.child("patientId").getValue(String.class);

                                                                        if (patientId.equals(pid)) {
                                                                            alertSnap.getRef().child("assignedDoctorId")
                                                                                    .setValue(selectedDoctorId);

                                                                            alertSnap.getRef().child("assignedDoctorName")
                                                                                    .setValue(selectedDoctor);

                                                                            alertSnap.getRef().child("status")
                                                                                    .setValue("doctor_assigned");
                                                                            break;
                                                                        }
                                                                    }
                                                                }

                                                                @Override
                                                                public void onCancelled(DatabaseError error) {
                                                                }
                                                            });

                                                    Toast.makeText(
                                                            HospitalManagerDashboardActivity.this,
                                                            "Patient assigned to " + selectedDoctor,
                                                            Toast.LENGTH_SHORT
                                                    ).show();
                                                })
                                                .show();
                                    })
                                    .setNegativeButton("Close", null)
                                    .show();
                        });
            });
        }

        @Override
        public int getItemCount() {
            return assignedPatients.size();
        }
    }
}