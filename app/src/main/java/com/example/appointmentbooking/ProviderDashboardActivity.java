package com.example.appointmentbooking;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

/**
 * Home screen for service providers.
 * Shows a greeting, a small summary, and shortcuts to the provider's tools.
 */
public class ProviderDashboardActivity extends AppCompatActivity {

    private TextView tvGreeting, tvTodayCount, tvPendingCount, tvServicesCount;
    private MaterialCardView cardManageServices, cardAvailability, cardRequests, cardAppointments;
    private MaterialButton btnProfile, btnLogout;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_provider_dashboard);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Safety check: nobody should see this screen without being signed in
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            goToLogin();
            return;
        }

        initViews();
        setClickListeners();
        loadProviderName(user.getUid());
    }

    /** Refresh the numbers every time the screen comes back (for example after adding a service). */
    @Override
    protected void onResume() {
        super.onResume();
        if (mAuth.getCurrentUser() != null && tvServicesCount != null) {
            loadSummary();
        }
    }

    /** Connect Java variables with the views in the XML file. */
    private void initViews() {
        tvGreeting = findViewById(R.id.tvGreeting);
        tvTodayCount = findViewById(R.id.tvTodayCount);
        tvPendingCount = findViewById(R.id.tvPendingCount);
        tvServicesCount = findViewById(R.id.tvServicesCount);

        cardManageServices = findViewById(R.id.cardManageServices);
        cardAvailability = findViewById(R.id.cardAvailability);
        cardRequests = findViewById(R.id.cardRequests);
        cardAppointments = findViewById(R.id.cardAppointments);

        btnProfile = findViewById(R.id.btnProfile);
        btnLogout = findViewById(R.id.btnLogout);
    }


    /**
     * Each card will open its own screen later.
     * Those screens do not exist yet, so for now we show a short message.
     * When you create a screen, replace the toast with startActivity(...).
     */
    private void setClickListeners() {
        cardManageServices.setOnClickListener(v ->
                startActivity(new Intent(this, ManageServicesActivity.class)));
        cardAvailability.setOnClickListener(v ->
                startActivity(new Intent(
                                this,
                                ManageAvailabilityActivity.class
                        )
//                comingSoon("Availability")
        );
        cardRequests.setOnClickListener(v -> comingSoon("Requests"));
        cardAppointments.setOnClickListener(v -> comingSoon("Appointments"));

        btnProfile.setOnClickListener(v ->
                startActivity(new Intent(this, ProviderProfileActivity.class)));
        btnLogout.setOnClickListener(v -> confirmLogout());
    }

    /** Read the provider's name from Firestore and show it in the greeting. */
    private void loadProviderName(String uid) {
        db.collection("users").document(uid).get()
                .addOnSuccessListener(doc -> {
                    String name = doc.getString("name");
                    if (name != null && !name.isEmpty()) {
                        tvGreeting.setText("Hello, " + name);
                    }
                });
        // If this fails we simply keep the default text "Hello, Provider"
    }

    /**
     * Summary numbers (appointments today, pending requests, services).
     * The services count is read from Firestore.
     * TODO: fill "Today" and "Pending" once the appointments collection exists.
     */
    private void loadSummary() {
        tvTodayCount.setText("0");
        tvPendingCount.setText("0");
        tvServicesCount.setText("0");

        // Count the services that belong to this provider
        db.collection(Constants.COLLECTION_SERVICES)
                .whereEqualTo("providerId", mAuth.getCurrentUser().getUid())
                .get()
                .addOnSuccessListener(snapshots ->
                        tvServicesCount.setText(String.valueOf(snapshots.size())));
    }

    private void comingSoon(String feature) {
        Toast.makeText(this, feature + " will be added soon", Toast.LENGTH_SHORT).show();
    }

    /** Ask before logging out so it is not done by accident. */
    private void confirmLogout() {
        new AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Logout", (dialog, which) -> {
                    mAuth.signOut();
                    goToLogin();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    /** Open the login screen and clear the back stack so Back can't return here. */
    private void goToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}