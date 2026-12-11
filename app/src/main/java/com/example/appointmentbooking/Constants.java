package com.example.appointmentbooking;

/**
 * Fixed values used in many places.
 * Keeping them here avoids spelling mistakes in collection names and intent keys.
 */
public final class Constants {

    private Constants() {
        // Nobody should create an object of this class
    }

    // Firestore collection names
    public static final String COLLECTION_USERS = "users";
    public static final String COLLECTION_CATEGORIES = "categories";
    public static final String COLLECTION_SERVICES = "services";

    // Keys used to pass data between screens with Intent extras
    public static final String EXTRA_SERVICE_ID = "serviceId";
}