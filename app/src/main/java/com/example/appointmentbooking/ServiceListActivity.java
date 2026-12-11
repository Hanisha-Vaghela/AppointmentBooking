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

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Customer screen to browse services.
 * Category chips at the top filter the list. Only ACTIVE services are shown.
 */
public class ServiceListActivity extends AppCompatActivity
        implements ServiceAdapter.Listener, CategoryAdapter.Listener {

    private RecyclerView rvCategories, rvServices;
    private TextView tvBack, tvEmpty;
    private ProgressBar progressBar;

    private CategoryAdapter categoryAdapter;
    private ServiceAdapter serviceAdapter;

    private FirebaseFirestore db;
    private ListenerRegistration servicesListener;
    private String selectedCategoryId = null; // null means "All"

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_service_list);

        db = FirebaseFirestore.getInstance();

        tvBack = findViewById(R.id.tvBack);
        tvEmpty = findViewById(R.id.tvEmpty);
        progressBar = findViewById(R.id.progressBar);
        rvCategories = findViewById(R.id.rvCategories);
        rvServices = findViewById(R.id.rvServices);

        // Chips scroll sideways, services scroll up and down
        categoryAdapter = new CategoryAdapter(this);
        rvCategories.setLayoutManager(
                new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        rvCategories.setAdapter(categoryAdapter);

        serviceAdapter = new ServiceAdapter(false, this);
        rvServices.setLayoutManager(new LinearLayoutManager(this));
        rvServices.setAdapter(serviceAdapter);

        tvBack.setOnClickListener(v -> finish());

        loadCategories();
    }

    @Override
    protected void onStart() {
        super.onStart();
        listenToServices();
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (servicesListener != null) {
            servicesListener.remove();
            servicesListener = null;
        }
    }

    /** Load the chips: "All" first, then every category from Firestore. */
    private void loadCategories() {
        db.collection(Constants.COLLECTION_CATEGORIES).orderBy("sortOrder").get()
                .addOnSuccessListener(snapshots -> {
                    List<Category> list = new ArrayList<>();
                    list.add(Category.all());
                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        list.add(Category.fromDocument(doc));
                    }
                    categoryAdapter.setCategories(list);
                })
                .addOnFailureListener(e -> {
                    // Without categories the user can still see all services
                    List<Category> list = new ArrayList<>();
                    list.add(Category.all());
                    categoryAdapter.setCategories(list);
                });
    }

    /** Live list of active services, optionally limited to one category. */
    private void listenToServices() {
        if (servicesListener != null) servicesListener.remove();
        progressBar.setVisibility(View.VISIBLE);

        Query query = db.collection(Constants.COLLECTION_SERVICES)
                .whereEqualTo("isActive", true);
        if (selectedCategoryId != null) {
            query = query.whereEqualTo("categoryId", selectedCategoryId);
        }

        servicesListener = query.addSnapshotListener((snapshots, error) -> {
            progressBar.setVisibility(View.GONE);

            if (error != null || snapshots == null) {
                Toast.makeText(this, "Could not load services", Toast.LENGTH_LONG).show();
                return;
            }

            List<Service> list = new ArrayList<>();
            for (DocumentSnapshot doc : snapshots.getDocuments()) {
                list.add(Service.fromDocument(doc));
            }
            Collections.sort(list, (a, b) -> a.getTitle().compareToIgnoreCase(b.getTitle()));

            serviceAdapter.setServices(list);
            tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    /** A chip was tapped: remember the category and reload the list. */
    @Override
    public void onCategorySelected(Category category) {
        selectedCategoryId = category.getId(); // null for "All"
        listenToServices();
    }

    @Override
    public void onServiceClick(Service service) {
        Intent intent = new Intent(this, ServiceDetailActivity.class);
        intent.putExtra(Constants.EXTRA_SERVICE_ID, service.getId());
        startActivity(intent);
    }

    /** Not used here: customers cannot switch services on or off. */
    @Override
    public void onActiveToggled(Service service, boolean isActive) {
    }
}