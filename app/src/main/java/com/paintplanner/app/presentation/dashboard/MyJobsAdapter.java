package com.paintplanner.app.presentation.dashboard;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.paintplanner.app.databinding.ItemMyJobBinding;
import java.util.ArrayList;
import java.util.List;

public class MyJobsAdapter extends RecyclerView.Adapter<MyJobsAdapter.ViewHolder> {

    public interface OnJobClickListener {
        void onLocationClick(JobItem item);
        void onDetailsClick(JobItem item);
        void onFavouriteClick(JobItem item);
        void onStartWorkClick(JobItem item);
        void onCompleteJobClick(JobItem item);
        void onCancelJobClick(JobItem item);
    }

    public static class JobItem {
        public String id;
        public String customerName; // The main title (e.g., "Sahil")
        public String status;
        public String workType;
        public String address;
        public String serviceTitle; // The subtitle (e.g., "1 BHK Job")
        public String dateTime;
        public String phone;
        public String latitude;
        public String longitude;
        public String carpetArea;
        public String sourceTable;
        public boolean isFavourite;

        public JobItem(String id, String customerName, String status, String workType, String address, String serviceTitle, String dateTime, String phone, String latitude, String longitude, String carpetArea, String sourceTable, boolean isFavourite) {
            this.id = id;
            this.customerName = customerName;
            this.status = status;
            this.workType = workType;
            this.address = address;
            this.serviceTitle = serviceTitle;
            this.dateTime = dateTime;
            this.phone = phone;
            this.latitude = latitude;
            this.longitude = longitude;
            this.carpetArea = carpetArea;
            this.sourceTable = sourceTable;
            this.isFavourite = isFavourite;
        }
    }

    private List<JobItem> jobs;
    private final OnJobClickListener listener;

    public MyJobsAdapter(List<JobItem> jobs, OnJobClickListener listener) {
        this.jobs = jobs;
        this.listener = listener;
    }

    public void updateList(List<JobItem> newList) {
        this.jobs = new ArrayList<>(newList);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemMyJobBinding binding = ItemMyJobBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        JobItem item = jobs.get(position);
        
        // Header Text
        holder.binding.tvCustomerName.setText(item.customerName != null ? item.customerName : "Unknown Customer");
        
        // Status Badge (Blue/Black theme)
        String displayStatus = item.status;
        int badgeColor = android.graphics.Color.parseColor("#2196F3"); // Default Blue

        if ("Accepted".equalsIgnoreCase(item.status) || "Inspected".equalsIgnoreCase(item.status) || "Inspection Completed".equalsIgnoreCase(item.status) || "Pending".equalsIgnoreCase(item.status) || "New".equalsIgnoreCase(item.status)) {
            displayStatus = "Pending";
            badgeColor = android.graphics.Color.parseColor("#6366F1"); // Indigo
        } else if ("Completed".equalsIgnoreCase(item.status) || "Complete".equalsIgnoreCase(item.status) || 
                   "Finished".equalsIgnoreCase(item.status) || "Done".equalsIgnoreCase(item.status) ||
                   "Finish".equalsIgnoreCase(item.status) || "Success".equalsIgnoreCase(item.status) ||
                   "Work Completed".equalsIgnoreCase(item.status) || "Work Finished".equalsIgnoreCase(item.status) ||
                   "Closed".equalsIgnoreCase(item.status)) {
            displayStatus = "Done";
            badgeColor = android.graphics.Color.parseColor("#10B981"); // Green
        } else if ("Ongoing".equalsIgnoreCase(item.status) || "In Progress".equalsIgnoreCase(item.status) || "Working".equalsIgnoreCase(item.status)) {
            displayStatus = "Ongoing";
            badgeColor = android.graphics.Color.parseColor("#F59E0B"); // Orange
        } else if ("Cancelled".equalsIgnoreCase(item.status) || "Rejected".equalsIgnoreCase(item.status)) {
            displayStatus = "Cancelled";
            badgeColor = android.graphics.Color.parseColor("#EF4444"); // Red
        }
        
        // Quick Action Buttons Visibility
        String s = item.status != null ? item.status.toLowerCase().trim() : "";
        if (s.equals("accepted") || s.equals("inspected") || s.equals("pending") || s.equals("new")) {
            holder.binding.btnStartWork.setVisibility(android.view.View.VISIBLE);
            holder.binding.btnCancelJob.setVisibility(android.view.View.VISIBLE);
            holder.binding.btnCompleteJob.setVisibility(android.view.View.GONE);
        } else if (s.equals("ongoing") || s.equals("in progress") || s.equals("working")) {
            holder.binding.btnStartWork.setVisibility(android.view.View.GONE);
            holder.binding.btnCancelJob.setVisibility(android.view.View.GONE);
            holder.binding.btnCompleteJob.setVisibility(android.view.View.VISIBLE);
        } else {
            holder.binding.btnStartWork.setVisibility(android.view.View.GONE);
            holder.binding.btnCancelJob.setVisibility(android.view.View.GONE);
            holder.binding.btnCompleteJob.setVisibility(android.view.View.GONE);
        }

        holder.binding.btnStartWork.setOnClickListener(v -> {
            if (listener != null) listener.onStartWorkClick(item);
        });

        holder.binding.btnCompleteJob.setOnClickListener(v -> {
            if (listener != null) listener.onCompleteJobClick(item);
        });

        holder.binding.btnCancelJob.setOnClickListener(v -> {
            if (listener != null) listener.onCancelJobClick(item);
        });

        holder.binding.tvJobStatus.setText(displayStatus);
        holder.binding.tvJobStatus.setTextColor(badgeColor);
        holder.binding.tvJobStatus.setBackgroundTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.WHITE));
        
        // Work Type Badge
        if (item.workType != null && !item.workType.isEmpty()) {
            holder.binding.tvJobWorkType.setText(item.workType);
            holder.binding.tvJobWorkType.setVisibility(android.view.View.VISIBLE);
        } else {
            holder.binding.tvJobWorkType.setVisibility(android.view.View.GONE);
        }

        holder.binding.tvJobAddress.setText(item.address);
        
        // Subtitle text (Service Title)
        holder.binding.tvJobService.setText(item.serviceTitle != null ? item.serviceTitle : "General Job");
        
        holder.binding.tvJobDatetime.setText(item.dateTime);

        // Favourite toggle
        holder.binding.btnFavourite.setColorFilter(item.isFavourite ? 
                android.graphics.Color.parseColor("#EF4444") : 
                android.graphics.Color.parseColor("#64748B"));

        holder.binding.btnFavourite.setOnClickListener(v -> {
            item.isFavourite = !item.isFavourite;
            notifyItemChanged(position);
            if (listener != null) listener.onFavouriteClick(item);
        });

        holder.binding.btnLocation.setOnClickListener(v -> listener.onLocationClick(item));
        holder.binding.btnDetails.setOnClickListener(v -> listener.onDetailsClick(item));
        
        holder.itemView.setOnClickListener(v -> listener.onDetailsClick(item));
    }

    @Override
    public int getItemCount() {
        return jobs.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemMyJobBinding binding;
        public ViewHolder(ItemMyJobBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
