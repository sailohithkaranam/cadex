package com.example.cadex;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import android.app.DatePickerDialog;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FieldValue;

public class EditProfileActivity extends AppCompatActivity {

    EditText nameInput, phoneInput, emailInput, genderInput, dobInput;
    Button saveBtn;

    FirebaseAuth auth;
    FirebaseFirestore firestore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_profile);

        nameInput = findViewById(R.id.nameInput);
        phoneInput = findViewById(R.id.phoneInput);
        emailInput = findViewById(R.id.emailInput);
        genderInput = findViewById(R.id.genderInput);
        dobInput = findViewById(R.id.dobInput);
        saveBtn = findViewById(R.id.saveBtn);

        auth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();

        if (auth.getCurrentUser() != null) {
            String userId = auth.getCurrentUser().getUid();

            firestore.collection("users")
                    .document(userId)
                    .get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            String name = documentSnapshot.getString("name");
                            String phone = documentSnapshot.getString("phone");
                            String email = documentSnapshot.getString("email");
                            String gender = documentSnapshot.getString("gender");
                            String dob = documentSnapshot.getString("dob");

                            if (name != null) nameInput.setText(name);
                            if (phone != null) phoneInput.setText(phone);
                            if (email != null) emailInput.setText(email);
                            if (gender != null) genderInput.setText(gender);
                            if (dob != null) dobInput.setText(dob);
                        }
                    });
        }

        dobInput.setOnClickListener(v -> {
            Calendar calendar = Calendar.getInstance();
            DatePickerDialog dialog = new DatePickerDialog(
                    EditProfileActivity.this,
                    (view, year, month, dayOfMonth) -> {
                        String day = String.format(java.util.Locale.getDefault(), "%02d", dayOfMonth);
                        String mon = String.format(java.util.Locale.getDefault(), "%02d", month + 1);
                        dobInput.setText(day + "/" + mon + "/" + year);
                    },
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH)
            );
            dialog.show();
        });

        saveBtn.setOnClickListener(v -> {
            if (auth.getCurrentUser() == null) {
                finish();
                return;
            }

            String name = nameInput.getText().toString().trim();
            String phone = phoneInput.getText().toString().trim();
            String email = emailInput.getText().toString().trim();
            String gender = genderInput.getText().toString().trim();
            String dob = dobInput.getText().toString().trim();
            String userId = auth.getCurrentUser().getUid();

            Map<String, Object> updates = new HashMap<>();
            updates.put("name", name);
            updates.put("phone", phone);
            updates.put("email", email);
            updates.put("gender", gender);
            updates.put("dob", dob);
            updates.put("updatedAt", FieldValue.serverTimestamp());
            updates.put("lastUpdatedScreen", "EditProfileActivity");

            firestore.collection("users")
                    .document(userId)
                    .update(updates)
                    .addOnSuccessListener(unused -> {
                        HistoryLogger.logUpdate("EditProfileActivity");
                        Toast.makeText(this, "Profile Updated", Toast.LENGTH_SHORT).show();
                        finish();
                    })
                    .addOnFailureListener(e -> Toast.makeText(EditProfileActivity.this, "Update failed", Toast.LENGTH_SHORT).show());
        });
    }
}