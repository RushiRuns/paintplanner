package com.paintplanner.app.presentation.dashboard;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.paintplanner.app.R;
import com.paintplanner.app.databinding.ItemPartnerJobBinding;
import java.util.List;

public class PartnerJobAdapter extends RecyclerView.Adapter<PartnerJobAdapter.ViewHolder> {

    public interface OnJobClickListener {
        void onLocationClick(JobItem item);
        void onDetailsClick(JobItem item);
        void onFavouriteClick(JobItem item);
    }

    public static class JobItem {
        public String id; // Added ID field
        public String customerName; // This will be the title (e.g. 2 BHK Enquiry)
        public String status;
        public String workType; 
        public String address;
        public String service; // Not used in current layout
        public String dateTime;
        public String phone;
        public String customerDisplayName; // The real human name
        public String latitude;
        public String longitude;
        public String sourceTable;
        public boolean isFavourite;

        public JobItem(String id, String customerName, String status, String workType, String address, String service, String dateTime, String phone, String customerDisplayName, String latitude, String longitude, String sourceTable) {
            this.id = id;
            this.customerName = customerName;
            this.status = status;
            this.workType = workType;
            this.address = address;
            this.service = service;
            this.dateTime = dateTime;
            this.phone = phone;
            this.customerDisplayName = customerDisplayName;
            this.latitude = latitude;
            this.longitude = longitude;
            this.sourceTable = sourceTable;
        }
    }

    private List<JobItem> jobs;
    private final OnJobClickListener listener;
    private boolean showFavourite = true;

    public PartnerJobAdapter(List<JobItem> jobs, OnJobClickListener listener) {
        this.jobs = jobs;
        this.listener = listener;
    }

    public void setShowFavourite(boolean showFavourite) {
        this.showFavourite = showFavourite;
        notifyDataSetChanged();
    }

    public void updateList(List<JobItem> newList) {
        this.jobs = newList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemPartnerJobBinding binding = ItemPartnerJobBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        JobItem item = jobs.get(position);
        
        // Header: Show actual customer name (Sahil Patil) instead of "New Enquiry"
        holder.binding.tvCustomerName.setText(item.customerDisplayName != null ? item.customerDisplayName : item.customerName);
        
        // Status Badge (Blue/Black theme)
        String displayStatus = item.status;
        int badgeColor = android.graphics.Color.parseColor("#2196F3"); // Default Blue

        // Map Inspected leads to "Done" for My Leads view
        if (("ongoing".equalsIgnoreCase(item.sourceTable) && "Pending".equalsIgnoreCase(item.status)) || "Inspected".equalsIgnoreCase(item.status) || "Inspection Completed".equalsIgnoreCase(item.status)) {
            displayStatus = "Done";
            badgeColor = android.graphics.Color.parseColor("#10B981"); // Green
        } else if ("Accepted".equalsIgnoreCase(item.status)) {
            displayStatus = "Process";
            badgeColor = android.graphics.Color.parseColor("#F59E0B"); // Orange
        } else if ("Pending".equalsIgnoreCase(item.status) || "New".equalsIgnoreCase(item.status) || "Enquiry".equalsIgnoreCase(item.status)) {
            displayStatus = "Queue";
            badgeColor = android.graphics.Color.parseColor("#6366F1"); // Indigo
        } else if ("Completed".equalsIgnoreCase(item.status) || "Complete".equalsIgnoreCase(item.status) || 
                   "Finished".equalsIgnoreCase(item.status) || "Done".equalsIgnoreCase(item.status) ||
                   "Finish".equalsIgnoreCase(item.status) || "Success".equalsIgnoreCase(item.status) ||
                   "Work Completed".equalsIgnoreCase(item.status) || "Work Finished".equalsIgnoreCase(item.status) ||
                   "Closed".equalsIgnoreCase(item.status)) {
            displayStatus = "Done";
            badgeColor = android.graphics.Color.parseColor("#10B981"); // Green
        } else if ("Ongoing".equalsIgnoreCase(item.status) || "In Progress".equalsIgnoreCase(item.status) || "Working".equalsIgnoreCase(item.status)) {
            displayStatus = "Process";
            badgeColor = android.graphics.Color.parseColor("#F59E0B"); // Orange
        } else if ("Cancelled".equalsIgnoreCase(item.status) || "Rejected".equalsIgnoreCase(item.status)) {
            displayStatus = "Cancelled";
            badgeColor = android.graphics.Color.parseColor("#EF4444"); // Red
        }
        
        holder.binding.tvJobStatus.setText(displayStatus);
        holder.binding.tvJobStatus.setTextColor(badgeColor);
        holder.binding.tvJobStatus.setBackgroundTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.WHITE));
        
        if (item.workType != null && !item.workType.isEmpty()) {
            holder.binding.tvJobWorkType.setText(item.workType);
            holder.binding.tvJobWorkType.setVisibility(android.view.View.VISIBLE);
        } else {
            holder.binding.tvJobWorkType.setVisibility(android.view.View.GONE);
        }

        holder.binding.tvJobAddress.setText(item.address);
        // Display Enquiry Title/Services here instead of name
        holder.binding.tvJobService.setText(item.customerName);
        holder.binding.tvJobDatetime.setText(item.dateTime);

        // Favourite toggle
        holder.binding.btnFavourite.setVisibility(showFavourite ? android.view.View.VISIBLE : android.view.View.GONE);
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
        
        // Also allow tapping the entire card to see details
        holder.itemView.setOnClickListener(v -> listener.onDetailsClick(item));
    }

    @Override
    public int getItemCount() {
        return jobs.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemPartnerJobBinding binding;
        public ViewHolder(ItemPartnerJobBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
