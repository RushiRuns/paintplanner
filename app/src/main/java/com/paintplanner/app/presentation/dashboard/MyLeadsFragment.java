package com.paintplanner.app.presentation.dashboard;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.ImageView;
import static com.paintplanner.app.utils.ToastUtils.show;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.paintplanner.app.R;
import com.paintplanner.app.databinding.FragmentMyLeadsBinding;
import com.paintplanner.app.utils.BaseFragment;
import com.paintplanner.app.utils.ToastUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MyLeadsFragment extends BaseFragment<FragmentMyLeadsBinding> {

    private final List<PartnerJobAdapter.JobItem> allLeads = new ArrayList<>();
    private PartnerJobAdapter adapter;
    private String currentFilterType = "QUEUE";

    @Override
    protected FragmentMyLeadsBinding inflateBinding(@NonNull LayoutInflater inflater, ViewGroup container) {
        return FragmentMyLeadsBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initView() {
        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        
        setupBottomNav();
        updateBottomNav(R.id.nav_leads);
        
        // Setup initial empty adapter
        adapter = new PartnerJobAdapter(new ArrayList<>(), new PartnerJobAdapter.OnJobClickListener() {
            @Override 
            public void onLocationClick(PartnerJobAdapter.JobItem item) { 
                try {
                    String mapUri;
                    if (item.latitude != null && !item.latitude.isEmpty() && item.longitude != null && !item.longitude.isEmpty()) {
                        // Geo URI with labeled pin at exact coordinates
                        String label = android.net.Uri.encode(item.customerName + " (" + item.latitude + ", " + item.longitude + ")");
                        mapUri = "geo:" + item.latitude + "," + item.longitude + "?q=" + item.latitude + "," + item.longitude + "(" + label + ")";
                    } else {
                        mapUri = "geo:0,0?q=" + android.net.Uri.encode(item.address);
                    }
                    android.content.Intent intent = new android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(mapUri));
                    intent.setPackage("com.google.android.apps.maps");
                    startActivity(intent);
                } catch (Exception e) {
                    try {
                        String mapUri;
                        if (item.latitude != null && !item.latitude.isEmpty() && item.longitude != null && !item.longitude.isEmpty()) {
                            mapUri = "https://www.google.com/maps/search/?api=1&query=" + item.latitude + "," + item.longitude;
                        } else {
                            mapUri = "https://www.google.com/maps/search/?api=1&query=" + android.net.Uri.encode(item.address);
                        }
                        startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(mapUri)));
                    } catch (Exception e2) {
                        show(getContext(), "Error opening maps");
                    }
                }
            }
            
            @Override 
            public void onDetailsClick(PartnerJobAdapter.JobItem item) {
                Bundle args = new Bundle();
                args.putString("enquiryId", item.id); // PASS THE FULL ID (e.g. #ENQ-127)
                args.putString("name", item.customerDisplayName != null ? item.customerDisplayName : item.customerName);
                args.putString("status", item.status);
                args.putString("workType", item.workType);
                args.putString("address", item.address);
                args.putString("service", item.service);
                args.putString("dateTime", item.dateTime);
                args.putString("phone", item.phone);
                args.putString("latitude", item.latitude);
                args.putString("longitude", item.longitude);
                args.putString("sourceTable", item.sourceTable);
                
                Navigation.findNavController(binding.getRoot())
                        .navigate(R.id.action_myLeads_to_jobDetails, args);
            }

            @Override public void onFavouriteClick(PartnerJobAdapter.JobItem item) { show(getContext(), "Fav"); }
        });
        
        binding.rvLeads.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter.setShowFavourite(false); // Hide heart icon on Leads page
        binding.rvLeads.setAdapter(adapter);

        binding.swipeRefresh.setColorSchemeResources(R.color.primary);
        binding.swipeRefresh.setOnRefreshListener(this::fetchLeadsFromServer);

        fetchLeadsFromServer();
        setupSearch();
        setupFilters();
    }

    private void fetchLeadsFromServer() {
        if (binding == null) return;
        
        if (!binding.swipeRefresh.isRefreshing()) {
            binding.progressBar.setVisibility(View.VISIBLE);
        }
        
        com.paintplanner.app.utils.PreferenceManager pm = new com.paintplanner.app.utils.PreferenceManager(requireContext());
        String currentUserId = pm.getUserId();
        
        Map<String, String> params = new HashMap<>();
        // Now fetching only assigned leads for this specific partner
        // If nothing is assigned yet, this will correctly show as empty
        params.put("user_id", currentUserId);

        Log.d("MyLeadsFragment", "Fetching assigned leads for user_id: " + currentUserId);

        com.paintplanner.app.data.remote.ApiClient.getApiService().getBookings(params)
            .enqueue(new retrofit2.Callback<com.paintplanner.app.data.model.BookingResponse>() {
                @Override
                public void onResponse(@NonNull retrofit2.Call<com.paintplanner.app.data.model.BookingResponse> call, @NonNull retrofit2.Response<com.paintplanner.app.data.model.BookingResponse> response) {
                    if (!isAdded() || binding == null || getContext() == null) return;
                    binding.progressBar.setVisibility(View.GONE);
                    binding.swipeRefresh.setRefreshing(false);

                    if (response.isSuccessful() && response.body() != null) {
                        List<com.paintplanner.app.presentation.dashboard.BookingAdapter.BookingItem> bookings = response.body().getBookings();
                        Log.d("MyLeadsFragment", "Response successful. Bookings count: " + (bookings != null ? bookings.size() : "null"));

                        if (bookings != null && !bookings.isEmpty()) {
                            allLeads.clear();
                            for (com.paintplanner.app.presentation.dashboard.BookingAdapter.BookingItem booking : bookings) {
                                if (booking == null) continue;
                                
                                String status = booking.status != null ? booking.status : "New";

                                String serviceList = classifyService(booking.services);

                                String phone = booking.customerPhone;
                                if (phone == null || phone.trim().isEmpty()) {
                                    phone = (booking.contact != null && !booking.contact.isEmpty()) ? booking.contact : "";
                                }

                                String displayName = booking.customerName;
                                if (displayName == null || displayName.isEmpty() || 
                                    displayName.equalsIgnoreCase("Unknown") || 
                                    displayName.equalsIgnoreCase("Unknown Customer")) {
                                    displayName = booking.title != null ? booking.title : "New Enquiry";
                                }

                                allLeads.add(new PartnerJobAdapter.JobItem(
                                        booking.id != null ? booking.id : "0",
                                        booking.title != null ? booking.title : "New Enquiry",
                                        booking.status != null ? booking.status : "New",
                                        booking.bhkType != null && !booking.bhkType.isEmpty() ? booking.bhkType + " Inspection" : "Inspection",
                                        booking.address != null ? booking.address : "Address not provided",
                                        serviceList,
                                        booking.date != null ? booking.date : "Date TBD",
                                        phone,
                                        displayName,
                                        booking.latitude,
                                        booking.longitude,
                                        booking.sourceTable
                                ));
                            }
                            filterLeadsByType(currentFilterType); // This will also update the adapter
                            show(getContext(), "Showing " + allLeads.size() + " leads");
                        } else {
                            show(getContext(), "No enquiries found");
                        }
                    } else {
                        show(getContext(), "Server error: " + response.code());
                    }
                }

                @Override
                public void onFailure(@NonNull retrofit2.Call<com.paintplanner.app.data.model.BookingResponse> call, @NonNull Throwable t) {
                    if (!isAdded() || binding == null || getContext() == null) return;
                    binding.progressBar.setVisibility(View.GONE);
                    binding.swipeRefresh.setRefreshing(false);
                    Log.e("MyLeadsFragment", "Network failure: " + t.getMessage(), t);
                    ToastUtils.show(getContext(), "Connection Error");
                }
            });
    }

    private void setupFilters() {
        binding.filterQueue.setOnClickListener(v -> filterLeadsByType("QUEUE"));
        binding.filterInProcess.setOnClickListener(v -> filterLeadsByType("PROCESS"));
        binding.filterCompleted.setOnClickListener(v -> filterLeadsByType("COMPLETED"));
        binding.filterCancelled.setOnClickListener(v -> filterLeadsByType("CANCELLED"));
    }

    private void filterLeadsByType(String type) {
        this.currentFilterType = type;
        if (adapter == null) return;

        // Visual update for filters
        binding.filterQueue.setCardBackgroundColor(android.graphics.Color.parseColor(type.equals("QUEUE") ? "#E0E7FF" : "#FFFFFF"));
        binding.filterInProcess.setCardBackgroundColor(android.graphics.Color.parseColor(type.equals("PROCESS") ? "#FEF3C7" : "#FFFFFF"));
        binding.filterCompleted.setCardBackgroundColor(android.graphics.Color.parseColor(type.equals("COMPLETED") ? "#DCFCE7" : "#FFFFFF"));
        binding.filterCancelled.setCardBackgroundColor(android.graphics.Color.parseColor(type.equals("CANCELLED") ? "#FEE2E2" : "#FFFFFF"));

        if (type.equals("CANCELLED")) {
            fetchCancelledLeadsFromServer();
            return;
        }

        List<PartnerJobAdapter.JobItem> filtered = new ArrayList<>();
        for (PartnerJobAdapter.JobItem item : allLeads) {
            String displayStatus = getDisplayStatus(item);

            switch (type) {
                case "QUEUE":
                    if ("Queue".equalsIgnoreCase(displayStatus)) {
                        filtered.add(item);
                    }
                    break;
                case "PROCESS":
                    if ("Process".equalsIgnoreCase(displayStatus)) {
                        filtered.add(item);
                    }
                    break;
                case "COMPLETED":
                    if ("Done".equalsIgnoreCase(displayStatus)) {
                        filtered.add(item);
                    }
                    break;
            }
        }
        adapter.updateList(filtered);
    }

    private void fetchCancelledLeadsFromServer() {
        binding.progressBar.setVisibility(View.VISIBLE);
        
        com.paintplanner.app.utils.PreferenceManager pm = new com.paintplanner.app.utils.PreferenceManager(requireContext());
        String currentUserId = pm.getUserId();
        
        Map<String, String> params = new HashMap<>();
        params.put("user_id", currentUserId);

        com.paintplanner.app.data.remote.ApiClient.getApiService().getCancelledLeads(params)
            .enqueue(new retrofit2.Callback<com.paintplanner.app.data.model.BookingResponse>() {
                @Override
                public void onResponse(@NonNull retrofit2.Call<com.paintplanner.app.data.model.BookingResponse> call, @NonNull retrofit2.Response<com.paintplanner.app.data.model.BookingResponse> response) {
                    if (!isAdded() || binding == null) return;
                    binding.progressBar.setVisibility(View.GONE);

                    if (response.isSuccessful() && response.body() != null) {
                        List<com.paintplanner.app.presentation.dashboard.BookingAdapter.BookingItem> bookings = response.body().getBookings();
                        List<PartnerJobAdapter.JobItem> cancelled = new ArrayList<>();
                        
                        if (bookings != null) {
                            for (com.paintplanner.app.presentation.dashboard.BookingAdapter.BookingItem b : bookings) {
                                cancelled.add(new PartnerJobAdapter.JobItem(
                                        b.id, b.title, b.status, b.bhkType + " Inspection",
                                        b.address, b.services, b.date, b.customerPhone,
                                        b.customerName, b.latitude, b.longitude, "cancelled"
                                ));
                            }
                        }
                        adapter.updateList(cancelled);
                        if (cancelled.isEmpty()) show(getContext(), "No cancelled leads found");
                    }
                }

                @Override
                public void onFailure(@NonNull retrofit2.Call<com.paintplanner.app.data.model.BookingResponse> call, @NonNull Throwable t) {
                    if (isAdded()) {
                        binding.progressBar.setVisibility(View.GONE);
                        show(getContext(), "Failed to load archive");
                    }
                }
            });
    }

    private void setupSearch() {
        binding.etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String query = s.toString().trim().toLowerCase();
                binding.btnClearSearch.setVisibility(query.isEmpty() ? View.GONE : View.VISIBLE);
                filterLeads(query);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        binding.btnClearSearch.setOnClickListener(v -> binding.etSearch.setText(""));
    }

    private void filterLeads(String query) {
        if (adapter == null) return;

        List<PartnerJobAdapter.JobItem> filtered = new ArrayList<>();
        for (PartnerJobAdapter.JobItem item : allLeads) {
            boolean matchesType = false;
            String displayStatus = getDisplayStatus(item);

            if (currentFilterType.equals("QUEUE") && "Queue".equalsIgnoreCase(displayStatus)) {
                matchesType = true;
            } else if (currentFilterType.equals("PROCESS") && "Process".equalsIgnoreCase(displayStatus)) {
                matchesType = true;
            } else if (currentFilterType.equals("COMPLETED") && "Done".equalsIgnoreCase(displayStatus)) {
                matchesType = true;
            } else if (currentFilterType.equals("CANCELLED") && "Cancelled".equalsIgnoreCase(displayStatus)) {
                matchesType = true;
            }

            if (matchesType) {
                if (item.customerName.toLowerCase().contains(query) ||
                        item.address.toLowerCase().contains(query) ||
                        item.service.toLowerCase().contains(query)) {
                    filtered.add(item);
                }
            }
        }

        adapter.updateList(filtered);
    }

    private void updateLeadStatus(PartnerJobAdapter.JobItem item, String status) {
        String cleanId = item.id != null ? item.id.replaceAll("[^0-9]", "") : "";
        if (cleanId.isEmpty()) return;

        binding.progressBar.setVisibility(View.VISIBLE);
        com.paintplanner.app.data.remote.ApiClient.getApiService()
            .updateEnquiryStatus(cleanId, status)
            .enqueue(new retrofit2.Callback<com.paintplanner.app.data.model.AuthResponse>() {
                @Override
                public void onResponse(@NonNull retrofit2.Call<com.paintplanner.app.data.model.AuthResponse> call, @NonNull retrofit2.Response<com.paintplanner.app.data.model.AuthResponse> response) {
                    if (isAdded() && binding != null) {
                        binding.progressBar.setVisibility(View.GONE);
                        if (response.isSuccessful()) {
                            if ("Cancelled".equalsIgnoreCase(status)) {
                                show(getContext(), "Lead archived to CANCEL tab");
                            } else {
                                show(getContext(), "Lead marked as " + status);
                            }
                            fetchLeadsFromServer(); // Refresh the list
                        } else {
                            show(getContext(), "Failed to update status");
                        }
                    }
                }

                @Override
                public void onFailure(@NonNull retrofit2.Call<com.paintplanner.app.data.model.AuthResponse> call, @NonNull Throwable t) {
                    if (isAdded() && binding != null) {
                        binding.progressBar.setVisibility(View.GONE);
                        show(getContext(), "Error: " + t.getMessage());
                    }
                }
            });
    }

    private String formatCategorizedServices(String services) {
        if (services == null || services.isEmpty()) return "Painting & Renovation";

        String[] parts = services.split(",");
        List<String> paintingList = new ArrayList<>();
        List<String> decorationList = new ArrayList<>();

        for (String part : parts) {
            String s = part.trim();
            if (s.isEmpty()) continue;

            String lower = s.toLowerCase();
            // Painting related keywords
            if (lower.contains("painting") || lower.contains("water proofing") ||
                    lower.contains("waterproofing") || lower.contains("texture") ||
                    lower.contains("polish") || lower.contains("varnish")) {
                paintingList.add(s);
            } else {
                decorationList.add(s);
            }
        }

        StringBuilder sb = new StringBuilder();
        if (!paintingList.isEmpty()) {
            sb.append("Painting Services: ");
            for (int i = 0; i < paintingList.size(); i++) {
                sb.append(paintingList.get(i));
                if (i < paintingList.size() - 1) sb.append(", ");
            }
        }

        if (!decorationList.isEmpty()) {
            if (sb.length() > 0) sb.append("\n\n");
            sb.append("Home Renovation: ");
            for (int i = 0; i < decorationList.size(); i++) {
                sb.append(decorationList.get(i));
                if (i < decorationList.size() - 1) sb.append(", ");
            }
        }

        return sb.length() > 0 ? sb.toString() : services;
    }

    private void setupBottomNav() {
        binding.navBank.setOnClickListener(v -> {
            animateIconTap(v);
            Navigation.findNavController(v).navigate(R.id.action_myLeads_to_bankTransfer);
        });
        binding.navJobs.setOnClickListener(v -> {
            animateIconTap(v);
            Navigation.findNavController(v).navigate(R.id.action_myLeads_to_myJobs);
        });
        binding.navLeads.setOnClickListener(v -> { /* Already here */ });
    }

    private void animateIconTap(View view) {
        view.animate().scaleX(0.85f).scaleY(0.85f).setDuration(100).withEndAction(() -> 
            view.animate().scaleX(1.0f).scaleY(1.0f).setDuration(200).start()).start();
    }

    private void updateBottomNav(int selectedId) {
        updateNavItem(binding.navBank, binding.textBank, binding.iconBank, selectedId == R.id.nav_bank);
        updateNavItem(binding.navJobs, binding.textJobs, binding.iconJobs, selectedId == R.id.nav_jobs);
        updateNavItem(binding.navLeads, binding.textLeads, binding.iconLeads, selectedId == R.id.nav_leads);
    }

    private void updateNavItem(LinearLayout layout, TextView text, ImageView icon, boolean isSelected) {
        if (getContext() == null) return;
        layout.setBackgroundResource(0);
        int activeColor = android.graphics.Color.parseColor("#15A6DF");
        int inactiveColor = android.graphics.Color.parseColor("#64748B");
        text.setTextColor(isSelected ? activeColor : inactiveColor);
        if (icon != null) {
            icon.setImageTintList(android.content.res.ColorStateList.valueOf(isSelected ? activeColor : inactiveColor));
        }
    }

    public static String classifyService(String services) {
        if (services == null || services.isEmpty()) {
            return "Painting";
        }
        String lower = services.toLowerCase();
        if (lower.contains("renovation") || 
            lower.contains("pop work") || 
            lower.contains("modular") || 
            lower.contains("civil") || 
            lower.contains("tiles") || 
            lower.contains("carpentry") ||
            lower.contains("decoration") ||
            lower.contains("plumbing") ||
            lower.contains("electrical") ||
            lower.contains("kitchen") ||
            lower.contains("fabrication") ||
            lower.contains("pigeon net")) {
            return "Home Renovation";
        }
        return "Painting";
    }

    private String getDisplayStatus(PartnerJobAdapter.JobItem item) {
        String status = item.status != null ? item.status.trim() : "";
        if (("ongoing".equalsIgnoreCase(item.sourceTable) && "Pending".equalsIgnoreCase(status)) || "Inspected".equalsIgnoreCase(status) || "Inspection Completed".equalsIgnoreCase(status)) {
            return "Done";
        } else if ("Accepted".equalsIgnoreCase(status)) {
            return "Process";
        } else if ("Pending".equalsIgnoreCase(status) || "New".equalsIgnoreCase(status) || "Enquiry".equalsIgnoreCase(status)) {
            return "Queue";
        } else if ("Completed".equalsIgnoreCase(status) || "Complete".equalsIgnoreCase(status) || 
                   "Finished".equalsIgnoreCase(status) || "Done".equalsIgnoreCase(status) ||
                   "Finish".equalsIgnoreCase(status) || "Success".equalsIgnoreCase(status) ||
                   "Work Completed".equalsIgnoreCase(status) || "Work Finished".equalsIgnoreCase(status) ||
                   "Closed".equalsIgnoreCase(status)) {
            return "Done";
        } else if ("Ongoing".equalsIgnoreCase(status) || "In Progress".equalsIgnoreCase(status) || "Working".equalsIgnoreCase(status)) {
            return "Process";
        } else if ("Cancelled".equalsIgnoreCase(status) || "Rejected".equalsIgnoreCase(status)) {
            return "Cancelled";
        }
        return "Queue";
    }
}
