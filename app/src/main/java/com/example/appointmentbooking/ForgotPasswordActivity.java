package com.example.appointmentbooking;

import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;

public class ForgotPasswordActivity extends AppCompatActivity {

    private TextInputLayout tilEmail;
    private TextInputEditText etEmail;
    private MaterialButton btnReset;
    private TextView tvBackToLogin;
    private ProgressBar progressBar;

    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);

        mAuth = FirebaseAuth.getInstance();

        tilEmail = findViewById(R.id.tilEmail);
        etEmail = findViewById(R.id.etEmail);
        btnReset = findViewById(R.id.btnReset);
        tvBackToLogin = findViewById(R.id.tvBackToLogin);
        progressBar = findViewById(R.id.progressBar);

        btnReset.setOnClickListener(v -> sendResetLink());
        tvBackToLogin.setOnClickListener(v -> finish());
    }

    private boolean validateEmail(String email) {
        tilEmail.setError(null);
        if (email.isEmpty()) {
            tilEmail.setError("Email is required");
            return false;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError("Enter a valid email address");
            return false;
        }
        return true;
    }

    private void sendResetLink() {
        String email = etEmail.getText() == null ? "" : etEmail.getText().toString().trim();
        if (!validateEmail(email)) return;

        setLoading(true);
        mAuth.sendPasswordResetEmail(email)
                .addOnCompleteListener(task -> {
                    setLoading(false);
                    if (task.isSuccessful()) {
                        Toast.makeText(this,
                                "Reset link sent. Check your email.",
                                Toast.LENGTH_LONG).show();
                        finish();
                    } else {
                        Exception e = task.getException();
                        String msg;
                        if (e instanceof com.google.firebase.auth.FirebaseAuthInvalidUserException) {
                            msg = "No account found with this email";
                        } else if (e instanceof com.google.firebase.FirebaseNetworkException) {
                            msg = "Network error. Check your connection";
                        } else {
                            msg = e != null ? e.getMessage() : "Failed to send reset link";
                        }
                        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnReset.setEnabled(!loading);
    }
}