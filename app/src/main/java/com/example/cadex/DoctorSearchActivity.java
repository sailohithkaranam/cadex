package com.example.cadex;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashSet;
import java.util.Set;

public class DoctorSearchActivity extends AppCompatActivity {

    EditText etSearch;
    LinearLayout resultsContainer;

    FirebaseFirestore firestore;
    DatabaseReference doctorPatientsRef;
    String doctorId;

    Set<String> displayedPatients = new HashSet<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_doctor_search);

        etSearch = findViewById(R.id.etSearch);
        resultsContainer = findViewById(R.id.resultsContainer);

        firestore = FirebaseFirestore.getInstance();

        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();

        FirebaseFirestore.getInstance()
                .collection("users")
                .document(uid)
                .get()
                .addOnSuccessListener(document -> {
                    doctorId = document.getString("mappedDoctorId");

                    if (doctorId == null || doctorId.trim().isEmpty()) {
                        Toast.makeText(this,
                                "Doctor profile not claimed",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    doctorPatientsRef = FirebaseDatabase
                            .getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/")
                            .getReference("doctorPatients")
                            .child(doctorId);
                });

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchPatients(s.toString().trim());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void searchPatients(String query) {
        resultsContainer.removeAllViews();
        displayedPatients.clear();
        if (doctorPatientsRef == null) return;

        if (query.isEmpty()) return;

        firestore.collection("users")
                .get()
                .addOnSuccessListener(snapshot -> {
                    for (QueryDocumentSnapshot doc : snapshot) {

                        String uid = doc.getId();
                        String name = doc.getString("name");
                        String cadexId = doc.getString("cadexId");
                        String role = doc.getString("role");

                        // Only allow patients
                        if (role == null || !role.equalsIgnoreCase("Patient")) continue;

                        if (name == null) continue;

                        boolean matchName = name.toLowerCase().contains(query.toLowerCase());
                        boolean matchUid = uid.contains(query);
                        boolean matchCadex = cadexId != null && cadexId.toLowerCase().contains(query.toLowerCase());

                        if (matchName || matchUid || matchCadex) {
                            doctorPatientsRef.child(uid).get().addOnSuccessListener(snapshot2 -> {
                                boolean alreadyAdded = snapshot2.exists();

                                // Prevent duplicates
                                if (!displayedPatients.contains(uid)) {
                                    displayedPatients.add(uid);
                                    addResultCard(uid, name, alreadyAdded);
                                }
                            });
                        }
                    }
                });
    }

    private void addResultCard(String patientId, String name, boolean alreadyAdded) {

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(20,20,20,20);
        card.setBackgroundResource(R.drawable.edittext_bg);

        TextView tvName = new TextView(this);
        tvName.setText("👤 " + name);
        tvName.setTextSize(16);

        TextView btnAdd = new TextView(this);

        if (alreadyAdded) {
            btnAdd.setText("✔ Already Added");
            btnAdd.setTextColor(0xFF9CA3AF);
        } else {
            btnAdd.setText("➕ Add Patient");
            btnAdd.setTextColor(0xFF2563EB);
        }

        btnAdd.setPadding(0,10,0,0);

        TextView btnView = new TextView(this);
        btnView.setText("View Profile");
        btnView.setTextColor(0xFF10B981);
        btnView.setPadding(0,10,0,0);

        if (!alreadyAdded) {
            btnAdd.setOnClickListener(v -> {

                long currentTime = System.currentTimeMillis();

                // 1. Add to doctorPatients (with timestamp)
                doctorPatientsRef.child(patientId).child("name").setValue(name);
                doctorPatientsRef.child(patientId).child("timestamp").setValue(currentTime);

                // 2. Add to myDoctors (reverse mapping)
                DatabaseReference myDoctorsRef = FirebaseDatabase
                        .getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/")
                        .getReference("myDoctors")
                        .child(patientId)
                        .child(doctorId);

                // Store doctor name (fallback if displayName is null)
                String doctorName = FirebaseAuth.getInstance().getCurrentUser().getDisplayName();
                if (doctorName == null) doctorName = "Doctor";

                myDoctorsRef.child("name").setValue(doctorName);

                // 3. Write history log (Doctor action)
                DatabaseReference historyRef = FirebaseDatabase
                        .getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/")
                        .getReference("historyLogs")
                        .child(patientId)
                        .push();

                historyRef.child("action").setValue("Doctor added this patient");
                historyRef.child("actor").setValue("doctor");
                historyRef.child("doctorId").setValue(doctorId);
                historyRef.child("doctorName").setValue(doctorName);
                historyRef.child("timestamp").setValue(currentTime);

                // Update UI instantly
                btnAdd.setText("✔ Already Added");
                btnAdd.setTextColor(0xFF9CA3AF);
                btnAdd.setOnClickListener(null);

                Toast.makeText(this, "Patient added", Toast.LENGTH_SHORT).show();
            });
        }

        btnView.setOnClickListener(v -> {
            Intent intent = new Intent(this, PatientProfileForDoctorActivity.class);
            intent.putExtra("patientId", patientId);
            intent.putExtra("patientName", name);
            startActivity(intent);
        });

        card.addView(tvName);
        card.addView(btnAdd);
        card.addView(btnView);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(0, 0, 0, 20);

        resultsContainer.addView(card, params);
    }
}