package com.paintplanner.app.presentation.booking;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.navigation.Navigation;

import com.paintplanner.app.R;
import com.paintplanner.app.databinding.FragmentEnquiryHistoryBinding;
import com.paintplanner.app.presentation.dashboard.BookingAdapter;
import com.paintplanner.app.presentation.dashboard.EstimateBottomSheetFragment;
import com.paintplanner.app.utils.BaseFragment;
import com.paintplanner.app.utils.PreferenceManager;
import com.paintplanner.app.utils.ToastUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class EnquiryHistoryFragment extends BaseFragment<FragmentEnquiryHistoryBinding> {

    @Override
    protected FragmentEnquiryHistoryBinding inflateBinding(LayoutInflater inflater, ViewGroup container) {
        return FragmentEnquiryHistoryBinding.inflate(inflater, container, false);
    }

    private List<BookingAdapter.BookingItem> fullList = new ArrayList<>();
    private String currentFilter = "all"; // "all", "active", "completed"

    @Override
    protected void initView() {
        setupBottomNav();
        updateBottomNavUI(R.id.nav_booking);
        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        
        binding.swipeRefresh.setColorSchemeResources(R.color.primary);
        binding.swipeRefresh.setOnRefreshListener(this::loadData);

        binding.btnNewBooking.setOnClickListener(v -> {
            EstimateBottomSheetFragment fragment = new EstimateBottomSheetFragment();
            fragment.show(getParentFragmentManager(), "EstimateBottomSheet");
        });

        binding.cardActive.setOnClickListener(v -> applyFilter("active"));
        binding.cardCompleted.setOnClickListener(v -> applyFilter("completed"));

        loadData();
    }

    private void applyFilter(String filter) {
        this.currentFilter = filter;
        List<BookingAdapter.BookingItem> filteredList = new ArrayList<>();
        
        for (BookingAdapter.BookingItem item : fullList) {
            String status = item.status != null ? item.status.toLowerCase() : "";
            boolean isCompleted = status.contains("complete") || status.contains("done") || status.contains("finish");
            
            if (filter.equals("active") && !isCompleted) {
                filteredList.add(item);
            } else if (filter.equals("completed") && isCompleted) {
                filteredList.add(item);
            } else if (filter.equals("all")) {
                filteredList.add(item);
            }
        }
        
        setupRecyclerView(filteredList);
        
        // Visual feedback for selected card
        int activeColor = androidx.core.content.ContextCompat.getColor(requireContext(), R.color.primary);
        int inactiveColor = androidx.core.content.ContextCompat.getColor(requireContext(), android.R.color.black);
        
        boolean isActiveSelected = filter.equals("active") || filter.equals("all");
        
        if (isActiveSelected) {
            binding.cardActive.setStrokeColor(android.content.res.ColorStateList.valueOf(activeColor));
            binding.cardActive.setStrokeWidth(6);
            
            binding.cardCompleted.setStrokeColor(android.content.res.ColorStateList.valueOf(inactiveColor));
            binding.cardCompleted.setStrokeWidth(6);
        } else {
            binding.cardActive.setStrokeColor(android.content.res.ColorStateList.valueOf(inactiveColor));
            binding.cardActive.setStrokeWidth(6);
            
            binding.cardCompleted.setStrokeColor(android.content.res.ColorStateList.valueOf(activeColor));
            binding.cardCompleted.setStrokeWidth(6);
        }
    }

    private void loadData() {
        PreferenceManager pm = new PreferenceManager(requireContext());
        String email = pm.getUserEmail();

        if (email == null || email.equals("No Email")) {
            binding.swipeRefresh.setRefreshing(false);
            showDummyEnquiries();
            return;
        }

        binding.layoutLoading.setVisibility(View.VISIBLE);
        binding.tvEmptyState.setVisibility(View.GONE);
        binding.rvEnquiries.setVisibility(View.GONE);

        fetchFromServer(email);
    }

    private void showDummyEnquiries() {
        List<BookingAdapter.BookingItem> list = new ArrayList<>();
        
        BookingAdapter.BookingItem item1 = new BookingAdapter.BookingItem(
                "#ENQ-42", "2 BHK Enquiry", "Completed", "10/06/2026 05:45 PM", "₹11500"
        );
        item1.address = "21 kasba peth, 204, Kasba Peth, Pune";
        item1.painting = "Exterior Painting";
        item1.homeRenovation = "";
        list.add(item1);

        BookingAdapter.BookingItem item2 = new BookingAdapter.BookingItem(
                "#ENQ-41", "1 BHK Enquiry", "Completed", "10/06/2026 03:30 PM", "₹5500"
        );
        item2.address = "21 kasba peth, 204, Kasba Peth, Pune";
        item2.painting = "Interior Painting";
        item2.homeRenovation = "";
        list.add(item2);

        this.fullList = list;
        applyFilter("all");

        binding.tvActiveCount.setText("0");
        binding.tvCompletedCount.setText("2");

        binding.tvEmptyState.setVisibility(View.GONE);
    }

    private void fetchFromServer(String email) {
        Map<String, String> params = new HashMap<>();
        params.put("user_id", email);

        Log.d("API_FETCH", "Fetching for: " + email);

        com.paintplanner.app.data.remote.ApiClient.getApiService().getBookings(params).enqueue(new Callback<com.paintplanner.app.data.model.BookingResponse>() {
            @Override
            public void onResponse(Call<com.paintplanner.app.data.model.BookingResponse> call, Response<com.paintplanner.app.data.model.BookingResponse> response) {
                if (!isAdded() || binding == null) return;
                binding.swipeRefresh.setRefreshing(false);
                binding.layoutLoading.setVisibility(View.GONE);

                if (response.isSuccessful() && response.body() != null) {
                    List<BookingAdapter.BookingItem> list = response.body().getBookings();
                    if (list != null && !list.isEmpty()) {
                        fullList = list;
                        int active = 0;
                        int completed = 0;
                        
                        for (BookingAdapter.BookingItem item : list) {
                            String status = item.status != null ? item.status.toLowerCase() : "";
                            if (status.contains("complete") || status.contains("done") || status.contains("finish")) {
                                completed++;
                            } else {
                                active++;
                            }
                        }
                        
                        binding.tvActiveCount.setText(String.valueOf(active));
                        binding.tvCompletedCount.setText(String.valueOf(completed));
                        
                        applyFilter("all");
                        binding.tvEmptyState.setVisibility(View.GONE);
                    } else {
                        binding.tvActiveCount.setText("0");
                        binding.tvCompletedCount.setText("0");
                        binding.tvEmptyState.setText("No bookings found for:\n" + email);
                    }
                } else {
                    binding.tvEmptyState.setText("Server Error: " + response.code());
                }
            }

            @Override
            public void onFailure(Call<com.paintplanner.app.data.model.BookingResponse> call, Throwable t) {
                if (!isAdded() || binding == null) return;
                binding.swipeRefresh.setRefreshing(false);
                binding.layoutLoading.setVisibility(View.GONE);
                binding.tvEmptyState.setText("Network Failure:\nCheck your connection.");
                fetchFromLocal(email);
            }
        });
    }

    private void fetchFromLocal(String email) {
        new Thread(() -> {
            try {
                com.paintplanner.app.data.local.AppDatabase db = com.paintplanner.app.data.local.AppDatabase.getDatabase(requireContext().getApplicationContext());
                List<com.paintplanner.app.data.local.entity.Booking> localBookings = db.bookingDao().getBookingsByUser(email);
                
                if (localBookings != null && !localBookings.isEmpty()) {
                    List<BookingAdapter.BookingItem> items = new ArrayList<>();
                    for (com.paintplanner.app.data.local.entity.Booking b : localBookings) {
                        items.add(mapLocalToItem(b));
                    }
                    
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            fullList = items;
                            applyFilter("all");
                            binding.tvEmptyState.setVisibility(View.GONE);
                        });
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    private BookingAdapter.BookingItem mapLocalToItem(com.paintplanner.app.data.local.entity.Booking b) {
        String title = (b.getBhkType() != null ? b.getBhkType() : "") + " Painting";
        String date = b.getScheduleDate() + " " + (b.getScheduleTime() != null ? b.getScheduleTime() : "");
        
        String carpetAreaStr = b.getCarpetArea() != null ? b.getCarpetArea().replaceAll("[^0-9]", "") : "";
        int carpetArea = carpetAreaStr.isEmpty() ? 0 : Integer.parseInt(carpetAreaStr);
        String price = "₹" + (carpetArea * 10);

        BookingAdapter.BookingItem item = new BookingAdapter.BookingItem(
                "ENQ-" + b.getId(),
                title,
                "Pending (Offline)",
                date,
                price
        );
        item.services = b.getServices();
        item.address = (b.getFlatNo() != null ? b.getFlatNo() + ", " : "") + 
                       (b.getLocationName() != null ? b.getLocationName() : "");
        item.bhkType = b.getBhkType();
        item.carpetArea = b.getCarpetArea();
        return item;
    }

    private void setupRecyclerView(List<BookingAdapter.BookingItem> list) {
        binding.rvEnquiries.setVisibility(View.VISIBLE);
        BookingAdapter adapter = new BookingAdapter(list, item -> {
            Bundle bundle = new Bundle();
            bundle.putString("booking_id", item.id);
            bundle.putString("booking_title", item.title);
            bundle.putString("booking_status", item.status);
            
            // Format date for details page
            String rawDate = (item.date != null && !item.date.isEmpty()) ? item.date : "";
            String detailDate;
            if (rawDate.isEmpty() && item.scheduleDate != null) {
                detailDate = item.scheduleDate + (item.scheduleTime != null ? " " + item.scheduleTime : "");
            } else {
                detailDate = rawDate;
            }
            bundle.putString("booking_date", detailDate);

            bundle.putString("booking_price", item.price);
            bundle.putString("booking_address", item.address);
            
            // Pass painting and renovation separately
            bundle.putString("booking_painting", item.painting);
            bundle.putString("booking_renovation", item.homeRenovation);

            bundle.putString("booking_bhk", item.bhkType);
            bundle.putString("area", item.carpetArea);
            bundle.putString("latitude", item.latitude);
            bundle.putString("longitude", item.longitude);
            
            Navigation.findNavController(binding.getRoot())
                    .navigate(R.id.action_enquiryHistory_to_bookingDetails, bundle);
        });
        binding.rvEnquiries.setAdapter(adapter);
    }

    private void setupBottomNav() {
        binding.navHome.setOnClickListener(v -> {
            animateIconTap(v);
            updateBottomNavUI(R.id.nav_home);
        });
        binding.navBooking.setOnClickListener(v -> {
            animateIconTap(v);
            // Already here
        });
        binding.navSupport.setOnClickListener(v -> {
            animateIconTap(v);
            updateBottomNavUI(R.id.nav_support);
        });
        binding.navProfile.setOnClickListener(v -> {
            animateIconTap(v);
            updateBottomNavUI(R.id.nav_profile);
        });
    }

    private void animateIconTap(View view) {
        view.animate()
                .scaleX(0.85f)
                .scaleY(0.85f)
                .setDuration(100)
                .setInterpolator(new android.view.animation.AccelerateInterpolator())
                .withEndAction(() -> view.animate()
                        .scaleX(1.0f)
                        .scaleY(1.0f)
                        .setDuration(200)
                        .setInterpolator(new android.view.animation.OvershootInterpolator())
                        .start())
                .start();
    }

    private void updateBottomNavUI(int selectedId) {
        android.transition.TransitionSet set = new android.transition.TransitionSet();
        set.addTransition(new android.transition.ChangeBounds());
        set.addTransition(new android.transition.Fade());
        set.setOrdering(android.transition.TransitionSet.ORDERING_TOGETHER);
        set.setDuration(300); 
        set.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator()); 
        
        android.transition.TransitionManager.beginDelayedTransition(binding.bottomNavContainer, set);

        updateNavItem(binding.navHome, binding.textHome, selectedId == R.id.nav_home);
        updateNavItem(binding.navBooking, binding.textBooking, selectedId == R.id.nav_booking);
        updateNavItem(binding.navSupport, binding.textSupport, selectedId == R.id.nav_support);
        updateNavItem(binding.navProfile, binding.textProfile, selectedId == R.id.nav_profile);

        // Fluid navigation
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
            if (!isAdded()) return;

            if (selectedId == R.id.nav_home) {
                Navigation.findNavController(binding.getRoot()).navigate(R.id.action_enquiryHistory_to_dashboard);
            } else if (selectedId == R.id.nav_support) {
                Navigation.findNavController(binding.getRoot()).navigate(R.id.action_enquiryHistory_to_notification);
            } else if (selectedId == R.id.nav_profile) {
                Navigation.findNavController(binding.getRoot()).navigate(R.id.action_enquiryHistory_to_profile);
            }
        }, 50);
    }

    private void updateNavItem(LinearLayout layout, android.widget.TextView text, boolean isSelected) {
        layout.setSelected(isSelected);
    }
}
