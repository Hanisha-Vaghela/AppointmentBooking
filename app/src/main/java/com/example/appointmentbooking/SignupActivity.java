package com.example.appointmentbooking;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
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

public class SignupActivity extends AppCompatActivity {

    // At least 8 chars, 1 upper, 1 lower, 1 digit, 1 special, no spaces
    private static final Pattern PASSWORD_PATTERN = Pattern.compile(
            "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9])(?=\\S+$).{8,}$");
    // Indian mobile number: 10 digits starting with 6-9
    private static final Pattern PHONE_PATTERN = Pattern.compile("^[6-9]\\d{9}$");
    private static final Pattern NAME_PATTERN = Pattern.compile("^[A-Za-z][A-Za-z .'-]{1,49}$");

    private TextInputLayout tilName, tilEmail, tilPhone, tilPassword, tilConfirmPassword;
    private TextInputEditText etName, etEmail, etPhone, etPassword, etConfirmPassword;
    private RadioGroup rgRole;
    private MaterialButton btnSignup;
    private TextView tvLogin;
    private ProgressBar progressBar;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        tilName = findViewById(R.id.tilName);
        tilEmail = findViewById(R.id.tilEmail);
        tilPhone = findViewById(R.id.tilPhone);
        tilPassword = findViewById(R.id.tilPassword);
        tilConfirmPassword = findViewById(R.id.tilConfirmPassword);
        etName = findViewById(R.id.etName);
        etEmail = findViewById(R.id.etEmail);
        etPhone = findViewById(R.id.etPhone);
        etPassword = findViewById(R.id.etPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);
        rgRole = findViewById(R.id.rgRole);
        btnSignup = findViewById(R.id.btnSignup);
        tvLogin = findViewById(R.id.tvLogin);
        progressBar = findViewById(R.id.progressBar);

        btnSignup.setOnClickListener(v -> attemptSignup());
        tvLogin.setOnClickListener(v -> finish());
    }

    private String text(TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString();
    }

    private boolean validateInputs(String name, String email, String phone,
                                   String password, String confirm) {
        boolean valid = true;
        tilName.setError(null);
        tilEmail.setError(null);
        tilPhone.setError(null);
        tilPassword.setError(null);
        tilConfirmPassword.setError(null);

        if (name.isEmpty()) {
            tilName.setError("Full name is required");
            valid = false;
        } else if (!NAME_PATTERN.matcher(name).matches()) {
            tilName.setError("Enter a valid name (letters only, 2-50 characters)");
            valid = false;
        }

        if (email.isEmpty()) {
            tilEmail.setError("Email is required");
            valid = false;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError("Enter a valid email address");
            valid = false;
        }

        if (phone.isEmpty()) {
            tilPhone.setError("Phone number is required");
            valid = false;
        } else if (!PHONE_PATTERN.matcher(phone).matches()) {
            tilPhone.setError("Enter a valid 10-digit mobile number");
            valid = false;
        }

        if (password.isEmpty()) {
            tilPassword.setError("Password is required");
            valid = false;
        } else if (!PASSWORD_PATTERN.matcher(password).matches()) {
            tilPassword.setError("Min 8 chars with upper, lower, number & special character, no spaces");
            valid = false;
        }

        if (confirm.isEmpty()) {
            tilConfirmPassword.setError("Please confirm your password");
            valid = false;
        } else if (!confirm.equals(password)) {
            tilConfirmPassword.setError("Passwords do not match");
            valid = false;
        }

        if (rgRole.getCheckedRadioButtonId() == -1) {
            Toast.makeText(this, "Please select a role", Toast.LENGTH_SHORT).show();
            valid = false;
        }
        return valid;
    }

    private void attemptSignup() {
        String name = text(etName).trim();
        String email = text(etEmail).trim();
        String phone = text(etPhone).trim();
        String password = text(etPassword);
        String confirm = text(etConfirmPassword);

        if (!validateInputs(name, email, phone, password, confirm)) return;

        final String role = rgRole.getCheckedRadioButtonId() == R.id.rbProvider
                ? "provider" : "customer";

        setLoading(true);
        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = mAuth.getCurrentUser();
                        if (user != null) saveUserProfile(user, name, email, phone, role);
                    } else {
                        setLoading(false);
                        Toast.makeText(this, getAuthErrorMessage(task.getException()),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void saveUserProfile(FirebaseUser user, String name, String email,
                                 String phone, String role) {
        Map<String, Object> data = new HashMap<>();
        data.put("uid", user.getUid());
        data.put("name", name);
        data.put("email", email);
        data.put("phone", phone);
        data.put("role", role);
        data.put("createdAt", Timestamp.now());

        db.collection("users").document(user.getUid()).set(data)
                .addOnSuccessListener(unused -> {
                    user.sendEmailVerification().addOnCompleteListener(t -> {
                        setLoading(false);
                        Toast.makeText(this,
                                "Account created! Verify your email, then login.",
                                Toast.LENGTH_LONG).show();
                        mAuth.signOut();
                        Intent intent = new Intent(this, LoginActivity.class);
                        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                        startActivity(intent);
                        finish();
                    });
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    // Roll back the auth account so the user can retry cleanly
                    user.delete();
                    Toast.makeText(this, "Failed to save profile: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    private String getAuthErrorMessage(Exception e) {
        if (e instanceof com.google.firebase.auth.FirebaseAuthUserCollisionException) {
            return "This email is already registered";
        } else if (e instanceof com.google.firebase.auth.FirebaseAuthWeakPasswordException) {
            return "Password is too weak";
        } else if (e instanceof com.google.firebase.FirebaseNetworkException) {
            return "Network error. Check your connection";
        }
        return e != null ? e.getMessage() : "Signup failed";
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnSignup.setEnabled(!loading);
    }
}