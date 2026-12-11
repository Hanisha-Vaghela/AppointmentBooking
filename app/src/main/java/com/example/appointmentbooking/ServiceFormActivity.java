package com.example.appointmentbooking;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * One form used for both adding and editing a service.
 *  - Opened without extras          -> "Add" mode
 *  - Opened with EXTRA_SERVICE_ID   -> "Edit" mode (form is filled, Delete button appears)
 */
public class ServiceFormActivity extends AppCompatActivity {

    private TextView tvBack, tvHeading;
    private TextInputLayout tilTitle, tilCategory, tilDescription, tilPrice, tilDuration;
    private TextInputEditText etTitle, etDescription, etPrice, etDuration;
    private AutoCompleteTextView actCategory;
    private MaterialButton btnSave, btnDelete;
    private ProgressBar progressBar;

    private FirebaseFirestore db;
    private String uid;

    private String editingServiceId;              // null = we are adding a new service
    private String providerName = "Provider";     // shown to customers on the service card
    private final List<Category> categories = new ArrayList<>();
    private Category selectedCategory;
    private boolean formReady = false;            // Save is allowed only after loading finishes

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_service_form);

        db = FirebaseFirestore.getInstance();

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            finish();
            return;
        }
        uid = user.getUid();
        editingServiceId = getIntent().getStringExtra(Constants.EXTRA_SERVICE_ID);

        initViews();

        tvHeading.setText(isEditMode() ? "Edit Service" : "Add Service");
        btnDelete.setVisibility(isEditMode() ? View.VISIBLE : View.GONE);

        tvBack.setOnClickListener(v -> finish());
        btnSave.setOnClickListener(v -> saveService());
        btnDelete.setOnClickListener(v -> confirmDelete());
        actCategory.setOnItemClickListener((parent, view, position, id) -> {
            selectedCategory = categories.get(position);
            tilCategory.setError(null);
        });

        // Loading order: provider name -> categories -> (edit mode) the service itself
        setLoading(true);
        loadProviderName();
        CategorySeeder.seedIfEmpty(db, this::loadCategories);
    }

    private boolean isEditMode() {
        return editingServiceId != null;
    }

    private void initViews() {
        tvBack = findViewById(R.id.tvBack);
        tvHeading = findViewById(R.id.tvHeading);
        tilTitle = findViewById(R.id.tilTitle);
        tilCategory = findViewById(R.id.tilCategory);
        tilDescription = findViewById(R.id.tilDescription);
        tilPrice = findViewById(R.id.tilPrice);
        tilDuration = findViewById(R.id.tilDuration);
        etTitle = findViewById(R.id.etTitle);
        etDescription = findViewById(R.id.etDescription);
        etPrice = findViewById(R.id.etPrice);
        etDuration = findViewById(R.id.etDuration);
        actCategory = findViewById(R.id.actCategory);
        btnSave = findViewById(R.id.btnSave);
        btnDelete = findViewById(R.id.btnDelete);
        progressBar = findViewById(R.id.progressBar);
    }

    // ---------------------------------------------------------------- loading

    /** The provider's business name (or personal name) is saved inside each service. */
    private void loadProviderName() {
        db.collection(Constants.COLLECTION_USERS).document(uid).get()
                .addOnSuccessListener(doc -> {
                    String business = doc.getString("businessName");
                    String name = doc.getString("name");
                    if (business != null && !business.isEmpty()) {
                        providerName = business;
                    } else if (name != null && !name.isEmpty()) {
                        providerName = name;
                    }
                });
    }

    private void loadCategories() {
        db.collection(Constants.COLLECTION_CATEGORIES).orderBy("sortOrder").get()
                .addOnSuccessListener(snapshots -> {
                    categories.clear();
                    List<String> names = new ArrayList<>();
                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        Category category = Category.fromDocument(doc);
                        categories.add(category);
                        names.add(category.getName());
                    }

                    actCategory.setAdapter(new ArrayAdapter<>(
                            this, android.R.layout.simple_dropdown_item_1line, names));

                    if (categories.isEmpty()) {
                        Toast.makeText(this, "No categories found. Check your connection and reopen.",
                                Toast.LENGTH_LONG).show();
                        setLoading(false);
                    } else if (isEditMode()) {
                        loadExistingService();
                    } else {
                        finishSetup();
                    }
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    Toast.makeText(this, "Could not load categories: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    /** Edit mode: fill the form with the saved values. */
    private void loadExistingService() {
        db.collection(Constants.COLLECTION_SERVICES).document(editingServiceId).get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) {
                        Toast.makeText(this, "Service not found", Toast.LENGTH_LONG).show();
                        finish();
                        return;
                    }
                    Service service = Service.fromDocument(doc);

                    // Safety check: a provider may only edit their own services
                    if (!uid.equals(service.getProviderId())) {
                        Toast.makeText(this, "You cannot edit this service", Toast.LENGTH_LONG).show();
                        finish();
                        return;
                    }

                    etTitle.setText(service.getTitle());
                    etDescription.setText(service.getDescription());
                    etDuration.setText(String.valueOf(service.getDurationMinutes()));

                    // Show 500 instead of 500.0
                    double price = service.getPrice();
                    etPrice.setText(price == Math.floor(price)
                            ? String.valueOf((long) price) : String.valueOf(price));

                    // Select the saved category in the dropdown
                    for (Category category : categories) {
                        if (category.getId().equals(service.getCategoryId())) {
                            selectedCategory = category;
                            actCategory.setText(category.getName(), false); // false = don't filter list
                            break;
                        }
                    }
                    finishSetup();
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    Toast.makeText(this, "Could not load service: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    private void finishSetup() {
        formReady = true;
        setLoading(false);
    }

    // ------------------------------------------------------------- validation

    private boolean validateInputs(String title, String description,
                                   String priceText, String durationText) {
        boolean valid = true;
        tilTitle.setError(null);
        tilCategory.setError(null);
        tilPrice.setError(null);
        tilDuration.setError(null);
        tilDescription.setError(null);

        if (title.isEmpty()) {
            tilTitle.setError("Service name is required");
            valid = false;
        } else if (title.length() < 2) {
            tilTitle.setError("Service name is too short");
            valid = false;
        }

        if (selectedCategory == null) {
            tilCategory.setError("Please select a category");
            valid = false;
        }

        double price = parsePrice(priceText);
        if (priceText.isEmpty()) {
            tilPrice.setError("Price is required");
            valid = false;
        } else if (price <= 0) {
            tilPrice.setError("Enter a price greater than 0");
            valid = false;
        } else if (price > 100000) {
            tilPrice.setError("Price is too high (max 100000)");
            valid = false;
        }

        int duration = parseDuration(durationText);
        if (durationText.isEmpty()) {
            tilDuration.setError("Duration is required");
            valid = false;
        } else if (duration < 5 || duration > 480) {
            tilDuration.setError("Enter 5 to 480 minutes");
            valid = false;
        }

        if (description.length() > 300) {
            tilDescription.setError("Maximum 300 characters");
            valid = false;
        }
        return valid;
    }

    /** Returns -1 when the text is not a valid number. */
    private double parsePrice(String text) {
        try {
            return Double.parseDouble(text);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** Returns -1 when the text is not a valid whole number. */
    private int parseDuration(String text) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    // ------------------------------------------------------------------ save

    private void saveService() {
        String title = getText(etTitle);
        String description = getText(etDescription);
        String priceText = getText(etPrice);
        String durationText = getText(etDuration);

        if (!validateInputs(title, description, priceText, durationText)) return;

        double price = Double.parseDouble(priceText);
        int duration = Integer.parseInt(durationText);

        // Fields that are the same for "add" and "edit"
        Map<String, Object> data = new HashMap<>();
        data.put("providerName", providerName);
        data.put("categoryId", selectedCategory.getId());
        data.put("categoryName", selectedCategory.getName());
        data.put("title", title);
        data.put("description", description);
        data.put("price", price);
        data.put("durationMinutes", duration);
        data.put("updatedAt", Timestamp.now());

        setLoading(true);

        if (isEditMode()) {
            // providerId, isActive and createdAt are not in "data", so they stay unchanged
            db.collection(Constants.COLLECTION_SERVICES).document(editingServiceId)
                    .update(data)
                    .addOnSuccessListener(unused -> onSaved("Service updated"))
                    .addOnFailureListener(this::onSaveFailed);
        } else {
            data.put("providerId", uid);
            data.put("isActive", true);
            data.put("createdAt", Timestamp.now());
            db.collection(Constants.COLLECTION_SERVICES)
                    .add(data)
                    .addOnSuccessListener(ref -> onSaved("Service added"))
                    .addOnFailureListener(this::onSaveFailed);
        }
    }

    private void onSaved(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
        finish();
    }

    private void onSaveFailed(Exception e) {
        setLoading(false);
        Toast.makeText(this, "Could not save: " + e.getMessage(), Toast.LENGTH_LONG).show();
    }

    // ---------------------------------------------------------------- delete

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle("Delete service")
                .setMessage("This cannot be undone. Delete this service?")
                .setPositiveButton("Delete", (dialog, which) -> deleteService())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteService() {
        setLoading(true);
        db.collection(Constants.COLLECTION_SERVICES).document(editingServiceId).delete()
                .addOnSuccessListener(unused -> onSaved("Service deleted"))
                .addOnFailureListener(e -> {
                    setLoading(false);
                    Toast.makeText(this, "Could not delete: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    // --------------------------------------------------------------- helpers

    private String getText(TextInputEditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString().trim();
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnSave.setEnabled(!loading && formReady);
        btnDelete.setEnabled(!loading);
    }
}