package com.example.appointmentbooking;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads and writes provider availability.
 *
 * Firestore structure:
 * providerAvailability/{providerId}/weeklyRules/{MONDAY...SUNDAY}
 * providerAvailability/{providerId}/blockedDates/{yyyy-MM-dd}
 */
public class AvailabilityRepository {
    public interface RulesCallback {
        void onSuccess(List<AvailabilityRule> rules);
        void onError(Exception error);
    }

    public interface ResultCallback {
        void onSuccess();
        void onError(Exception error);
    }

    private final FirebaseFirestore db;

    public AvailabilityRepository() {
        db = FirebaseFirestore.getInstance();
    }

    private com.google.firebase.firestore.CollectionReference weekly(String uid) {
        return db.collection("providerAvailability").document(uid).collection("weeklyRules");
    }

    private com.google.firebase.firestore.CollectionReference blocked(String uid) {
        return db.collection("providerAvailability").document(uid).collection("blockedDates");
    }

    public void loadWeeklyRules(String uid, RulesCallback callback) {
        weekly(uid).get()
                .addOnSuccessListener(snapshot -> {
                    List<AvailabilityRule> result = new ArrayList<>();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        String day = doc.getString("dayOfWeek");
                        Boolean enabled = doc.getBoolean("isEnabled");
                        result.add(new AvailabilityRule(
                                day == null ? doc.getId() : day,
                                enabled != null && enabled,
                                safe(doc.getString("startTime"), "09:00"),
                                safe(doc.getString("endTime"), "17:00"),
                                safe(doc.getString("breakStart"), ""),
                                safe(doc.getString("breakEnd"), "")
                        ));
                    }
                    callback.onSuccess(result);
                })
                .addOnFailureListener(callback::onError);
    }

    public void saveWeeklyRules(String uid, List<AvailabilityRule> rules, ResultCallback callback) {
        WriteBatch batch = db.batch();
        for (AvailabilityRule rule : rules) {
            Map<String, Object> data = new HashMap<>();
            data.put("dayOfWeek", rule.getDayOfWeek());
            data.put("isEnabled", rule.isEnabled());
            data.put("startTime", rule.getStartTime());
            data.put("endTime", rule.getEndTime());
            data.put("breakStart", rule.getBreakStart());
            data.put("breakEnd", rule.getBreakEnd());
            data.put("updatedAt", Timestamp.now());
            batch.set(weekly(uid).document(rule.getDayOfWeek()), data);
        }
        batch.commit()
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(callback::onError);
    }

    public void loadBlockedDates(String uid, ResultCallbackWithDates callback) {
        blocked(uid).get()
                .addOnSuccessListener(snapshot -> {
                    List<String> dates = new ArrayList<>();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        String date = doc.getString("date");
                        dates.add(date == null ? doc.getId() : date);
                    }
                    java.util.Collections.sort(dates);
                    callback.onSuccess(dates);
                })
                .addOnFailureListener(callback::onError);
    }

    public interface ResultCallbackWithDates {
        void onSuccess(List<String> dates);
        void onError(Exception error);
    }

    public void addBlockedDate(String uid, String date, ResultCallback callback) {
        Map<String, Object> data = new HashMap<>();
        data.put("date", date);
        data.put("reason", "Unavailable");
        data.put("createdAt", Timestamp.now());
        blocked(uid).document(date).set(data)
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(callback::onError);
    }

    public void removeBlockedDate(String uid, String date, ResultCallback callback) {
        blocked(uid).document(date).delete()
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(callback::onError);
    }

    private static String safe(String value, String fallback) {
        return value == null ? fallback : value;
    }
}
