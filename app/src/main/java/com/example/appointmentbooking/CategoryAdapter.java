package com.example.appointmentbooking;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;

import java.util.ArrayList;
import java.util.List;

/**
 * Shows categories as a row of chips. Exactly one chip is selected at a time.
 * The first chip is always "All" (its category id is null).
 */
public class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.CategoryViewHolder> {

    public interface Listener {
        /** Called when a chip is tapped. category.getId() is null for "All". */
        void onCategorySelected(Category category);
    }

    private final List<Category> categories = new ArrayList<>();
    private final Listener listener;
    private int selectedPosition = 0; // "All" is selected at the start

    public CategoryAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setCategories(List<Category> newCategories) {
        categories.clear();
        categories.addAll(newCategories);
        selectedPosition = 0;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CategoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_category, parent, false);
        return new CategoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CategoryViewHolder holder, int position) {
        Category category = categories.get(position);

        holder.chip.setText(category.getName());
        holder.chip.setChecked(position == selectedPosition);

        holder.chip.setOnClickListener(v -> {
            int clicked = holder.getBindingAdapterPosition();
            if (clicked == RecyclerView.NO_POSITION) return;

            selectedPosition = clicked;
            notifyDataSetChanged(); // redraw so only the tapped chip looks selected
            listener.onCategorySelected(categories.get(clicked));
        });
    }

    @Override
    public int getItemCount() {
        return categories.size();
    }

    static class CategoryViewHolder extends RecyclerView.ViewHolder {
        final Chip chip;

        CategoryViewHolder(@NonNull View itemView) {
            super(itemView);
            chip = itemView.findViewById(R.id.chipCategory);
        }
    }
}