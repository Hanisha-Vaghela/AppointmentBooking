package com.example.appointmentbooking;

import com.google.firebase.firestore.DocumentSnapshot;

import java.util.Locale;

/**
 * One bookable service offered by a provider.
 * Stored in Firestore at services/{serviceId}.
 *
 * Note: providerName and categoryName are saved inside the service on purpose.
 * That way the customer list can show them without extra Firestore reads.
 */
public class Service {

    private final String id;
    private final String providerId;
    private final String providerName;
    private final String categoryId;
    private final String categoryName;
    private final String title;
    private final String description;
    private final double price;
    private final int durationMinutes;
    private final boolean active;

    public Service(String id, String providerId, String providerName,
                   String categoryId, String categoryName, String title,
                   String description, double price, int durationMinutes,
                   boolean active) {
        this.id = id;
        this.providerId = providerId;
        this.providerName = providerName;
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.title = title;
        this.description = description;
        this.price = price;
        this.durationMinutes = durationMinutes;
        this.active = active;
    }

    /**
     * Build a Service from a Firestore document.
     * We read each field by hand (instead of toObject) so the field name
     * "isActive" in Firestore maps correctly to our boolean.
     */
    public static Service fromDocument(DocumentSnapshot doc) {
        Double price = doc.getDouble("price");
        Long duration = doc.getLong("durationMinutes");
        Boolean active = doc.getBoolean("isActive");

        return new Service(
                doc.getId(),
                orEmpty(doc.getString("providerId")),
                orEmpty(doc.getString("providerName")),
                orEmpty(doc.getString("categoryId")),
                orEmpty(doc.getString("categoryName")),
                orEmpty(doc.getString("title")),
                orEmpty(doc.getString("description")),
                price == null ? 0 : price,
                duration == null ? 0 : duration.intValue(),
                active != null && active);
    }

    private static String orEmpty(String value) {
        return value == null ? "" : value;
    }

    /** Price as text, for example "₹500" or "₹499.50". */
    public String getPriceText() {
        if (price == Math.floor(price)) {
            return String.format(Locale.getDefault(), "₹%.0f", price);
        }
        return String.format(Locale.getDefault(), "₹%.2f", price);
    }

    /** Duration as text, for example "45 min", "1 hr" or "1 hr 30 min". */
    public String getDurationText() {
        int hours = durationMinutes / 60;
        int minutes = durationMinutes % 60;
        if (hours == 0) return minutes + " min";
        if (minutes == 0) return hours + (hours == 1 ? " hr" : " hrs");
        return hours + " hr " + minutes + " min";
    }

    public String getId() { return id; }
    public String getProviderId() { return providerId; }
    public String getProviderName() { return providerName; }
    public String getCategoryId() { return categoryId; }
    public String getCategoryName() { return categoryName; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public double getPrice() { return price; }
    public int getDurationMinutes() { return durationMinutes; }
    public boolean isActive() { return active; }
}