package com.example.cadex;

import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.graphics.Color;
import android.util.TypedValue;
import android.content.Intent;
import android.net.Uri;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

public class HistoryActivity extends AppCompatActivity {

    FirebaseFirestore firestore;
    FirebaseAuth auth;
    LinearLayout historyContainer;
    LinearLayout filterBar;
    String currentFilter = "All";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        auth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();

        ViewGroup root = findViewById(R.id.main);
        root.removeAllViews();

        filterBar = new LinearLayout(this);
        filterBar.setOrientation(LinearLayout.HORIZONTAL);
        filterBar.setPadding(16, 24, 16, 24);
        root.addView(filterBar);

        ScrollView scrollView = new ScrollView(this);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
        );
        scrollView.setLayoutParams(scrollParams);

        historyContainer = new LinearLayout(this);
        historyContainer.setOrientation(LinearLayout.VERTICAL);
        historyContainer.setPadding(32, 8, 32, 32);
        scrollView.addView(historyContainer);

        root.addView(scrollView);

        addTitle();
        addFilterButtons();
        loadHistory();
    }

    private void addTitle() {
        TextView title = new TextView(this);
        title.setText("History");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
        title.setPadding(0, 0, 0, 24);
        historyContainer.addView(title);
    }

    private void addFilterButtons() {
        addFilterButton("All");
        addFilterButton("Emergency");
        addFilterButton("Profile");
        addFilterButton("Doctors");
    }

    private void addFilterButton(String label) {
        Button btn = new Button(this);
        btn.setText(label);
        btn.setAllCaps(false);
        btn.setOnClickListener(v -> {
            currentFilter = label;
            historyContainer.removeAllViews();
            addTitle();
            loadHistory();
        });
        filterBar.addView(btn);
    }

    private void loadHistory() {
        if (auth.getCurrentUser() == null) {
            addRow("Please login to view history");
            return;
        }

        String userId = auth.getCurrentUser().getUid();

        firestore.collection("users")
                .document(userId)
                .collection("historyLogs")
                .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (queryDocumentSnapshots.isEmpty()) {
                        addRow("No history available yet");
                        return;
                    }

                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        String action = doc.getString("action");
                        String time = doc.getString("time");
                        String type = doc.getString("type");
                        String locationText = doc.getString("locationText");
                        Double lat = doc.getDouble("latitude");
                        Double lng = doc.getDouble("longitude");

                        if (!matchesFilter(action, type)) {
                            continue;
                        }

                        if (action == null) action = "Unknown Action";
                        if (time == null) time = "";

                        if ("emergency".equals(type) && lat != null && lng != null) {
                            addEmergencyRow(action, time, locationText, lat, lng);
                        } else {
                            addRow(action + "\n" + time);
                        }
                    }
                })
                .addOnFailureListener(e -> addRow("Failed to load history"));
    }

    private boolean matchesFilter(String action, String type) {
        if (currentFilter.equals("All")) return true;
        if (currentFilter.equals("Emergency")) return "emergency".equals(type);
        if (action == null) return false;

        String lower = action.toLowerCase();

        if (currentFilter.equals("Profile")) {
            return lower.contains("profile") || lower.contains("medical") || lower.contains("editprofileactivity") || lower.contains("editmedicalactivity") || lower.contains("medicalfilesactivity") || lower.contains("records") || lower.contains("files");
        }

        if (currentFilter.equals("Doctors")) {
            return lower.contains("doctor");
        }

        return true;
    }

    private void addRow(String text) {
        TextView row = new TextView(this);
        row.setText(text);
        row.setTextColor(Color.WHITE);
        row.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        row.setBackgroundResource(R.drawable.bg_history_card);
        row.setPadding(24, 24, 24, 24);
        row.setElevation(6f);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(0, 0, 0, 20);
        row.setLayoutParams(params);

        historyContainer.addView(row);
    }

    private void addEmergencyRow(String action, String time, String locationText, double lat, double lng) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_history_card);
        card.setPadding(24, 24, 24, 24);
        card.setElevation(6f);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(0, 0, 0, 20);
        card.setLayoutParams(params);

        TextView text = new TextView(this);
        text.setText(action + "\n" + time + "\n" + (locationText == null ? "" : locationText));
        text.setTextColor(Color.WHITE);
        text.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);

        Button mapsBtn = new Button(this);
        mapsBtn.setText("Open in Maps");
        mapsBtn.setAllCaps(false);
        mapsBtn.setBackgroundColor(Color.parseColor("#2563EB"));
        mapsBtn.setTextColor(Color.WHITE);
        mapsBtn.setOnClickListener(v -> {
            Uri uri = Uri.parse("geo:" + lat + "," + lng + "?q=" + lat + "," + lng);
            Intent intent = new Intent(Intent.ACTION_VIEW, uri);
            startActivity(intent);
        });

        card.addView(text);
        card.addView(mapsBtn);
        historyContainer.addView(card);
    }
}