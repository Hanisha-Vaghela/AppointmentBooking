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
 * Home screen for customers.
 * Shows a greeting, the next appointment, and shortcuts to the main features.
 */
public class CustomerDashboardActivity extends AppCompatActivity {

    private TextView tvGreeting, tvUpcomingTitle, tvUpcomingSubtitle;
    private MaterialCardView cardUpcoming, cardBrowse, cardMyAppointments,
            cardProfile, cardNotifications;
    private MaterialButton btnLogout;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_dashboard);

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
        loadCustomerName(user.getUid());
        loadUpcomingAppointment();
    }

    /** Connect Java variables with the views in the XML file. */
    private void initViews() {
        tvGreeting = findViewById(R.id.tvGreeting);
        tvUpcomingTitle = findViewById(R.id.tvUpcomingTitle);
        tvUpcomingSubtitle = findViewById(R.id.tvUpcomingSubtitle);

        cardUpcoming = findViewById(R.id.cardUpcoming);
        cardBrowse = findViewById(R.id.cardBrowse);
        cardMyAppointments = findViewById(R.id.cardMyAppointments);
        cardProfile = findViewById(R.id.cardProfile);
        cardNotifications = findViewById(R.id.cardNotifications);

        btnLogout = findViewById(R.id.btnLogout);
    }

    /**
     * Each card will open its own screen later.
     * Those screens do not exist yet, so for now we show a short message.
     * When you create a screen, replace the toast with startActivity(...).
     */
    private void setClickListeners() {
        cardUpcoming.setOnClickListener(v -> comingSoon("Appointment details"));
        cardBrowse.setOnClickListener(v ->
                startActivity(new Intent(this, ServiceListActivity.class)));
        cardMyAppointments.setOnClickListener(v -> comingSoon("My Appointments"));
        cardProfile.setOnClickListener(v ->
                startActivity(new Intent(this, CustomerProfileActivity.class)));
        cardNotifications.setOnClickListener(v -> comingSoon("Notifications"));

        btnLogout.setOnClickListener(v -> confirmLogout());
    }

    /** Read the customer's name from Firestore and show it in the greeting. */
    private void loadCustomerName(String uid) {
        db.collection("users").document(uid).get()
                .addOnSuccessListener(doc -> {
                    String name = doc.getString("name");
                    if (name != null && !name.isEmpty()) {
                        tvGreeting.setText("Hello, " + name);
                    }
                });
        // If this fails we simply keep the default text "Hello, Customer"
    }

    /**
     * Shows the customer's next appointment.
     * TODO: query the appointments collection (status pending/approved, nearest
     * date first) and fill the two TextViews. Until then we show the empty state.
     */
    private void loadUpcomingAppointment() {
        tvUpcomingTitle.setText("No upcoming appointments");
        tvUpcomingSubtitle.setText("Browse services to book your first one");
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