package com.example.cadex;

import android.app.ProgressDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class PatientProfileForDoctorActivity extends AppCompatActivity {

    TextView tvName, tvMedicalData, tvDoctors;
    Button btnAddRecord;

    String patientId, patientName;

    ProgressDialog progressDialog;

    RecyclerView rvFiles;
    MedicalRecordsAdapter filesAdapter;
    List<Map<String, Object>> recordList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_patient_profile_for_doctor);

        // Initialize views
        tvName = findViewById(R.id.tvPatientName);
        tvMedicalData = findViewById(R.id.tvMedicalData);
        tvDoctors = findViewById(R.id.tvDoctors);
        btnAddRecord = findViewById(R.id.btnAddFile);
        btnAddRecord.setText("Add Medical Record");

        progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Loading...");

        // Get data from intent
        patientId = getIntent().getStringExtra("patientId");
        patientName = getIntent().getStringExtra("patientName");

        if (patientId == null) {
            Toast.makeText(this, "Invalid patient", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        tvName.setText(patientName != null ? patientName : "Patient");

        loadPatientData();

        // Doctor can add medical records
        btnAddRecord.setOnClickListener(v -> showAddRecordDialog());

        rvFiles = findViewById(R.id.rvFiles);
        rvFiles.setLayoutManager(new LinearLayoutManager(this));
        filesAdapter = new MedicalRecordsAdapter();
        rvFiles.setAdapter(filesAdapter);

        loadMedicalRecords();
    }

    private void loadPatientData() {
        progressDialog.show();

        DatabaseReference medicalRef = FirebaseDatabase.getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference("medical_records")
                .child(patientId);

        DatabaseReference doctorRef = FirebaseDatabase.getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference("myDoctors")
                .child(patientId);

        medicalRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                String medical = snapshot.getValue(String.class);
                if (medical == null) medical = "No medical data";
                tvMedicalData.setText(medical);

                doctorRef.addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot docSnap) {
                        progressDialog.dismiss();

                        StringBuilder doctorList = new StringBuilder();

                        for (DataSnapshot child : docSnap.getChildren()) {

                            String name = child.child("name").getValue(String.class);
                            String hospital = child.child("hospital").getValue(String.class);

                            if (name == null) name = "Unknown";
                            if (hospital == null) hospital = "Unknown Hospital";

                            doctorList.append("• ")
                                    .append(name)
                                    .append(" (")
                                    .append(hospital)
                                    .append(")")
                                    .append("\n");
                        }

                        tvDoctors.setText(
                                doctorList.length() > 0 ? doctorList.toString() : "No doctors"
                        );
                    }

                    @Override
                    public void onCancelled(DatabaseError error) {
                        progressDialog.dismiss();
                        Toast.makeText(PatientProfileForDoctorActivity.this, "Failed to load doctors", Toast.LENGTH_SHORT).show();
                    }
                });
            }

            @Override
            public void onCancelled(DatabaseError error) {
                progressDialog.dismiss();
                Toast.makeText(PatientProfileForDoctorActivity.this, "Failed to load medical data", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void populateUI(DocumentSnapshot doc) {
        progressDialog.dismiss();

        if (doc == null || !doc.exists()) {
            Toast.makeText(this, "No data found", Toast.LENGTH_SHORT).show();
            return;
        }

        // Medical data (read-only)
        String medical = doc.getString("medical_records");
        if (medical == null) medical = "No medical data";
        tvMedicalData.setText(medical);

        // Doctors list (read-only)
        String doctors = doc.getString("myDoctors");
        if (doctors == null) doctors = "No doctors";
        tvDoctors.setText(doctors);
    }

    private void showAddRecordDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Add Medical Record");

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (16 * getResources().getDisplayMetrics().density);
        layout.setPadding(padding, padding, padding, padding);

        final EditText etDiagnosis = new EditText(this);
        etDiagnosis.setHint("Diagnosis");
        layout.addView(etDiagnosis);

        final EditText etPrescription = new EditText(this);
        etPrescription.setHint("Prescription");
        layout.addView(etPrescription);

        final EditText etNotes = new EditText(this);
        etNotes.setHint("Notes");
        layout.addView(etNotes);

        builder.setView(layout);

        builder.setPositiveButton("Save", (dialog, which) -> {
            String diagnosis = etDiagnosis.getText().toString().trim();
            String prescription = etPrescription.getText().toString().trim();
            String notes = etNotes.getText().toString().trim();

            if (diagnosis.isEmpty() && prescription.isEmpty() && notes.isEmpty()) {
                Toast.makeText(this, "Please enter at least one field", Toast.LENGTH_SHORT).show();
                return;
            }

            String doctorUid = FirebaseAuth.getInstance().getCurrentUser().getUid();

            FirebaseFirestore.getInstance()
                    .collection("users")
                    .document(doctorUid)
                    .get()
                    .addOnSuccessListener(doctorDoc -> {

                        String doctorName = doctorDoc.getString("name");
                        if (doctorName == null || doctorName.trim().isEmpty()) {
                            doctorName = "Doctor";
                        }

                        Map<String, Object> record = new java.util.HashMap<>();
                        record.put("diagnosis", diagnosis);
                        record.put("prescription", prescription);
                        record.put("notes", notes);
                        record.put("doctorName", doctorName);
                        record.put("date", java.text.DateFormat.getDateInstance().format(new java.util.Date()));
                        record.put("uploadedAt", System.currentTimeMillis());

                        FirebaseFirestore.getInstance()
                                .collection("users")
                                .document(patientId)
                                .collection("medicalRecords")
                                .add(record)
                                .addOnSuccessListener(docRef -> {
                                    Toast.makeText(this, "Medical record added", Toast.LENGTH_SHORT).show();
                                })
                                .addOnFailureListener(e -> {
                                    Toast.makeText(this, "Failed to add medical record", Toast.LENGTH_SHORT).show();
                                });
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(this, "Failed to load doctor information", Toast.LENGTH_SHORT).show();
                    });
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());

        builder.show();
    }

    private void loadMedicalRecords() {
        FirebaseFirestore.getInstance()
                .collection("users")
                .document(patientId)
                .collection("medicalRecords")
                .orderBy("uploadedAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .addSnapshotListener((value, error) -> {
                    if (value == null) return;

                    recordList.clear();
                    for (DocumentSnapshot doc : value.getDocuments()) {
                        recordList.add(doc.getData());
                    }
                    filesAdapter.notifyDataSetChanged();
                });
    }

    class MedicalRecordsAdapter extends RecyclerView.Adapter<MedicalRecordsAdapter.FileViewHolder> {

        @Override
        public FileViewHolder onCreateViewHolder(android.view.ViewGroup parent, int viewType) {
            TextView tv = new TextView(parent.getContext());
            tv.setPadding(20, 20, 20, 20);
            tv.setTextColor(android.graphics.Color.WHITE);
            return new FileViewHolder(tv);
        }

        @Override
        public void onBindViewHolder(FileViewHolder holder, int position) {
            Map<String, Object> file = recordList.get(position);
            String diagnosis = String.valueOf(file.get("diagnosis"));
            String prescription = String.valueOf(file.get("prescription"));
            String notes = String.valueOf(file.get("notes"));
            String doctor = String.valueOf(file.get("doctorName"));

            holder.tv.setText(
                "Diagnosis: " + diagnosis +
                "\nPrescription: " + prescription +
                "\nNotes: " + notes +
                "\nDoctor: " + doctor
            );
        }

        @Override
        public int getItemCount() {
            return recordList.size();
        }

        class FileViewHolder extends RecyclerView.ViewHolder {
            TextView tv;

            public FileViewHolder(View itemView) {
                super(itemView);
                tv = (TextView) itemView;
            }
        }
    }
}
