package com.example.appointmentbooking;

import com.google.firebase.firestore.DocumentSnapshot;

/**
 * One service category, for example "Salon & Beauty".
 * Stored in Firestore at categories/{categoryId}.
 */
public class Category {

    private final String id;
    private final String name;
    private final String description;
    private final int sortOrder;

    public Category(String id, String name, String description, int sortOrder) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.sortOrder = sortOrder;
    }

    /** A fake "All" category used by the filter chips. Its id is null. */
    public static Category all() {
        return new Category(null, "All", "", 0);
    }

    /** Build a Category from a Firestore document. */
    public static Category fromDocument(DocumentSnapshot doc) {
        String name = doc.getString("name");
        String description = doc.getString("description");
        Long order = doc.getLong("sortOrder");
        return new Category(
                doc.getId(),
                name == null ? "" : name,
                description == null ? "" : description,
                order == null ? 0 : order.intValue());
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public int getSortOrder() { return sortOrder; }
}