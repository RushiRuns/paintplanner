package com.paintplanner.app.presentation.search;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.navigation.Navigation;

import com.paintplanner.app.R;
import com.paintplanner.app.databinding.FragmentSearchBinding;
import com.paintplanner.app.presentation.dashboard.BookingAdapter;
import com.paintplanner.app.utils.BaseFragment;
import com.paintplanner.app.utils.ToastUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

public class SearchFragment extends BaseFragment<FragmentSearchBinding> {

    @Override
    protected FragmentSearchBinding inflateBinding(LayoutInflater inflater, ViewGroup container) {
        return FragmentSearchBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initView() {
        setupBottomNav();
        updateBottomNav(R.id.nav_booking);

        binding.tvUserEmailHeader.setText("My Bookings");

        binding.btnBack.setOnClickListener(v -> {
            if (getActivity() != null) {
                getActivity().onBackPressed();
            }
        });
        
        binding.btnExplore.setOnClickListener(v -> {
            Navigation.findNavController(binding.getRoot()).navigate(R.id.action_search_to_dashboard);
        });

        binding.btnShowEnquiry.setOnClickListener(v -> {
            if (Navigation.findNavController(v).getCurrentDestination().getId() == R.id.searchFragment) {
                Navigation.findNavController(v).navigate(R.id.action_search_to_enquiryHistory);
            }
        });

        fetchBookingsFromServer();
    }

    private void fetchBookingsFromServer() {
        com.paintplanner.app.utils.PreferenceManager pm = new com.paintplanner.app.utils.PreferenceManager(getContext());
        String userEmail = pm.getUserEmail();

        if (userEmail.equals("No Email")) {
            showDummyBookings();
            return;
        }

        Map<String, String> params = new HashMap<>();
        params.put("user_id", userEmail);

        binding.rvBookings.setVisibility(View.GONE);

        com.paintplanner.app.data.remote.ApiClient.getApiService().getBookings(params)
            .enqueue(new retrofit2.Callback<com.paintplanner.app.data.model.BookingResponse>() {
                @Override
                public void onResponse(retrofit2.Call<com.paintplanner.app.data.model.BookingResponse> call, retrofit2.Response<com.paintplanner.app.data.model.BookingResponse> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        List<BookingAdapter.BookingItem> allBookings = response.body().getBookings();
                        if (allBookings != null && !allBookings.isEmpty()) {
                            List<BookingAdapter.BookingItem> startedWork = new ArrayList<>();
                            for (BookingAdapter.BookingItem item : allBookings) {
                                // ONLY show items where work has started
                                if ("In Progress".equalsIgnoreCase(item.status) || "Work Started".equalsIgnoreCase(item.status) || "Completed".equalsIgnoreCase(item.status)) {
                                    startedWork.add(item);
                                }
                            }
                            
                            if (!startedWork.isEmpty()) {
                                updateAdapter(startedWork);
                                updateStats(startedWork);
                                binding.rvBookings.setVisibility(View.VISIBLE);
                            } else {
                                binding.rvBookings.setVisibility(View.GONE);
                                updateStats(new ArrayList<>());
                            }
                        } else {
                            binding.rvBookings.setVisibility(View.GONE);
                            updateStats(new ArrayList<>());
                        }
                    } else {
                        ToastUtils.show(getContext(), "Failed to fetch bookings");
                    }
                }

                @Override
                public void onFailure(retrofit2.Call<com.paintplanner.app.data.model.BookingResponse> call, Throwable t) {
                    ToastUtils.show(getContext(), "Network error: " + t.getMessage());
                }
            });
    }

    private void showDummyBookings() {
        List<BookingAdapter.BookingItem> list = new ArrayList<>();
        
        BookingAdapter.BookingItem item1 = new BookingAdapter.BookingItem(
                "#BK-5001", "Full Home Painting", "In Progress", "20 May 2026\n11:00 AM", "₹12,450"
        );
        item1.address = "Viman Nagar, Phoenix Road, Pune";
        item1.painting = "Interior Painting, Texture Paint";
        item1.homeRenovation = "";
        list.add(item1);

        BookingAdapter.BookingItem item2 = new BookingAdapter.BookingItem(
                "#BK-5002", "Living Room Update", "Completed", "15 May 2026\n04:30 PM", "₹3,200"
        );
        item2.address = "Hinjewadi Phase 1, Pune";
        item2.painting = "Interior Painting";
        item2.homeRenovation = "Electrical Work";
        list.add(item2);

        updateAdapter(list);
        updateStats(list);
    }

    private void updateStats(List<BookingAdapter.BookingItem> bookings) {
        int active = 0;
        int completed = 0;
        for (BookingAdapter.BookingItem item : bookings) {
            if ("Scheduled".equalsIgnoreCase(item.status) || "In Progress".equalsIgnoreCase(item.status)) {
                active++;
            } else if ("Completed".equalsIgnoreCase(item.status)) {
                completed++;
            }
        }
        
        binding.tvActiveCount.setText(String.valueOf(active));
        binding.tvCompletedCount.setText(String.valueOf(completed));
    }

    private void updateAdapter(List<BookingAdapter.BookingItem> bookings) {
        binding.rvBookings.setVisibility(View.VISIBLE);
        BookingAdapter adapter = new BookingAdapter(bookings, item -> {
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
            bundle.putString("booking_address", item.address != null ? item.address : "Saved Location");
            
            // Pass painting and renovation separately
            bundle.putString("booking_painting", item.painting);
            bundle.putString("booking_renovation", item.homeRenovation);
            
            Navigation.findNavController(binding.getRoot())
                    .navigate(R.id.action_search_to_bookingDetails, bundle);
        });
        binding.rvBookings.setAdapter(adapter);
    }

    private void setupBottomNav() {
        binding.navHome.setOnClickListener(v -> {
            animateIconTap(v);
            updateBottomNav(R.id.nav_home);
        });
        binding.navBooking.setOnClickListener(v -> {
            animateIconTap(v);
            updateBottomNav(R.id.nav_booking);
        });
        binding.navSupport.setOnClickListener(v -> {
            animateIconTap(v);
            updateBottomNav(R.id.nav_support);
        });
        binding.navProfile.setOnClickListener(v -> {
            animateIconTap(v);
            updateBottomNav(R.id.nav_profile);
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

    private void updateBottomNav(int selectedId) {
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
                Navigation.findNavController(binding.getRoot()).navigate(R.id.action_search_to_dashboard);
            } else if (selectedId == R.id.nav_support) {
                Navigation.findNavController(binding.getRoot()).navigate(R.id.action_search_to_notification);
            } else if (selectedId == R.id.nav_profile) {
                Navigation.findNavController(binding.getRoot()).navigate(R.id.action_search_to_profile);
            }
        }, 50);
    }

    private void updateNavItem(LinearLayout layout, android.widget.TextView text, boolean isSelected) {
        layout.setBackgroundResource(isSelected ? R.drawable.bg_toggle_selected : 0);
        text.setTextColor(isSelected ? android.graphics.Color.WHITE : getResources().getColor(R.color.learn_text_grey, null));
    }
}
