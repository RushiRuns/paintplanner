package com.paintplanner.app.presentation.notification;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import static com.paintplanner.app.utils.ToastUtils.show;

import androidx.navigation.Navigation;

import com.paintplanner.app.R;
import com.paintplanner.app.databinding.FragmentNotificationBinding;
import com.paintplanner.app.utils.BaseFragment;

public class NotificationFragment extends BaseFragment<FragmentNotificationBinding> {

    @Override
    protected FragmentNotificationBinding inflateBinding(LayoutInflater inflater, ViewGroup container) {
        return FragmentNotificationBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initView() {
        setupBottomNav();
        updateBottomNav(R.id.nav_support);

        binding.btnBack.setOnClickListener(v -> {
            if (getActivity() != null) {
                getActivity().onBackPressed();
            }
        });
        
        binding.btnWhatsapp.setOnClickListener(v -> {
            String phoneNumber = "919175373300"; // Business WhatsApp Number
            String message = "Hello Paint Planner Support, I need help with my enquiry.";
            try {
                String url = "https://api.whatsapp.com/send?phone=" + phoneNumber + "&text=" + android.net.Uri.encode(message);
                android.content.Intent intent = new android.content.Intent(android.content.Intent.ACTION_VIEW);
                intent.setData(android.net.Uri.parse(url));
                intent.setPackage("com.whatsapp");
                startActivity(intent);
            } catch (Exception e) {
                // Fallback if WhatsApp is not installed
                String url = "https://wa.me/" + phoneNumber + "?text=" + android.net.Uri.encode(message);
                android.content.Intent intent = new android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url));
                startActivity(intent);
            }
        });

        binding.btnCall.setOnClickListener(v -> {
            String phoneNumber = "919175373300";
            android.content.Intent intent = new android.content.Intent(android.content.Intent.ACTION_DIAL);
            intent.setData(android.net.Uri.parse("tel:" + phoneNumber));
            startActivity(intent);
        });

        binding.btnEmail.setOnClickListener(v -> {
            android.content.Intent intent = new android.content.Intent(android.content.Intent.ACTION_SENDTO);
            intent.setData(android.net.Uri.parse("mailto:support@paintplanner.com"));
            intent.putExtra(android.content.Intent.EXTRA_SUBJECT, "Support Request - Paint Planner");
            try {
                startActivity(android.content.Intent.createChooser(intent, "Send Email"));
            } catch (Exception e) {
                show(getContext(), "No email app found");
            }
        });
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
                Navigation.findNavController(binding.getRoot()).navigate(R.id.action_notification_to_dashboard);
            } else if (selectedId == R.id.nav_booking) {
                Navigation.findNavController(binding.getRoot()).navigate(R.id.action_notification_to_enquiryHistory);
            } else if (selectedId == R.id.nav_profile) {
                Navigation.findNavController(binding.getRoot()).navigate(R.id.action_notification_to_profile);
            }
        }, 50);
    }

    private void updateNavItem(LinearLayout layout, android.widget.TextView text, boolean isSelected) {
        layout.setSelected(isSelected);
    }
}
