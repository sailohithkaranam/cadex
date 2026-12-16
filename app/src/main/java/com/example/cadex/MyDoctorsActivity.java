package com.example.cadex;

import android.os.Bundle;
import androidx.appcompat.app.AlertDialog;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import android.content.Intent;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.database.ChildEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.HashSet;

public class MyDoctorsActivity extends AppCompatActivity {

    ListView listView;
    TextView emptyText;
    EditText searchBar;
    ArrayList<String> doctorsList = new ArrayList<>();
    ArrayAdapter<String> adapter;
    HashMap<String, String> doctorKeyMap = new HashMap<>();

    FirebaseAuth auth;
    DatabaseReference myDoctorsRef;

    HashSet<String> existingDoctorKeys = new HashSet<>();
    boolean initialLoadCaptured = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_my_doctors);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        listView = findViewById(R.id.listView);
        emptyText = findViewById(R.id.emptyText);
        searchBar = findViewById(R.id.searchBar);

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, doctorsList);
        listView.setAdapter(adapter);

        auth = FirebaseAuth.getInstance();

        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "Login required", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        String uid = auth.getCurrentUser().getUid();

        myDoctorsRef = FirebaseDatabase
                .getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference("myDoctors")
                .child(uid);

        myDoctorsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                existingDoctorKeys.clear();
                for (DataSnapshot child : snapshot.getChildren()) {
                    if (child.getKey() != null) {
                        existingDoctorKeys.add(child.getKey());
                    }
                }
                initialLoadCaptured = true;
            }

            @Override
            public void onCancelled(DatabaseError error) { }
        });

        myDoctorsRef.addChildEventListener(new ChildEventListener() {
            @Override
            public void onChildAdded(DataSnapshot snapshot, String previousChildName) {
                if (!initialLoadCaptured) return;

                String doctorId = snapshot.getKey();
                if (doctorId == null) return;

                // If this doctor already existed before screen opened, skip logging
                if (existingDoctorKeys.contains(doctorId)) return;

                existingDoctorKeys.add(doctorId);

                String patientId = auth.getCurrentUser().getUid();
                String doctorName = snapshot.child("name").getValue(String.class);
                if (doctorName == null) doctorName = "Doctor";

                long currentTime = System.currentTimeMillis();

                DatabaseReference historyRef = FirebaseDatabase
                        .getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/")
                        .getReference("historyLogs")
                        .child(patientId)
                        .push();

                historyRef.child("action").setValue("Patient added this doctor");
                historyRef.child("actor").setValue("patient");
                historyRef.child("doctorId").setValue(doctorId);
                historyRef.child("doctorName").setValue(doctorName);
                historyRef.child("timestamp").setValue(currentTime);
            }

            @Override public void onChildChanged(DataSnapshot snapshot, String previousChildName) { }
            @Override public void onChildRemoved(DataSnapshot snapshot) { }
            @Override public void onChildMoved(DataSnapshot snapshot, String previousChildName) { }
            @Override public void onCancelled(DatabaseError error) { }
        });

        loadDoctors();

        listView.setOnItemClickListener((parent, view, position, id) -> {
            String selectedDoctor = String.valueOf(parent.getItemAtPosition(position));
            String selectedHospital = extractHospitalFromDisplay(selectedDoctor);
            Intent intent = new Intent(MyDoctorsActivity.this, DoctorProfileActivity.class);
            intent.putExtra("selectedDoctor", selectedDoctor);
            intent.putExtra("selectedHospital", selectedHospital);
            startActivity(intent);
        });

        listView.setOnItemLongClickListener((parent, view, position, id) -> {
            String selectedDoctor = String.valueOf(parent.getItemAtPosition(position));
            showRemoveDoctorDialog(selectedDoctor);
            return true;
        });

        searchBar.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (adapter != null) {
                    adapter.getFilter().filter(s);
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private String extractHospitalFromDisplay(String selectedDoctor) {
        if (selectedDoctor == null) return "";
        String[] lines = selectedDoctor.split("\\n");
        if (lines.length > 1) {
            String secondLine = lines[1].trim();
            if (secondLine.contains("•")) {
                String[] parts = secondLine.split("•", 2);
                return parts[1].trim();
            }
        }
        return "";
    }

    private void showRemoveDoctorDialog(String selectedDoctor) {
        new AlertDialog.Builder(this)
                .setTitle("Remove Doctor")
                .setMessage("Remove " + selectedDoctor + " from My Doctors?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Remove", (dialog, which) -> removeDoctor(selectedDoctor))
                .show();
    }

    private void removeDoctor(String selectedDoctor) {
        if (auth.getCurrentUser() == null) {
            return;
        }

        String patientUid = auth.getCurrentUser().getUid();
        String doctorKey = doctorKeyMap.containsKey(selectedDoctor)
                ? doctorKeyMap.get(selectedDoctor)
                : selectedDoctor.replace("👨‍⚕️", "").trim().replace(" ", "_");

        FirebaseDatabase db = FirebaseDatabase.getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/");

        db.getReference("myDoctors")
                .child(patientUid)
                .child(doctorKey)
                .removeValue();

        db.getReference("doctorPatients")
                .child(doctorKey)
                .child(patientUid)
                .removeValue();

        Toast.makeText(this, "Doctor removed", Toast.LENGTH_SHORT).show();
    }

    private void loadDoctors() {
        myDoctorsRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                doctorsList.clear();
                doctorKeyMap.clear();

                for (DataSnapshot child : snapshot.getChildren()) {
                    String doctorKey = child.getKey();

                    if (child.hasChild("name")) {
                        String name = String.valueOf(child.child("name").getValue());
                        String specialization = child.hasChild("specialization")
                                ? String.valueOf(child.child("specialization").getValue())
                                : "Specialist";
                        String hospital = child.hasChild("hospital")
                                ? String.valueOf(child.child("hospital").getValue())
                                : "Hospital";

                        String display = "👨‍⚕️ " + name + "\n" + specialization + " • " + hospital;
                        doctorsList.add(display);
                        doctorKeyMap.put(display, doctorKey);
                    } else {
                        String doctor = child.getValue(String.class);
                        if (doctor != null) {
                            String cleanDoctor = doctor.replace("👨‍⚕️", "").trim();
                            String display = "👨‍⚕️ " + cleanDoctor + "\nGeneral Medicine • Cadex Partner Hospital";
                            doctorsList.add(display);
                            doctorKeyMap.put(display, doctorKey);
                        }
                    }
                }

                Collections.sort(doctorsList, String.CASE_INSENSITIVE_ORDER);

                adapter.notifyDataSetChanged();

                if (searchBar != null && searchBar.getText() != null) {
                    adapter.getFilter().filter(searchBar.getText().toString());
                }

                if (doctorsList.isEmpty()) {
                    emptyText.setVisibility(TextView.VISIBLE);
                } else {
                    emptyText.setVisibility(TextView.GONE);
                }
            }

            @Override
            public void onCancelled(DatabaseError error) {
                Toast.makeText(MyDoctorsActivity.this, "Failed to load doctors", Toast.LENGTH_SHORT).show();
            }
        });
    }
}