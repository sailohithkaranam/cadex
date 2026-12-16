package com.example.cadex;

import android.os.Bundle;

import android.content.Intent;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Collections;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import android.location.Geocoder;
import android.location.Address;
import java.io.IOException;
import java.util.List;

public class HelperHistoryActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private SOSAdapter adapter;
    private List<SOSModel> historyList;
    private DatabaseReference databaseReference;
    private android.widget.TextView tvEmpty;


    private String getAddressFromLatLng(double lat, double lng) {
        Geocoder geocoder = new Geocoder(this, Locale.getDefault());
        try {
            List<Address> addresses = geocoder.getFromLocation(lat, lng, 1);
            if (addresses != null && !addresses.isEmpty()) {
                Address address = addresses.get(0);
                String locality = address.getLocality();
                String country = address.getCountryName();
                return (locality != null ? locality : "") + ", " + (country != null ? country : "");
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return "Location unavailable";
    }

    private String formatTime(long timestamp) {
        long now = System.currentTimeMillis();
        long diff = now - timestamp;
        long oneDay = 24 * 60 * 60 * 1000;
        SimpleDateFormat timeFormat = new SimpleDateFormat("hh:mm a", Locale.getDefault());
        SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM", Locale.getDefault());
        if (diff < oneDay) {
            return "Today, " + timeFormat.format(new Date(timestamp));
        } else if (diff < 2 * oneDay) {
            return "Yesterday, " + timeFormat.format(new Date(timestamp));
        } else {
            return dateFormat.format(new Date(timestamp)) + ", " + timeFormat.format(new Date(timestamp));
        }
    }

    private void loadHistory(String currentUserId) {
        databaseReference.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                historyList.clear();

                for (DataSnapshot data : snapshot.getChildren()) {
                    SOSModel sos = data.getValue(SOSModel.class);
                    if (sos != null) {
                        sos.sosId = data.getKey(); // ensure ID is set
                    }

                    if (sos != null && sos.acceptedBy != null &&
                            sos.acceptedBy.equals(currentUserId)) {

                        if ("accepted".equals(sos.status) ||
                                "completed".equals(sos.status) ||
                                "rejected".equals(sos.status)) {

                            // No filtering, show all relevant items
                            {

                                // Convert lat/lng to address
                                String address = getAddressFromLatLng(sos.lat, sos.lng);
                                String name = (sos.patientName != null && !sos.patientName.trim().isEmpty())
                                        ? sos.patientName : "Emergency";
                                sos.patientName = name + " • " + address;

                                historyList.add(sos);
                            }
                        }
                    }
                }

                // 🔥 Sort by latest completed time (fallback to timestamp if not completed)
                Collections.sort(historyList, (a, b) -> {
                    long timeA = ("completed".equalsIgnoreCase(a.status) && a.completedAt > 0)
                            ? a.completedAt : a.timestamp;

                    long timeB = ("completed".equalsIgnoreCase(b.status) && b.completedAt > 0)
                            ? b.completedAt : b.timestamp;

                    return Long.compare(timeB, timeA);
                });
                // 🔥 Group into Today / Yesterday / Older + duration
                List<SOSModel> groupedList = new ArrayList<>();

                long now = System.currentTimeMillis();
                long oneDay = 24 * 60 * 60 * 1000;

                String lastHeader = "";

                for (SOSModel s : historyList) {

                    long baseTime = ("completed".equalsIgnoreCase(s.status) && s.completedAt > 0)
                            ? s.completedAt : s.timestamp;

                    String header;
                    if (now - baseTime < oneDay) {
                        header = "Today";
                    } else if (now - baseTime < 2 * oneDay) {
                        header = "Yesterday";
                    } else {
                        header = "Older";
                    }

                    // Add header only once
                    if (!header.equals(lastHeader)) {
                        SOSModel headerItem = new SOSModel();
                        headerItem.isHeader = true;
                        headerItem.headerTitle = header;
                        groupedList.add(headerItem);
                        lastHeader = header;
                    }

                    // Add duration info
                    if ("completed".equalsIgnoreCase(s.status) &&
                            s.completedAt > 0 && s.acceptedAt > 0) {
                        long duration = s.completedAt - s.acceptedAt;
                        long minutes = Math.max(1, duration / (1000 * 60));
                        s.patientName = s.patientName + " (" + minutes + " min)";
                    }

                    groupedList.add(s);
                }

                historyList.clear();
                historyList.addAll(groupedList);
                adapter.notifyDataSetChanged();

                if (historyList.isEmpty()) {
                    if (tvEmpty != null) tvEmpty.setVisibility(android.view.View.VISIBLE);
                } else {
                    if (tvEmpty != null) tvEmpty.setVisibility(android.view.View.GONE);
                }
            }

            @Override
            public void onCancelled(DatabaseError error) {
                Toast.makeText(HelperHistoryActivity.this,
                        "Failed to load history", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_helper_history);
        recyclerView = findViewById(R.id.recyclerViewHistory);
        tvEmpty = findViewById(R.id.tvEmpty);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        historyList = new ArrayList<>();
        adapter = new SOSAdapter(this, historyList);
        recyclerView.setAdapter(adapter);

        adapter.setOnItemClickListener(sos -> {

            if (sos == null || sos.isHeader) return;

            Intent intent = new Intent(HelperHistoryActivity.this, SOSDetailActivity.class);

            intent.putExtra("patientName", sos.patientName);
            intent.putExtra("patientLat", sos.lat);
            intent.putExtra("patientLng", sos.lng);
            intent.putExtra("helperLat", sos.helperLat);
            intent.putExtra("helperLng", sos.helperLng);
            intent.putExtra("duration", sos.getDurationText());

            startActivity(intent);
        });

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        String currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();

        databaseReference = FirebaseDatabase.getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference("EmergencyAlerts");

        loadHistory(currentUserId);


        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }
}