package com.example.cadex;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class EditHelperProfileActivity extends AppCompatActivity {

    private EditText etName, etEmail, etGender, etDob, etPhone, etLicense;
    private Button btnSave;

    private FirebaseFirestore firestore;
    private String userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_helper_profile);

        // Initialize views
        etName = findViewById(R.id.etName);
        etEmail = findViewById(R.id.etEmail);
        etGender = findViewById(R.id.etGender);
        etDob = findViewById(R.id.etDob);
        etPhone = findViewById(R.id.etPhone);
        etLicense = findViewById(R.id.etLicense);
        btnSave = findViewById(R.id.btnSave);

        // Firebase
        firestore = FirebaseFirestore.getInstance();

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        userId = FirebaseAuth.getInstance().getCurrentUser().getUid();

        // Load existing data
        firestore.collection("users").document(userId)
                .get()
                .addOnSuccessListener(document -> {
                    if (document.exists()) {
                        etName.setText(document.getString("name"));
                        etEmail.setText(document.getString("email"));
                        etGender.setText(document.getString("gender"));
                        etDob.setText(document.getString("dob"));
                        etPhone.setText(document.getString("phone"));
                        etLicense.setText(document.getString("licenseNumber"));
                    }
                });

        // Save updates
        btnSave.setOnClickListener(v -> {

            String name = etName.getText().toString().trim();
            String email = etEmail.getText().toString().trim();
            String gender = etGender.getText().toString().trim();
            String dob = etDob.getText().toString().trim();
            String phone = etPhone.getText().toString().trim();
            String license = etLicense.getText().toString().trim();

            if (name.isEmpty() || email.isEmpty()) {
                Toast.makeText(this, "Name and Email required", Toast.LENGTH_SHORT).show();
                return;
            }

            firestore.collection("users").document(userId)
                    .update(
                            "name", name,
                            "email", email,
                            "gender", gender,
                            "dob", dob,
                            "phone", phone,
                            "licenseNumber", license
                    )
                    .addOnSuccessListener(unused -> {
                        Toast.makeText(this, "Profile Updated", Toast.LENGTH_SHORT).show();
                        finish(); // go back to profile
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(this, "Update Failed", Toast.LENGTH_SHORT).show();
                    });
        });
    }
}