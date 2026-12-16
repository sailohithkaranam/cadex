package com.example.cadex;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class HelperHistoryAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_HEADER = 0;
    private static final int TYPE_ITEM = 1;

    private Context context;
    private List<SOSModel> list;

    public HelperHistoryAdapter(Context context, List<SOSModel> list) {
        this.context = context;
        this.list = list;
    }

    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == TYPE_HEADER) {
            View view = LayoutInflater.from(context).inflate(android.R.layout.simple_list_item_1, parent, false);
            return new HeaderViewHolder(view);
        } else {
            View view = LayoutInflater.from(context).inflate(R.layout.item_history, parent, false);
            return new ViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        SOSModel sos = list.get(position);

        if (holder instanceof HeaderViewHolder) {
            ((HeaderViewHolder) holder).txtHeader.setText(sos.headerTitle);
            return;
        }

        ViewHolder h = (ViewHolder) holder;

        // Patient / title
        h.txtTitle.setText(sos.patientName != null ? sos.patientName : "Emergency Alert");

        // Location
        h.txtLocation.setText("Lat: " + sos.lat + ", Lng: " + sos.lng);

        // Status
        h.txtStatus.setText(sos.status);

        SimpleDateFormat sdf = new SimpleDateFormat("hh:mm a", Locale.getDefault());

        if (sos.acceptedAt > 0) {
            h.txtAccepted.setText("Accepted: " + sdf.format(sos.acceptedAt));
        }

        if (sos.completedAt > 0) {
            h.txtCompleted.setText("Completed: " + sdf.format(sos.completedAt));
        }

        if (sos.completedAt > 0 && sos.acceptedAt > 0) {
            long duration = sos.completedAt - sos.acceptedAt;
            long minutes = duration / (1000 * 60);
            h.txtDuration.setText("Duration: " + minutes + " min");
        }
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    @Override
    public int getItemViewType(int position) {
        return list.get(position).isHeader ? TYPE_HEADER : TYPE_ITEM;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {

        TextView txtTitle, txtLocation, txtStatus, txtAccepted, txtCompleted, txtDuration;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);

            txtTitle = itemView.findViewById(R.id.txtTitle);
            txtLocation = itemView.findViewById(R.id.txtLocation);
            txtStatus = itemView.findViewById(R.id.txtStatus);
            txtAccepted = itemView.findViewById(R.id.txtAccepted);
            txtCompleted = itemView.findViewById(R.id.txtCompleted);
            txtDuration = itemView.findViewById(R.id.txtDuration);
        }
    }

    public static class HeaderViewHolder extends RecyclerView.ViewHolder {
        TextView txtHeader;

        public HeaderViewHolder(@NonNull View itemView) {
            super(itemView);
            txtHeader = itemView.findViewById(android.R.id.text1);
            txtHeader.setTextSize(16f);
            txtHeader.setPadding(16, 16, 16, 8);
        }
    }
}