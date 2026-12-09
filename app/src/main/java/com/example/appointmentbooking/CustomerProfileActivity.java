package com.example.appointmentbooking;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Lets a customer view and update their own profile.
 * Only the signed-in user's own document (users/{uid}) is read or written.
 */
public class CustomerProfileActivity extends AppCompatActivity {

    // Same rules as the signup screen
    private static final Pattern PHONE_PATTERN = Pattern.compile("^[6-9]\\d{9}$");
    private static final Pattern NAME_PATTERN = Pattern.compile("^[A-Za-z][A-Za-z .'-]{1,49}$");

    private TextInputLayout tilName, tilPhone;
    private TextInputEditText etName, etEmail, etPhone;
    private TextView tvBack, tvInitial;
    private MaterialButton btnSave;
    private ProgressBar progressBar;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private String uid;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_profile);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            finish();
            return;
        }
        uid = user.getUid();

        initViews();
        tvBack.setOnClickListener(v -> finish());
        btnSave.setOnClickListener(v -> saveProfile());

        loadProfile();
    }

    private void initViews() {
        tvBack = findViewById(R.id.tvBack);
        tvInitial = findViewById(R.id.tvInitial);
        tilName = findViewById(R.id.tilName);
        tilPhone = findViewById(R.id.tilPhone);
        etName = findViewById(R.id.etName);
        etEmail = findViewById(R.id.etEmail);
        etPhone = findViewById(R.id.etPhone);
        btnSave = findViewById(R.id.btnSave);
        progressBar = findViewById(R.id.progressBar);
    }

    /** Fill the form with the data saved in Firestore. */
    private void loadProfile() {
        setLoading(true);
        db.collection("users").document(uid).get()
                .addOnSuccessListener(doc -> {
                    setLoading(false);
                    if (!doc.exists()) {
                        Toast.makeText(this, "Profile not found", Toast.LENGTH_LONG).show();
                        return;
                    }
                    String name = doc.getString("name");
                    etName.setText(name);
                    etEmail.setText(doc.getString("email"));
                    etPhone.setText(doc.getString("phone"));
                    showInitial(name);
                    btnSave.setEnabled(true); // allow saving only after data has loaded
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    Toast.makeText(this, "Could not load profile: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    private boolean validateInputs(String name, String phone) {
        boolean valid = true;
        tilName.setError(null);
        tilPhone.setError(null);

        if (name.isEmpty()) {
            tilName.setError("Full name is required");
            valid = false;
        } else if (!NAME_PATTERN.matcher(name).matches()) {
            tilName.setError("Enter a valid name (letters only, 2-50 characters)");
            valid = false;
        }

        if (phone.isEmpty()) {
            tilPhone.setError("Phone number is required");
            valid = false;
        } else if (!PHONE_PATTERN.matcher(phone).matches()) {
            tilPhone.setError("Enter a valid 10-digit mobile number");
            valid = false;
        }
        return valid;
    }

    private void saveProfile() {
        String name = etName.getText() == null ? "" : etName.getText().toString().trim();
        String phone = etPhone.getText() == null ? "" : etPhone.getText().toString().trim();

        if (!validateInputs(name, phone)) return;

        // Only these fields are updated. The role is never touched here.
        Map<String, Object> updates = new HashMap<>();
        updates.put("name", name);
        updates.put("phone", phone);
        updates.put("updatedAt", Timestamp.now());

        setLoading(true);
        db.collection("users").document(uid).update(updates)
                .addOnSuccessListener(unused -> {
                    setLoading(false);
                    showInitial(name);
                    Toast.makeText(this, "Profile updated", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    Toast.makeText(this, "Update failed: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    /** Show the first letter of the name inside the round avatar. */
    private void showInitial(String name) {
        if (name != null && !name.isEmpty()) {
            tvInitial.setText(name.substring(0, 1).toUpperCase());
        }
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        if (loading) btnSave.setEnabled(false);
        else if (etName.getText() != null && etName.getText().length() > 0) btnSave.setEnabled(true);
    }
}