package com.example.cadex;

import android.os.Bundle;
import android.content.Intent;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.TextView;
import android.media.MediaPlayer;
import android.net.Uri;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.MutableData;
import com.google.firebase.database.Transaction;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import androidx.appcompat.app.AppCompatActivity;
import androidx.activity.EdgeToEdge;
import androidx.core.view.ViewCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.WindowInsetsCompat;

// SOSModel and HelperDashboardActivity assumed imported elsewhere or in same package

public class EmergencyAlertActivity extends AppCompatActivity {

    private MediaPlayer mediaPlayer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_emergency_alert);
        mediaPlayer = MediaPlayer.create(this, android.provider.Settings.System.DEFAULT_ALARM_ALERT_URI);
        if (mediaPlayer != null) {
            mediaPlayer.setLooping(true);
            mediaPlayer.start();
        }
        getWindow().addFlags(
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON |
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON |
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
        );
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        TextView textTitle = findViewById(R.id.textTitle);
        Button btnAccept = findViewById(R.id.btnAccept);
        Button btnIgnore = findViewById(R.id.btnIgnore);

        String sosId = getIntent().getStringExtra("sosId");

        textTitle.setText("🚨 Emergency Alert");

        btnAccept.setOnClickListener(v -> {
            if (sosId != null) {
                DatabaseReference ref = FirebaseDatabase
                        .getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/")
                        .getReference("EmergencyAlerts")
                        .child(sosId);

                String helperId = FirebaseAuth.getInstance().getCurrentUser() != null
                        ? FirebaseAuth.getInstance().getCurrentUser().getUid()
                        : "unknown_helper";

                ref.runTransaction(new Transaction.Handler() {
                    @Override
                    public Transaction.Result doTransaction(MutableData currentData) {
                        SOSModel sos = currentData.getValue(SOSModel.class);

                        if (sos == null) return Transaction.success(currentData);

                        if ("pending".equals(sos.status)) {
                            sos.status = "accepted";
                            sos.acceptedBy = helperId;
                            currentData.setValue(sos);
                        }

                        return Transaction.success(currentData);
                    }

                    @Override
                    public void onComplete(DatabaseError error, boolean committed, DataSnapshot currentData) {
                        if (committed) {
                            // Stop siren
                            if (mediaPlayer != null) {
                                mediaPlayer.stop();
                                mediaPlayer.release();
                            }

                            // Open navigation directly
                            String uri = "google.navigation:q=" + currentData.child("lat").getValue() + "," + currentData.child("lng").getValue();
                            Intent mapIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(uri));
                            mapIntent.setPackage("com.google.android.apps.maps");
                            startActivity(mapIntent);

                            finish();
                        }
                    }
                });
            }
        });

        btnIgnore.setOnClickListener(v -> {
            if (mediaPlayer != null) {
                mediaPlayer.stop();
                mediaPlayer.release();
            }
            finish();
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (mediaPlayer != null) {
            mediaPlayer.release();
        }
    }
}