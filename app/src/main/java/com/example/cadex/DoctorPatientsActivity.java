package com.example.cadex;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.appcompat.app.AlertDialog;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class DoctorPatientsActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private PatientAdapter adapter;
    private List<PatientModel> patientList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_doctor_patients);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        recyclerView = findViewById(R.id.recyclerPatients);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        patientList = new ArrayList<>();
        adapter = new PatientAdapter(patientList, this);
        recyclerView.setAdapter(adapter);

        loadPatients();
    }

    private void loadPatients() {
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            Toast.makeText(this, "Not logged in", Toast.LENGTH_SHORT).show();
            return;
        }

        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();

        FirebaseFirestore.getInstance()
                .collection("users")
                .document(uid)
                .get()
                .addOnSuccessListener(document -> {

                    String doctorId = document.getString("mappedDoctorId");

                    if (doctorId == null || doctorId.trim().isEmpty()) {
                        Toast.makeText(this,
                                "Doctor profile not claimed",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    DatabaseReference ref = FirebaseDatabase
                            .getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/")
                            .getReference("doctorPatients")
                            .child(doctorId);

                    ref.get().addOnSuccessListener(snapshot -> {

                        patientList.clear();

                        if (snapshot.exists()) {
                            for (DataSnapshot patientSnap : snapshot.getChildren()) {
                                String patientId = patientSnap.getKey();

                                if (patientId == null) continue;

                                String name = patientSnap.child("name").getValue(String.class);
                                String phone = patientSnap.child("phone").getValue(String.class);

                                if (name == null) name = "Unknown";
                                if (phone == null) phone = "N/A";

                                patientList.add(new PatientModel(
                                        patientId,
                                        name,
                                        phone,
                                        "Active"
                                ));
                            }

                            adapter.notifyDataSetChanged();
                        } else {
                            Toast.makeText(this,
                                    "No patients found",
                                    Toast.LENGTH_SHORT).show();
                        }
                    });
                });
    }

    static class PatientModel {
        String id;
        String name;
        String phone;
        String status;

        public PatientModel(String id, String name, String phone, String status) {
            this.id = id;
            this.name = name;
            this.phone = phone;
            this.status = status;
        }
    }

    static class PatientAdapter extends RecyclerView.Adapter<PatientAdapter.ViewHolder> {

        private final List<PatientModel> list;
        private final AppCompatActivity context;

        PatientAdapter(List<PatientModel> list, AppCompatActivity context) {
            this.list = list;
            this.context = context;
        }

        @Override
        public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_patient_card, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(ViewHolder holder, int position) {
            PatientModel p = list.get(position);

            holder.name.setText(p.name);
            holder.phone.setText(p.phone);
            holder.status.setText(p.status);

            holder.itemView.setOnClickListener(v -> {
                android.content.Intent intent =
                        new android.content.Intent(context, PatientProfileForDoctorActivity.class);
                intent.putExtra("patientId", p.id);
                intent.putExtra("patientName", p.name);
                context.startActivity(intent);
            });

            holder.itemView.setOnLongClickListener(v -> {

                new androidx.appcompat.app.AlertDialog.Builder(context)
                        .setTitle("Remove Patient")
                        .setMessage("Remove this patient from your list?")
                        .setPositiveButton("Remove", (dialog, which) -> {

                            String uid = FirebaseAuth.getInstance()
                                    .getCurrentUser()
                                    .getUid();

                            FirebaseFirestore.getInstance()
                                    .collection("users")
                                    .document(uid)
                                    .get()
                                    .addOnSuccessListener(document -> {

                                        String doctorId = document.getString("mappedDoctorId");

                                        if (doctorId == null || doctorId.trim().isEmpty()) {
                                            Toast.makeText(context,
                                                    "Doctor profile not claimed",
                                                    Toast.LENGTH_SHORT).show();
                                            return;
                                        }

                                        FirebaseDatabase
                                                .getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/")
                                                .getReference("doctorPatients")
                                                .child(doctorId)
                                                .child(p.id)
                                                .removeValue()
                                                .addOnSuccessListener(unused -> {

                                                    int adapterPos = holder.getAdapterPosition();
                                                    if (adapterPos != RecyclerView.NO_POSITION) {
                                                        list.remove(adapterPos);
                                                        notifyItemRemoved(adapterPos);
                                                    }

                                                    Toast.makeText(
                                                            context,
                                                            "Patient removed",
                                                            Toast.LENGTH_SHORT
                                                    ).show();
                                                })
                                                .addOnFailureListener(e -> Toast.makeText(
                                                        context,
                                                        "Failed to remove patient",
                                                        Toast.LENGTH_SHORT
                                                ).show());
                                    });
                        })
                        .setNegativeButton("Cancel", null)
                        .show();

                return true;
            });
        }

        @Override
        public int getItemCount() {
            return list.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {

            TextView name, phone, status;

            ViewHolder(View itemView) {
                super(itemView);
                name = itemView.findViewById(R.id.tvName);
                phone = itemView.findViewById(R.id.tvPhone);
                status = itemView.findViewById(R.id.tvStatus);
            }
        }
    }
}