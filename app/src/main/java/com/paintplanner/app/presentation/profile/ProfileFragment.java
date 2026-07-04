package com.paintplanner.app.presentation.profile;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import static com.paintplanner.app.utils.ToastUtils.show;

import androidx.navigation.Navigation;

import com.google.firebase.auth.FirebaseAuth;
import com.paintplanner.app.R;
import com.paintplanner.app.data.model.NetworkResult;
import com.paintplanner.app.databinding.FragmentProfileBinding;
import com.paintplanner.app.presentation.auth.AuthViewModel;
import com.paintplanner.app.utils.BaseFragment;
import com.paintplanner.app.utils.PreferenceManager;
import com.paintplanner.app.utils.ToastUtils;

public class ProfileFragment extends BaseFragment<FragmentProfileBinding> {

    private AuthViewModel viewModel;
    private PreferenceManager pm;
    private boolean isEditMode = false;

    private final androidx.activity.result.ActivityResultLauncher<String> pickImageLauncher =
            registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    saveImageToInternalStorage(uri);
                }
            });

    private void saveImageToInternalStorage(android.net.Uri uri) {
        try {
            android.content.Context context = requireContext();
            String userEmail = pm.getUserEmail();
            java.io.InputStream inputStream = context.getContentResolver().openInputStream(uri);
            
            // Create unique filename per user to prevent overwriting
            String fileName = "profile_" + userEmail.replaceAll("[^a-zA-Z0-9]", "_") + ".jpg";
            java.io.File file = new java.io.File(context.getFilesDir(), fileName);
            java.io.FileOutputStream outputStream = new java.io.FileOutputStream(file);

            byte[] buffer = new byte[1024];
            int bytesRead;
            while ((bytesRead = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, bytesRead);
            }

            inputStream.close();
            outputStream.close();

            String path = file.getAbsolutePath();
            pm.setProfileImagePath(userEmail, path);
            
            // Use Glide for smooth loading and circular crop
            com.bumptech.glide.Glide.with(this)
                    .load(file)
                    .circleCrop()
                    .into(binding.profileAvatar);
            
            show(getContext(), "Profile picture saved locally!");

        } catch (Exception e) {
            e.printStackTrace();
            show(getContext(), "Failed to save image");
        }
    }

    @Override
    protected FragmentProfileBinding inflateBinding(LayoutInflater inflater, ViewGroup container) {
        return FragmentProfileBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initView() {
        viewModel = new androidx.lifecycle.ViewModelProvider(this).get(AuthViewModel.class);
        pm = new PreferenceManager(requireContext());
        
        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());

        String userType = pm.getUserType();
        if ("partner".equalsIgnoreCase(userType)) {
            binding.bottomNavContainer.setVisibility(View.GONE);
        } else {
            binding.bottomNavContainer.setVisibility(View.VISIBLE);
            setupBottomNav();
            updateBottomNav(R.id.nav_profile);
        }

        // 1. Initial UI from Preferences
        refreshUIFromPrefs();

        // 1b. Fetch latest data from database
        String userId = pm.getUserId();
        if (userId != null && !userId.isEmpty()) {
            viewModel.fetchProfile(userId);
        }

        // 1c. Observer for Profile Fetch Results (Background refresh)
        viewModel.getProfileFetchResult().observe(getViewLifecycleOwner(), result -> {
            if (result != null && result.getStatus() == NetworkResult.Status.SUCCESS) {
                refreshUIFromPrefs();
            }
        });

        // 2. Observer for Profile Update Results
        viewModel.getAuthResult().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;

            switch (result.getStatus()) {
                case LOADING:
                    binding.btnSaveProfile.setEnabled(false);
                    binding.btnSaveProfile.setText("Saving...");
                    break;
                case SUCCESS:
                    binding.btnSaveProfile.setEnabled(true);
                    binding.btnSaveProfile.setText("Save Changes");
                    
                    if (isEditMode) {
                        setEditMode(false);
                        show(getContext(), "Profile updated successfully!");
                    }
                    
                    // Force refresh data from updated Preferences
                    refreshUIFromPrefs();
                    break;
                case ERROR:
                    binding.btnSaveProfile.setEnabled(true);
                    binding.btnSaveProfile.setText("Save Changes");
                    show(getContext(), "Error: " + result.getMessage());
                    break;
            }
        });

        // 3. Edit Button Click
        binding.btnEditProfile.setOnClickListener(v -> {
            if (isEditMode) {
                setEditMode(false);
                refreshUIFromPrefs(); // Cancel changes
            } else {
                setEditMode(true);
            }
        });

        // 3b. Profile Picture Edit Click
        binding.btnChangeAvatar.setOnClickListener(v -> showImagePickerDialog());

        // 4. Save Button Click
        binding.btnSaveProfile.setOnClickListener(v -> {
            String newName = binding.etName.getText() != null ? binding.etName.getText().toString().trim() : "";
            String newEmail = binding.etEmail.getText() != null ? binding.etEmail.getText().toString().trim() : "";
            String newPhone = binding.etPhone.getText() != null ? binding.etPhone.getText().toString().trim() : "";
            String newAddress = binding.etAddress.getText() != null ? binding.etAddress.getText().toString().trim() : "";
            
            if (newName.isEmpty()) {
                binding.tilName.setError("Name cannot be empty");
                return;
            }

            if (newEmail.isEmpty()) {
                binding.tilEmail.setError("Email cannot be empty");
                return;
            }

            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(newEmail).matches()) {
                binding.tilEmail.setError("Invalid email format");
                return;
            }
            
            viewModel.updateProfile(newName, newEmail, newPhone, pm.getUserType(), newAddress, "", "");
        });

        binding.btnLogoutAction.setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            pm.clearSession();
            Navigation.findNavController(binding.getRoot()).navigate(R.id.action_profile_to_login); 
        });
    }

    private void setEditMode(boolean enable) {
        this.isEditMode = enable;
        binding.etName.setEnabled(enable);
        binding.etEmail.setEnabled(enable);
        binding.etPhone.setEnabled(enable);
        binding.etAddress.setEnabled(enable);

        binding.btnEditProfile.setText(enable ? "Cancel" : "Edit");
        binding.btnSaveProfile.setVisibility(enable ? View.VISIBLE : View.GONE);
        
        if (enable) {
            binding.etName.requestFocus();
        } else {
            binding.tilName.setError(null);
            binding.tilEmail.setError(null);
            binding.tilPhone.setError(null);
            binding.tilAddress.setError(null);
        }
    }

    private void showImagePickerDialog() {
        String[] options = {"Choose from Gallery", "Remove Photo"};
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                .setTitle("Profile Picture")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        pickImageLauncher.launch("image/*");
                    } else {
                        String email = pm.getUserEmail();
                        String path = pm.getProfileImagePath(email);
                        if (path != null) {
                            java.io.File file = new java.io.File(path);
                            if (file.exists()) file.delete();
                        }
                        pm.setProfileImagePath(email, null);
                        binding.profileAvatar.setImageResource(R.drawable.ic_profile);
                        show(getContext(), "Profile picture removed");
                    }
                })
                .show();
    }

    private void refreshUIFromPrefs() {
        String name = pm.getUserName();
        String email = pm.getUserEmail();
        String phone = pm.getUserPhone();
        String address = pm.getUserAddress();
        String imagePath = pm.getProfileImagePath(email);

        binding.profileHeaderTitle.setText(name);
        binding.etName.setText(name);
        binding.etEmail.setText(email);
        binding.etAddress.setText(address);

        if (imagePath != null) {
            java.io.File file = new java.io.File(imagePath);
            if (file.exists()) {
                com.bumptech.glide.Glide.with(this)
                        .load(file)
                        .circleCrop()
                        .placeholder(R.drawable.ic_profile)
                        .into(binding.profileAvatar);
            } else {
                binding.profileAvatar.setImageResource(R.drawable.ic_profile);
            }
        } else {
            binding.profileAvatar.setImageResource(R.drawable.ic_profile);
        }

        // Handle Ref ID display for Partners
        String userType = pm.getUserType();
        String refId = pm.getRefId();
        if ("partner".equalsIgnoreCase(userType) && refId != null && !refId.isEmpty() && !refId.equals("No ID")) {
            binding.tilRefId.setVisibility(android.view.View.VISIBLE);
            binding.etRefId.setText(refId);
        } else {
            binding.tilRefId.setVisibility(android.view.View.GONE);
        }
        
        if (phone != null && !phone.isEmpty() && !phone.contains("No Phone")) {
            binding.etPhone.setText(phone);
            int primaryColor = androidx.core.content.ContextCompat.getColor(requireContext(), R.color.primary);
            int darkColor = androidx.core.content.ContextCompat.getColor(requireContext(), R.color.text_main);
            String label = "Verified User: ";
            String fullText = label + phone;
            android.text.SpannableStringBuilder spannable = new android.text.SpannableStringBuilder(fullText);
            spannable.setSpan(
                new android.text.style.ForegroundColorSpan(primaryColor),
                0,
                label.length(),
                android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            );
            spannable.setSpan(
                new android.text.style.ForegroundColorSpan(darkColor),
                label.length(),
                fullText.length(),
                android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            );
            binding.profileIdText.setText(spannable);
        } else {
            binding.etPhone.setText("");
            binding.profileIdText.setText("Member since 2024");
        }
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
                Navigation.findNavController(binding.getRoot()).navigate(R.id.action_profile_to_dashboard);
            } else if (selectedId == R.id.nav_booking) {
                Navigation.findNavController(binding.getRoot()).navigate(R.id.action_profile_to_enquiryHistory);
            } else if (selectedId == R.id.nav_support) {
                Navigation.findNavController(binding.getRoot()).navigate(R.id.action_profile_to_notification);
            }
        }, 50);
    }

    private void updateNavItem(LinearLayout layout, android.widget.TextView text, boolean isSelected) {
        layout.setSelected(isSelected);
    }
}
