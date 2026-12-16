package com.example.cadex;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class SplashActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        new Handler(Looper.getMainLooper()).postDelayed(() -> {

            if (mAuth.getCurrentUser() != null) {

                String userId = mAuth.getCurrentUser().getUid();
                Toast.makeText(this, "UID: " + userId, Toast.LENGTH_LONG).show();

                db.collection("users").document(userId).get()
                        .addOnSuccessListener(doc -> {
                            if (doc.exists() && doc.getString("role") != null) {

                                String role = doc.getString("role");
                                Toast.makeText(this, "Role: " + role, Toast.LENGTH_LONG).show();

                                if (role.equalsIgnoreCase("patient")) {
                                    startActivity(new Intent(SplashActivity.this, PatientDashboard.class));
                                } else if (role.equalsIgnoreCase("doctor")) {
                                    startActivity(new Intent(SplashActivity.this, DoctorDashboardActivity.class));
                                } else if (role.equalsIgnoreCase("helper")) {
                                    startActivity(new Intent(SplashActivity.this, HelperDashboardActivity.class));
                                } else if (role.equalsIgnoreCase("Hospital Manager")) {
                                    startActivity(new Intent(SplashActivity.this, HospitalManagerDashboardActivity.class));
                                } else {
                                    startActivity(new Intent(SplashActivity.this, LoginActivity.class));
                                }
                            } else {
                                Toast.makeText(this, "Role missing!", Toast.LENGTH_SHORT).show();
                                startActivity(new Intent(SplashActivity.this, LoginActivity.class));
                            }
                            finish();
                        })
                        .addOnFailureListener(e -> {
                            Toast.makeText(this, "Firestore error", Toast.LENGTH_SHORT).show();
                            startActivity(new Intent(SplashActivity.this, LoginActivity.class));
                            finish();
                        });

            } else {
                startActivity(new Intent(SplashActivity.this, LoginActivity.class));
                finish();
            }
        }, 2000);

    }
}