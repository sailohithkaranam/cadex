package com.example.cadex;

import android.content.Intent;
import android.graphics.pdf.PdfDocument;
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import android.os.Build;
import android.content.ContentValues;
import android.net.Uri;
import android.provider.MediaStore;

import android.widget.TextView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.io.File;
import java.io.FileOutputStream;

public class MedicalDataActivity extends AppCompatActivity {

    private LinearLayout[] sections;
    private DatabaseReference medicalRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_medical_data);

        View root = findViewById(R.id.main);
        if (root != null) {
            ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
                Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
                return insets;
            });
        }

        sections = new LinearLayout[]{
                findViewById(R.id.contentPersonal),
                findViewById(R.id.contentPhysical),
                findViewById(R.id.contentEmergency),
                findViewById(R.id.contentLifestyle),
                findViewById(R.id.contentAllergies),
                findViewById(R.id.contentConditions),
                findViewById(R.id.contentHistory),
                findViewById(R.id.contentInsurance),
                findViewById(R.id.contentRecords)
        };

        setupSection(R.id.headerPersonal, R.id.contentPersonal, R.id.arrowPersonal);
        setupSection(R.id.headerPhysical, R.id.contentPhysical, R.id.arrowPhysical);
        setupSection(R.id.headerEmergency, R.id.contentEmergency, R.id.arrowEmergency);
        setupSection(R.id.headerLifestyle, R.id.contentLifestyle, R.id.arrowLifestyle);
        setupSection(R.id.headerAllergies, R.id.contentAllergies, R.id.arrowAllergies);
        setupSection(R.id.headerConditions, R.id.contentConditions, R.id.arrowConditions);
        setupSection(R.id.headerHistory, R.id.contentHistory, R.id.arrowHistory);
        setupSection(R.id.headerInsurance, R.id.contentInsurance, R.id.arrowInsurance);
        setupSection(R.id.headerRecords, R.id.contentRecords, R.id.arrowRecords);

        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
            medicalRef = FirebaseDatabase.getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference("medical_records").child(uid);
        }

        openDefaultSection();
        loadMedicalData();
        setupButtons();
    }

    private void setupButtons() {
        ImageButton editButton = findViewById(R.id.btnEditMedical);
        ImageButton pdfButton = findViewById(R.id.btnDownloadPdf);

        if (editButton != null) {
            editButton.setOnClickListener(v -> {
                startActivity(new Intent(this, EditMedicalActivity.class));
            });
        }

        if (pdfButton != null) {
            pdfButton.setOnClickListener(v -> generatePdf());
        }
    }

    private void setupSection(int headerId, int contentId, int arrowId) {
        View header = findViewById(headerId);
        LinearLayout content = findViewById(contentId);
        View arrow = findViewById(arrowId);

        if (header == null || content == null) return;

        header.setOnClickListener(v -> {
            boolean isOpen = content.getVisibility() == View.VISIBLE;
            closeAllSections();

            if (!isOpen) {
                content.setVisibility(View.VISIBLE);
                if (arrow != null) {
                    arrow.animate().rotation(180f).setDuration(220).start();
                }
            } else {
                if (arrow != null) {
                    arrow.animate().rotation(0f).setDuration(220).start();
                }
            }
        });
    }

    private void closeAllSections() {
        int[] arrows = {
                R.id.arrowPersonal, R.id.arrowPhysical, R.id.arrowEmergency,
                R.id.arrowLifestyle, R.id.arrowAllergies, R.id.arrowConditions,
                R.id.arrowHistory, R.id.arrowInsurance, R.id.arrowRecords
        };

        for (LinearLayout section : sections) {
            if (section != null) section.setVisibility(View.GONE);
        }

        for (int id : arrows) {
            View arrow = findViewById(id);
            if (arrow != null) arrow.setRotation(0f);
        }
    }

    private void openDefaultSection() {
        LinearLayout first = findViewById(R.id.contentPersonal);
        View arrow = findViewById(R.id.arrowPersonal);
        if (first != null) first.setVisibility(View.VISIBLE);
        if (arrow != null) arrow.setRotation(180f);
    }

    private void loadMedicalData() {
        if (medicalRef == null) return;

        medicalRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                if (!snapshot.exists()) return;

                setTextByLabel("Full Name:", snapshot.child("fullName").getValue(String.class));
                setTextByLabel("Date of Birth:", snapshot.child("dob").getValue(String.class));
                setTextByLabel("Gender:", snapshot.child("gender").getValue(String.class));
                setTextByLabel("Blood Group:", snapshot.child("bloodGroup").getValue(String.class));
                setTextByLabel("Phone Number:", snapshot.child("phone").getValue(String.class));
                setTextByLabel("Address:", snapshot.child("address").getValue(String.class));
                setTextByLabel("Occupation:", snapshot.child("occupation").getValue(String.class));
                setTextByLabel("Religion:", snapshot.child("religion").getValue(String.class));
                setTextByLabel("Marital Status:", snapshot.child("maritalStatus").getValue(String.class));

                setTextByLabel("Height:", snapshot.child("height").getValue(String.class));
                setTextByLabel("Weight:", snapshot.child("weight").getValue(String.class));
                setTextByLabel("BMI:", snapshot.child("bmi").getValue(String.class));
                setTextByLabel("Disabilities:", snapshot.child("disabilities").getValue(String.class));

                setTextByLabel("Emergency Contact Name:", snapshot.child("emergencyName").getValue(String.class));
                setTextByLabel("Relation to Emergency Contact:", snapshot.child("emergencyRelation").getValue(String.class));
                setTextByLabel("Emergency Contact Number:", snapshot.child("emergencyPhone").getValue(String.class));
                setTextByLabel("Secondary Emergency Contact Name:", snapshot.child("secondaryEmergencyName").getValue(String.class));
                setTextByLabel("Relation to Secondary Contact:", snapshot.child("secondaryEmergencyRelation").getValue(String.class));
                setTextByLabel("Secondary Emergency Contact Number:", snapshot.child("secondaryEmergencyPhone").getValue(String.class));

                setTextByLabel("Smoking:", snapshot.child("smoking").getValue(String.class));
                setTextByLabel("Drinking:", snapshot.child("drinking").getValue(String.class));
                setTextByLabel("Previous Drug Use:", snapshot.child("drugUse").getValue(String.class));

                setTextByLabel("Allergies:", snapshot.child("allergies").getValue(String.class));
                setTextByLabel("Vitamin Deficiencies:", snapshot.child("vitaminDeficiencies").getValue(String.class));

                setTextByLabel("Current Medical Conditions:", snapshot.child("conditions").getValue(String.class));
                setTextByLabel("Past Medical Conditions:", snapshot.child("pastConditions").getValue(String.class));
                setTextByLabel("Current Medications:", snapshot.child("medications").getValue(String.class));
                setTextByLabel("Chronic Conditions:", snapshot.child("chronicConditions").getValue(String.class));
                setTextByLabel("Thyroid Condition:", snapshot.child("thyroid").getValue(String.class));
                setTextByLabel("Prone to Diabetes:", snapshot.child("diabetes").getValue(String.class));
                setTextByLabel("Hypertension:", snapshot.child("hypertension").getValue(String.class));
                setTextByLabel("Asthma:", snapshot.child("asthma").getValue(String.class));

                setTextByLabel("Previous Fractures:", snapshot.child("fractures").getValue(String.class));
                setTextByLabel("Previous Surgeries:", snapshot.child("surgeries").getValue(String.class));
                setTextByLabel("Previous Vaccinations:", snapshot.child("vaccinations").getValue(String.class));
                setTextByLabel("Family Medical History:", snapshot.child("familyHistory").getValue(String.class));
                setTextByLabel("Anxiety / Depression History:", snapshot.child("mentalHistory").getValue(String.class));

                setTextByLabel("Insurance Data:", snapshot.child("insurance").getValue(String.class));
                setTextByLabel("Insurance Company Name:", snapshot.child("insuranceCompanyName").getValue(String.class));
                setTextByLabel("Policy Name:", snapshot.child("policyName").getValue(String.class));
                setTextByLabel("Policy ID:", snapshot.child("policyId").getValue(String.class));
                setTextByLabel("Registered Number for that Policy:", snapshot.child("policyRegisteredNumber").getValue(String.class));
                setTextByLabel("Organ Donation Status:", snapshot.child("organDonation").getValue(String.class));

                setTextByLabel("Last Date of Check-up:", snapshot.child("checkup").getValue(String.class));
                setTextByLabel("Last Date of Medical Record Update in App:", snapshot.child("lastUpdate").getValue(String.class));
            }

            @Override
            public void onCancelled(DatabaseError error) {
                Toast.makeText(MedicalDataActivity.this, "Failed to load medical data", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setTextByLabel(String labelPrefix, String value) {
        if (value == null) return;
        View root = findViewById(android.R.id.content);
        if (root == null) return;
        updateTextViewsRecursive(root, labelPrefix, value);
    }

    private void updateTextViewsRecursive(View view, String labelPrefix, String value) {
        if (view instanceof TextView) {
            TextView tv = (TextView) view;
            CharSequence text = tv.getText();
            if (text != null && text.toString().startsWith(labelPrefix)) {
                tv.setText(labelPrefix + " " + value);
            }
        } else if (view instanceof android.view.ViewGroup) {
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                updateTextViewsRecursive(group.getChildAt(i), labelPrefix, value);
            }
        }
    }

    private void generatePdf() {
        PdfDocument document = null;
        java.io.OutputStream outputStream = null;

        try {
            document = new PdfDocument();

            android.graphics.Paint titlePaint = new android.graphics.Paint();
            titlePaint.setTextSize(18f);
            titlePaint.setFakeBoldText(true);

            android.graphics.Paint sectionPaint = new android.graphics.Paint();
            sectionPaint.setTextSize(12f);
            sectionPaint.setFakeBoldText(true);

            android.graphics.Paint textPaint = new android.graphics.Paint();
            textPaint.setTextSize(10f);

            int pageWidth = 595;
            int pageHeight = 842;
            int left = 30;
            int top = 40;
            int bottomMargin = 40;
            int line = 18;
            int pageNumber = 1;

            PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create();
            PdfDocument.Page page = document.startPage(pageInfo);
            android.graphics.Canvas canvas = page.getCanvas();
            int y = top;

            canvas.drawText("CADEX Medical Report", left, y, titlePaint);
            y += 25;
            canvas.drawText("Generated on: " + new java.text.SimpleDateFormat("dd/MM/yyyy hh:mm a", java.util.Locale.getDefault()).format(new java.util.Date()), left, y, textPaint);
            y += 30;

            View root = findViewById(android.R.id.content);
            java.util.ArrayList<String> lines = new java.util.ArrayList<>();
            collectPdfLines(root, lines);

            String currentSection = "";
            for (String item : lines) {
                if (y > pageHeight - bottomMargin) {
                    canvas.drawText("Page " + pageNumber, pageWidth - 80, pageHeight - 15, textPaint);
                    document.finishPage(page);
                    pageNumber++;
                    pageInfo = new PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create();
                    page = document.startPage(pageInfo);
                    canvas = page.getCanvas();
                    y = top;
                    canvas.drawText("CADEX Medical Report", left, y, titlePaint);
                    y += 30;
                }

                if (item.endsWith("__SECTION__")) {
                    currentSection = item.replace("__SECTION__", "");
                    canvas.drawText(currentSection, left, y, sectionPaint);
                    y += line;
                } else {
                    canvas.drawText(item, left, y, textPaint);
                    y += line;
                }
            }

            canvas.drawText("Page " + pageNumber, pageWidth - 80, pageHeight - 15, textPaint);
            document.finishPage(page);

            String fileName = "CADEX_Medical_Report_" + System.currentTimeMillis() + ".pdf";

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.Downloads.DISPLAY_NAME, fileName);
                values.put(MediaStore.Downloads.MIME_TYPE, "application/pdf");
                values.put(MediaStore.Downloads.RELATIVE_PATH, android.os.Environment.DIRECTORY_DOWNLOADS);
                Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (uri == null) throw new Exception("Unable to create file");
                outputStream = getContentResolver().openOutputStream(uri);
            } else {
                java.io.File dir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS);
                if (!dir.exists()) dir.mkdirs();
                java.io.File file = new java.io.File(dir, fileName);
                outputStream = new FileOutputStream(file);
            }

            if (outputStream == null) throw new Exception("Unable to open output stream");

            document.writeTo(outputStream);
            outputStream.flush();

            Toast.makeText(this, "Medical Data PDF saved to Downloads", Toast.LENGTH_LONG).show();

        } catch (Exception e) {
            Toast.makeText(this, "PDF failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
        } finally {
            try { if (outputStream != null) outputStream.close(); } catch (Exception ignored) {}
            try { if (document != null) document.close(); } catch (Exception ignored) {}
        }
    }
    private void collectPdfLines(View view, java.util.ArrayList<String> lines) {
        if (view instanceof TextView) {
            TextView tv = (TextView) view;
            CharSequence text = tv.getText();
            if (text != null) {
                String value = text.toString().trim();
                if (!value.isEmpty()) {
                    if (!value.contains(":")) {
                        lines.add(value + "__SECTION__");
                    } else {
                        lines.add(value);
                    }
                }
            }
        } else if (view instanceof android.view.ViewGroup) {
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                collectPdfLines(group.getChildAt(i), lines);
            }
        }
    }

    private int drawTextViewsToPdf(View view, android.graphics.Canvas canvas, android.graphics.Paint paint, int x, int y, int line, int pageHeight) {
        return y;
    }
}