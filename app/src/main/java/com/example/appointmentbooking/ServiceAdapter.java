package com.example.appointmentbooking;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.switchmaterial.SwitchMaterial;

import java.util.ArrayList;
import java.util.List;

/**
 * Shows a list of services in a RecyclerView.
 *
 * It works in two modes:
 *  - manageMode = true  : provider's "My Services" list (shows an Active switch)
 *  - manageMode = false : customer's browse list (shows the provider's name)
 */
public class ServiceAdapter extends RecyclerView.Adapter<ServiceAdapter.ServiceViewHolder> {

    /** The screen that owns the list implements this to react to taps. */
    public interface Listener {
        void onServiceClick(Service service);

        void onActiveToggled(Service service, boolean isActive);
    }

    private final List<Service> services = new ArrayList<>();
    private final boolean manageMode;
    private final Listener listener;

    public ServiceAdapter(boolean manageMode, Listener listener) {
        this.manageMode = manageMode;
        this.listener = listener;
    }

    /** Replace the whole list with new data and redraw. */
    public void setServices(List<Service> newServices) {
        services.clear();
        services.addAll(newServices);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ServiceViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_service, parent, false);
        return new ServiceViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ServiceViewHolder holder, int position) {
        Service service = services.get(position);

        holder.tvTitle.setText(service.getTitle());
        holder.tvCategory.setText(service.getCategoryName());
        holder.tvPriceDuration.setText(
                service.getPriceText() + "  •  " + service.getDurationText());

        // Description is optional, so hide the line when it is empty
        if (service.getDescription().isEmpty()) {
            holder.tvDescription.setVisibility(View.GONE);
        } else {
            holder.tvDescription.setVisibility(View.VISIBLE);
            holder.tvDescription.setText(service.getDescription());
        }

        if (manageMode) {
            holder.tvProvider.setVisibility(View.GONE);
            holder.switchActive.setVisibility(View.VISIBLE);
            holder.tvStatus.setVisibility(View.VISIBLE);
            holder.tvStatus.setText(service.isActive() ? "Active" : "Inactive");

            // Remove the old listener first, otherwise setChecked() would trigger it
            holder.switchActive.setOnCheckedChangeListener(null);
            holder.switchActive.setChecked(service.isActive());
            holder.switchActive.setOnCheckedChangeListener(
                    (button, isChecked) -> listener.onActiveToggled(service, isChecked));

            // Fade out inactive services so they are easy to spot
            holder.itemView.setAlpha(service.isActive() ? 1f : 0.6f);
        } else {
            holder.tvProvider.setVisibility(View.VISIBLE);
            holder.tvProvider.setText("by " + service.getProviderName());
            holder.switchActive.setVisibility(View.GONE);
            holder.tvStatus.setVisibility(View.GONE);
            holder.itemView.setAlpha(1f);
        }

        holder.itemView.setOnClickListener(v -> listener.onServiceClick(service));
    }

    @Override
    public int getItemCount() {
        return services.size();
    }

    /** Holds the views of one row so they are not looked up again and again. */
    static class ServiceViewHolder extends RecyclerView.ViewHolder {
        final TextView tvTitle, tvCategory, tvProvider, tvDescription, tvPriceDuration, tvStatus;
        final SwitchMaterial switchActive;

        ServiceViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvCategory = itemView.findViewById(R.id.tvCategory);
            tvProvider = itemView.findViewById(R.id.tvProvider);
            tvDescription = itemView.findViewById(R.id.tvDescription);
            tvPriceDuration = itemView.findViewById(R.id.tvPriceDuration);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            switchActive = itemView.findViewById(R.id.switchActive);
        }
    }
}