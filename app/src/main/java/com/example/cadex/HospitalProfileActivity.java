package com.example.cadex;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import android.content.Intent;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;

public class HospitalProfileActivity extends AppCompatActivity {

    TextView hospitalNameText, hospitalInfoText;
    ListView doctorsListView;

    ArrayList<String> doctorsList = new ArrayList<>();
    ArrayAdapter<String> adapter;
    DatabaseReference doctorsRef;

    String selectedHospital;
    String selectedHospitalId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_hospital_profile);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        hospitalNameText = findViewById(R.id.hospitalNameText);
        hospitalInfoText = findViewById(R.id.hospitalInfoText);
        doctorsListView = findViewById(R.id.doctorsListView);

        selectedHospital = getIntent().getStringExtra("selectedHospital");
        selectedHospitalId = getIntent().getStringExtra("selectedHospitalId");
        if (selectedHospital == null || selectedHospital.trim().isEmpty()) {
            selectedHospital = "Cadex Hospital";
        }

        setupHospital();
        doctorsRef = FirebaseDatabase.getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference("doctors");
        loadDoctorsFromDatabase();

        doctorsListView.setOnItemClickListener((parent, view, position, id) -> {
            String doctor = String.valueOf(parent.getItemAtPosition(position));
            if (doctor.equalsIgnoreCase("No doctors found for this hospital")) {
                return;
            }
            Intent intent = new Intent(HospitalProfileActivity.this, DoctorProfileActivity.class);
            intent.putExtra("selectedDoctor", doctor);
            intent.putExtra("selectedHospital", selectedHospital);
            intent.putExtra("selectedHospitalId", selectedHospitalId);
            startActivity(intent);
        });
    }

    private void setupHospital() {
        String cleanHospital = selectedHospital.replace("🏥", "").trim();
        hospitalNameText.setText(cleanHospital);
        hospitalInfoText.setText("Multi-speciality hospital • Verified partner • Open today");
    }

    private void loadDoctorsFromDatabase() {
        doctorsList.clear();

        String cleanHospital = selectedHospital.replace("🏥", "").trim().toLowerCase();
        if (selectedHospitalId == null) selectedHospitalId = "";

        doctorsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                doctorsList.clear();

                for (DataSnapshot child : snapshot.getChildren()) {
                    String name = child.child("name").getValue(String.class);
                    String doctorId = child.getKey();
                    String specialization = child.child("specialization").getValue(String.class);
                    String hospital = child.child("hospital").getValue(String.class);
                    String hospitalId = child.child("hospitalId").getValue(String.class);

                    if (name == null) continue;
                    if (specialization == null) specialization = "General Medicine";
                    if (hospital == null) hospital = "";
                    if (hospitalId == null) hospitalId = "";

                    boolean matchByName = hospital.toLowerCase().trim().equals(cleanHospital);
                    boolean matchById = !selectedHospitalId.isEmpty()
                            && hospitalId.equalsIgnoreCase(selectedHospitalId);

                    if (matchByName || matchById) {
                        doctorsList.add("👨‍⚕️ " + name + " - " + specialization);
                    }
                }

                if (doctorsList.isEmpty()) {
                    doctorsList.add("No doctors found for this hospital");
                }

                adapter = new ArrayAdapter<>(HospitalProfileActivity.this,
                        android.R.layout.simple_list_item_1, doctorsList);
                doctorsListView.setAdapter(adapter);
            }

            @Override
            public void onCancelled(DatabaseError error) {
                Toast.makeText(HospitalProfileActivity.this,
                        "Failed to load doctors", Toast.LENGTH_SHORT).show();
            }
        });
    }
}