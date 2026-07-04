package com.paintplanner.app.presentation.dashboard;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.paintplanner.app.R;
import com.paintplanner.app.databinding.ItemPaintingCategoryBinding;

import java.util.List;

public class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.ViewHolder> {

    public static class CategoryItem {
        String name;
        String imageUrl;

        public CategoryItem(String name, String imageUrl) {
            this.name = name;
            this.imageUrl = imageUrl;
        }
    }

    public interface OnCategoryClickListener {
        void onCategoryClick(CategoryItem item);
    }

    private final List<CategoryItem> categories;
    private final OnCategoryClickListener listener;

    public CategoryAdapter(List<CategoryItem> categories, OnCategoryClickListener listener) {
        this.categories = categories;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemPaintingCategoryBinding binding = ItemPaintingCategoryBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        CategoryItem item = categories.get(position);
        holder.binding.categoryName.setText(item.name);

        Glide.with(holder.itemView.getContext())
                .load(item.imageUrl)
                .centerInside()
                .into(holder.binding.categoryIcon);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onCategoryClick(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return categories.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemPaintingCategoryBinding binding;

        public ViewHolder(ItemPaintingCategoryBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
