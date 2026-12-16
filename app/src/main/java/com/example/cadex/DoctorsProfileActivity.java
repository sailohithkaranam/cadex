package com.example.cadex;

import android.content.Intent;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import android.content.ClipboardManager;
import android.content.ClipData;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.view.View;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.DataSnapshot;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AlertDialog;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.ArrayList;



public class DoctorsProfileActivity extends AppCompatActivity {

    TextView tvName, tvEmail;
    TextView tvGender, tvDob, tvCadexId, tvPhone, tvHospital, tvSpecialization;
    Button btnLogout, btnEditProfile;
    ImageView btnCopyCadex;
    LinearLayout patientsContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_doctors_profile);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        tvName = findViewById(R.id.tvName);
        tvEmail = findViewById(R.id.tvEmail);
        tvGender = findViewById(R.id.tvGender);
        tvDob = findViewById(R.id.tvDob);
        tvCadexId = findViewById(R.id.tvCadexId);
        tvPhone = findViewById(R.id.tvPhone);
        tvHospital = findViewById(R.id.tvHospital);
        tvSpecialization = findViewById(R.id.tvSpecialization);
        btnLogout = findViewById(R.id.btnLogout);
        btnEditProfile = findViewById(R.id.btnEditProfile);
        btnCopyCadex = findViewById(R.id.btnCopyCadex);
        patientsContainer = findViewById(R.id.patientsContainer);
        patientsContainer.setOnClickListener(v -> {
            Intent intent = new Intent(DoctorsProfileActivity.this, DoctorPatientsActivity.class);
            startActivity(intent);
        });
        TextView tv = new TextView(this);
        tv.setText("View Patients");
        tv.setTextSize(16);
        tv.setTextColor(getResources().getColor(android.R.color.white));
        tv.setPadding(20, 20, 20, 20);
        patientsContainer.addView(tv);

        btnCopyCadex.setOnClickListener(v -> {
            String cadexId = tvCadexId.getText().toString();

            if (!cadexId.isEmpty()) {
                ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                ClipData clip = ClipData.newPlainText("Cadex ID", cadexId);
                clipboard.setPrimaryClip(clip);

                Toast.makeText(this, "Cadex ID copied", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "No Cadex ID to copy", Toast.LENGTH_SHORT).show();
            }
        });

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();

        // Load doctor data from Firestore
        FirebaseFirestore.getInstance()
                .collection("users")
                .document(userId)
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        tvName.setText(doc.getString("name"));
                        tvEmail.setText(doc.getString("email"));
                        tvGender.setText(doc.getString("gender"));
                        tvDob.setText(doc.getString("dob"));
                        tvCadexId.setText(doc.getString("cadexId"));
                        tvPhone.setText(doc.getString("phone"));


                        String tempDoctorId = doc.getString("mappedDoctorId");

                        if (tempDoctorId != null) {
                            tempDoctorId = tempDoctorId.trim();
                        }

                        final String doctorId = tempDoctorId;

                        if (doctorId != null && !doctorId.isEmpty()) {

                            DatabaseReference rootRef = FirebaseDatabase
                                    .getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/")
                                    .getReference();

                            rootRef.child("doctors")
                                    .child(doctorId)
                                    .child("hospitalId")
                                    .get()
                                    .addOnSuccessListener(hospitalIdSnap -> {

                                        if (hospitalIdSnap.exists()) {

                                            String hospitalId = hospitalIdSnap.getValue(String.class);

                                            rootRef.child("hospitals")
                                                    .child(hospitalId)
                                                    .get()
                                                    .addOnSuccessListener(hospitalSnap -> {

                                                        if (hospitalSnap.exists()) {

                                                            String name = hospitalSnap.child("name").getValue(String.class);
                                                            String address = hospitalSnap.child("address").getValue(String.class);

                                                            if (name == null) name = "Unknown Hospital";
                                                            if (address == null) address = "Address not available";

                                                            tvHospital.setText(name + " • " + address);

                                                            // set specialization separately
                                                            rootRef.child("doctors")
                                                                    .child(doctorId)
                                                                    .child("specialization")
                                                                    .get()
                                                                    .addOnSuccessListener(specSnap -> {
                                                                        String specialization = specSnap.getValue(String.class);
                                                                        if (specialization == null) specialization = "Specialization not available";
                                                                        tvSpecialization.setText(specialization);
                                                                    })
                                                                    .addOnFailureListener(e -> {
                                                                        tvSpecialization.setText("Specialization not available");
                                                                    });
                                                        } else {
                                                            tvHospital.setText("Hospital not found");
                                                        }
                                                    });

                                        } else {
                                            tvHospital.setText("No hospital linked");
                                        }

                                    })
                                    .addOnFailureListener(e -> tvHospital.setText("Error"));

                        } else {
                            tvHospital.setText("No doctor ID");
                        }
                    }
                });

        btnEditProfile.setOnClickListener(v -> {
            Intent intent = new Intent(this, EditProfileActivity.class);
            startActivity(intent);
        });

        btnLogout.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("Logout")
                    .setMessage("Are you sure you want to logout?")
                    .setPositiveButton("Logout", (dialog, which) -> {
                        FirebaseAuth.getInstance().signOut();
                        Toast.makeText(this, "Logged out", Toast.LENGTH_SHORT).show();

                        Intent intent = new Intent(this, LoginActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });
    }
}