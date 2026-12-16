package com.example.cadex;

import java.util.HashSet;

import android.util.Log;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class DoctorHistoryActivity extends AppCompatActivity {

    LinearLayout historyContainer;
    DatabaseReference dbRef;
    String doctorId;
    HashSet<String> displayedLogs = new HashSet<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_doctor_history);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        historyContainer = findViewById(R.id.history_container);

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            finish();
            return;
        }

        // 🔥 Use UID or doctorId (adjust if needed)
        doctorId = FirebaseAuth.getInstance().getCurrentUser().getUid();

        // 🔥 Realtime DB reference
        dbRef = FirebaseDatabase
                .getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference();

        loadHistory();
    }

    private void loadHistory() {

        // 🔥 Listen for doctor-patient links
        dbRef.child("doctorPatients").child(doctorId)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot snapshot) {
                        historyContainer.removeAllViews();

                        if (!snapshot.exists()) return;

                        for (DataSnapshot patientSnap : snapshot.getChildren()) {
                            String patientId = patientSnap.getKey();
                            // 🔥 Fetch patient name instead of ID
                            fetchPatientName(patientId);
                            // 🔥 Load patient updates
                            listenPatientUpdates(patientId);
                        }
                    }

                    @Override
                    public void onCancelled(DatabaseError error) {
                        Log.e("HISTORY", error.getMessage());
                    }
                });
    }

    private void listenPatientUpdates(String patientId) {
        dbRef.child("historyLogs").child(patientId)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot snapshot) {
                        if (!snapshot.exists()) return;
                        for (DataSnapshot log : snapshot.getChildren()) {
                            String action = log.child("action").getValue(String.class);
                            Long time = log.child("timestamp").getValue(Long.class);

                            if (action == null || time == null) continue;

                            String uniqueKey = action + time;
                            String displayTime = getRelativeTime(time);

                            // 🔥 Avoid duplicate logs
                            if (displayedLogs.contains(uniqueKey)) continue;

                            displayedLogs.add(uniqueKey);

                            addPremiumHistoryItem(action, displayTime);
                        }
                    }

                    @Override
                    public void onCancelled(DatabaseError error) {
                        Log.e("HISTORY", error.getMessage());
                    }
                });
    }

    private void addPremiumHistoryItem(String action, String time) {

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setPadding(30, 30, 30, 30);
        card.setBackgroundResource(R.drawable.bg_rounded_dark);

        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        cardParams.setMargins(0, 0, 0, 25);
        card.setLayoutParams(cardParams);

        // 🔥 Icon
        TextView icon = new TextView(this);
        icon.setText(getIconForAction(action));
        icon.setTextSize(20f);
        icon.setPadding(0, 0, 20, 0);
        icon.setTextColor(getResources().getColor(android.R.color.white));

        // 🔥 Text container
        LinearLayout textContainer = new LinearLayout(this);
        textContainer.setOrientation(LinearLayout.VERTICAL);

        TextView actionText = new TextView(this);
        actionText.setText(action);
        actionText.setTextSize(16f);
        actionText.setTextColor(getResources().getColor(android.R.color.white));

        TextView timeText = new TextView(this);
        timeText.setText(time);
        timeText.setTextSize(12f);
        timeText.setTextColor(getResources().getColor(android.R.color.white));

        textContainer.addView(actionText);
        textContainer.addView(timeText);

        card.addView(icon);
        card.addView(textContainer);

        historyContainer.addView(card);
    }

    private String getIconForAction(String action) {
        if (action.toLowerCase().contains("added patient")) return "➕";
        if (action.toLowerCase().contains("added doctor")) return "👤";
        if (action.toLowerCase().contains("uploaded")) return "📄";
        return "🔔";
    }

    private String getRelativeTime(long timestamp) {
        long diff = System.currentTimeMillis() - timestamp;

        long minutes = diff / (1000 * 60);
        long hours = diff / (1000 * 60 * 60);

        if (minutes < 1) return "Just now";
        if (minutes < 60) return minutes + " min ago";
        if (hours < 24) return hours + " hr ago";
        return (hours / 24) + " days ago";
    }

    private void fetchPatientName(String patientId) {

        dbRef.child("users").child(patientId)
                .child("name")
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.exists()) {
                        String name = snapshot.getValue(String.class);
                        addPremiumHistoryItem("Patient linked: " + name, "Just now");
                    } else {
                        addPremiumHistoryItem("Patient linked: " + patientId, "Just now");
                    }
                });
    }
}