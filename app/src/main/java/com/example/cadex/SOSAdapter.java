package com.example.cadex;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import android.content.res.ColorStateList;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.MutableData;
import com.google.firebase.database.Transaction;
import com.google.firebase.auth.FirebaseAuth;

import com.google.android.material.chip.Chip;

import java.util.List;

public class SOSAdapter extends RecyclerView.Adapter<SOSAdapter.SOSViewHolder> {

    private Context context;
    private List<SOSModel> sosList;

    public SOSAdapter(Context context, List<SOSModel> sosList) {
        this.context = context;
        this.sosList = sosList;
    }

    public interface OnItemClickListener {
        void onItemClick(SOSModel sos);
    }

    private OnItemClickListener listener;

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    @Override
    public int getItemViewType(int position) {
        return sosList.get(position).isHeader ? 0 : 1;
    }

    @NonNull
    @Override
    public SOSViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == 0) {
            View view = LayoutInflater.from(context).inflate(android.R.layout.simple_list_item_1, parent, false);
            return new SOSViewHolder(view);
        } else {
            View view = LayoutInflater.from(context).inflate(R.layout.item_sos, parent, false);
            return new SOSViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull SOSViewHolder holder, int position) {
        SOSModel sos = sosList.get(position);

        if (sos.isHeader) {
            holder.name.setText(sos.headerTitle != null ? sos.headerTitle : "");
            holder.name.setTextSize(16f);
            holder.name.setPadding(16, 16, 16, 8);

            if (holder.status != null) holder.status.setVisibility(View.GONE);
            if (holder.acceptBtn != null) holder.acceptBtn.setVisibility(View.GONE);
            if (holder.navigateBtn != null) holder.navigateBtn.setVisibility(View.GONE);
            if (holder.completeBtn != null) holder.completeBtn.setVisibility(View.GONE);
            if (holder.time != null) holder.time.setVisibility(View.GONE);

            return;
        }

        holder.name.setText(sos.patientName != null ? sos.patientName : "Emergency Alert");

        // 🔹 Status chip (text + background color)
        String statusText = (sos.status != null) ? sos.status.toUpperCase() : "";
        holder.status.setText(statusText);

        if ("completed".equalsIgnoreCase(sos.status)) {
            holder.status.setChipBackgroundColor(ColorStateList.valueOf(0xFF16A34A));
        }
        else if ("assigned_to_hospital".equalsIgnoreCase(sos.status)) {
            holder.status.setChipBackgroundColor(ColorStateList.valueOf(0xFF2563EB));
        }
        else if ("assigned_to_doctor".equalsIgnoreCase(sos.status)) {
            holder.status.setChipBackgroundColor(ColorStateList.valueOf(0xFF7C3AED));
        }
        else if ("accepted".equals(sos.status)) {
            holder.status.setChipBackgroundColor(ColorStateList.valueOf(0xFFF59E0B));
        } else if ("rejected".equals(sos.status)) {
            holder.status.setChipBackgroundColor(ColorStateList.valueOf(0xFFDC2626));
        } else {
            holder.status.setChipBackgroundColor(ColorStateList.valueOf(0xFF64748B));
        }

        // 🔹 Time display (Today / Yesterday / Date format)
        if (holder.time != null && sos.timestamp > 0) {

            long now = System.currentTimeMillis();
            long diff = now - sos.timestamp;

            long oneDay = 24 * 60 * 60 * 1000;

            java.text.SimpleDateFormat timeFormat =
                    new java.text.SimpleDateFormat("hh:mm a", java.util.Locale.getDefault());
            java.text.SimpleDateFormat dateFormat =
                    new java.text.SimpleDateFormat("dd MMM", java.util.Locale.getDefault());

            String formattedTime;

            if (diff < oneDay) {
                formattedTime = "Today, " + timeFormat.format(new java.util.Date(sos.timestamp));
            } else if (diff < 2 * oneDay) {
                formattedTime = "Yesterday, " + timeFormat.format(new java.util.Date(sos.timestamp));
            } else {
                formattedTime = dateFormat.format(new java.util.Date(sos.timestamp)) + ", "
                        + timeFormat.format(new java.util.Date(sos.timestamp));
            }

            holder.time.setText(formattedTime);
        }

        String currentUserId = FirebaseAuth.getInstance().getCurrentUser() != null
                ? FirebaseAuth.getInstance().getCurrentUser().getUid()
                : "";

        // Treat ACTIVE as pending from Firebase
        boolean isPending = sos.status != null &&
                ("pending".equalsIgnoreCase(sos.status)
                || "active".equalsIgnoreCase(sos.status));
        boolean isAccepted = sos.status != null &&
                "accepted".equalsIgnoreCase(sos.status);
        boolean isAssignedHospital = sos.status != null &&
                "assigned_to_hospital".equalsIgnoreCase(sos.status);
        boolean isMine = sos.acceptedBy != null && sos.acceptedBy.equals(currentUserId);

        if (isPending) {
            // Show normal Accept button
            holder.acceptBtn.setVisibility(View.VISIBLE);
            holder.acceptBtn.setEnabled(true);
            holder.acceptBtn.setText("Accept");
            holder.acceptBtn.setOnClickListener(v -> acceptSOS(sos));
        } else if (isAccepted && isMine) {
            // Show disabled "Accepted" for the helper who accepted
            holder.acceptBtn.setVisibility(View.VISIBLE);
            holder.acceptBtn.setEnabled(false);
            holder.acceptBtn.setText("Accepted");
        } else {
            // Hide for others
            holder.acceptBtn.setVisibility(View.GONE);
        }

        // Show navigation ONLY if accepted by this helper
        if (("accepted".equalsIgnoreCase(sos.status)
                || "assigned_to_hospital".equalsIgnoreCase(sos.status))
                && sos.acceptedBy != null
                && sos.acceptedBy.equals(currentUserId)) {

            holder.navigateBtn.setVisibility(View.VISIBLE);

            holder.navigateBtn.setOnClickListener(v -> {
                String uri = "google.navigation:q=" + sos.lat + "," + sos.lng;
                Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(uri));
                intent.setPackage("com.google.android.apps.maps");
                context.startActivity(intent);
            });

        } else {
            holder.navigateBtn.setVisibility(View.GONE);
        }

        // 🔹 Show Complete button: "Assign Hospital" if accepted, "End Case" if assigned_to_hospital, only for current user
        if (isAccepted && isMine) {
            holder.completeBtn.setVisibility(View.VISIBLE);
            holder.completeBtn.setText("Assign Hospital");

            holder.completeBtn.setOnClickListener(v -> {

                if (sos.sosId == null) return;

                Intent intent = new Intent(context, AssignHospitalActivity.class);
                intent.putExtra("sosId", sos.sosId);
                intent.putExtra("patientId", sos.patientId);
                intent.putExtra("patientName", sos.patientName);
                intent.putExtra("assignedHospitalId", sos.assignedHospitalId);
                intent.putExtra("assignedDoctorId", sos.assignedDoctorId);

                context.startActivity(intent);
            });

        } else if (isAssignedHospital && isMine) {

            holder.completeBtn.setVisibility(View.VISIBLE);
            holder.completeBtn.setText("End Case");

            holder.completeBtn.setOnClickListener(v -> {

                if (sos.sosId == null) return;

                FirebaseDatabase
                        .getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/")
                        .getReference("EmergencyAlerts")
                        .child(sos.sosId)
                        .child("status")
                        .setValue("completed");

                Toast.makeText(context,
                        "Case completed",
                        Toast.LENGTH_SHORT).show();
            });

        } else {
            holder.completeBtn.setVisibility(View.GONE);
        }

        holder.itemView.setOnClickListener(v -> {

            if (sos == null || sos.isHeader) return;

            // prevent double clicks
            v.setEnabled(false);
            v.postDelayed(() -> v.setEnabled(true), 1000);

            Intent intent = new Intent(context, SOSDetailActivity.class);
            intent.putExtra("sosId", sos.sosId);

            context.startActivity(intent);
            // 🔥 remove listener call to avoid duplicate launch
        });
    }

    @Override
    public int getItemCount() {
        return sosList.size();
    }

    private void assignHospitalToEmergency(
            String sosId,
            String hospitalId,
            String hospitalName
    ) {

        DatabaseReference ref = FirebaseDatabase
                .getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference("EmergencyAlerts")
                .child(sosId);

        ref.child("assignedHospitalId").setValue(hospitalId);
        ref.child("assignedHospitalName").setValue(hospitalName);
        ref.child("status").setValue("assigned_to_hospital");
    }

    private void acceptSOS(SOSModel sos) {
        DatabaseReference ref = FirebaseDatabase
                .getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference("EmergencyAlerts")
                .child(sos.sosId);

        String helperId = FirebaseAuth.getInstance().getCurrentUser() != null
                ? FirebaseAuth.getInstance().getCurrentUser().getUid()
                : "unknown_helper";

        ref.runTransaction(new Transaction.Handler() {
            @NonNull
            @Override
            public Transaction.Result doTransaction(@NonNull MutableData currentData) {
                SOSModel current = currentData.getValue(SOSModel.class);

                if (current == null) return Transaction.success(currentData);

                if ("pending".equalsIgnoreCase(current.status)
                        || "active".equalsIgnoreCase(current.status)) {

                    current.status = "accepted";
                    current.acceptedBy = helperId;
                    current.acceptedAt = System.currentTimeMillis(); // 🔥 store accept time

                    // 🔥 Save helper location using correct keys
                    // (using existing sos lat/lng as fallback if helper location not separately available)
                    current.helperLat = current.helperLat != 0 ? current.helperLat : current.lat;
                    current.helperLng = current.helperLng != 0 ? current.helperLng : current.lng;

                    currentData.setValue(current);
                }

                return Transaction.success(currentData);
            }

            @Override
            public void onComplete(DatabaseError error, boolean committed, DataSnapshot currentData) {
                if (committed) {
                    Toast.makeText(context, "Accepted", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(context, "Already taken", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    static class SOSViewHolder extends RecyclerView.ViewHolder {
        TextView name, time;
        Chip status;
        Button acceptBtn, navigateBtn, completeBtn;

        public SOSViewHolder(@NonNull View itemView) {
            super(itemView);

            name = itemView.findViewById(R.id.textName);
            status = itemView.findViewById(R.id.textStatus);
            time = itemView.findViewById(R.id.textTime);
            acceptBtn = itemView.findViewById(R.id.btnAccept);
            navigateBtn = itemView.findViewById(R.id.btnNavigate);
            completeBtn = itemView.findViewById(R.id.btnComplete);

            // Handle header layout fallback
            if (name == null) {
                name = itemView.findViewById(android.R.id.text1);
            }
        }
    }
}