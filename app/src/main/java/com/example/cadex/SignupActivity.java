package com.example.cadex;

import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.auth.FirebaseAuth;
import java.util.HashMap;
import java.util.Map;
import android.app.DatePickerDialog;
import java.util.Calendar;
import java.util.Locale;
import java.util.Date;
import android.app.ProgressDialog;

public class SignupActivity extends AppCompatActivity {

    EditText name, email, password, phone, dob, hospitalId;
    Spinner role, gender;
    Button signup;
    FirebaseAuth mAuth = FirebaseAuth.getInstance();
    FirebaseFirestore db = FirebaseFirestore.getInstance();
    private static final String BASE_PREFIX = "CDX";

    private ProgressDialog progressDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup);

        progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Processing...");
        progressDialog.setCancelable(false);

        name = findViewById(R.id.name);
        email = findViewById(R.id.email);
        password = findViewById(R.id.password);
        phone = findViewById(R.id.phone);
        dob = findViewById(R.id.dob);
        hospitalId = findViewById(R.id.hospitalId);
        hospitalId.setVisibility(android.view.View.GONE);
        role = findViewById(R.id.roleSpinner);
        gender = findViewById(R.id.genderSpinner);
        signup = findViewById(R.id.signupBtn);

        role.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, android.view.View view, int position, long id) {
                String selectedRole = parent.getItemAtPosition(position).toString();

                if (selectedRole.equalsIgnoreCase("Hospital Manager")) {
                    gender.setEnabled(false);
                    gender.setAlpha(0.5f);
                    hospitalId.setVisibility(android.view.View.VISIBLE);
                } else {
                    gender.setEnabled(true);
                    gender.setAlpha(1.0f);
                    hospitalId.setVisibility(android.view.View.GONE);
                    hospitalId.setText("");
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        dob.setOnClickListener(v -> {
            Calendar calendar = Calendar.getInstance();

            DatePickerDialog dialog = new DatePickerDialog(
                    SignupActivity.this,
                    (view, year, month, dayOfMonth) -> {
                        String day = String.format(java.util.Locale.getDefault(), "%02d", dayOfMonth);
                        String mon = String.format(java.util.Locale.getDefault(), "%02d", month + 1);
                        dob.setText(day + "/" + mon + "/" + year);
                    },
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH)
            );

            dialog.show();
        });


        signup.setOnClickListener(v -> {
            progressDialog.show();

            String n = name.getText().toString();
            String e = email.getText().toString();
            String p = password.getText().toString();
            String ph = phone.getText().toString().trim();
            String d = dob.getText().toString().trim();
            String r = role.getSelectedItem().toString();
            String g = gender.getSelectedItem().toString();
            String hospitalIdValue = hospitalId.getText().toString().trim();

            if (n.isEmpty() || e.isEmpty() || p.isEmpty() || ph.isEmpty() || d.isEmpty()) {
                progressDialog.dismiss();
                Toast.makeText(SignupActivity.this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                return;
            } else if (ph.length() != 10) {
                progressDialog.dismiss();
                Toast.makeText(SignupActivity.this, "Phone number must be 10 digits", Toast.LENGTH_SHORT).show();
                return;
            } else if (p.length() < 6) {
                progressDialog.dismiss();
                Toast.makeText(SignupActivity.this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show();
                return;
            } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(e).matches()) {
                progressDialog.dismiss();
                Toast.makeText(SignupActivity.this, "Invalid email format", Toast.LENGTH_SHORT).show();
                return;
            }

            if (r.equalsIgnoreCase("Hospital Manager") && hospitalIdValue.isEmpty()) {
                progressDialog.dismiss();
                Toast.makeText(SignupActivity.this,
                        "Please enter Hospital ID",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            int age = calculateAge(d);

            if (age < 16) {
                progressDialog.dismiss();
                Toast.makeText(SignupActivity.this,
                        "Age requirement not satisfied",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            // Direct signup without OTP
            mAuth.createUserWithEmailAndPassword(e, p)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {

                            if (mAuth.getCurrentUser() != null) {

                                mAuth.getCurrentUser().sendEmailVerification()
                                        .addOnCompleteListener(emailTask -> {

                                            if (emailTask.isSuccessful()) {

                                                Toast.makeText(SignupActivity.this,
                                                        "Verification email sent. Please verify your email before logging in.",
                                                        Toast.LENGTH_LONG).show();

                                                signUpUser(e, p, n, ph, d, r, g, hospitalIdValue);

                                            } else {
                                                progressDialog.dismiss();

                                                Toast.makeText(SignupActivity.this,
                                                        "Failed to send verification email",
                                                        Toast.LENGTH_LONG).show();
                                            }
                                        });

                            } else {
                                progressDialog.dismiss();

                                Toast.makeText(SignupActivity.this,
                                        "User authentication failed",
                                        Toast.LENGTH_LONG).show();
                            }

                        } else {
                            progressDialog.dismiss();
                            Toast.makeText(SignupActivity.this,
                                    "Signup Failed: " + task.getException().getMessage(),
                                    Toast.LENGTH_LONG).show();
                        }
                    });
        });
    }

    private String generateCadexId(String role) {
        long timePart = System.currentTimeMillis() % 1000000;
        int randomPart = new java.util.Random().nextInt(900) + 100;

        String rolePrefix = "P";
        if (role != null) {
            String lower = role.toLowerCase(Locale.getDefault());
            if (lower.contains("doctor")) {
                rolePrefix = "D";
            } else if (lower.contains("helper")) {
                rolePrefix = "H";
            } else if (lower.contains("hospital manager")) {
                rolePrefix = "M";
            } else if (lower.contains("patient")) {
                rolePrefix = "P";
            }
        }

        return BASE_PREFIX + rolePrefix + String.format(Locale.getDefault(), "%06d%03d", timePart, randomPart);
    }

    private void signUpUser(String email, String password, String n, String ph,
                            String d, String r, String g, String hospitalIdValue) {

        progressDialog.show();

        if (mAuth.getCurrentUser() == null) {
            progressDialog.dismiss();
            Toast.makeText(this, "User not authenticated", Toast.LENGTH_SHORT).show();
            return;
        }
        String userId = mAuth.getCurrentUser().getUid();
        String cadexId = generateCadexId(r);
        boolean isDoctor = r.toLowerCase().contains("doctor");

        Map<String, Object> user = new HashMap<>();
        user.put("name", n);
        user.put("email", email);
        user.put("phone", ph);
        user.put("gender", g);
        user.put("dob", d);
        user.put("role", r);
        user.put("cadexId", cadexId);
        user.put("uid", userId);
        user.put("createdAt", System.currentTimeMillis());
        user.put("isDoctor", isDoctor);
        user.put("mappedDoctorId", "");
        user.put("emailVerified", false);
        if (r.equalsIgnoreCase("Hospital Manager")) {
            user.put("hospitalId", hospitalIdValue);
        }

        db.collection("users").document(userId).set(user)
                .addOnSuccessListener(unused -> {
                    progressDialog.dismiss();
                    Toast.makeText(SignupActivity.this,
                            "Signup Successful. Please verify your email before login.",
                            Toast.LENGTH_LONG).show();

                    if (isDoctor) {
                        android.content.Intent intent =
                                new android.content.Intent(SignupActivity.this, DoctorClaimActivity.class);
                        startActivity(intent);
                    }

                    finish();
                })
                .addOnFailureListener(e1 -> {
                    progressDialog.dismiss();
                    Toast.makeText(SignupActivity.this,
                            "Error: " + e1.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
    }
    private int calculateAge(String dobText) {
        try {
            String[] parts = dobText.split("/");

            int day = Integer.parseInt(parts[0]);
            int month = Integer.parseInt(parts[1]) - 1;
            int year = Integer.parseInt(parts[2]);

            Calendar dobCalendar = Calendar.getInstance();
            dobCalendar.set(year, month, day);

            Calendar today = Calendar.getInstance();

            int age = today.get(Calendar.YEAR) - dobCalendar.get(Calendar.YEAR);

            if (today.get(Calendar.DAY_OF_YEAR) < dobCalendar.get(Calendar.DAY_OF_YEAR)) {
                age--;
            }

            return age;

        } catch (Exception e) {
            return 0;
        }
    }
}