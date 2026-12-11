package com.example.appointmentbooking;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.firestore.FirebaseFirestore;

/**
 * Shows everything about one service.
 * The "Book Appointment" button is the start of the booking flow (built in a later phase).
 */
public class ServiceDetailActivity extends AppCompatActivity {

    private TextView tvBack, tvTitle, tvCategory, tvProvider, tvPrice, tvDuration, tvDescription;
    private MaterialButton btnBook;
    private ProgressBar progressBar;

    private String serviceId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_service_detail);

        serviceId = getIntent().getStringExtra(Constants.EXTRA_SERVICE_ID);
        if (serviceId == null) {
            Toast.makeText(this, "Service not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        tvBack = findViewById(R.id.tvBack);
        tvTitle = findViewById(R.id.tvTitle);
        tvCategory = findViewById(R.id.tvCategory);
        tvProvider = findViewById(R.id.tvProvider);
        tvPrice = findViewById(R.id.tvPrice);
        tvDuration = findViewById(R.id.tvDuration);
        tvDescription = findViewById(R.id.tvDescription);
        btnBook = findViewById(R.id.btnBook);
        progressBar = findViewById(R.id.progressBar);

        tvBack.setOnClickListener(v -> finish());

        loadService();
    }

    private void loadService() {
        progressBar.setVisibility(View.VISIBLE);

        FirebaseFirestore.getInstance()
                .collection(Constants.COLLECTION_SERVICES).document(serviceId).get()
                .addOnSuccessListener(doc -> {
                    progressBar.setVisibility(View.GONE);

                    if (!doc.exists()) {
                        Toast.makeText(this, "This service no longer exists", Toast.LENGTH_LONG).show();
                        finish();
                        return;
                    }

                    Service service = Service.fromDocument(doc);

                    // An inactive service cannot be booked
                    if (!service.isActive()) {
                        Toast.makeText(this, "This service is not available right now",
                                Toast.LENGTH_LONG).show();
                        finish();
                        return;
                    }

                    showService(service);
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Could not load service: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    private void showService(Service service) {
        tvTitle.setText(service.getTitle());
        tvCategory.setText(service.getCategoryName());
        tvProvider.setText("Provided by " + service.getProviderName());
        tvPrice.setText(service.getPriceText());
        tvDuration.setText(service.getDurationText());
        tvDescription.setText(service.getDescription().isEmpty()
                ? "No description provided." : service.getDescription());

        btnBook.setEnabled(true);
        btnBook.setOnClickListener(v -> {
            // TODO (booking phase): open BookAppointmentActivity and pass this service's id
            Toast.makeText(this, "Booking will be added in the next phase",
                    Toast.LENGTH_SHORT).show();
        });
    }
}