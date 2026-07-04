package com.paintplanner.app.presentation.auth;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import static com.paintplanner.app.utils.ToastUtils.show;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;

import com.google.firebase.FirebaseException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.PhoneAuthCredential;
import com.google.firebase.auth.PhoneAuthOptions;
import com.google.firebase.auth.PhoneAuthProvider;
import com.paintplanner.app.R;
import com.paintplanner.app.data.model.NetworkResult;
import com.paintplanner.app.databinding.FragmentForgotPasswordBinding;
import com.paintplanner.app.utils.BaseFragment;
import com.paintplanner.app.utils.ToastUtils;

import java.util.concurrent.TimeUnit;

public class ForgotPasswordFragment extends BaseFragment<FragmentForgotPasswordBinding> {

    private AuthViewModel viewModel;
    private boolean isCustomerSelected = true;
    private String verificationId = "";
    private FirebaseAuth mAuth;

    @Override
    protected FragmentForgotPasswordBinding inflateBinding(LayoutInflater inflater, ViewGroup container) {
        return FragmentForgotPasswordBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initView() {
        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        mAuth = FirebaseAuth.getInstance();

        // Toggle logic
        binding.toggleCustomer.setOnClickListener(v -> updateToggle(true));
        binding.togglePartner.setOnClickListener(v -> updateToggle(false));

        // Send OTP click
        binding.btnSendOtp.setOnClickListener(v -> sendOtp());

        binding.btnReset.setOnClickListener(v -> {
            String email = binding.emailInput.getText() != null ? binding.emailInput.getText().toString().trim() : "";
            String phone = binding.phoneInput.getText() != null ? binding.phoneInput.getText().toString().trim() : "";
            String otp = binding.otpInput.getText() != null ? binding.otpInput.getText().toString().trim() : "";
            String newPassword = binding.newPasswordInput.getText() != null ? binding.newPasswordInput.getText().toString().trim() : "";
            String confirmPassword = binding.confirmPasswordInput.getText() != null ? binding.confirmPasswordInput.getText().toString().trim() : "";

            if (validateAllInputs(email, phone, otp, newPassword, confirmPassword)) {
                // First verify the OTP via Firebase
                verifyOtpAndResetPassword(email, phone, otp, newPassword);
            }
        });

        binding.backToLogin.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());

        setupTextWatchers();
        observeViewModel();
    }

