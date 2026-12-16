package com.example.cadex;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FieldValue;
import java.util.HashMap;
import java.util.Map;

public class EmergencyDataActivity extends AppCompatActivity {

    EditText contactNameInput, contactNumberInput, contactAddressInput, relationInput, addressInput, occupationInput;
    Button saveBtn;
    String userId;
    FirebaseAuth auth;
    FirebaseFirestore firestore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_emergency_data);

        contactNameInput = findViewById(R.id.contactNameInput);
        contactNumberInput = findViewById(R.id.contactNumberInput);
        contactAddressInput = findViewById(R.id.contactAddressInput);
        relationInput = findViewById(R.id.relationInput);
        addressInput = findViewById(R.id.addressInput);
        occupationInput = findViewById(R.id.occupationInput);
        saveBtn = findViewById(R.id.saveEmergencyBtn);
        auth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();

        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "Please login again", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        userId = auth.getCurrentUser().getUid();

        // Auto-fill saved emergency data
        firestore.collection("emergencyData")
                .document(userId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.exists()) {
                        String address = snapshot.getString("address");
                        String contactName = snapshot.getString("contactName");
                        String contactNumber = snapshot.getString("contactNumber");
                        String contactAddress = snapshot.getString("contactAddress");
                        String occupation = snapshot.getString("occupation");
                        String relation = snapshot.getString("relation");

                        if (address != null) addressInput.setText(address);
                        if (contactName != null) contactNameInput.setText(contactName);
                        if (contactNumber != null) contactNumberInput.setText(contactNumber);
                        if (contactAddress != null) contactAddressInput.setText(contactAddress);
                        if (occupation != null) occupationInput.setText(occupation);
                        if (relation != null) relationInput.setText(relation);

                        saveBtn.setText("Update Emergency Data");
                    }
                });

        saveBtn.setOnClickListener(v -> {
            String contactName = contactNameInput.getText().toString().trim();
            String contactNumber = contactNumberInput.getText().toString().trim();
            String contactAddress = contactAddressInput.getText().toString().trim();
            String relation = relationInput.getText().toString().trim();
            String address = addressInput.getText().toString().trim();
            String occupation = occupationInput.getText().toString().trim();

            if (contactName.isEmpty() || contactNumber.isEmpty() || contactAddress.isEmpty() || relation.isEmpty() || address.isEmpty() || occupation.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            if (contactNumber.length() != 10) {
                Toast.makeText(this, "Contact number must be 10 digits", Toast.LENGTH_SHORT).show();
                return;
            }

            Map<String, Object> data = new HashMap<>();
            data.put("contactName", contactName);
            data.put("contactNumber", contactNumber);
            data.put("contactAddress", contactAddress);
            data.put("relation", relation);
            data.put("address", address);
            data.put("occupation", occupation);
            data.put("updatedAt", FieldValue.serverTimestamp());
            data.put("lastUpdatedScreen", "EmergencyDataActivity");

            firestore.collection("emergencyData")
                    .document(userId)
                    .set(data)
                    .addOnSuccessListener(unused -> {
                        HistoryLogger.logUpdate("EmergencyDataActivity");
                        Toast.makeText(EmergencyDataActivity.this, "Emergency Data Updated", Toast.LENGTH_SHORT).show();
                        finish();
                    })
                    .addOnFailureListener(e ->
                            Toast.makeText(EmergencyDataActivity.this, "Save failed", Toast.LENGTH_SHORT).show());
        });
    }
}