package com.paintplanner.app.presentation.dashboard;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.paintplanner.app.R;
import com.paintplanner.app.databinding.ItemPaintingServiceBinding;

import java.util.List;

public class ServiceAdapter extends RecyclerView.Adapter<ServiceAdapter.ViewHolder> {

    public static class ServiceItem {
        String title;
        String subtitle;
        String imageUrl;

        public ServiceItem(String title, String subtitle, String imageUrl) {
            this.title = title;
            this.subtitle = subtitle;
            this.imageUrl = imageUrl;
        }
    }

    public interface OnServiceClickListener {
        void onGetEstimateClick(ServiceItem item);
    }

    private List<ServiceItem> services;
    private final OnServiceClickListener listener;

    public ServiceAdapter(List<ServiceItem> services, OnServiceClickListener listener) {
        this.services = services;
        this.listener = listener;
    }

    public void updateList(List<ServiceItem> newList) {
        this.services = newList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemPaintingServiceBinding binding = ItemPaintingServiceBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ServiceItem item = services.get(position);
        holder.binding.serviceTitle.setText(item.title);
        holder.binding.serviceSubtitle.setText(item.subtitle);

        Glide.with(holder.itemView.getContext())
                .load(item.imageUrl)
                .centerCrop()
                .into(holder.binding.serviceImage);

        holder.binding.btnAction.setOnClickListener(v -> {
            if (listener != null) {
                listener.onGetEstimateClick(item);
            }
        });

        holder.binding.serviceImage.setOnClickListener(v -> {
            if (listener != null) {
                listener.onGetEstimateClick(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return services.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemPaintingServiceBinding binding;

        public ViewHolder(ItemPaintingServiceBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