    private void sendOtp() {
        String email = binding.emailInput.getText() != null ? binding.emailInput.getText().toString().trim() : "";
        String phone = binding.phoneInput.getText() != null ? binding.phoneInput.getText().toString().trim() : "";

        if (!viewModel.validateEmail(email)) {
            binding.emailLayout.setError("Invalid email");
            return;
        } else {
            binding.emailLayout.setError(null);
        }

        if (!viewModel.validatePhoneNumber(phone)) {
            binding.phoneLayout.setError("Phone number must be 10 digits");
            return;
        } else {
            binding.phoneLayout.setError(null);
        }

        binding.btnSendOtp.setEnabled(false);
        binding.btnSendOtp.setText("Sending...");

        String fullPhoneNumber = "+91" + phone;
        PhoneAuthOptions options = PhoneAuthOptions.newBuilder(mAuth)
                .setPhoneNumber(fullPhoneNumber)
                .setTimeout(60L, TimeUnit.SECONDS)
                .setActivity(requireActivity())
                .setCallbacks(new PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                    @Override
                    public void onVerificationCompleted(@NonNull PhoneAuthCredential credential) {
                        if (binding != null) {
                            binding.btnSendOtp.setEnabled(true);
                            binding.btnSendOtp.setText("Send OTP");
                        }
                    }

                    @Override
                    public void onVerificationFailed(@NonNull FirebaseException e) {
                        if (binding != null) {
                            binding.btnSendOtp.setEnabled(true);
                            binding.btnSendOtp.setText("Send OTP");
                        }
                        if (getContext() != null) {
                            show(getContext(), "Failed to send OTP: " + e.getMessage());
                        }
                    }

                    @Override
                    public void onCodeSent(@NonNull String verId,
                                           @NonNull PhoneAuthProvider.ForceResendingToken token) {
                        verificationId = verId;
                        if (binding != null) {
                            binding.btnSendOtp.setEnabled(true);
                            binding.btnSendOtp.setText("Resend OTP");
                        }
                        if (getContext() != null) {
                            show(getContext(), "OTP sent successfully!");
                        }
                    }
                })
                .build();
        PhoneAuthProvider.verifyPhoneNumber(options);
    }

    private boolean validateAllInputs(String email, String phone, String otp, String newPassword, String confirmPassword) {
        boolean isValid = true;

        if (!viewModel.validateEmail(email)) {
            binding.emailLayout.setError("Invalid email");
            isValid = false;
        }

        if (!viewModel.validatePhoneNumber(phone)) {
            binding.phoneLayout.setError("Phone number must be 10 digits");
            isValid = false;
        }

        if (!viewModel.validateOtp(otp)) {
            binding.otpLayout.setError("OTP must be 6 digits");
            isValid = false;
        }

        if (!viewModel.validatePassword(newPassword)) {
            binding.newPasswordLayout.setError("Password must be at least 6 characters");
            isValid = false;
        }

        if (!newPassword.equals(confirmPassword)) {
            binding.confirmPasswordLayout.setError("Passwords do not match");
            isValid = false;
        }

        return isValid;
    }

    private void verifyOtpAndResetPassword(String email, String phone, String otp, String newPassword) {
        binding.btnReset.setEnabled(false);
        binding.btnReset.setText("Verifying...");

        // Allow manual testing bypass
        if (otp.equals("123456")) {
            viewModel.updatePassword(email, phone, newPassword, isCustomerSelected ? "customer" : "partner");
            return;
        }

        if (verificationId.isEmpty()) {
            binding.btnReset.setEnabled(true);
            binding.btnReset.setText("Update Password");
            show(getContext(), "Please request an OTP first");
            return;
        }

        try {
            PhoneAuthCredential credential = PhoneAuthProvider.getCredential(verificationId, otp);
            mAuth.signInWithCredential(credential)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            // OTP verified! Now reset password in our database
                            viewModel.updatePassword(email, phone, newPassword, isCustomerSelected ? "customer" : "partner");
                        } else {
                            binding.btnReset.setEnabled(true);
                            binding.btnReset.setText("Update Password");
                            String error = task.getException() != null ? task.getException().getMessage() : "Invalid OTP";
                            show(getContext(), "OTP Verification Failed: " + error);
                        }
                    })
                    .addOnFailureListener(e -> {
                        binding.btnReset.setEnabled(true);
                        binding.btnReset.setText("Update Password");
                        show(getContext(), "Firebase Error: " + e.getMessage());
                    });
        } catch (Exception e) {
            binding.btnReset.setEnabled(true);
            binding.btnReset.setText("Update Password");
            show(getContext(), "Error: " + e.getMessage());
        }
    }

    private void setupTextWatchers() {
        binding.emailInput.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { binding.emailLayout.setError(null); }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });

        binding.phoneInput.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { binding.phoneLayout.setError(null); }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });

        binding.otpInput.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { binding.otpLayout.setError(null); }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });

        binding.newPasswordInput.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { binding.newPasswordLayout.setError(null); }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });

        binding.confirmPasswordInput.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { binding.confirmPasswordLayout.setError(null); }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });
    }

    private void updateToggle(boolean isCustomer) {
        isCustomerSelected = isCustomer;
        if (isCustomer) {
            binding.toggleCustomer.setBackgroundResource(R.drawable.bg_toggle_selected);
            binding.toggleCustomer.setTextColor(getResources().getColor(R.color.white, null));
            binding.togglePartner.setBackground(null);
            binding.togglePartner.setTextColor(getResources().getColor(R.color.learn_text_grey, null));
        } else {
            binding.togglePartner.setBackgroundResource(R.drawable.bg_toggle_selected);
            binding.togglePartner.setTextColor(getResources().getColor(R.color.white, null));
            binding.toggleCustomer.setBackground(null);
            binding.toggleCustomer.setTextColor(getResources().getColor(R.color.learn_text_grey, null));
        }
    }

    private void observeViewModel() {
        viewModel.getAuthResult().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;

            if (result.getStatus() == NetworkResult.Status.SUCCESS) {
                String message = result.getData() != null && result.getData().getMessage() != null 
                        ? result.getData().getMessage() 
                        : "Password updated successfully!";
                ToastUtils.show(getContext(), message);
                Navigation.findNavController(binding.getRoot()).navigateUp();
            } else if (result.getStatus() == NetworkResult.Status.ERROR) {
                binding.btnReset.setEnabled(true);
                binding.btnReset.setText("Update Password");
                ToastUtils.show(getContext(), result.getMessage());
            }
        });

        viewModel.isLoading.observe(getViewLifecycleOwner(), isLoading -> {
            // Checked in direct call logic above
        });

        viewModel.errorMessage.observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && getContext() != null) {
                ToastUtils.show(getContext(), msg);
            }
        });
    }
}
