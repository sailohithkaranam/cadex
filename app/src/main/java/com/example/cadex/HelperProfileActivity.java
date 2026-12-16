package com.example.cadex;
import android.util.Log;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import android.widget.TextView;
import android.widget.Toast;
import android.content.Intent;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;

import android.app.AlertDialog;

public class HelperProfileActivity extends AppCompatActivity {

    private TextView tvName, tvEmail, tvGender, tvDob, tvCadexId, tvPhone, tvLicense;
    // private DatabaseReference databaseReference;
    private FirebaseFirestore firestore;
    private ListenerRegistration profileListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_helper_profile);
        if (findViewById(R.id.main) != null) {
            ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        }

        tvName = findViewById(R.id.tvName);
        tvEmail = findViewById(R.id.tvEmail);
        tvGender = findViewById(R.id.tvGender);
        tvDob = findViewById(R.id.tvDob);
        tvCadexId = findViewById(R.id.tvCadexId);
        tvPhone = findViewById(R.id.tvPhone);
        tvLicense = findViewById(R.id.tvLicense);

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();

        firestore = FirebaseFirestore.getInstance();

        profileListener = firestore.collection("users").document(userId)
                .addSnapshotListener((document, e) -> {
                    if (e != null) {
                        Log.e("FIRESTORE_DEBUG", "Error: ", e);
                        Toast.makeText(HelperProfileActivity.this, "Failed to load data", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (document != null && document.exists()) {

                        Log.d("FIRESTORE_DEBUG", "Document data: " + document.getData());

                        tvName.setText(document.getString("name") != null ? document.getString("name") : "N/A");
                        tvEmail.setText(document.getString("email") != null ? document.getString("email") : "N/A");
                        tvGender.setText(document.getString("gender") != null ? document.getString("gender") : "N/A");
                        tvDob.setText(document.getString("dob") != null ? document.getString("dob") : "N/A");
                        tvCadexId.setText(tvCadexId.getText() + document.getString("cadexId") != null ? document.getString("cadexId") : "N/A");
                        tvPhone.setText(document.getString("phone") != null ? document.getString("phone") : "N/A");
                        if (tvLicense != null) {
                            tvLicense.setText(document.getString("licenseNumber") != null ? document.getString("licenseNumber") : "N/A");
                        }

                    } else {
                        Log.e("FIRESTORE_DEBUG", "Document is null or does not exist");
                        Toast.makeText(HelperProfileActivity.this, "No data found", Toast.LENGTH_SHORT).show();
                    }
                });

        BottomNavigationView bottomNav = findViewById(R.id.bottomNavigation);

        if (bottomNav != null) {
            bottomNav.setItemRippleColor(null);

            bottomNav.setOnItemSelectedListener(item -> {

                if (item.getItemId() == R.id.nav_history) {
                    Intent intent = new Intent(this, HelperHistoryActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                    startActivity(intent);
                    overridePendingTransition(0, 0);
                    return true;
                }

                else if (item.getItemId() == R.id.nav_profile) {
                    return true;
                }

                return false;
            });
        }

        if (findViewById(R.id.btnEditProfile) != null) {
            findViewById(R.id.btnEditProfile).setOnClickListener(v -> {
                Intent intent = new Intent(this, EditHelperProfileActivity.class);
                startActivity(intent);
            });
        }

        if (findViewById(R.id.btnLogout) != null) {
            findViewById(R.id.btnLogout).setOnClickListener(v -> {

                new AlertDialog.Builder(this)
                        .setTitle("Logout")
                        .setMessage("Are you sure you want to logout?")
                        .setPositiveButton("Logout", (dialog, which) -> {
                            FirebaseAuth.getInstance().signOut();
                            startActivity(new Intent(this, LoginActivity.class));
                            finish();
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
            });
        }

    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (profileListener != null) {
            profileListener.remove();
        }
    }
}