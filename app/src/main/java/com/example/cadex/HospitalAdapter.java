package com.example.cadex;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;

public class HospitalAdapter extends RecyclerView.Adapter<HospitalAdapter.HospitalVH> {

    public interface OnHospitalClickListener {
        void onHospitalSelected(String hospitalId, String hospitalName);
    }

    private final Context context;
    private final ArrayList<String> hospitalIds;
    private final ArrayList<String> hospitalNames;
    private final ArrayList<String> hospitalAddresses;
    private final OnHospitalClickListener listener;

    public HospitalAdapter(
            Context context,
            ArrayList<String> hospitalIds,
            ArrayList<String> hospitalNames,
            ArrayList<String> hospitalAddresses,
            OnHospitalClickListener listener
    ) {
        this.context = context;
        this.hospitalIds = hospitalIds;
        this.hospitalNames = hospitalNames;
        this.hospitalAddresses = hospitalAddresses;
        this.listener = listener;
    }

    @NonNull
    @Override
    public HospitalVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context)
                .inflate(R.layout.activity_hospital_adapter, parent, false);
        return new HospitalVH(view);
    }

    @Override
    public void onBindViewHolder(@NonNull HospitalVH holder, int position) {

        holder.tvHospitalName.setText(hospitalNames.get(position));
        holder.tvHospitalAddress.setText(hospitalAddresses.get(position));

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onHospitalSelected(
                        hospitalIds.get(position),
                        hospitalNames.get(position)
                );
            }
        });
    }

    @Override
    public int getItemCount() {
        return hospitalNames.size();
    }

    static class HospitalVH extends RecyclerView.ViewHolder {

        TextView tvHospitalName;
        TextView tvHospitalAddress;

        HospitalVH(@NonNull View itemView) {
            super(itemView);
            tvHospitalName = itemView.findViewById(R.id.tvHospitalName);
            tvHospitalAddress = itemView.findViewById(R.id.tvHospitalAddress);
        }
    }
}