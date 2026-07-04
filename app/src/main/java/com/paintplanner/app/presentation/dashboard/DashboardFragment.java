package com.paintplanner.app.presentation.dashboard;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.core.content.ContextCompat;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.paintplanner.app.R;
import com.paintplanner.app.databinding.FragmentDashboardBinding;
import com.paintplanner.app.utils.BaseFragment;

import java.util.ArrayList;
import java.util.List;

public class DashboardFragment extends BaseFragment<FragmentDashboardBinding> {

    private List<ServiceAdapter.ServiceItem> allServices = new ArrayList<>();
    private List<ServiceAdapter.ServiceItem> renovationServices = new ArrayList<>();
    private ServiceAdapter mainCarouselAdapter;
    private ServiceAdapter searchResultAdapter;
    private com.paintplanner.app.utils.PreferenceManager pm;
    private java.util.List<com.paintplanner.app.data.model.OfferItem> activeOffers = new java.util.ArrayList<>();
    private int currentOfferIndex = 0;

    @Override
    protected FragmentDashboardBinding inflateBinding(LayoutInflater inflater, ViewGroup container) {
        return FragmentDashboardBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initView() {
        // Handle Back Press to exit app from Dashboard
        requireActivity().getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                requireActivity().finish();
            }
        });

        pm = new com.paintplanner.app.utils.PreferenceManager(requireContext());

        setupData();
        setupCategoryCards();
        setupServices();
        setupSearch();
        setupBottomNav();
        
        // Set Home as active by default
        updateBottomNav(R.id.nav_home);
        
        binding.btnBack.setOnClickListener(v -> {
            if (getActivity() != null) {
                getActivity().onBackPressed();
            }
        });

        binding.btnClearSearch.setOnClickListener(v -> {
            binding.etSearch.setText("");
            showSearchMode(false);
        });

        fetchOffers();
        fetchNotifications();
    }

    private void setupBottomNav() {
        binding.navHome.setOnClickListener(v -> {
            animateIconTap(v);
            updateBottomNav(R.id.nav_home);
            binding.defaultContentScroll.smoothScrollTo(0, 0);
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
        // Use an enhanced TransitionSet for a high-end, fluid "sidebar" feel
        android.transition.TransitionSet set = new android.transition.TransitionSet();
        set.addTransition(new android.transition.ChangeBounds());
        set.addTransition(new android.transition.Fade());
        set.setOrdering(android.transition.TransitionSet.ORDERING_TOGETHER);
        set.setDuration(300); 
        set.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator()); 
        
        android.transition.TransitionManager.beginDelayedTransition(binding.bottomNavContainer, set);

        // Update each item manually for maximum stability
        updateNavItem(binding.navHome, binding.textHome, selectedId == R.id.nav_home);
        updateNavItem(binding.navBooking, binding.textBooking, selectedId == R.id.nav_booking);
        updateNavItem(binding.navSupport, binding.textSupport, selectedId == R.id.nav_support);
        updateNavItem(binding.navProfile, binding.textProfile, selectedId == R.id.nav_profile);

        // Fluid navigation: add a very tiny delay
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
            if (!isAdded() || binding == null) return;
            
            if (selectedId == R.id.nav_booking) {
                Navigation.findNavController(binding.getRoot()).navigate(R.id.action_dashboard_to_enquiryHistory);
            } else if (selectedId == R.id.nav_support) {
                Navigation.findNavController(binding.getRoot()).navigate(R.id.action_dashboard_to_notification);
            } else if (selectedId == R.id.nav_profile) {
                Navigation.findNavController(binding.getRoot()).navigate(R.id.action_dashboard_to_profile);
            }
        }, 50);
    }

    private void updateNavItem(LinearLayout layout, android.widget.TextView text, boolean isSelected) {
        layout.setSelected(isSelected);
    }

    // No longer need resetNavItem as updateBottomNav handles both states

    private void setupData() {
        allServices.clear();
        allServices.add(new ServiceAdapter.ServiceItem(
                "Interior Painting",
                "Add style and personality to your rooms with expert wall painting and premium finishes.",
                "https://i1-e.pinimg.com/1200x/01/51/64/015164611f248eb62294d9c15246c8c1.jpg"));

        allServices.add(new ServiceAdapter.ServiceItem(
                "Exterior Painting",
                "Protect and enhance your home with weather-proof, durable exterior painting solutions.",
                "https://i.pinimg.com/736x/23/a7/88/23a788a910efd610bf7d945dd5f83dc0.jpg"));

        renovationServices.clear();
        renovationServices.add(new ServiceAdapter.ServiceItem(
                "POP Work",
                "Decorative POP designs and\nfalse ceiling installation",
                "https://i1-e.pinimg.com/1200x/90/5b/5f/905b5ff5a467185891ae07d7b10cee2b.jpg"));
        renovationServices.add(new ServiceAdapter.ServiceItem(
                "Kitchen Renovation",
                "Complete kitchen remodeling\nand upgrades",
                "https://i.pinimg.com/736x/d6/24/b2/d624b2fc0dbc58dadf9ae43fdafb3831.jpg"));
        renovationServices.add(new ServiceAdapter.ServiceItem(
                "Electrical Work",
                "Safe and professional home\nwiring and electrical repairs",
                "https://i1-e.pinimg.com/1200x/9f/9b/70/9f9b70ddb2f9462ddd87ab5db8ab889c.jpg"));
        renovationServices.add(new ServiceAdapter.ServiceItem(
                "Kitchen Modular",
                "Modern modular kitchen designs\nand installation",
                "https://i.pinimg.com/736x/a8/ea/53/a8ea53f07bc4226479b63d5858cc6d08.jpg"));
        renovationServices.add(new ServiceAdapter.ServiceItem(
                "Tiles Work",
                "Expert floor and wall tiling\nfor all rooms",
                "https://i1-e.pinimg.com/736x/9e/d3/3f/9ed33fe9911b1ee2a5f694ad86076c93.jpg"));
        renovationServices.add(new ServiceAdapter.ServiceItem(
                "Fabrication Work",
                "Custom metal fabrication and\ngrill work",
                "https://images.unsplash.com/photo-1504917595217-d4dc5ebe6122?auto=format&fit=crop&w=600&q=80"));
        renovationServices.add(new ServiceAdapter.ServiceItem(
                "Pigeon Net Fixing",
                "Durable and high-quality\npigeon safety netting",
                "https://i1-e.pinimg.com/1200x/f7/70/e0/f770e0d5398c8acc0b861a9c528b6bef.jpg"));
        renovationServices.add(new ServiceAdapter.ServiceItem(
                "Internal Civil Work",
                "Plastering, brickwork and\nstructural modifications",
                "https://i1-e.pinimg.com/1200x/87/6e/33/876e33c19eb0157851444b2af8408ae5.jpg"));
        renovationServices.add(new ServiceAdapter.ServiceItem(
                "Carpentry Work",
                "Custom furniture making and\nwoodwork repairs",
                "https://i1-e.pinimg.com/736x/d0/41/f4/d041f44344842f3efe77e49deb3d157f.jpg"));
    }

    private void setupCategoryCards() {
        binding.cardPainting.setOnClickListener(v -> {
            // Filter to show painting services only
            mainCarouselAdapter.updateList(new ArrayList<>(allServices));
            binding.defaultContentScroll.smoothScrollTo(0, binding.rvServicesCarousel.getTop());
        });

        binding.cardRenovation.setOnClickListener(v -> {
            // Show renovation services
            mainCarouselAdapter.updateList(new ArrayList<>(renovationServices));
            binding.defaultContentScroll.smoothScrollTo(0, binding.rvServicesCarousel.getTop());
        });
    }

    private void scrollToService(String itemName) {
        int index = -1;
        String searchName = itemName.toLowerCase().trim();
        for (int i = 0; i < allServices.size(); i++) {
            String serviceTitle = allServices.get(i).title.toLowerCase().trim();
            if (serviceTitle.contains(searchName) || searchName.contains(serviceTitle)) {
                index = i;
                break;
            }
        }

        if (index != -1) {
            final int finalIndex = index;
            RecyclerView.ViewHolder viewHolder = binding.rvServicesCarousel.findViewHolderForAdapterPosition(index);
            
            int scrollTarget;
            if (viewHolder != null) {
                scrollTarget = viewHolder.itemView.getTop() + binding.rvServicesCarousel.getTop();
            } else {
                int estimatedItemHeight = (int)(430 * getResources().getDisplayMetrics().density);
                scrollTarget = binding.rvServicesCarousel.getTop() + (index * estimatedItemHeight);
            }

            android.animation.ObjectAnimator animator = android.animation.ObjectAnimator.ofInt(
                    binding.defaultContentScroll, 
                    "scrollY", 
                    scrollTarget - 20
            );
            animator.setDuration(800);
            animator.setInterpolator(new android.view.animation.PathInterpolator(0.4f, 0f, 0.2f, 1f));
            animator.start();

            animator.addListener(new android.animation.AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(android.animation.Animator animation) {
                    RecyclerView.ViewHolder targetHolder = binding.rvServicesCarousel.findViewHolderForAdapterPosition(finalIndex);
                    if (targetHolder != null) {
                        targetHolder.itemView.animate()
                                .scaleX(1.03f)
                                .scaleY(1.03f)
                                .setDuration(300)
                                .withEndAction(() -> targetHolder.itemView.animate()
                                        .scaleX(1.0f)
                                        .scaleY(1.0f)
                                        .setDuration(250)
                                        .start())
                                .start();
                    }
                }
            });
        }
    }

    private void setupServices() {
        // Main Vertical List
        mainCarouselAdapter = new ServiceAdapter(new ArrayList<>(allServices), item -> {
            EstimateBottomSheetFragment fragment = new EstimateBottomSheetFragment();
            android.os.Bundle args = new android.os.Bundle();
            args.putString("selected_service", item.title);
            fragment.setArguments(args);
            fragment.show(getParentFragmentManager(), "EstimateBottomSheet");
        });
        binding.rvServicesCarousel.setAdapter(mainCarouselAdapter);
        
        // Search Results Vertical List
        searchResultAdapter = new ServiceAdapter(new ArrayList<>(), item -> {
            EstimateBottomSheetFragment fragment = new EstimateBottomSheetFragment();
            android.os.Bundle args = new android.os.Bundle();
            args.putString("selected_service", item.title);
            fragment.setArguments(args);
            fragment.show(getParentFragmentManager(), "EstimateBottomSheet");
        });
        binding.rvSearchResults.setAdapter(searchResultAdapter);
    }

    private void setupSearch() {
        binding.etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String query = s.toString();
                if (query.isEmpty()) {
                    showSearchMode(false);
                } else {
                    showSearchMode(true);
                    filterSearchResults(query);
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void showSearchMode(boolean isSearching) {
        if (isSearching) {
            binding.defaultContentScroll.setVisibility(View.GONE);
            binding.rvSearchResults.setVisibility(View.VISIBLE);
            binding.btnClearSearch.setVisibility(View.VISIBLE);
            binding.btnFilter.setVisibility(View.GONE);
            binding.searchMagnifier.setVisibility(View.GONE);
            binding.btnBack.setVisibility(View.VISIBLE);
        } else {
            binding.defaultContentScroll.setVisibility(View.VISIBLE);
            binding.rvSearchResults.setVisibility(View.GONE);
            binding.btnClearSearch.setVisibility(View.GONE);
            binding.btnFilter.setVisibility(View.VISIBLE);
            binding.searchMagnifier.setVisibility(View.VISIBLE);
            binding.btnBack.setVisibility(View.GONE);
        }
    }

    private void filterSearchResults(String query) {
        List<ServiceAdapter.ServiceItem> combinedList = new ArrayList<>(allServices);
        combinedList.addAll(renovationServices);

        String lowerQuery = query.toLowerCase();
        List<ServiceAdapter.ServiceItem> filtered = new ArrayList<>();
        for (ServiceAdapter.ServiceItem item : combinedList) {
            if (item.title.toLowerCase().contains(lowerQuery)) {
                filtered.add(item);
            }
        }
        searchResultAdapter.updateList(filtered);
    }

    private void fetchOffers() {
        com.paintplanner.app.data.remote.ApiClient.getApiService().getOffers().enqueue(new retrofit2.Callback<java.util.List<com.paintplanner.app.data.model.OfferItem>>() {
            @Override
            public void onResponse(retrofit2.Call<java.util.List<com.paintplanner.app.data.model.OfferItem>> call, retrofit2.Response<java.util.List<com.paintplanner.app.data.model.OfferItem>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    activeOffers.clear();
                    activeOffers.addAll(response.body());
                    setupOffersCarousel();
                } else {
                    setupStaticOffers();
                }
            }

            @Override
            public void onFailure(retrofit2.Call<java.util.List<com.paintplanner.app.data.model.OfferItem>> call, Throwable t) {
                setupStaticOffers();
            }
        });
    }

    private void setupStaticOffers() {
        activeOffers.clear();
        activeOffers.add(new com.paintplanner.app.data.model.OfferItem() {{
            id = 1;
            discount = "20% OFF";
            subtitle = "on your first booking";
            code = "MAKEIT20";
        }});
        setupOffersCarousel();
    }

    private void setupOffersCarousel() {
        if (activeOffers.isEmpty()) {
            binding.cardOffers.setVisibility(View.GONE);
            binding.tvOffersForYouTitle.setVisibility(View.GONE);
            return;
        }
        binding.cardOffers.setVisibility(View.VISIBLE);
        binding.tvOffersForYouTitle.setVisibility(View.VISIBLE);

        bindOffer(activeOffers.get(currentOfferIndex));

        binding.btnOfferPrev.setOnClickListener(v -> {
            if (activeOffers.size() <= 1) return;
            if (currentOfferIndex > 0) {
                currentOfferIndex--;
            } else {
                currentOfferIndex = activeOffers.size() - 1;
            }
            bindOffer(activeOffers.get(currentOfferIndex));
        });

        binding.btnOfferNext.setOnClickListener(v -> {
            if (activeOffers.size() <= 1) return;
            if (currentOfferIndex < activeOffers.size() - 1) {
                currentOfferIndex++;
            } else {
                currentOfferIndex = 0;
            }
            bindOffer(activeOffers.get(currentOfferIndex));
        });
    }

    private void bindOffer(com.paintplanner.app.data.model.OfferItem offer) {
        binding.tvOfferDiscount.setText(offer.discount);
        binding.tvOfferSubtitle.setText(offer.subtitle);
        binding.tvOfferCode.setText(offer.code);

        int totalSize = activeOffers.size();
        binding.offerDot1.setVisibility(totalSize >= 1 ? View.VISIBLE : View.GONE);
        binding.offerDot2.setVisibility(totalSize >= 2 ? View.VISIBLE : View.GONE);
        binding.offerDot3.setVisibility(totalSize >= 3 ? View.VISIBLE : View.GONE);
        binding.offerDot4.setVisibility(totalSize >= 4 ? View.VISIBLE : View.GONE);

        if (getContext() != null) {
            binding.offerDot1.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                    currentOfferIndex == 0 ? ContextCompat.getColor(requireContext(), R.color.primary) : android.graphics.Color.parseColor("#CBD5E1")));
            binding.offerDot2.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                    currentOfferIndex == 1 ? ContextCompat.getColor(requireContext(), R.color.primary) : android.graphics.Color.parseColor("#CBD5E1")));
            binding.offerDot3.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                    currentOfferIndex == 2 ? ContextCompat.getColor(requireContext(), R.color.primary) : android.graphics.Color.parseColor("#CBD5E1")));
            binding.offerDot4.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                    currentOfferIndex == 3 ? ContextCompat.getColor(requireContext(), R.color.primary) : android.graphics.Color.parseColor("#CBD5E1")));
        }
    }

    private void fetchNotifications() {
        if (pm == null) return;
        String userEmail = pm.getUserEmail();
        if (userEmail == null || userEmail.isEmpty() || "No Email".equalsIgnoreCase(userEmail)) {
            binding.notificationBadge.setVisibility(View.GONE);
            binding.btnNotifications.setOnClickListener(v -> {
                showNotificationsDialog(new ArrayList<>());
            });
            return;
        }

        com.paintplanner.app.data.remote.ApiClient.getApiService().getNotifications(userEmail).enqueue(new retrofit2.Callback<com.paintplanner.app.data.model.NotificationResponse>() {
            @Override
            public void onResponse(retrofit2.Call<com.paintplanner.app.data.model.NotificationResponse> call, retrofit2.Response<com.paintplanner.app.data.model.NotificationResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().data != null) {
                    java.util.List<com.paintplanner.app.data.model.NotificationResponse.NotificationItem> items = response.body().data;
                    if (!items.isEmpty()) {
                        binding.notificationBadge.setVisibility(View.VISIBLE);
                    } else {
                        binding.notificationBadge.setVisibility(View.GONE);
                    }
                    binding.btnNotifications.setOnClickListener(v -> {
                        showNotificationsDialog(items);
                    });
                } else {
                    binding.notificationBadge.setVisibility(View.GONE);
                    binding.btnNotifications.setOnClickListener(v -> {
                        showNotificationsDialog(new ArrayList<>());
                    });
                }
            }

            @Override
            public void onFailure(retrofit2.Call<com.paintplanner.app.data.model.NotificationResponse> call, Throwable t) {
                binding.notificationBadge.setVisibility(View.GONE);
                binding.btnNotifications.setOnClickListener(v -> {
                    showNotificationsDialog(new ArrayList<>());
                });
            }
        });
    }

    private void showNotificationsDialog(java.util.List<com.paintplanner.app.data.model.NotificationResponse.NotificationItem> items) {
        binding.notificationBadge.setVisibility(View.GONE);

        if (items.isEmpty()) {
            new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Notifications")
                    .setMessage("No new notifications.")
                    .setPositiveButton("Close", null)
                    .show();
            return;
        }

        StringBuilder sb = new StringBuilder();
        for (com.paintplanner.app.data.model.NotificationResponse.NotificationItem item : items) {
            sb.append("• ").append(item.title).append("\n")
              .append(item.message).append("\n\n");
        }

        new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                .setTitle("Notifications")
                .setMessage(sb.toString().trim())
                .setPositiveButton("View Booking", (dialog, which) -> {
                    binding.navBooking.performClick();
                })
                .setNegativeButton("Close", null)
                .show();
    }
}
