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
import com.paintplanner.app.databinding.FragmentMyJobsBinding;
import com.paintplanner.app.utils.BaseFragment;
import com.paintplanner.app.utils.ToastUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MyJobsFragment extends BaseFragment<FragmentMyJobsBinding> {

    private final List<MyJobsAdapter.JobItem> allJobs = new ArrayList<>();
    private MyJobsAdapter adapter;
    private String currentFilterType = "PENDING";

    @Override
    protected FragmentMyJobsBinding inflateBinding(@NonNull LayoutInflater inflater, ViewGroup container) {
        return FragmentMyJobsBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initView() {
        if (getArguments() != null && getArguments().containsKey("defaultFilter")) {
            currentFilterType = getArguments().getString("defaultFilter", "PENDING");
        }

        // Handle Back Press to exit app from My Jobs
        requireActivity().getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                requireActivity().finish();
            }
        });

        binding.btnProfile.setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.profileFragment));

        setupBottomNav();
        updateBottomNav(R.id.nav_jobs);
        
        setupJobsList();
        setupSearch();
        setupFilters();
        
        binding.swipeRefresh.setColorSchemeResources(R.color.primary);
        binding.swipeRefresh.setOnRefreshListener(this::fetchJobsFromServer);
    }

    @Override
    public void onResume() {
        super.onResume();
        fetchJobsFromServer();
    }

    private void setupSearch() {
        binding.etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                String query = s.toString().trim().toLowerCase();
                binding.btnClearSearch.setVisibility(query.isEmpty() ? View.GONE : View.VISIBLE);
                filterJobsBySearch(query);
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        binding.btnClearSearch.setOnClickListener(v -> binding.etSearch.setText(""));
    }

    private void setupFilters() {
        binding.filterPending.setOnClickListener(v -> filterJobsByType("PENDING"));
        binding.filterOngoing.setOnClickListener(v -> filterJobsByType("ONGOING"));
        binding.filterCompleted.setOnClickListener(v -> filterJobsByType("COMPLETED"));
        binding.filterFavourite.setOnClickListener(v -> filterJobsByType("FAVOURITE"));
        binding.filterCancelled.setOnClickListener(v -> filterJobsByType("CANCELLED"));
    }

    private void filterJobsByType(String type) {
        this.currentFilterType = type;
        if (adapter == null) return;

        Log.d("MyJobsFragment", "Filtering by type: " + type + ", Total jobs: " + allJobs.size());

        // Visual update for filters
        updateChipStyle(binding.filterPending, binding.filterPendingText, binding.filterPendingIcon, type.equals("PENDING"));
        updateChipStyle(binding.filterOngoing, binding.filterOngoingText, binding.filterOngoingIcon, type.equals("ONGOING"));
        updateChipStyle(binding.filterCompleted, binding.filterCompletedText, binding.filterCompletedIcon, type.equals("COMPLETED"));
        updateChipStyle(binding.filterFavourite, binding.filterFavouriteText, binding.filterFavouriteIcon, type.equals("FAVOURITE"));
        updateChipStyle(binding.filterCancelled, binding.filterCancelledText, binding.filterCancelledIcon, type.equals("CANCELLED"));


        if (type.equals("CANCELLED")) {
            fetchCancelledJobsFromServer();
            return;
        }

        List<MyJobsAdapter.JobItem> filtered = new ArrayList<>();
        for (MyJobsAdapter.JobItem item : allJobs) {
            // If we are in FAVOURITE tab, show everything that is marked as favourite regardless of table/status
            if (type.equals("FAVOURITE")) {
                if (item.isFavourite) {
                    filtered.add(item);
                }
                continue;
            }

            // Exclude uninspected leads if from enquiry table (allow pending/accepted/new/inspected)
            if ("enquiry".equalsIgnoreCase(item.sourceTable)) {
                String s = item.status != null ? item.status.toLowerCase().trim() : "";
                if (!s.equals("pending") && !s.equals("new") && !s.equals("accepted") && 
                    !s.equals("inspected") && !s.equals("ongoing") && 
                    !s.equals("work finished") && !s.equals("work completed") && !s.equals("completed")) {
                    continue;
                }
            }

            String displayStatus = getDisplayStatus(item.status);
            switch (type) {
                case "PENDING":
                    if ("Pending".equalsIgnoreCase(displayStatus)) {
                        filtered.add(item);
                    }
                    break;
                case "ONGOING":
                    if ("Ongoing".equalsIgnoreCase(displayStatus)) {
                        filtered.add(item);
                    }
                    break;
                case "COMPLETED":
                    if ("Done".equalsIgnoreCase(displayStatus)) {
                        filtered.add(item);
                    }
                    break;
                case "CANCELLED":
                    if ("Cancelled".equalsIgnoreCase(displayStatus)) {
                        filtered.add(item);
                    }
                    break;
            }
        }
        
        Log.d("MyJobsFragment", "Found " + filtered.size() + " jobs for " + type);
        adapter.updateList(filtered);
    }

    private void filterJobsBySearch(String query) {
        if (adapter == null) return;
        List<MyJobsAdapter.JobItem> filtered = new ArrayList<>();
        for (MyJobsAdapter.JobItem item : allJobs) {
            boolean matchesType = false;
            String displayStatus = getDisplayStatus(item.status);
            
            if (currentFilterType.equals("PENDING") && "Pending".equalsIgnoreCase(displayStatus)) {
                matchesType = true;
            } else if (currentFilterType.equals("ONGOING") && "Ongoing".equalsIgnoreCase(displayStatus)) {
                matchesType = true;
            } else if (currentFilterType.equals("COMPLETED") && "Done".equalsIgnoreCase(displayStatus)) {
                matchesType = true;
            } else if (currentFilterType.equals("FAVOURITE") && item.isFavourite) {
                matchesType = true;
            } else if (currentFilterType.equals("CANCELLED") && "Cancelled".equalsIgnoreCase(displayStatus)) {
                matchesType = true;
            }

            if (matchesType) {
                if (item.customerName.toLowerCase().contains(query) ||
                    item.address.toLowerCase().contains(query) ||
                    item.serviceTitle.toLowerCase().contains(query)) {
                    filtered.add(item);
                }
            }
        }
        adapter.updateList(filtered);
    }

    private void setupBottomNav() {
        binding.navBank.setOnClickListener(v -> {
            animateIconTap(v);
            Navigation.findNavController(v).navigate(R.id.bankTransferFragment);
        });
        binding.navJobs.setOnClickListener(v -> { /* Already here */ });
        binding.navLeads.setOnClickListener(v -> {
            animateIconTap(v);
            Navigation.findNavController(v).navigate(R.id.myLeadsFragment);
        });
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

    private void updateChipStyle(com.google.android.material.card.MaterialCardView card, TextView text, ImageView icon, boolean isSelected) {
        if (getContext() == null) return;
        if (isSelected) {
            card.setCardBackgroundColor(android.graphics.Color.parseColor("#15A6DF"));
            card.setStrokeColor(android.graphics.Color.parseColor("#15A6DF"));
            card.setStrokeWidth(0);
            if (text != null) text.setTextColor(android.graphics.Color.WHITE);
            if (icon != null) icon.setImageTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.WHITE));
        } else {
            card.setCardBackgroundColor(android.graphics.Color.WHITE);
            card.setStrokeColor(android.graphics.Color.parseColor("#0F172A"));
            card.setStrokeWidth((int) (1 * getResources().getDisplayMetrics().density));
            if (text != null) text.setTextColor(android.graphics.Color.parseColor("#0F172A"));
            if (icon != null) icon.setImageTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#0F172A")));
        }
    }


    private void setupJobsList() {
        adapter = new MyJobsAdapter(new ArrayList<>(), new MyJobsAdapter.OnJobClickListener() {
            @Override
            public void onLocationClick(MyJobsAdapter.JobItem item) {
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
            public void onDetailsClick(MyJobsAdapter.JobItem item) {
                Bundle args = new Bundle();
                String cleanId = item.id != null ? item.id.replaceAll("[^0-9]", "") : "0";
                args.putString("enquiryId", cleanId);
                args.putString("name", item.customerName); // In MyJobs, item.customerName IS the name
                args.putString("status", item.status);
                args.putString("workType", item.workType);
                args.putString("address", item.address);
                args.putString("service", item.serviceTitle);
                args.putString("dateTime", item.dateTime);
                args.putString("phone", item.phone);
                args.putString("area", item.carpetArea);
                args.putString("latitude", item.latitude);
                args.putString("longitude", item.longitude);
                Navigation.findNavController(binding.getRoot()).navigate(R.id.action_myJobs_to_jobDetails, args);
            }

            @Override
            public void onFavouriteClick(MyJobsAdapter.JobItem item) {
                String cleanId = item.id != null ? item.id.replaceAll("[^0-9]", "") : "";
                if (cleanId.isEmpty()) return;


                int favStatus = item.isFavourite ? 1 : 0;
                
                com.paintplanner.app.data.remote.ApiClient.getApiService()
                    .toggleFavourite(cleanId, favStatus)
                    .enqueue(new retrofit2.Callback<com.paintplanner.app.data.model.AuthResponse>() {
                        @Override
                        public void onResponse(@NonNull retrofit2.Call<com.paintplanner.app.data.model.AuthResponse> call, @NonNull retrofit2.Response<com.paintplanner.app.data.model.AuthResponse> response) {
                            if (isAdded() && response.isSuccessful()) {
                                show(getContext(), item.isFavourite ? "Added to Favourites" : "Removed from Favourites");
                                if (currentFilterType.equals("FAVOURITE")) {
                                    filterJobsByType("FAVOURITE");
                                }
                            }
                        }

                        @Override
                        public void onFailure(@NonNull retrofit2.Call<com.paintplanner.app.data.model.AuthResponse> call, @NonNull Throwable t) {
                            if (isAdded()) {
                                // Revert locally if failed
                                item.isFavourite = !item.isFavourite;
                                adapter.notifyDataSetChanged();
                                show(getContext(), "Failed to sync favourite");
                            }
                        }
                    });
            }

            @Override
            public void onStartWorkClick(MyJobsAdapter.JobItem item) {
                Bundle args = new Bundle();
                String cleanId = item.id != null ? item.id.replaceAll("[^0-9]", "") : "0";
                args.putString("enquiryId", cleanId);
                args.putString("phoneNumber", item.phone);
                args.putString("customerName", item.customerName);
                args.putBoolean("isStartWork", true);
                
                Navigation.findNavController(binding.getRoot()).navigate(R.id.action_myJobs_to_inspectionOtp, args);
            }

            @Override
            public void onCompleteJobClick(MyJobsAdapter.JobItem item) {
                Bundle args = new Bundle();
                String cleanId = item.id != null ? item.id.replaceAll("[^0-9]", "") : "0";
                args.putString("enquiryId", cleanId);
                args.putString("phoneNumber", item.phone);
                args.putString("customerName", item.customerName);
                args.putBoolean("isCompletion", true);
                
                Navigation.findNavController(binding.getRoot()).navigate(R.id.action_myJobs_to_inspectionOtp, args);
            }

            @Override
            public void onCancelJobClick(MyJobsAdapter.JobItem item) {
                new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                        .setTitle("Cancel Job")
                        .setMessage("Are you sure you want to cancel this job?")
                        .setPositiveButton("Yes, Cancel", (dialog, which) -> updateJobStatus(item, "Cancelled"))
                        .setNegativeButton("No", null)
                        .show();
            }
        });
        
        binding.rvJobs.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.rvJobs.setAdapter(adapter);
    }

    private void fetchJobsFromServer() {
        if (binding == null) return;
        
        if (!binding.swipeRefresh.isRefreshing()) {
            binding.progressBar.setVisibility(View.VISIBLE);
        }
        
        com.paintplanner.app.utils.PreferenceManager pm = new com.paintplanner.app.utils.PreferenceManager(requireContext());
        String currentUserId = pm.getUserId();
        
        Map<String, String> params = new HashMap<>();
        // Fetch only jobs assigned to or associated with this partner
        params.put("user_id", currentUserId);

        Log.d("MyJobsFragment", "Fetching jobs for user_id: " + currentUserId);

        com.paintplanner.app.data.remote.ApiClient.getApiService().getBookings(params)
            .enqueue(new retrofit2.Callback<com.paintplanner.app.data.model.BookingResponse>() {
                @Override
                public void onResponse(@NonNull retrofit2.Call<com.paintplanner.app.data.model.BookingResponse> call, @NonNull retrofit2.Response<com.paintplanner.app.data.model.BookingResponse> response) {
                    if (!isAdded() || binding == null) return;
                    binding.progressBar.setVisibility(View.GONE);
                    binding.swipeRefresh.setRefreshing(false);

                    if (response.isSuccessful() && response.body() != null) {
                        List<com.paintplanner.app.presentation.dashboard.BookingAdapter.BookingItem> bookings = response.body().getBookings();
                        if (bookings != null) {
                            allJobs.clear();
                            for (com.paintplanner.app.presentation.dashboard.BookingAdapter.BookingItem booking : bookings) {
                                if (booking == null) continue;
                                
                                String status = booking.status != null ? booking.status : "Pending";

                                String serviceList = classifyService(booking.services);

                                String displayName = booking.customerName;
                                if (displayName == null || displayName.isEmpty() || 
                                    displayName.equalsIgnoreCase("Unknown") || 
                                    displayName.equalsIgnoreCase("Unknown Customer")) {
                                    displayName = booking.title != null ? booking.title : "Customer";
                                }

                                allJobs.add(new MyJobsAdapter.JobItem(
                                        booking.id != null ? booking.id : "0",
                                        displayName,
                                        status,
                                        booking.bhkType != null && !booking.bhkType.isEmpty() ? booking.bhkType + " Inspection" : "Work Ready",
                                        booking.address != null ? booking.address : "Address not provided",
                                        serviceList,
                                        booking.date != null ? booking.date : "Date TBD",
                                        booking.customerPhone != null ? booking.customerPhone : "",
                                        booking.latitude,
                                        booking.longitude,
                                        booking.carpetArea,
                                        booking.sourceTable,
                                        booking.isFavourite == 1
                                ));
                            }
                            filterJobsByType(currentFilterType);
                        }
                    }
                }

                @Override
                public void onFailure(@NonNull retrofit2.Call<com.paintplanner.app.data.model.BookingResponse> call, @NonNull Throwable t) {
                    if (!isAdded() || binding == null) return;
                    binding.progressBar.setVisibility(View.GONE);
                    binding.swipeRefresh.setRefreshing(false);
                    ToastUtils.show(getContext(), "Failed to fetch jobs");
                }
            });
    }

    private void updateJobStatus(MyJobsAdapter.JobItem item, String status) {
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
                            show(getContext(), "Job marked as " + status);
                            
                            // Automatically switch to the tab where the job has moved
                            if ("Ongoing".equalsIgnoreCase(status)) {
                                currentFilterType = "ONGOING";
                            } else if ("Completed".equalsIgnoreCase(status)) {
                                currentFilterType = "COMPLETED";
                            } else if ("Cancelled".equalsIgnoreCase(status)) {
                                currentFilterType = "CANCELLED";
                            }

                            fetchJobsFromServer(); // Refresh the list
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

    private void fetchCancelledJobsFromServer() {
        binding.progressBar.setVisibility(View.VISIBLE);
        Map<String, String> params = new HashMap<>();
        params.put("user_id", "all");

        com.paintplanner.app.data.remote.ApiClient.getApiService().getCancelledJobs(params)
            .enqueue(new retrofit2.Callback<com.paintplanner.app.data.model.BookingResponse>() {
                @Override
                public void onResponse(@NonNull retrofit2.Call<com.paintplanner.app.data.model.BookingResponse> call, @NonNull retrofit2.Response<com.paintplanner.app.data.model.BookingResponse> response) {
                    if (!isAdded() || binding == null) return;
                    binding.progressBar.setVisibility(View.GONE);

                    if (response.isSuccessful() && response.body() != null) {
                        List<com.paintplanner.app.presentation.dashboard.BookingAdapter.BookingItem> bookings = response.body().getBookings();
                        List<MyJobsAdapter.JobItem> cancelled = new ArrayList<>();
                        
                        if (bookings != null) {
                            for (com.paintplanner.app.presentation.dashboard.BookingAdapter.BookingItem b : bookings) {
                                String displayName = b.customerName;
                                if (displayName == null || displayName.isEmpty() || 
                                    displayName.equalsIgnoreCase("Unknown") || 
                                    displayName.equalsIgnoreCase("Unknown Customer")) {
                                    displayName = b.title != null ? b.title : "Customer";
                                }

                                 cancelled.add(new MyJobsAdapter.JobItem(
                                         b.id, displayName, b.status,
                                         b.bhkType != null ? b.bhkType + " Inspection" : "Job",
                                         b.address, classifyService(b.services), b.date, b.customerPhone,
                                         b.latitude, b.longitude, b.carpetArea, "cancelled_job", false
                                 ));
                            }
                        }
                        adapter.updateList(cancelled);
                        if (cancelled.isEmpty()) show(getContext(), "No cancelled jobs found");
                    }
                }

                @Override
                public void onFailure(@NonNull retrofit2.Call<com.paintplanner.app.data.model.BookingResponse> call, @NonNull Throwable t) {
                    if (isAdded()) {
                        binding.progressBar.setVisibility(View.GONE);
                        show(getContext(), "Failed to load job archive");
                    }
                }
            });
    }

    private boolean isJobAccepted(com.paintplanner.app.presentation.dashboard.BookingAdapter.BookingItem booking) {
        String s = booking.status;
        if (s == null) return false;
        
        String status = s.toLowerCase().trim();
        return status.equals("accepted") || 
               status.equals("ongoing") || 
               status.equals("in progress") ||
               status.equals("working") ||
               status.equals("inspected") ||
               status.equals("completed") || 
               status.equals("complete") || 
               status.equals("done") ||
               status.equals("finished") ||
               status.equals("success") ||
               status.equals("finish") ||
               status.equals("work completed") ||
               status.equals("work finished") ||
               status.equals("closed");
    }

    private String formatCategorizedServices(String services) {
        if (services == null || services.isEmpty()) return "General Painting";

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
            sb.append("Home Decoration: ");
            for (int i = 0; i < decorationList.size(); i++) {
                sb.append(decorationList.get(i));
                if (i < decorationList.size() - 1) sb.append(", ");
            }
        }

        return sb.length() > 0 ? sb.toString() : services;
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

    private String getDisplayStatus(String status) {
        if (status == null) return "Pending";
        String s = status.trim();
        if ("Accepted".equalsIgnoreCase(s) || "Inspected".equalsIgnoreCase(s) || "Inspection Completed".equalsIgnoreCase(s) || "Pending".equalsIgnoreCase(s) || "New".equalsIgnoreCase(s)) {
            return "Pending";
        } else if ("Completed".equalsIgnoreCase(s) || "Complete".equalsIgnoreCase(s) || 
                   "Finished".equalsIgnoreCase(s) || "Done".equalsIgnoreCase(s) ||
                   "Finish".equalsIgnoreCase(s) || "Success".equalsIgnoreCase(s) ||
                   "Work Completed".equalsIgnoreCase(s) || "Work Finished".equalsIgnoreCase(s) ||
                   "Closed".equalsIgnoreCase(s) || "Job Done".equalsIgnoreCase(s)) {
            return "Done";
        } else if ("Ongoing".equalsIgnoreCase(s) || "In Progress".equalsIgnoreCase(s) || "Working".equalsIgnoreCase(s)) {
            return "Ongoing";
        } else if ("Cancelled".equalsIgnoreCase(s) || "Rejected".equalsIgnoreCase(s)) {
            return "Cancelled";
        }
        return "Pending";
    }
}
