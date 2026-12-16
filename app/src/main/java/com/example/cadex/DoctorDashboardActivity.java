package com.example.cadex;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.cardview.widget.CardView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class DoctorDashboardActivity extends AppCompatActivity {

    static class PatientItem {
        String name;
        String id;
        boolean emergencyAssigned;
        PatientItem(String name, String id) {
            this.name = name;
            this.id = id;
            this.emergencyAssigned = false;
        }
    }

    android.widget.TextView tvWelcome;
    RecyclerView recyclerPatients;
    com.google.android.material.bottomnavigation.BottomNavigationView bottomNav;
    java.util.ArrayList<PatientItem> patientList = new java.util.ArrayList<>();
    PatientsAdapter patientsAdapter;
    com.google.firebase.database.ValueEventListener patientsListener;

    FirebaseAuth auth;
    DatabaseReference db;
    String doctorUid;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_doctor_dashboard);

        tvWelcome = findViewById(R.id.tvWelcome);
        tvWelcome.setText("Loading doctor data...");

        auth = FirebaseAuth.getInstance();
        db = FirebaseDatabase.getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference();
        doctorUid = ""; // will be replaced with mappedDoctorId
        fetchMappedDoctorIdAndLoad();

        recyclerPatients = findViewById(R.id.recyclerPatients);
        recyclerPatients.setLayoutManager(new GridLayoutManager(this, 2));
        patientsAdapter = new PatientsAdapter();
        recyclerPatients.setAdapter(patientsAdapter);

        bottomNav = findViewById(R.id.bottomNav);

        bottomNav.setOnItemSelectedListener(item -> {
            if (item.getItemId() == R.id.nav_history) {
                startActivity(new Intent(this, DoctorHistoryActivity.class));
                return true;
            } else if (item.getItemId() == R.id.nav_search) {
                startActivity(new Intent(this, DoctorSearchActivity.class));
                return true;
            } else if (item.getItemId() == R.id.nav_profile) {
                startActivity(new Intent(this, DoctorsProfileActivity.class));
                return true;
            }
            return false;
        });
    }


    private void fetchMappedDoctorIdAndLoad() {
        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "Session expired. Please login again.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        String uid = auth.getCurrentUser().getUid();

        FirebaseFirestore.getInstance()
                .collection("users")
                .document(uid)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String mappedId = documentSnapshot.getString("mappedDoctorId");

                        if (mappedId != null && !mappedId.isEmpty()) {
                            doctorUid = mappedId; // IMPORTANT: now using dataset doctorId
                            loadDoctorNameFromDataset();
                            loadPatients();
                            loadAssignedEmergencyPatients();
                        } else {
                            Toast.makeText(this, "Please claim your doctor profile", Toast.LENGTH_SHORT).show();

                            Intent intent = new Intent(DoctorDashboardActivity.this, SearchActivity.class);
                            intent.putExtra("mode", "claim_doctor_profile");
                            startActivity(intent);
                            finish();
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Failed to load doctor data", Toast.LENGTH_SHORT).show();
                });
    }

    private void loadDoctorNameFromDataset() {
        if (doctorUid.isEmpty()) return;

        db.child("doctors").child(doctorUid).child("name")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot snapshot) {
                        String name = snapshot.getValue(String.class);
                        tvWelcome.setText("Welcome " + (name == null ? "Doctor" : name));
                    }

                    @Override
                    public void onCancelled(DatabaseError error) { }
                });
    }

    private void loadPatients() {
        if (doctorUid.isEmpty()) return;

        DatabaseReference ref = db.child("myDoctors");

        // remove previous listener if any
        if (patientsListener != null) {
            ref.removeEventListener(patientsListener);
        }

        patientsListener = new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                patientList.clear();
                patientsAdapter.notifyDataSetChanged();

                for (DataSnapshot patientSnap : snapshot.getChildren()) {
                    String patientId = patientSnap.getKey();

                    for (DataSnapshot doctorEntry : patientSnap.getChildren()) {
                        Object value = doctorEntry.getValue();
                        String doctorName = null;

                        if (value instanceof String) {
                            doctorName = (String) value;
                        } else if (value instanceof java.util.Map) {
                            Object nameObj = ((java.util.Map) value).get("name");
                            if (nameObj != null) doctorName = nameObj.toString();
                        }

                        // Match doctor name with logged-in doctor's name (from tvWelcome)
                        String currentDoctorName = tvWelcome.getText().toString().replace("Welcome ", "").trim();

                        if (doctorName != null && doctorName.equalsIgnoreCase(currentDoctorName)) {

                            // Fetch patient name
                            FirebaseFirestore.getInstance()
                                    .collection("users")
                                    .document(patientId)
                                    .get()
                                    .addOnSuccessListener(doc -> {
                                        String pname = doc.getString("name");
                                        if (pname == null || pname.isEmpty()) pname = "Patient";

                                        patientList.add(new PatientItem(pname, patientId));
                                        patientsAdapter.notifyDataSetChanged();
                                        // Keep DoctorPatientsActivity synchronized
                                        DatabaseReference doctorPatientsRef = db
                                                .child("doctorPatients")
                                                .child(doctorUid)
                                                .child(patientId);
                                        doctorPatientsRef.child("id").setValue(patientId);
                                        doctorPatientsRef.child("name").setValue(pname);
                                    });
                        }
                    }
                }

                // Only show placeholder if there are actually no patient nodes at all
                if (!snapshot.hasChildren()) {
                    patientList.add(new PatientItem("No patient yet", ""));
                    patientsAdapter.notifyDataSetChanged();
                }
            }

            @Override
            public void onCancelled(DatabaseError error) {
                Toast.makeText(DoctorDashboardActivity.this, "Failed to load patients", Toast.LENGTH_SHORT).show();
            }
        };

        ref.addValueEventListener(patientsListener);
    }

    private void loadAssignedEmergencyPatients() {

        if (doctorUid == null || doctorUid.isEmpty()) return;

        DatabaseReference emergencyRef = db.child("EmergencyAlerts");

        emergencyRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {

                for (DataSnapshot alertSnap : snapshot.getChildren()) {

                    String assignedDoctorId = alertSnap
                            .child("assignedDoctorId")
                            .getValue(String.class);

                    if (assignedDoctorId == null
                            || !assignedDoctorId.equals(doctorUid)) {
                        continue;
                    }

                    String patientId = alertSnap
                            .child("patientId")
                            .getValue(String.class);

                    String patientName = alertSnap
                            .child("patientName")
                            .getValue(String.class);

                    if (patientId == null || patientId.trim().isEmpty()) {
                        continue;
                    }

                    if (patientName == null || patientName.trim().isEmpty()) {
                        patientName = "Emergency Patient";
                    }

                    boolean alreadyAdded = false;

                    for (PatientItem item : patientList) {
                        if (patientId.equals(item.id)) {
                            item.emergencyAssigned = true;
                            alreadyAdded = true;
                            break;
                        }
                    }

                    if (!alreadyAdded) {
                        PatientItem item = new PatientItem(patientName, patientId);
                        item.emergencyAssigned = true;
                        patientList.add(item);
                    }
                }

                patientsAdapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(DatabaseError error) {
                Toast.makeText(
                        DoctorDashboardActivity.this,
                        "Failed to load emergency patients",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });
    }

    class PatientsAdapter extends RecyclerView.Adapter<PatientsAdapter.VH> {

        class VH extends RecyclerView.ViewHolder {
            android.widget.TextView tv;
            VH(View itemView) {
                super(itemView);
                tv = (android.widget.TextView) itemView.findViewById(1001);
            }
        }

        @Override
        public VH onCreateViewHolder(ViewGroup parent, int viewType) {
            // Card container
            CardView card = new CardView(parent.getContext());
            card.setRadius(24f);
            card.setCardElevation(12f);
            card.setUseCompatPadding(true);

            ViewGroup.MarginLayoutParams lp = new ViewGroup.MarginLayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(18,18,18,18);
            card.setLayoutParams(lp);

            // Text inside card
            android.widget.TextView tv = new android.widget.TextView(parent.getContext());
            tv.setId(1001);
            tv.setPadding(36,36,36,36);
            tv.setTextColor(android.graphics.Color.parseColor("#111827"));
            tv.setTextSize(15f);
            tv.setTypeface(null, android.graphics.Typeface.BOLD);
            tv.setLineSpacing(8f, 1f);
            tv.setMinHeight(280);
            tv.setGravity(android.view.Gravity.START | android.view.Gravity.TOP);

            card.addView(tv);
            return new VH(card);
        }

        @Override
        public void onBindViewHolder(VH holder, int position) {
            PatientItem item = patientList.get(position);

            if ("No patient yet".equalsIgnoreCase(item.name)) {
                holder.tv.setText("No patient yet");
                holder.itemView.setOnClickListener(null);
                return;
            }

            String text;

            if (item.emergencyAssigned) {
                text = "🚑 " + item.name + "\n\nEmergency Patient\nTap to view profile";
            } else {
                text = "👤 " + item.name + "\n\nView profile";
            }
            holder.tv.setText(text);

            holder.itemView.setOnClickListener(v -> {
                Intent intent = new Intent(DoctorDashboardActivity.this, PatientProfileForDoctorActivity.class);
                intent.putExtra("patientName", item.name);
                intent.putExtra("patientId", item.id);
                startActivity(intent);
            });

            holder.itemView.setOnLongClickListener(v -> {

                if (item.id == null || item.id.isEmpty()) {
                    return true;
                }

                new androidx.appcompat.app.AlertDialog.Builder(DoctorDashboardActivity.this)
                        .setTitle("Remove Patient")
                        .setMessage("Remove this patient from your dashboard?")
                        .setPositiveButton("Remove", (dialog, which) -> {

                            DatabaseReference myDoctorsRef = db
                                    .child("myDoctors")
                                    .child(item.id);

                            myDoctorsRef.addListenerForSingleValueEvent(new ValueEventListener() {
                                @Override
                                public void onDataChange(DataSnapshot snapshot) {

                                    String currentDoctorName = tvWelcome.getText()
                                            .toString()
                                            .replace("Welcome ", "")
                                            .trim();

                                    for (DataSnapshot child : snapshot.getChildren()) {

                                        Object value = child.getValue();
                                        String doctorName = null;

                                        if (value instanceof String) {
                                            doctorName = (String) value;
                                        } else if (value instanceof java.util.Map) {
                                            Object nameObj = ((java.util.Map) value).get("name");
                                            if (nameObj != null) {
                                                doctorName = nameObj.toString();
                                            }
                                        }

                                        if (doctorName != null
                                                && doctorName.equalsIgnoreCase(currentDoctorName)) {
                                            child.getRef().removeValue();
                                            break;
                                        }
                                    }

                                    patientList.remove(holder.getAdapterPosition());
                                    notifyDataSetChanged();

                                    Toast.makeText(
                                            DoctorDashboardActivity.this,
                                            "Patient removed",
                                            Toast.LENGTH_SHORT
                                    ).show();
                                }

                                @Override
                                public void onCancelled(DatabaseError error) {
                                    Toast.makeText(
                                            DoctorDashboardActivity.this,
                                            "Failed to remove patient",
                                            Toast.LENGTH_SHORT
                                    ).show();
                                }
                            });
                        })
                        .setNegativeButton("Cancel", null)
                        .show();

                return true;
            });
        }

        @Override
        public int getItemCount() {
            return patientList.size();
        }
    }


    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (doctorUid != null && !doctorUid.isEmpty() && patientsListener != null) {
            db.child("myDoctors").removeEventListener(patientsListener);
        }
    }
}