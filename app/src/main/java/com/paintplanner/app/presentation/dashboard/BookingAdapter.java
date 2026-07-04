package com.paintplanner.app.presentation.dashboard;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.google.gson.annotations.SerializedName;
import com.paintplanner.app.databinding.ItemBookingBinding;
import java.util.List;

public class BookingAdapter extends RecyclerView.Adapter<BookingAdapter.ViewHolder> {

    public interface OnBookingClickListener {
        void onBookingClick(BookingItem item);
    }

    public static class BookingItem {
        @SerializedName("id") public String id;
        @SerializedName("title") public String title;
        @SerializedName("customer_name") public String customerName;
        @SerializedName("customer_phone") public String customerPhone;
        @SerializedName("services") public String services;
        @SerializedName("painting") public String painting;
        @SerializedName("home_renovation") public String homeRenovation;
        @SerializedName("status") public String status; // 'Enquiry', 'In Progress', 'Completed'
        @SerializedName("date") public String date;
        @SerializedName("schedule_date") public String scheduleDate;
        @SerializedName("schedule_time") public String scheduleTime;
        @SerializedName("price") public String price;
        @SerializedName("address") public String address;
        @SerializedName("contact") public String contact;
        @SerializedName("bhk_type") public String bhkType;
        @SerializedName("carpet_area") public String carpetArea;
        @SerializedName("latitude") public String latitude;
        @SerializedName("longitude") public String longitude;
        @SerializedName("source_table") public String sourceTable;
        @SerializedName("is_favourite") public int isFavourite;

        public BookingItem(String id, String title, String status, String date, String price) {
            this.id = id;
            this.title = title;
            this.status = status;
            this.date = date;
            this.price = price;
        }
    }

    private final List<BookingItem> bookings;
    private final OnBookingClickListener listener;

    public BookingAdapter(List<BookingItem> bookings, OnBookingClickListener listener) {
        this.bookings = bookings;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemBookingBinding binding = ItemBookingBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        BookingItem item = bookings.get(position);
        holder.binding.tvBookingId.setText(item.id);
        holder.binding.tvBookingTitle.setText(item.title);
        
        // Show address in the new premium layout field
        if (item.address != null && !item.address.isEmpty()) {
            holder.binding.tvBookingAddress.setText(item.address);
        } else {
            holder.binding.tvBookingAddress.setText("Saved Location");
        }

        // Show combined services from both columns
        StringBuilder allServices = new StringBuilder();
        if (item.painting != null && !item.painting.isEmpty()) allServices.append(item.painting);
        if (item.homeRenovation != null && !item.homeRenovation.isEmpty()) {
            if (allServices.length() > 0) allServices.append(", ");
            allServices.append(item.homeRenovation);
        }
        
        // Fallback to legacy services if both new columns are empty
        final String combinedStr = allServices.toString();
        final String finalServices = combinedStr.isEmpty() ? item.services : combinedStr;
        
        holder.binding.tvBookingServices.setText(finalServices);
        holder.binding.tvBookingStatus.setText(item.status);

        // Display combined date and time if available
        String rawDate = (item.date != null && !item.date.isEmpty()) ? item.date : "";
        String displayDate;
        if (rawDate.isEmpty() && item.scheduleDate != null) {
            displayDate = item.scheduleDate + (item.scheduleTime != null ? " " + item.scheduleTime : "");
        } else {
            displayDate = rawDate;
        }
        holder.binding.tvBookingDate.setText(displayDate.isEmpty() ? "Not scheduled" : displayDate);

        holder.binding.tvBookingPrice.setVisibility(android.view.View.GONE);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onBookingClick(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return bookings.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemBookingBinding binding;
        public ViewHolder(ItemBookingBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
