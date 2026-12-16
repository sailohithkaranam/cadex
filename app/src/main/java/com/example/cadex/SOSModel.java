package com.example.cadex;

public class SOSModel {

    public static final String STATUS_PENDING = "pending";
    public static final String STATUS_ACCEPTED = "accepted";
    public static final String STATUS_ON_THE_WAY = "on_the_way";
    public static final String STATUS_REACHED = "reached";
    public static final String STATUS_ASSIGNED_TO_HOSPITAL = "assigned_to_hospital";
    public static final String STATUS_ASSIGNED_TO_DOCTOR = "assigned_to_doctor";
    public static final String STATUS_COMPLETED = "completed";
    public static final String STATUS_REJECTED = "rejected";

    public String sosId;
    public String patientId;
    public String patientName;

    public double lat;
    public double lng;

    public String status;        // pending, accepted, on_the_way, reached
    public String acceptedBy;    // helper ID
    public String helperName;    // cached helper name (optional)
    public String helperPhone;   // cached helper phone (optional)

    // Hospital assignment
    public String assignedHospitalId;
    public String assignedHospitalName;

    // Doctor assignment
    public String assignedDoctorId;
    public String assignedDoctorName;

    // ⚠️ Some parts of app use helperId instead of acceptedBy
    public String helperId;     // alias for acceptedBy (for compatibility)
    public String id;           // for adapter click navigation

    // 🔥 Live tracking fields
    public double helperLat;
    public double helperLng;

    public long timestamp;
    // 🔥 Time tracking fields
    public long acceptedAt;     // when helper accepted
    public long completedAt;    // when case completed

    // 🔥 Header support for grouped history
    public boolean isHeader = false;
    public String headerTitle;

    // Required empty constructor for Firebase
    public SOSModel() {
        // Required for Firebase
    }

    // Optional convenience constructor
    public SOSModel(String sosId, String patientId, String patientName,
                    double lat, double lng, String status, long timestamp) {
        this.sosId = sosId;
        this.id = sosId;
        this.helperId = null;
        this.acceptedBy = null;
        this.patientId = patientId;
        this.patientName = patientName;
        this.lat = lat;
        this.lng = lng;
        this.status = status;
        this.timestamp = timestamp;
    }

    public void syncIds() {
        this.id = this.sosId;
    }

    public String getHelperId() {
        return helperId != null ? helperId : acceptedBy;
    }

    public void setHelperId(String helperId) {
        this.helperId = helperId;
        this.acceptedBy = helperId;
    }

    public void setAcceptedBy(String helperId) {
        this.acceptedBy = helperId;
        this.helperId = helperId;
    }

    public String getHelperName() {
        return helperName;
    }

    public void setHelperName(String helperName) {
        this.helperName = helperName;
    }

    public String getHelperPhone() {
        return helperPhone;
    }

    public void setHelperPhone(String helperPhone) {
        this.helperPhone = helperPhone;
    }

    public boolean isActive() {
        return STATUS_PENDING.equalsIgnoreCase(status) ||
               STATUS_ACCEPTED.equalsIgnoreCase(status) ||
               STATUS_ON_THE_WAY.equalsIgnoreCase(status) ||
               STATUS_REACHED.equalsIgnoreCase(status) ||
               STATUS_ASSIGNED_TO_HOSPITAL.equalsIgnoreCase(status) ||
               STATUS_ASSIGNED_TO_DOCTOR.equalsIgnoreCase(status);
    }

    public long getDurationMinutes() {
        if (acceptedAt > 0 && completedAt > 0 && completedAt >= acceptedAt) {
            return (completedAt - acceptedAt) / (1000 * 60);
        }
        return 0;
    }

    public String getDurationText() {
        long minutes = getDurationMinutes();
        if (minutes <= 0) return "N/A";

        long hours = minutes / 60;
        long remainingMinutes = minutes % 60;

        if (hours > 0) {
            return hours + "h " + remainingMinutes + "m";
        } else {
            return minutes + " min";
        }
    }
}