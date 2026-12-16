package com.example.cadex;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class DoctorClaimActivity extends AppCompatActivity {

    private EditText etDoctorId;
    private Button btnClaim;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_doctor_claim);

        etDoctorId = findViewById(R.id.etDoctorId);
        btnClaim = findViewById(R.id.btnClaimDoctor);

        btnClaim.setOnClickListener(v -> {

            String doctorId = etDoctorId.getText().toString().trim();

            if (doctorId.isEmpty()) {
                Toast.makeText(this,
                        "Enter Doctor ID",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            if (FirebaseAuth.getInstance().getCurrentUser() == null) {
                Toast.makeText(this,
                        "User not logged in",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            String uid = FirebaseAuth.getInstance()
                    .getCurrentUser()
                    .getUid();

            FirebaseFirestore.getInstance()
                    .collection("users")
                    .document(uid)
                    .update("mappedDoctorId", doctorId)
                    .addOnSuccessListener(unused -> {

                        Toast.makeText(
                                DoctorClaimActivity.this,
                                "Doctor profile claimed successfully",
                                Toast.LENGTH_SHORT
                        ).show();

                        Intent intent = new Intent(
                                DoctorClaimActivity.this,
                                DoctorDashboardActivity.class
                        );
                        startActivity(intent);
                        finish();
                    })
                    .addOnFailureListener(e -> Toast.makeText(
                            DoctorClaimActivity.this,
                            "Failed to claim profile",
                            Toast.LENGTH_SHORT
                    ).show());
        });
    }
}