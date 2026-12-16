package com.example.cadex;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;
import java.util.Map;

public class DoctorProfileActivity extends AppCompatActivity {

    TextView doctorNameText, specializationText, hospitalText;
    Button addDoctorBtn, removeDoctorBtn;

    FirebaseAuth auth;
    DatabaseReference myDoctorsRef;
    DatabaseReference doctorPatientsRef;

    String selectedDoctor;
    String selectedDoctorId;
    String selectedHospital;
    String selectedHospitalId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_doctor_profile);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        doctorNameText = findViewById(R.id.doctorNameText);
        specializationText = findViewById(R.id.specializationText);
        hospitalText = findViewById(R.id.hospitalText);
        addDoctorBtn = findViewById(R.id.addDoctorBtn);
        removeDoctorBtn = findViewById(R.id.removeDoctorBtn);

        auth = FirebaseAuth.getInstance();

        selectedDoctor = getIntent().getStringExtra("selectedDoctor");
        selectedDoctorId = getIntent().getStringExtra("selectedDoctorId");
        selectedHospital = getIntent().getStringExtra("selectedHospital");
        selectedHospitalId = getIntent().getStringExtra("selectedHospitalId");
        if (selectedDoctor == null || selectedDoctor.trim().isEmpty()) {
            selectedDoctor = "Doctor Profile";
        }

        populateDoctorData(selectedDoctor);
        addDoctorBtn.setText("Checking...");
        addDoctorBtn.setEnabled(false);
        removeDoctorBtn.setEnabled(false);
        checkIfDoctorAlreadyAdded();

        addDoctorBtn.setOnClickListener(v -> addDoctorToMyList());

        removeDoctorBtn.setOnClickListener(v -> removeDoctorFromMyList());
    }

    private void populateDoctorData(String rawDoctor) {
        String clean = rawDoctor.replace("👨‍⚕️", "").trim();

        String[] lines = clean.split("\\n");
        String firstLine = lines[0].trim();

        String name = firstLine;
        String specialization = "General Medicine";
        String hospital = "";
        if (selectedHospital != null) {
            String tempHospital = selectedHospital.replace("🏥", "").trim();
            if (!tempHospital.isEmpty()
                    && !tempHospital.equalsIgnoreCase("Cadex Partner Hospital")
                    && !tempHospital.equalsIgnoreCase("Loading...")) {
                hospital = tempHospital;
            }
        }

        if (firstLine.contains(" - ")) {
            String[] parts = firstLine.split(" - ", 2);
            name = parts[0].trim();
            specialization = parts[1].trim();
        }

        if (lines.length > 1) {
            String secondLine = lines[1].trim();
            if (secondLine.contains("•")) {
                String[] parts = secondLine.split("•", 2);
                specialization = parts[0].trim();
                hospital = parts[1].trim();
            } else if (!secondLine.isEmpty()) {
                specialization = secondLine;
            }
        }

        doctorNameText.setText(name);
        specializationText.setText(specialization);
        hospitalText.setText(hospital.isEmpty() ? "Loading..." : hospital);

        if (hospital.isEmpty()) {
            fetchDoctorHospitalFromDatabase(name);
        }
    }

    private void fetchDoctorHospitalFromDatabase(String doctorName) {
        FirebaseDatabase db = FirebaseDatabase.getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/");
        db.getReference("doctors").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                if (selectedDoctorId != null && !selectedDoctorId.trim().isEmpty()) {
                    DataSnapshot directSnap = snapshot.child(selectedDoctorId);
                    if (directSnap.exists()) {
                        String directHospital = directSnap.child("hospital").getValue(String.class);
                        if (directHospital != null && !directHospital.trim().isEmpty()) {
                            hospitalText.setText(directHospital.trim());
                            return;
                        }
                        String directHospitalId = directSnap.child("hospitalId").getValue(String.class);
                        if (directHospitalId != null && !directHospitalId.trim().isEmpty()) {
                            db.getReference("hospitals").child(directHospitalId).child("name")
                                    .addListenerForSingleValueEvent(new ValueEventListener() {
                                        @Override
                                        public void onDataChange(DataSnapshot hospitalSnap) {
                                            String realName = hospitalSnap.getValue(String.class);
                                            hospitalText.setText(realName != null && !realName.trim().isEmpty() ? realName.trim() : "Cadex Partner Hospital");
                                        }

                                        @Override
                                        public void onCancelled(DatabaseError error) {
                                            hospitalText.setText("Cadex Partner Hospital");
                                        }
                                    });
                            return;
                        }
                    }
                }
                for (DataSnapshot child : snapshot.getChildren()) {
                    String name = child.child("name").getValue(String.class);
                    if (name != null && name.trim().equalsIgnoreCase(doctorName.trim())) {
                        String hospital = child.child("hospital").getValue(String.class);
                        if (hospital != null && !hospital.trim().isEmpty()) {
                            hospitalText.setText(hospital.trim());
                            return;
                        }

                        String hospitalId = child.child("hospitalId").getValue(String.class);
                        if (hospitalId != null && !hospitalId.trim().isEmpty()) {
                            db.getReference("hospitals").child(hospitalId).child("name")
                              .addListenerForSingleValueEvent(new ValueEventListener() {
                                  @Override
                                  public void onDataChange(DataSnapshot hospitalSnap) {
                                      String realName = hospitalSnap.getValue(String.class);
                                      hospitalText.setText(realName != null && !realName.trim().isEmpty() ? realName.trim() : "Cadex Partner Hospital");
                                  }

                                  @Override
                                  public void onCancelled(DatabaseError error) {
                                      hospitalText.setText("Cadex Partner Hospital");
                                  }
                              });
                            return;
                        }
                    }
                }
                hospitalText.setText("Cadex Partner Hospital");
            }

            @Override
            public void onCancelled(DatabaseError error) {
                hospitalText.setText("Cadex Partner Hospital");
            }
        });
    }

    private String getDoctorKey() {
        return doctorNameText.getText().toString()
                .trim()
                .toLowerCase()
                .replace("dr ", "")
                .replace("dr.", "")
                .replace("dr", "")
                .replace(".", "")
                .replace("-", "")
                .replace(" ", "_");
    }

    private String getLegacyDoctorKey() {
        return doctorNameText.getText().toString()
                .trim()
                .replace(".", "")
                .replace("-", "")
                .replace(" ", "_");
    }

    private void setAddedState() {
        addDoctorBtn.setText("Added ✓");
        addDoctorBtn.setEnabled(false);
        removeDoctorBtn.setEnabled(true);
    }

    private void setNotAddedState() {
        addDoctorBtn.setText("Add Doctor");
        addDoctorBtn.setEnabled(true);
        removeDoctorBtn.setEnabled(false);
    }

    private void checkIfDoctorAlreadyAdded() {
        if (auth.getCurrentUser() == null) {
            return;
        }

        String patientUid = auth.getCurrentUser().getUid();
        String doctorKey = getDoctorKey();

        FirebaseDatabase db = FirebaseDatabase.getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/");
        DatabaseReference checkRef = db.getReference("myDoctors").child(patientUid).child(doctorKey);

        checkRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    setAddedState();
                } else {
                    DatabaseReference legacyRef = db.getReference("myDoctors").child(patientUid).child(getLegacyDoctorKey());
                    legacyRef.addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override
                        public void onDataChange(DataSnapshot legacySnap) {
                            if (legacySnap.exists()) {
                                setAddedState();
                            } else {
                                setNotAddedState();
                            }
                        }

                        @Override
                        public void onCancelled(DatabaseError error) {
                            setNotAddedState();
                        }
                    });
                }
            }

            @Override
            public void onCancelled(DatabaseError error) {
                setNotAddedState();
            }
        });
    }

    private void addDoctorToMyList() {
        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            return;
        }

        String patientUid = auth.getCurrentUser().getUid();
        String doctorKey = getDoctorKey();

        FirebaseDatabase db = FirebaseDatabase.getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/");
        myDoctorsRef = db.getReference("myDoctors").child(patientUid).child(doctorKey);
        doctorPatientsRef = db.getReference("doctorPatients").child(doctorKey).child(patientUid);

        Map<String, Object> doctorData = new HashMap<>();
        doctorData.put("name", doctorNameText.getText().toString().trim());
        doctorData.put("specialization", specializationText.getText().toString().trim());
        String finalHospital = hospitalText.getText().toString().trim();
        if (finalHospital.equalsIgnoreCase("Loading...")) {
            finalHospital = "Cadex Partner Hospital";
        }
        doctorData.put("hospital", finalHospital);

        myDoctorsRef.setValue(doctorData).addOnSuccessListener(unused -> {
            Map<String, Object> patientData = new HashMap<>();
            patientData.put("uid", patientUid);
            patientData.put("linkedAt", System.currentTimeMillis());

            doctorPatientsRef.setValue(patientData).addOnFailureListener(err ->
                    Toast.makeText(this, "Linked partially", Toast.LENGTH_SHORT).show());
            Toast.makeText(this, "Doctor added successfully", Toast.LENGTH_SHORT).show();
            setAddedState();
        }).addOnFailureListener(e ->
                Toast.makeText(this, "Failed to add doctor", Toast.LENGTH_SHORT).show());
    }

    private void removeDoctorFromMyList() {
        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "Removing not possible", Toast.LENGTH_SHORT).show();
            return;
        }

        String patientUid = auth.getCurrentUser().getUid();
        String doctorKey = getDoctorKey();

        FirebaseDatabase db = FirebaseDatabase.getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/");

        db.getReference("myDoctors")
                .child(patientUid)
                .child(doctorKey)
                .removeValue()
                .addOnSuccessListener(unused -> {
                    db.getReference("myDoctors")
                            .child(patientUid)
                            .child(getLegacyDoctorKey())
                            .removeValue();

                    db.getReference("doctorPatients")
                            .child(doctorKey)
                            .child(patientUid)
                            .removeValue();

                    db.getReference("doctorPatients")
                            .child(getLegacyDoctorKey())
                            .child(patientUid)
                            .removeValue();

                    Toast.makeText(this, "Doctor removed", Toast.LENGTH_SHORT).show();
                    setNotAddedState();
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Removing not possible", Toast.LENGTH_SHORT).show());
    }
}