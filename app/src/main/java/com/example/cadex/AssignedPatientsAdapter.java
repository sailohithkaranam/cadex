package com.example.cadex;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class AssignedPatientsAdapter extends RecyclerView.Adapter<AssignedPatientsAdapter.PatientVH> {

    private final Context context;
    private final ArrayList<AssignedPatientModel> patients;

    public AssignedPatientsAdapter(Context context,
                                   ArrayList<AssignedPatientModel> patients) {
        this.context = context;
        this.patients = patients;
    }

    @NonNull
    @Override
    public PatientVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context)
                .inflate(R.layout.activity_assigned_patients_adapter, parent, false);
        return new PatientVH(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PatientVH holder, int position) {

        AssignedPatientModel patient = patients.get(position);

        holder.tvPatientName.setText(patient.patientName);

        holder.btnAssignDoctor.setOnClickListener(v -> {

            if (patient.assignedHospitalId == null || patient.assignedHospitalId.trim().isEmpty()) {
                Toast.makeText(context,
                        "Hospital not assigned",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            DatabaseReference doctorsRef = FirebaseDatabase
                    .getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/")
                    .getReference("doctors");

            doctorsRef.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(DataSnapshot snapshot) {

                    ArrayList<String> doctorNames = new ArrayList<>();
                    ArrayList<String> doctorIds = new ArrayList<>();

                    for (DataSnapshot doctorSnap : snapshot.getChildren()) {

                        String hospitalId = doctorSnap.child("hospitalId")
                                .getValue(String.class);

                        if (!patient.assignedHospitalId.equals(hospitalId)) {
                            continue;
                        }

                        String doctorName = doctorSnap.child("name")
                                .getValue(String.class);

                        String doctorId = doctorSnap.child("doctorId")
                                .getValue(String.class);

                        if (doctorName != null && doctorId != null) {
                            doctorNames.add(doctorName);
                            doctorIds.add(doctorId);
                        }
                    }

                    if (doctorNames.isEmpty()) {
                        Toast.makeText(context,
                                "No doctors found for this hospital",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    String[] doctorsArray = doctorNames.toArray(new String[0]);

                    new AlertDialog.Builder(context)
                            .setTitle("Assign Doctor")
                            .setItems(doctorsArray, (dialog, which) -> {

                                patient.assignedDoctorId = doctorIds.get(which);
                                patient.assignedDoctorName = doctorNames.get(which);
                                patient.status = "doctor_assigned";

                                Toast.makeText(
                                        context,
                                        "Assigned to " + patient.assignedDoctorName,
                                        Toast.LENGTH_SHORT
                                ).show();

                                DatabaseReference emergencyRef = FirebaseDatabase
                                        .getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/")
                                        .getReference("EmergencyAlerts")
                                        .child(patient.sosId);

                                emergencyRef.child("assignedDoctorId")
                                        .setValue(patient.assignedDoctorId);

                                emergencyRef.child("assignedDoctorName")
                                        .setValue(patient.assignedDoctorName);

                                emergencyRef.child("status")
                                        .setValue("doctor_assigned");

                                FirebaseDatabase
                                        .getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/")
                                        .getReference("doctorPatients")
                                        .child(patient.assignedDoctorId)
                                        .child(patient.patientId)
                                        .child("id")
                                        .setValue(patient.patientId);

                                FirebaseDatabase
                                        .getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/")
                                        .getReference("doctorPatients")
                                        .child(patient.assignedDoctorId)
                                        .child(patient.patientId)
                                        .child("name")
                                        .setValue(patient.patientName);
                            })
                            .show();
                }

                @Override
                public void onCancelled(DatabaseError error) {
                    Toast.makeText(context,
                            "Failed to load doctors",
                            Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    @Override
    public int getItemCount() {
        return patients.size();
    }

    static class PatientVH extends RecyclerView.ViewHolder {

        TextView tvPatientName;
        Button btnAssignDoctor;

        public PatientVH(@NonNull View itemView) {
            super(itemView);

            tvPatientName = itemView.findViewById(R.id.tvPatientName);
            btnAssignDoctor = itemView.findViewById(R.id.btnAssignDoctor);
        }
    }
}