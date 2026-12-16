package com.example.cadex;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import android.content.Context;
import android.location.Address;
import android.location.Geocoder;
import java.io.IOException;
import java.util.List;
import android.util.Log;

public class HistoryLogger {

    public static void log(String action) {
        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() == null) return;

        String userId = auth.getCurrentUser().getUid();

        Map<String, Object> data = new HashMap<>();
        data.put("action", action);
        data.put("time", new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(new Date()));
        data.put("timestamp", FieldValue.serverTimestamp());
        data.put("type", "general");
        data.put("source", action);

        FirebaseFirestore.getInstance()
                .collection("users")
                .document(userId)
                .collection("historyLogs")
                .add(data)
                .addOnFailureListener(e -> Log.e("HistoryLogger", "Failed to log history", e));
    }

    public static void logEmergency(Context context, String action, double latitude, double longitude) {
        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() == null) return;

        String userId = auth.getCurrentUser().getUid();
        String locationText = String.format(Locale.getDefault(), "Lat: %.6f, Lng: %.6f", latitude, longitude);

        try {
            Geocoder geocoder = new Geocoder(context, Locale.getDefault());
            List<Address> addresses = geocoder.getFromLocation(latitude, longitude, 1);
            if (addresses != null && !addresses.isEmpty()) {
                Address address = addresses.get(0);
                String line = address.getAddressLine(0);
                if (line != null && !line.isEmpty()) {
                    locationText = line;
                }
            }
        } catch (IOException ignored) {
        }

        Map<String, Object> data = new HashMap<>();
        data.put("action", action);
        data.put("time", new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(new Date()));
        data.put("timestamp", FieldValue.serverTimestamp());
        data.put("latitude", latitude);
        data.put("longitude", longitude);
        data.put("locationText", locationText);
        data.put("type", "emergency");
        data.put("source", "EmergencySOS");

        FirebaseFirestore.getInstance()
                .collection("users")
                .document(userId)
                .collection("historyLogs")
                .add(data)
                .addOnFailureListener(e -> Log.e("HistoryLogger", "Failed to log emergency", e));
    }

    public static void logUpdate(String screenName) {
        log(screenName + " updated successfully");
    }
}