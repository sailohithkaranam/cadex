package com.example.cadex;

import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

public class MedicalFilesActivity extends AppCompatActivity {

    private LinearLayout root;
    private LinearLayout filesContainer;
    private FirebaseFirestore firestore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        String uid = FirebaseAuth.getInstance().getCurrentUser() != null ? FirebaseAuth.getInstance().getCurrentUser().getUid() : "demoUser";
        firestore = FirebaseFirestore.getInstance();

        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Color.parseColor("#0B0B0B"));

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32, 32, 32, 32);
        scrollView.addView(root);

        TextView title = new TextView(this);
        title.setText("Medical Records");
        title.setTextSize(24f);
        title.setTextColor(Color.WHITE);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Doctors can create medical records. Patients can view their medical history.");
        subtitle.setTextColor(Color.parseColor("#BDBDBD"));
        subtitle.setPadding(0,12,0,28);
        root.addView(subtitle);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER);

        Button refresh = buildButton("Refresh");
        actions.addView(refresh);
        root.addView(actions);

        refresh.setOnClickListener(v -> loadFiles());

        addSection(root, "Patient Records");
        filesContainer = new LinearLayout(this);
        filesContainer.setOrientation(LinearLayout.VERTICAL);
        root.addView(filesContainer);

        setContentView(scrollView);
        loadFiles();
    }

    private Button buildButton(String text){
        Button b = new Button(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT,1f);
        lp.setMargins(8,0,8,24);
        b.setLayoutParams(lp);
        b.setText(text);
        b.setTextColor(Color.WHITE);
        b.setBackgroundColor(Color.parseColor("#2563EB"));
        return b;
    }

    private void addSection(LinearLayout root, String txt){
        TextView t = new TextView(this);
        t.setText(txt);
        t.setTextSize(18f);
        t.setTextColor(Color.WHITE);
        t.setPadding(0,12,0,16);
        root.addView(t);
    }

    private void addCard(String diagnosis, String prescription, String notes, String doctorName, String date){
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(24,24,24,24);
        card.setBackgroundColor(Color.parseColor("#171717"));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cp.setMargins(0,0,0,18);
        card.setLayoutParams(cp);

        TextView tvDiagnosis = new TextView(this);
        tvDiagnosis.setText("Diagnosis: " + (diagnosis != null ? diagnosis : ""));
        tvDiagnosis.setTextColor(Color.WHITE);
        tvDiagnosis.setTextSize(16f);
        card.addView(tvDiagnosis);

        TextView tvPrescription = new TextView(this);
        tvPrescription.setText("Prescription: " + (prescription != null ? prescription : ""));
        tvPrescription.setTextColor(Color.WHITE);
        tvPrescription.setTextSize(16f);
        card.addView(tvPrescription);

        TextView tvNotes = new TextView(this);
        tvNotes.setText("Notes: " + (notes != null ? notes : ""));
        tvNotes.setTextColor(Color.WHITE);
        tvNotes.setTextSize(16f);
        card.addView(tvNotes);

        TextView tvDoctor = new TextView(this);
        tvDoctor.setText("Doctor: " + (doctorName != null ? doctorName : ""));
        tvDoctor.setTextColor(Color.WHITE);
        tvDoctor.setTextSize(16f);
        card.addView(tvDoctor);

        TextView tvDate = new TextView(this);
        tvDate.setText("Date: " + (date != null ? date : ""));
        tvDate.setTextColor(Color.parseColor("#9E9E9E"));
        tvDate.setTextSize(14f);
        card.addView(tvDate);

        filesContainer.addView(card);
    }

    private void loadFiles(){
        filesContainer.removeAllViews();

        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();

        firestore.collection("users")
                .document(uid)
                .collection("medicalRecords")
                .orderBy("uploadedAt")
                .get()
                .addOnSuccessListener(snapshot -> {

                    if (snapshot.isEmpty()) {
                        TextView empty = new TextView(this);
                        empty.setText("No medical records available");
                        empty.setTextColor(Color.parseColor("#BDBDBD"));
                        empty.setPadding(0,24,0,24);
                        filesContainer.addView(empty);
                        return;
                    }

                    for (QueryDocumentSnapshot doc : snapshot) {
                        String diagnosis = doc.getString("diagnosis");
                        String prescription = doc.getString("prescription");
                        String notes = doc.getString("notes");
                        String doctorName = doc.getString("doctorName");
                        String date = doc.getString("date");

                        addCard(diagnosis, prescription, notes, doctorName, date);
                    }
                })
                .addOnFailureListener(e ->
                    Toast.makeText(this, "Load failed", Toast.LENGTH_SHORT).show()
                );
    }
}