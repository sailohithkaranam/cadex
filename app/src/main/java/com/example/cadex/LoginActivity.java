package com.example.cadex;

import android.content.Intent;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.android.material.button.MaterialButton;

public class LoginActivity extends AppCompatActivity {

    EditText email, password;
    MaterialButton login;
    TextView signup;
    FirebaseFirestore db = FirebaseFirestore.getInstance();
    FirebaseAuth mAuth = FirebaseAuth.getInstance();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        email = findViewById(R.id.email);
        password = findViewById(R.id.password);
        login = findViewById(R.id.loginBtn);
        signup = findViewById(R.id.signupBtn);

        login.setOnClickListener(v -> {

            String e = email.getText().toString().trim();
            String p = password.getText().toString().trim();

            if (e.isEmpty() || p.isEmpty()) {
                Toast.makeText(LoginActivity.this, "Enter email and password", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(e).matches()) {
                Toast.makeText(LoginActivity.this, "Enter valid email", Toast.LENGTH_SHORT).show();
                return;
            }

            // Email login only (OTP removed)
            mAuth.signInWithEmailAndPassword(e, p)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {

                            FirebaseUser currentUser = mAuth.getCurrentUser();

                            if (currentUser != null && currentUser.isEmailVerified()) {

                                db.collection("users")
                                        .document(currentUser.getUid())
                                        .update("emailVerified", true);

                                handleLoginSuccess();

                            } else {

                                mAuth.signOut();

                                Toast.makeText(LoginActivity.this,
                                        "Please verify your email before login",
                                        Toast.LENGTH_LONG).show();
                            }

                        } else {
                            Toast.makeText(LoginActivity.this,
                                    "Login Failed: " + task.getException().getMessage(),
                                    Toast.LENGTH_SHORT).show();
                        }
                    });
        });

        signup.setOnClickListener(v ->
                startActivity(new Intent(this, SignupActivity.class)));
    }

    private void handleLoginSuccess() {
        if (mAuth.getCurrentUser() == null) {
            Toast.makeText(this, "Login failed", Toast.LENGTH_SHORT).show();
            return;
        }
        String userId = mAuth.getCurrentUser().getUid();

        db.collection("users").document(userId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {

                        String savedRole = documentSnapshot.getString("role");
                        String patientId = documentSnapshot.getString("patientId");

                        if (savedRole == null || savedRole.trim().isEmpty()) {
                            Toast.makeText(LoginActivity.this, "User role not found", Toast.LENGTH_SHORT).show();
                            mAuth.signOut();
                            return;
                        }

                        getSharedPreferences("UserPrefs", MODE_PRIVATE)
                                .edit()
                                .putString("role", savedRole)
                                .putString("uid", userId)
                                .putString("patientId", patientId == null ? "" : patientId)
                                .apply();

                        // 🔒 Ensure fall detection service is stopped for non-patient users
                        if (!"patient".equalsIgnoreCase(savedRole)) {
                            stopService(new Intent(this, EmergencyService.class));
                        }

                        if ("patient".equalsIgnoreCase(savedRole)) {
                            startActivity(new Intent(this, PatientDashboard.class));
                        } else if ("doctor".equalsIgnoreCase(savedRole)) {

                            String mappedDoctorId = documentSnapshot.getString("mappedDoctorId");

                            if (mappedDoctorId == null || mappedDoctorId.trim().isEmpty()) {
                                startActivity(new Intent(this, DoctorClaimActivity.class));
                            } else {
                                startActivity(new Intent(this, DoctorDashboardActivity.class));
                            }
                        } else if ("hospital manager".equalsIgnoreCase(savedRole)) {
                            startActivity(new Intent(this, HospitalManagerDashboardActivity.class));
                        } else {
                            startActivity(new Intent(this, HelperDashboardActivity.class));
                        }

                        finish();

                    } else {
                        Toast.makeText(LoginActivity.this, "User profile not found", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(LoginActivity.this, "Failed to load profile", Toast.LENGTH_SHORT).show());
    }
}