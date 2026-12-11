package com.example.appointmentbooking;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.util.HashMap;
import java.util.Map;

/**
 * Creates the default categories the first time a provider opens the app.
 *
 * Why this exists: categories are fixed data that must exist before any
 * service can be created. Instead of typing them by hand in the Firebase
 * Console, the app adds them once, only if the collection is empty.
 *
 * (In a bigger app an admin screen would manage categories instead.)
 */
public class CategorySeeder {

    // { document id, name, description }
    private static final String[][] DEFAULT_CATEGORIES = {
            {"salon-beauty", "Salon & Beauty", "Haircuts, styling, skin care and grooming"},
            {"health-wellness", "Health & Wellness", "Clinics, therapy, nutrition and wellbeing"},
            {"education", "Education & Tutoring", "Tutors, coaching classes and training"},
            {"consulting", "Consulting", "Business, career, legal and financial advice"},
            {"fitness", "Fitness & Sports", "Personal trainers, yoga and sports coaching"},
            {"home-services", "Home Services", "Repairs, cleaning and maintenance"}
    };

    private CategorySeeder() {
    }

    /**
     * Adds the default categories if none exist yet.
     * onDone is always called afterwards, whether or not anything was added.
     */
    public static void seedIfEmpty(FirebaseFirestore db, Runnable onDone) {
        db.collection(Constants.COLLECTION_CATEGORIES).limit(1).get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.isEmpty()) {
                        onDone.run(); // categories already exist, nothing to do
                        return;
                    }

                    // One batch = all categories are saved together or not at all
                    WriteBatch batch = db.batch();
                    for (int i = 0; i < DEFAULT_CATEGORIES.length; i++) {
                        String[] c = DEFAULT_CATEGORIES[i];
                        Map<String, Object> data = new HashMap<>();
                        data.put("name", c[1]);
                        data.put("description", c[2]);
                        data.put("isActive", true);
                        data.put("sortOrder", i + 1);
                        batch.set(db.collection(Constants.COLLECTION_CATEGORIES).document(c[0]), data);
                    }
                    batch.commit().addOnCompleteListener(task -> onDone.run());
                })
                .addOnFailureListener(e -> onDone.run());
    }
}