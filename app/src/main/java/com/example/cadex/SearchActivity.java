package com.example.cadex;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.Toast;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.content.Intent;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;

public class SearchActivity extends AppCompatActivity {

    ListView listView;
    ArrayList<String> list;
    ArrayAdapter<String> adapter;

    DatabaseReference hospitalsRef, doctorsRef;

    ArrayList<String> fullList;
    String currentQuery = "";
    java.util.HashMap<String, String> hospitalIdMap = new java.util.HashMap<>();
    java.util.HashMap<String, String> doctorIdMap = new java.util.HashMap<>();

    String mode;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_search);

        // Removed claim mode logic

        EditText searchBar = findViewById(R.id.searchBar);
        listView = findViewById(R.id.listView);

        listView.setDividerHeight(12);
        listView.setBackgroundColor(android.graphics.Color.TRANSPARENT);

        list = new ArrayList<>();
        fullList = new ArrayList<>();
        adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1,
                list) {
            @Override
            public android.view.View getView(int position, android.view.View convertView, android.view.ViewGroup parent) {
                android.view.View view = super.getView(position, convertView, parent);
                android.widget.TextView text = view.findViewById(android.R.id.text1);
                text.setTextSize(16f);
                text.setTypeface(null, android.graphics.Typeface.BOLD);
                text.setPadding(48, 40, 48, 40);
                text.setLineSpacing(8f, 1f);
                text.setTextColor(android.graphics.Color.parseColor("#111111"));
                view.setBackgroundColor(android.graphics.Color.WHITE);
                view.setElevation(12f);
                view.setMinimumHeight(180);
                android.widget.AbsListView.LayoutParams params = new android.widget.AbsListView.LayoutParams(
                        android.widget.AbsListView.LayoutParams.MATCH_PARENT,
                        android.widget.AbsListView.LayoutParams.WRAP_CONTENT);
                view.setLayoutParams(params);
                view.setPadding(0, 0, 0, 0);
                return view;
            }
        };

        listView.setAdapter(adapter);

        // No claim mode, so no special search hint

        listView.setOnItemClickListener((parent, view, position, id) -> {
            String selectedItem = String.valueOf(parent.getItemAtPosition(position));

            if (selectedItem.startsWith("🏥")) {
                Intent intent = new Intent(SearchActivity.this, HospitalProfileActivity.class);
                intent.putExtra("selectedHospital", selectedItem);
                intent.putExtra("selectedHospitalId", hospitalIdMap.get(selectedItem));
                startActivity(intent);
            } else if (selectedItem.startsWith("👨‍⚕️")) {
                String doctorId = doctorIdMap.get(selectedItem);

                Intent intent = new Intent(SearchActivity.this, DoctorProfileActivity.class);
                intent.putExtra("selectedDoctor", selectedItem);
                intent.putExtra("selectedDoctorId", doctorId);
                startActivity(intent);
            } else {
                Toast.makeText(this, selectedItem, Toast.LENGTH_SHORT).show();
            }
        });

        searchBar.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentQuery = s.toString().toLowerCase();
                filterList();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        Toast.makeText(this, "Opening Search...", Toast.LENGTH_SHORT).show();
        FirebaseDatabase database = FirebaseDatabase.getInstance("https://cadexapp-e8c49-default-rtdb.asia-southeast1.firebasedatabase.app/");
        hospitalsRef = database.getReference("hospitals");
        doctorsRef = database.getReference("doctors");
        loadHospitals();
        loadDoctors();
    }

    private void loadHospitals() {
        hospitalsRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                fullList.removeIf(item -> item.startsWith("🏥"));
                hospitalIdMap.clear();
                for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                    String hospitalId = dataSnapshot.getKey();
                    String name = dataSnapshot.child("name").getValue(String.class);
                    if (name == null) name = dataSnapshot.child("Hospital").getValue(String.class);

                    String city = dataSnapshot.child("city").getValue(String.class);
                    if (city == null) city = dataSnapshot.child("City").getValue(String.class);

                    String state = dataSnapshot.child("state").getValue(String.class);
                    if (state == null) state = dataSnapshot.child("State").getValue(String.class);

                    String address = dataSnapshot.child("address").getValue(String.class);
                    if (address == null) address = dataSnapshot.child("LocalAddress").getValue(String.class);

                    if (name == null || name.trim().isEmpty()) continue;

                    StringBuilder combined = new StringBuilder("🏥 ").append(name.trim());

                    if (city != null && !city.trim().isEmpty()) combined.append(" - ").append(city.trim());
                    if (state != null && !state.trim().isEmpty()) combined.append(", ").append(state.trim());
                    if (address != null && !address.trim().isEmpty()) combined.append(" | ").append(address.trim());

                    fullList.add(combined.toString());
                    hospitalIdMap.put(combined.toString(), hospitalId);
                }
                filterList();
            }

            @Override
            public void onCancelled(DatabaseError error) {
                Toast.makeText(SearchActivity.this,
                        "Hospital load failed: " + error.getMessage(),
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private void loadDoctors() {
        doctorsRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                fullList.removeIf(item -> item.startsWith("👨‍⚕️"));
                doctorIdMap.clear();
                for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                    String doctorId = dataSnapshot.getKey();
                    String name = dataSnapshot.child("name").getValue(String.class);
                    if (name == null) name = dataSnapshot.child("doctorName").getValue(String.class);

                    String city = dataSnapshot.child("city").getValue(String.class);
                    if (city == null) city = dataSnapshot.child("City").getValue(String.class);

                    String specialization = dataSnapshot.child("specialization").getValue(String.class);
                    if (specialization == null) specialization = dataSnapshot.child("Specialization").getValue(String.class);

                    if (name == null || name.trim().isEmpty()) continue;

                    StringBuilder combined = new StringBuilder("👨‍⚕️ ").append(name.trim());

                    if (specialization != null && !specialization.trim().isEmpty()) combined.append(" | ").append(specialization.trim());
                    if (city != null && !city.trim().isEmpty()) combined.append(" - ").append(city.trim());

                    fullList.add(combined.toString());
                    doctorIdMap.put(combined.toString(), doctorId);
                }
                filterList();
            }

            @Override
            public void onCancelled(DatabaseError error) {
                Toast.makeText(SearchActivity.this,
                        "Doctor load failed: " + error.getMessage(),
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private void filterList() {
        list.clear();

        String normalizedQuery = currentQuery == null ? "" : currentQuery.toLowerCase().trim();

        LinkedHashSet<String> unique = new LinkedHashSet<>(fullList);
        ArrayList<String> sorted = new ArrayList<>(unique);
        Collections.sort(sorted, String.CASE_INSENSITIVE_ORDER);

        for (String item : sorted) {
            if (normalizedQuery.isEmpty() || item.toLowerCase().contains(normalizedQuery)) {
                list.add(item);
            }
        }

        adapter.notifyDataSetChanged();
    }
}
