package com.example.appointmentbooking;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Provider screen that lists all services created by the signed-in provider.
 * The list updates live: when a service is added, edited or deleted, it refreshes by itself.
 */
public class ManageServicesActivity extends AppCompatActivity implements ServiceAdapter.Listener {

    private RecyclerView rvServices;
    private TextView tvBack, tvEmpty;
    private ProgressBar progressBar;
    private ExtendedFloatingActionButton fabAdd;

    private ServiceAdapter adapter;
    private FirebaseFirestore db;
    private String uid;
    private ListenerRegistration servicesListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manage_services);

        db = FirebaseFirestore.getInstance();

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            finish();
            return;
        }
        uid = user.getUid();

        tvBack = findViewById(R.id.tvBack);
        tvEmpty = findViewById(R.id.tvEmpty);
        progressBar = findViewById(R.id.progressBar);
        fabAdd = findViewById(R.id.fabAdd);
        rvServices = findViewById(R.id.rvServices);

        adapter = new ServiceAdapter(true, this);
        rvServices.setLayoutManager(new LinearLayoutManager(this));
        rvServices.setAdapter(adapter);

        tvBack.setOnClickListener(v -> finish());
        fabAdd.setOnClickListener(v ->
                startActivity(new Intent(this, ServiceFormActivity.class)));

        // Make sure the default categories exist before the provider adds a service
        CategorySeeder.seedIfEmpty(db, () -> { });
    }

    /** Start listening when the screen becomes visible... */
    @Override
    protected void onStart() {
        super.onStart();
        listenToMyServices();
    }

    /** ...and stop when it is hidden, so we don't waste data or battery. */
    @Override
    protected void onStop() {
        super.onStop();
        if (servicesListener != null) {
            servicesListener.remove();
            servicesListener = null;
        }
    }

    private void listenToMyServices() {
        progressBar.setVisibility(View.VISIBLE);

        servicesListener = db.collection(Constants.COLLECTION_SERVICES)
                .whereEqualTo("providerId", uid)
                .addSnapshotListener((snapshots, error) -> {
                    progressBar.setVisibility(View.GONE);

                    if (error != null || snapshots == null) {
                        Toast.makeText(this, "Could not load services", Toast.LENGTH_LONG).show();
                        return;
                    }

                    List<Service> list = new ArrayList<>();
                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        list.add(Service.fromDocument(doc));
                    }
                    // Sorting here (not in the query) means no extra Firestore index is needed
                    Collections.sort(list, (a, b) -> a.getTitle().compareToIgnoreCase(b.getTitle()));

                    adapter.setServices(list);
                    tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
                });
    }

    /** Tapping a card opens the form in "edit" mode. */
    @Override
    public void onServiceClick(Service service) {
        Intent intent = new Intent(this, ServiceFormActivity.class);
        intent.putExtra(Constants.EXTRA_SERVICE_ID, service.getId());
        startActivity(intent);
    }

    /** The switch on a card turns a service on or off (customers only see active ones). */
    @Override
    public void onActiveToggled(Service service, boolean isActive) {
        db.collection(Constants.COLLECTION_SERVICES).document(service.getId())
                .update("isActive", isActive, "updatedAt", Timestamp.now())
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Could not update: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                    adapter.notifyDataSetChanged(); // put the switch back to its real state
                });
    }
}