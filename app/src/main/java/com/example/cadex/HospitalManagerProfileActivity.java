package com.example.cadex;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class HospitalManagerProfileActivity extends AppCompatActivity {

    private TextView tvName, tvEmail, tvHospitalName, tvHospitalId;
    private Button btnLogout;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_hospital_manager_profile);

        tvName = findViewById(R.id.tvName);
        tvEmail = findViewById(R.id.tvEmail);
        tvHospitalName = findViewById(R.id.tvHospitalName);
        tvHospitalId = findViewById(R.id.tvHospitalId);
        btnLogout = findViewById(R.id.btnLogout);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        if (user != null) {
            FirebaseFirestore.getInstance()
                    .collection("users")
                    .document(user.getUid())
                    .get()
                    .addOnSuccessListener(document -> {
                        tvName.setText("Name: " + document.getString("name"));
                        tvEmail.setText("Email: " + document.getString("email"));
                        tvHospitalId.setText("Hospital ID: " + document.getString("hospitalId"));
                    });
        }

        btnLogout.setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();

            Intent intent = new Intent(
                    HospitalManagerProfileActivity.this,
                    LoginActivity.class
            );

            intent.addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK |
                            Intent.FLAG_ACTIVITY_CLEAR_TASK
            );

            startActivity(intent);
            finish();
        });

        BottomNavigationView bottomNav = findViewById(R.id.bottomNavigation);

        if (bottomNav != null) {
            bottomNav.setSelectedItemId(R.id.nav_profile);

            bottomNav.setOnItemSelectedListener(item -> {

                if (item.getItemId() == R.id.nav_profile) {
                    return true;
                }

                if (item.getItemId() == R.id.nav_patients) {
                    startActivity(new Intent(
                            HospitalManagerProfileActivity.this,
                            HospitalManagerDashboardActivity.class
                    ));
                    overridePendingTransition(0, 0);
                    return true;
                }

                return false;
            });
        }
    }
}