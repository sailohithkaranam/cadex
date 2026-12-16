package com.example.cadex;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.graphics.Color;
import android.view.ViewGroup;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;

public class EditMedicalActivity extends AppCompatActivity {

    private EditText etFirstName, etLastName, etDob, etPhone, etAddress,
            etOccupation, etReligion,
            etHeight, etWeight, etBmi,
            etEmergencyName, etEmergencyRelation, etEmergencyPhone,
            etSecondaryEmergencyName, etSecondaryEmergencyRelation, etSecondaryEmergencyPhone,
            etConditions, etPastConditions, etMedications,
            etFractures, etSurgeries, etVaccinations, etFamilyHistory, etMentalHistory,
            etInsurance, etInsuranceCompanyName, etPolicyName, etPolicyId, etPolicyRegisteredNumber, etCheckup,
            etDisabilityDetails, etAllergyDetails, etVitaminDetails;

    private Spinner spGender, spBloodGroup, spMaritalStatus, spDisabilities,
            spSmoking, spDrinking, spDrugUse, spAllergies, spVitaminDeficiencies,
            spChronicConditions, spThyroid, spDiabetes, spHypertension, spAsthma, spOrganDonation;
    private Button btnSaveMedical;
    private DatabaseReference medicalRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_edit_medical);

        View root = findViewById(R.id.main);
        if (root != null) {
            ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        }

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            Toast.makeText(this, "Please login again", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        medicalRef = FirebaseDatabase.getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference("medical_records").child(uid);

        initViews();
        setupSpinners();
        setupSaveButton();
        setupBmiAutoCalculation();
        loadExistingData();
    }


    private void initViews() {
        etFirstName = findViewById(R.id.etFirstName);
        etLastName = findViewById(R.id.etLastName);
        etDob = findViewById(R.id.etDob);
        spGender = findViewById(R.id.spGender);
        etPhone = findViewById(R.id.etPhone);
        spBloodGroup = findViewById(R.id.spBloodGroup);
        etAddress = findViewById(R.id.etAddress);
        etOccupation = findViewById(R.id.etOccupation);
        etReligion = findViewById(R.id.etReligion);
        spMaritalStatus = findViewById(R.id.spMaritalStatus);
        etHeight = findViewById(R.id.etHeight);
        etWeight = findViewById(R.id.etWeight);
        etBmi = findViewById(R.id.etBmi);
        spDisabilities = findViewById(R.id.spDisabilities);
        etDisabilityDetails = findViewById(R.id.etDisabilityDetails);
        etEmergencyName = findViewById(R.id.etEmergencyName);
        etEmergencyRelation = findViewById(R.id.etEmergencyRelation);
        etEmergencyPhone = findViewById(R.id.etEmergencyPhone);
        etSecondaryEmergencyName = findViewById(R.id.etSecondaryEmergencyName);
        etSecondaryEmergencyRelation = findViewById(R.id.etSecondaryEmergencyRelation);
        etSecondaryEmergencyPhone = findViewById(R.id.etSecondaryEmergencyPhone);
        spSmoking = findViewById(R.id.spSmoking);
        spDrinking = findViewById(R.id.spDrinking);
        spDrugUse = findViewById(R.id.spDrugUse);
        spAllergies = findViewById(R.id.spAllergies);
        etAllergyDetails = findViewById(R.id.etAllergyDetails);
        spVitaminDeficiencies = findViewById(R.id.spVitaminDeficiencies);
        etVitaminDetails = findViewById(R.id.etVitaminDetails);
        etConditions = findViewById(R.id.etConditions);
        etPastConditions = findViewById(R.id.etPastConditions);
        etMedications = findViewById(R.id.etMedications);
        spChronicConditions = findViewById(R.id.spChronicConditions);
        spThyroid = findViewById(R.id.spThyroid);
        spDiabetes = findViewById(R.id.spDiabetes);
        spHypertension = findViewById(R.id.spHypertension);
        spAsthma = findViewById(R.id.spAsthma);
        etFractures = findViewById(R.id.etFractures);
        etSurgeries = findViewById(R.id.etSurgeries);
        etVaccinations = findViewById(R.id.etVaccinations);
        etFamilyHistory = findViewById(R.id.etFamilyHistory);
        etMentalHistory = findViewById(R.id.etMentalHistory);
        etInsurance = findViewById(R.id.etInsurance);
        etInsuranceCompanyName = findViewById(R.id.etInsuranceCompanyName);
        etPolicyName = findViewById(R.id.etPolicyName);
        etPolicyId = findViewById(R.id.etPolicyId);
        etPolicyRegisteredNumber = findViewById(R.id.etPolicyRegisteredNumber);
        spOrganDonation = findViewById(R.id.spOrganDonation);
        etCheckup = findViewById(R.id.etCheckup);
        btnSaveMedical = findViewById(R.id.btnSaveMedical);
        if (etWeight != null) etWeight.setHint("Weight (kg)");
        if (etHeight != null) etHeight.setHint("Height (inches)");
    }

    private void setupSpinners() {
        setSpinner(spGender, new String[]{"Male","Female","Other"});
        setSpinner(spBloodGroup, new String[]{"A+","A-","B+","B-","AB+","AB-","O+","O-"});
        setSpinner(spMaritalStatus, new String[]{"Yes","No"});
        setSpinner(spDisabilities, new String[]{"No","Yes"});
        setSpinner(spSmoking, new String[]{"No","Yes"});
        setSpinner(spDrinking, new String[]{"No","Yes"});
        setSpinner(spDrugUse, new String[]{"No","Yes"});
        setSpinner(spAllergies, new String[]{"No","Yes"});
        setSpinner(spVitaminDeficiencies, new String[]{"No","Yes"});
        setSpinner(spChronicConditions, new String[]{"No","Yes"});
        setSpinner(spThyroid, new String[]{"No","Yes"});
        setSpinner(spDiabetes, new String[]{"No","Yes"});
        setSpinner(spHypertension, new String[]{"No","Yes"});
        setSpinner(spAsthma, new String[]{"No","Yes"});
        setSpinner(spOrganDonation, new String[]{"No","Yes"});

        if (spDisabilities != null && etDisabilityDetails != null) {
            spDisabilities.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
                public void onItemSelected(android.widget.AdapterView<?> parent, android.view.View view, int position, long id) {
                    etDisabilityDetails.setVisibility(position == 1 ? View.VISIBLE : View.GONE);
                }
                public void onNothingSelected(android.widget.AdapterView<?> parent) {}
            });
        }

        if (spAllergies != null && etAllergyDetails != null) {
            spAllergies.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
                public void onItemSelected(android.widget.AdapterView<?> parent, android.view.View view, int position, long id) {
                    etAllergyDetails.setVisibility(position == 1 ? View.VISIBLE : View.GONE);
                }
                public void onNothingSelected(android.widget.AdapterView<?> parent) {}
            });
        }

        if (spVitaminDeficiencies != null && etVitaminDetails != null) {
            spVitaminDeficiencies.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
                public void onItemSelected(android.widget.AdapterView<?> parent, android.view.View view, int position, long id) {
                    etVitaminDetails.setVisibility(position == 1 ? View.VISIBLE : View.GONE);
                }
                public void onNothingSelected(android.widget.AdapterView<?> parent) {}
            });
        }
    }

    private void setSpinner(Spinner spinner, String[] items) {
        if (spinner == null) return;
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, items) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View view = super.getView(position, convertView, parent);
                if (view instanceof android.widget.TextView) {
                    android.widget.TextView tv = (android.widget.TextView) view;
                    tv.setTextColor(Color.WHITE);
                    tv.setTextSize(16);
                    tv.setPadding(24, 24, 24, 24);
                }
                return view;
            }

            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                View view = super.getDropDownView(position, convertView, parent);
                if (view instanceof android.widget.TextView) {
                    android.widget.TextView tv = (android.widget.TextView) view;
                    tv.setTextColor(Color.WHITE);
                    tv.setBackgroundColor(Color.parseColor("#121212"));
                    tv.setTextSize(16);
                    tv.setPadding(24, 24, 24, 24);
                }
                return view;
            }
        };
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.WHITE));
        spinner.setPopupBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.parseColor("#121212")));
        spinner.setAdapter(adapter);
    }

    private String getSpinnerValue(Spinner spinner) {
        return spinner == null || spinner.getSelectedItem() == null ? "" : spinner.getSelectedItem().toString();
    }

    private void loadExistingData() {
        medicalRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                if (!snapshot.exists()) return;

                String savedFullName = snapshot.child("fullName").getValue(String.class);
                if (savedFullName != null) {
                    String[] parts = savedFullName.trim().split("\\s+", 2);
                    setText(etFirstName, parts[0]);
                    setText(etLastName, parts.length > 1 ? parts[1] : "");
                }
                setText(etDob, snapshot.child("dob").getValue(String.class));
                setSpinnerSelection(spGender, snapshot.child("gender").getValue(String.class));
                setText(etPhone, snapshot.child("phone").getValue(String.class));
                setSpinnerSelection(spBloodGroup, snapshot.child("bloodGroup").getValue(String.class));
                setText(etAddress, snapshot.child("address").getValue(String.class));
                setText(etOccupation, snapshot.child("occupation").getValue(String.class));
                setText(etReligion, snapshot.child("religion").getValue(String.class));
                setSpinnerSelection(spMaritalStatus, snapshot.child("maritalStatus").getValue(String.class));
                setText(etHeight, snapshot.child("height").getValue(String.class));
                if (etHeight != null) etHeight.setHint("Height (inches)");
                setText(etWeight, snapshot.child("weight").getValue(String.class));
                if (etWeight != null) etWeight.setHint("Weight (kg)");
                setText(etBmi, snapshot.child("bmi").getValue(String.class));
                setSpinnerSelection(spDisabilities, snapshot.child("disabilities").getValue(String.class));
                setText(etDisabilityDetails, snapshot.child("disabilityDetails").getValue(String.class));
                setText(etEmergencyName, snapshot.child("emergencyName").getValue(String.class));
                setText(etEmergencyRelation, snapshot.child("emergencyRelation").getValue(String.class));
                setText(etEmergencyPhone, snapshot.child("emergencyPhone").getValue(String.class));
                setText(etSecondaryEmergencyName, snapshot.child("secondaryEmergencyName").getValue(String.class));
                setText(etSecondaryEmergencyRelation, snapshot.child("secondaryEmergencyRelation").getValue(String.class));
                setText(etSecondaryEmergencyPhone, snapshot.child("secondaryEmergencyPhone").getValue(String.class));
                setSpinnerSelection(spSmoking, snapshot.child("smoking").getValue(String.class));
                setSpinnerSelection(spDrinking, snapshot.child("drinking").getValue(String.class));
                setSpinnerSelection(spDrugUse, snapshot.child("drugUse").getValue(String.class));
                setSpinnerSelection(spAllergies, snapshot.child("allergies").getValue(String.class));
                setText(etAllergyDetails, snapshot.child("allergyDetails").getValue(String.class));
                setSpinnerSelection(spVitaminDeficiencies, snapshot.child("vitaminDeficiencies").getValue(String.class));
                setText(etVitaminDetails, snapshot.child("vitaminDetails").getValue(String.class));
                setText(etConditions, snapshot.child("conditions").getValue(String.class));
                setText(etPastConditions, snapshot.child("pastConditions").getValue(String.class));
                setText(etMedications, snapshot.child("medications").getValue(String.class));
                setSpinnerSelection(spChronicConditions, snapshot.child("chronicConditions").getValue(String.class));
                setSpinnerSelection(spThyroid, snapshot.child("thyroid").getValue(String.class));
                setSpinnerSelection(spDiabetes, snapshot.child("diabetes").getValue(String.class));
                setSpinnerSelection(spHypertension, snapshot.child("hypertension").getValue(String.class));
                setSpinnerSelection(spAsthma, snapshot.child("asthma").getValue(String.class));
                setText(etFractures, snapshot.child("fractures").getValue(String.class));
                setText(etSurgeries, snapshot.child("surgeries").getValue(String.class));
                setText(etVaccinations, snapshot.child("vaccinations").getValue(String.class));
                setText(etFamilyHistory, snapshot.child("familyHistory").getValue(String.class));
                setText(etMentalHistory, snapshot.child("mentalHistory").getValue(String.class));
                setText(etInsurance, snapshot.child("insurance").getValue(String.class));
                setText(etInsuranceCompanyName, snapshot.child("insuranceCompanyName").getValue(String.class));
                setText(etPolicyName, snapshot.child("policyName").getValue(String.class));
                setText(etPolicyId, snapshot.child("policyId").getValue(String.class));
                setText(etPolicyRegisteredNumber, snapshot.child("policyRegisteredNumber").getValue(String.class));
                setSpinnerSelection(spOrganDonation, snapshot.child("organDonation").getValue(String.class));
                setText(etCheckup, snapshot.child("checkup").getValue(String.class));
                calculateBmi();
            }

            @Override
            public void onCancelled(DatabaseError error) {
                Toast.makeText(EditMedicalActivity.this, "Load failed: " + error.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setupSaveButton() {
        if (btnSaveMedical != null) {
            btnSaveMedical.setOnClickListener(v -> saveMedicalData());
        }
    }

    private void setupBmiAutoCalculation() {
        android.text.TextWatcher watcher = new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(android.text.Editable s) {
                calculateBmi();
            }
        };

        if (etHeight != null) etHeight.addTextChangedListener(watcher);
        if (etWeight != null) etWeight.addTextChangedListener(watcher);
    }

    private void calculateBmi() {
        try {
            String h = getText(etHeight);
            String w = getText(etWeight);
            if (h.isEmpty() || w.isEmpty()) return;

            double heightInches = Double.parseDouble(h);
            double weightKg = Double.parseDouble(w);
            if (heightInches <= 0) return;

            double heightM = heightInches * 0.0254;
            double bmi = weightKg / (heightM * heightM);
            if (etBmi != null) {
                etBmi.setText(String.format(java.util.Locale.US, "%.2f", bmi));
            }
        } catch (Exception ignored) {
            if (etBmi != null) etBmi.setText("");
        }
    }

    private void saveMedicalData() {
        String firstName = getText(etFirstName);
        String lastName = getText(etLastName);
        String fullName = (firstName + " " + lastName).trim();
        String dob = getText(etDob);
        String gender = getSpinnerValue(spGender);
        String phone = getText(etPhone);
        phone = phone.replaceAll("\\D", "");
        String bloodGroup = getSpinnerValue(spBloodGroup);
        String address = getText(etAddress);
        String occupation = getText(etOccupation);
        String religion = getText(etReligion);
        String maritalStatus = getSpinnerValue(spMaritalStatus);
        String height = getText(etHeight);
        String weight = getText(etWeight);
        String bmi = getText(etBmi);
        String disabilities = getSpinnerValue(spDisabilities);
        String disabilityDetails = getText(etDisabilityDetails);
        String emergencyName = getText(etEmergencyName);
        String emergencyRelation = getText(etEmergencyRelation);
        String emergencyPhone = getText(etEmergencyPhone);
        String secondaryEmergencyName = getText(etSecondaryEmergencyName);
        String secondaryEmergencyRelation = getText(etSecondaryEmergencyRelation);
        String secondaryEmergencyPhone = getText(etSecondaryEmergencyPhone);
        String smoking = getSpinnerValue(spSmoking);
        String drinking = getSpinnerValue(spDrinking);
        String drugUse = getSpinnerValue(spDrugUse);
        String allergies = getSpinnerValue(spAllergies);
        String allergyDetails = getText(etAllergyDetails);
        String vitaminDeficiencies = getSpinnerValue(spVitaminDeficiencies);
        String vitaminDetails = getText(etVitaminDetails);
        String conditions = getText(etConditions);
        String pastConditions = getText(etPastConditions);
        String chronicConditions = getSpinnerValue(spChronicConditions);
        String thyroid = getSpinnerValue(spThyroid);
        String diabetes = getSpinnerValue(spDiabetes);
        String hypertension = getSpinnerValue(spHypertension);
        String asthma = getSpinnerValue(spAsthma);
        String medications = getText(etMedications);
        String fractures = getText(etFractures);
        String surgeries = getText(etSurgeries);
        String vaccinations = getText(etVaccinations);
        String familyHistory = getText(etFamilyHistory);
        String mentalHistory = getText(etMentalHistory);
        String insurance = getText(etInsurance);
        String insuranceCompanyName = getText(etInsuranceCompanyName);
        String policyName = getText(etPolicyName);
        String policyId = getText(etPolicyId);
        String policyRegisteredNumber = getText(etPolicyRegisteredNumber);
        String organDonation = getSpinnerValue(spOrganDonation);
        String checkup = getText(etCheckup);
        String lastUpdate = new java.text.SimpleDateFormat("dd/MM/yyyy hh:mm a", java.util.Locale.getDefault())
                .format(new java.util.Date());

        if (firstName.isEmpty()) {
            Toast.makeText(this, "Enter first name", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!phone.matches("\\d{10}")) {
            Toast.makeText(this, "Enter valid 10 digit phone number", Toast.LENGTH_SHORT).show();
            return;
        }

        HashMap<String, Object> map = new HashMap<>();
        map.put("fullName", fullName);
        map.put("dob", dob);
        map.put("gender", gender);
        map.put("phone", phone);
        map.put("bloodGroup", bloodGroup);
        map.put("address", address);
        map.put("occupation", occupation);
        map.put("religion", religion);
        map.put("maritalStatus", maritalStatus);
        map.put("height", height);
        map.put("weight", weight);
        map.put("bmi", bmi);
        map.put("disabilities", disabilities);
        map.put("disabilityDetails", disabilityDetails);
        map.put("emergencyName", emergencyName);
        map.put("emergencyRelation", emergencyRelation);
        map.put("emergencyPhone", emergencyPhone);
        map.put("secondaryEmergencyName", secondaryEmergencyName);
        map.put("secondaryEmergencyRelation", secondaryEmergencyRelation);
        map.put("secondaryEmergencyPhone", secondaryEmergencyPhone);
        map.put("smoking", smoking);
        map.put("drinking", drinking);
        map.put("drugUse", drugUse);
        map.put("allergies", allergies);
        map.put("allergyDetails", allergyDetails);
        map.put("vitaminDeficiencies", vitaminDeficiencies);
        map.put("vitaminDetails", vitaminDetails);
        map.put("conditions", conditions);
        map.put("pastConditions", pastConditions);
        map.put("chronicConditions", chronicConditions);
        map.put("thyroid", thyroid);
        map.put("diabetes", diabetes);
        map.put("hypertension", hypertension);
        map.put("asthma", asthma);
        map.put("medications", medications);
        map.put("fractures", fractures);
        map.put("surgeries", surgeries);
        map.put("vaccinations", vaccinations);
        map.put("familyHistory", familyHistory);
        map.put("mentalHistory", mentalHistory);
        map.put("insurance", insurance);
        map.put("insuranceCompanyName", insuranceCompanyName);
        map.put("policyName", policyName);
        map.put("policyId", policyId);
        map.put("policyRegisteredNumber", policyRegisteredNumber);
        map.put("organDonation", organDonation);
        map.put("checkup", checkup);
        map.put("lastUpdate", lastUpdate);
        map.put("updatedAt", System.currentTimeMillis());
        map.put("lastUpdatedScreen", "EditMedicalActivity");

        medicalRef.setValue(map)
                .addOnSuccessListener(unused -> {
                    HistoryLogger.logUpdate("EditMedicalActivity");
                    Toast.makeText(EditMedicalActivity.this, "Medical data saved successfully", Toast.LENGTH_SHORT).show();
                    setResult(RESULT_OK);
                    finish();
                })
                .addOnFailureListener(e -> Toast.makeText(EditMedicalActivity.this, "Save failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void setText(EditText editText, String value) {
        if (editText != null && value != null) {
            editText.setText(value);
        }
    }

    private String getText(EditText editText) {
        return editText == null ? "" : editText.getText().toString().trim();
    }

    private void setSpinnerSelection(Spinner spinner, String value) {
        if (spinner == null || value == null) return;
        for (int i = 0; i < spinner.getCount(); i++) {
            if (value.equalsIgnoreCase(String.valueOf(spinner.getItemAtPosition(i)))) {
                spinner.setSelection(i);
                break;
            }
        }
    }
}