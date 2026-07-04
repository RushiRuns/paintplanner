package com.paintplanner.app.presentation.auth;

import android.os.Bundle;
import android.util.Log;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import static com.paintplanner.app.utils.ToastUtils.show;

import androidx.annotation.NonNull;
import androidx.navigation.Navigation;

import com.google.firebase.FirebaseException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.PhoneAuthOptions;
import com.google.firebase.auth.PhoneAuthProvider;
import com.paintplanner.app.R;
import com.paintplanner.app.databinding.FragmentRegisterBinding;
import com.paintplanner.app.utils.BaseFragment;

import java.util.concurrent.TimeUnit;

public class RegisterFragment extends BaseFragment<FragmentRegisterBinding> {

    private boolean isCustomerSelected = true;

    @Override
    protected FragmentRegisterBinding inflateBinding(LayoutInflater inflater, ViewGroup container) {
        return FragmentRegisterBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initView() {
        AuthViewModel viewModel = new androidx.lifecycle.ViewModelProvider(this).get(AuthViewModel.class);

        // Toggle logic
        binding.toggleCustomer.setOnClickListener(v -> updateToggle(true));
        binding.togglePartner.setOnClickListener(v -> updateToggle(false));

        // Terms click
        setupTermsClick();

        // Navigate to login
        binding.loginLink.setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.action_register_to_login));

        // Register button click listener
        binding.registerButton.setOnClickListener(v -> {
            String name = binding.nameInput.getText() != null ? binding.nameInput.getText().toString().trim() : "";
            String email = binding.emailInput.getText() != null ? binding.emailInput.getText().toString().trim() : "";
            String password = binding.passwordInput.getText() != null ? binding.passwordInput.getText().toString().trim() : "";
            String phone = binding.phoneInput.getText() != null ? binding.phoneInput.getText().toString().trim() : "";

            boolean isValid = true;

            if (!viewModel.validateName(name)) {
                binding.nameLayout.setError(viewModel.errorMessage.getValue());
                isValid = false;
            } else {
                binding.nameLayout.setError(null);
            }

            if (!viewModel.validateEmail(email)) {
                binding.emailLayout.setError(viewModel.errorMessage.getValue());
                isValid = false;
            } else {
                binding.emailLayout.setError(null);
            }

            if (!viewModel.validatePassword(password)) {
                binding.passwordLayout.setError(viewModel.errorMessage.getValue());
                isValid = false;
            } else {
                binding.passwordLayout.setError(null);
            }

            if (!viewModel.validatePhoneNumber(phone)) {
                binding.phoneLayout.setError(viewModel.errorMessage.getValue());
                isValid = false;
            } else {
                binding.phoneLayout.setError(null);
            }

            if (!binding.termsCheckbox.isChecked()) {
                show(getContext(), getString(R.string.error_terms_required));
                isValid = false;
            }

            if (isValid) {
                sendOtp();
            }
        });

