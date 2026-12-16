package com.example.cadex;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AlertDialog;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.database.FirebaseDatabase;

public class ProfileActivity extends AppCompatActivity {

    TextView nameText, phoneText, editProfile, patientIdText, copyIdText;
    TextView medicalRecordsCard, myDoctorsCard, appointmentsCard, emergencyContactsCard;
    Button logoutBtn;

    FirebaseAuth auth;
    FirebaseFirestore firestore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Use XML layout
        setContentView(R.layout.activity_profile);

        // Initialize views
        nameText = findViewById(R.id.nameText);
        phoneText = findViewById(R.id.phoneText);
        editProfile = findViewById(R.id.editProfile);
        logoutBtn = findViewById(R.id.logoutBtn);
        patientIdText = findViewById(R.id.patientIdText);
        copyIdText = findViewById(R.id.copyIdText);

        medicalRecordsCard = findViewById(R.id.medicalRecordsCard);
        myDoctorsCard = findViewById(R.id.myDoctorsCard);
        appointmentsCard = findViewById(R.id.medicalDataCard);
        emergencyContactsCard = findViewById(R.id.emergencyCard);

        auth = FirebaseAuth.getInstance();

        if (auth.getCurrentUser() == null) {
            Intent intent = new Intent(this, LoginActivity.class);
            startActivity(intent);
            finish();
            return;
        }

        String userId = auth.getCurrentUser().getUid();
        firestore = FirebaseFirestore.getInstance();

        firestore.collection("users")
                .document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String name = documentSnapshot.getString("name");
                        String phone = documentSnapshot.getString("phone");
                        String patientId = documentSnapshot.getString("cadexId");
                        if (patientId == null || patientId.trim().isEmpty()) {
                            patientId = documentSnapshot.getString("patientId");
                        }

                        if (name != null) nameText.setText(name);
                        if (phone != null) phoneText.setText(phone);
                        if (patientId != null && !patientId.trim().isEmpty()) {
                            patientIdText.setText(patientId);
                        } else {
                            patientIdText.setText("Cadex ID Not Generated");
                        }
                    }
                });

        // Default empty states
        medicalRecordsCard.setText("Add Medical files");
        myDoctorsCard.setText("My Doctors");
        appointmentsCard.setText("Add Medical Data");
        emergencyContactsCard.setText("Add Emergency Data");

        firestore.collection("medicalRecords")
                .document(userId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.exists()) {
                        medicalRecordsCard.setText("Medical files");
                    }
                });

        FirebaseDatabase
                .getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference("medical_records")
                .child(userId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.exists()) {
                        appointmentsCard.setText("Medical Data");
                    }
                });

        firestore.collection("emergencyData")
                .document(userId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.exists()) {
                        emergencyContactsCard.setText("Emergency Data");
                    }
                });

        editProfile.setOnClickListener(v -> {
            Intent intent = new Intent(this, EditProfileActivity.class);
            startActivity(intent);
        });

        copyIdText.setOnClickListener(v -> {
            String idValue = patientIdText.getText().toString().trim();
            if (!idValue.equals("")
                    && !idValue.equalsIgnoreCase("Not Generated")
                    && !idValue.equalsIgnoreCase("Cadex ID Not Generated")) {
                ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                ClipData clip = ClipData.newPlainText("Cadex ID", idValue);
                clipboard.setPrimaryClip(clip);
                Toast.makeText(ProfileActivity.this, "Cadex ID copied", Toast.LENGTH_SHORT).show();
            }
        });

        medicalRecordsCard.setOnClickListener(v -> {
            Intent intent = new Intent(this, MedicalFilesActivity.class);
            startActivity(intent);
        });

        myDoctorsCard.setOnClickListener(v -> {
            Intent intent = new Intent(this, MyDoctorsActivity.class);
            startActivity(intent);
        });

        appointmentsCard.setOnClickListener(v -> {
            Intent intent = new Intent(this, MedicalDataActivity.class);
            startActivity(intent);
        });

        emergencyContactsCard.setOnClickListener(v -> {
            Intent intent = new Intent(this, EmergencyDataActivity.class);
            startActivity(intent);
        });

        // Logout functionality - premium styled dialog
        logoutBtn.setOnClickListener(v -> {
            AlertDialog dialog = new AlertDialog.Builder(ProfileActivity.this)
                    .setTitle("Logout")
                    .setMessage("Are you sure you want to logout?")
                    .setCancelable(true)
                    .setNegativeButton("Cancel", (d, which) -> d.dismiss())
                    .setPositiveButton("Logout", (d, which) -> {
                        auth.signOut();
                        Intent intent = new Intent(ProfileActivity.this, LoginActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        finish();
                    })
                    .create();

            dialog.show();

            // Style buttons (premium look)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(getResources().getColor(android.R.color.holo_red_dark));
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(getResources().getColor(android.R.color.darker_gray));

            // Add slight animation
            if (dialog.getWindow() != null) {
                dialog.getWindow().setWindowAnimations(android.R.style.Animation_Dialog);
            }
        });
    }
}