        // Clear errors on type
        binding.nameInput.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { binding.nameLayout.setError(null); }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });

        binding.emailInput.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { binding.emailLayout.setError(null); }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });

        binding.passwordInput.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { binding.passwordLayout.setError(null); }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });

        binding.phoneInput.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { binding.phoneLayout.setError(null); }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });
    }

    private void setupTermsClick() {
        String fullText = "I agree to the Terms & Conditions";
        android.text.SpannableString spannableString = new android.text.SpannableString(fullText);

        android.text.style.ClickableSpan clickableSpan = new android.text.style.ClickableSpan() {
            @Override
            public void onClick(@NonNull android.view.View widget) {
                TermsBottomSheetFragment.newInstance(!isCustomerSelected)
                        .show(getParentFragmentManager(), "TermsBottomSheet");
            }

            @Override
            public void updateDrawState(@NonNull android.text.TextPaint ds) {
                super.updateDrawState(ds);
                ds.setUnderlineText(true);
                ds.setColor(getResources().getColor(R.color.primary, null));
                ds.setFakeBoldText(true);
            }
        };

        int startIndex = fullText.indexOf("Terms & Conditions");
        int endIndex = startIndex + "Terms & Conditions".length();

        spannableString.setSpan(clickableSpan, startIndex, endIndex, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        binding.tvTermsLabel.setText(spannableString);
        binding.tvTermsLabel.setMovementMethod(android.text.method.LinkMovementMethod.getInstance());
    }

    private void updateToggle(boolean isCustomer) {
        isCustomerSelected = isCustomer;
        // Animation
        android.transition.TransitionManager.beginDelayedTransition(binding.toggleContainer);
        
        if (isCustomer) {
            binding.toggleCustomer.setBackgroundResource(R.drawable.bg_toggle_selected);
            binding.toggleCustomer.setTextColor(getResources().getColor(R.color.white, null));
            binding.togglePartner.setBackground(null);
            binding.togglePartner.setTextColor(getResources().getColor(R.color.learn_text_grey, null));
            
            binding.registerHeader.setText("Create Your Account");
            binding.registerSub.setText("We're here to help you reach the peaks\nof learning. Are you ready?");
            binding.registerButton.setText("Get Started");
        } else {
            binding.togglePartner.setBackgroundResource(R.drawable.bg_toggle_selected);
            binding.togglePartner.setTextColor(getResources().getColor(R.color.white, null));
            binding.toggleCustomer.setBackground(null);
            binding.toggleCustomer.setTextColor(getResources().getColor(R.color.learn_text_grey, null));
            
            binding.registerHeader.setText("Partner Registration");
            binding.registerSub.setText("Join our network of professional painters\nand grow your business today!");
            binding.registerButton.setText("Become a Partner");
        }
    }

    private void sendOtp() {
        String phone = binding.phoneInput.getText() != null ? binding.phoneInput.getText().toString().trim() : "";
        String fullPhoneNumber = "+91" + phone;

        binding.registerButton.setEnabled(false);
        String originalButtonText = binding.registerButton.getText().toString();
        binding.registerButton.setText("Sending OTP...");

        PhoneAuthOptions options = PhoneAuthOptions.newBuilder(FirebaseAuth.getInstance())
                .setPhoneNumber(fullPhoneNumber)
                .setTimeout(60L, TimeUnit.SECONDS)
                .setActivity(requireActivity())
                .setCallbacks(new PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                    @Override
                    public void onVerificationCompleted(@NonNull com.google.firebase.auth.PhoneAuthCredential credential) {
                        if (binding != null) {
                            binding.registerButton.setEnabled(true);
                            binding.registerButton.setText(originalButtonText);
                        }
                    }

                    @Override
                    public void onVerificationFailed(@NonNull FirebaseException e) {
                        if (binding != null) {
                            binding.registerButton.setEnabled(true);
                            binding.registerButton.setText(originalButtonText);
                        }
                        if (getContext() != null) {
                            show(getContext(), "Verification Failed: " + e.getMessage());
                        }
                    }

                    @Override
                    public void onCodeSent(@NonNull String verificationId,
                                           @NonNull PhoneAuthProvider.ForceResendingToken token) {
                        if (binding == null) return;
                        
                        binding.registerButton.setEnabled(true);
                        binding.registerButton.setText(originalButtonText);

                        String nameVal = binding.nameInput.getText() != null ? binding.nameInput.getText().toString().trim() : "";
                        String emailVal = binding.emailInput.getText() != null ? binding.emailInput.getText().toString().trim() : "";
                        String passwordVal = binding.passwordInput.getText() != null ? binding.passwordInput.getText().toString().trim() : "";
                        String phoneVal = binding.phoneInput.getText() != null ? binding.phoneInput.getText().toString().trim() : "";

                        Bundle args = new Bundle();
                        args.putString("phoneNumber", phoneVal);
                        args.putString("name", nameVal);
                        args.putString("email", emailVal);
                        args.putString("password", passwordVal);
                        args.putString("type", isCustomerSelected ? "customer" : "partner");
                        args.putString("verificationId", verificationId);

                        if (isAdded()) {
                            Navigation.findNavController(binding.getRoot())
                                    .navigate(R.id.action_register_to_otpVerification, args);
                        }
                    }
                })
                .build();
        PhoneAuthProvider.verifyPhoneNumber(options);
    }
}
