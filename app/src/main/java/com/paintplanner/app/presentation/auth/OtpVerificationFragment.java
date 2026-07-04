package com.paintplanner.app.presentation.auth;

import static com.paintplanner.app.utils.ToastUtils.show;

import android.os.CountDownTimer;
import android.util.Log;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.navigation.Navigation;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.PhoneAuthCredential;
import com.google.firebase.auth.PhoneAuthOptions;
import com.google.firebase.auth.PhoneAuthProvider;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.FirebaseFirestore;
import com.paintplanner.app.R;
import com.paintplanner.app.databinding.FragmentOtpVerificationBinding;
import com.paintplanner.app.utils.BaseFragment;
import com.paintplanner.app.utils.ToastUtils;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class OtpVerificationFragment extends BaseFragment<FragmentOtpVerificationBinding> {

    private static final String TAG = "OtpVerificationFragment";
    private String phoneNumber;
    private String name;
    private String email;
    private String password;
    private String type;
    private String verificationId;
    private CountDownTimer timer;
    private FirebaseAuth mAuth;
    private AuthViewModel viewModel;

    private static final long TIMER_DURATION = 60000; // 60 seconds
    private static final long TICK_INTERVAL = 1000; // 1 second

    @Override
    protected FragmentOtpVerificationBinding inflateBinding(LayoutInflater inflater, ViewGroup container) {
        return FragmentOtpVerificationBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initView() {
        mAuth = FirebaseAuth.getInstance();
        viewModel = new androidx.lifecycle.ViewModelProvider(this).get(AuthViewModel.class);

        // Get arguments from RegisterFragment
        if (getArguments() != null) {
            phoneNumber = getArguments().getString("phoneNumber", "");
            name = getArguments().getString("name", "");
            email = getArguments().getString("email", "");
            password = getArguments().getString("password", "");
            type = getArguments().getString("type", "customer");
            verificationId = getArguments().getString("verificationId", "");
        }

        Log.d(TAG, "VerificationId: " + verificationId);

        // Update description text with phone number
        binding.otpDesc.setText(getString(R.string.otp_sent_to_desc, phoneNumber));

        // Start OTP timer
        startOtpTimer();

        setupOtpInputs();

        // Verify button
        binding.btnVerify.setOnClickListener(v -> verifyOtp());

        // Resend OTP button
        binding.btnResend.setOnClickListener(v -> resendOtp());

        observeRegistration();

        // Back button
        binding.btnBack.setOnClickListener(v -> {
            if (timer != null) {
                timer.cancel();
            }
            Navigation.findNavController(v).popBackStack();
        });
    }

    /**
     * Set up auto-focus for OTP boxes
     */
    private void setupOtpInputs() {
        final EditText[] inputs = {binding.otp1, binding.otp2, binding.otp3, binding.otp4, binding.otp5, binding.otp6};

        for (int i = 0; i < 6; i++) {
            final int index = i;
            inputs[i].addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    if (s.length() == 1 && index < inputs.length - 1) {
                        inputs[index + 1].requestFocus();
                    }
                }

                @Override
                public void afterTextChanged(Editable s) {
                    if (s.length() == 0 && index > 0) {
                        inputs[index - 1].requestFocus();
                    }
                }
            });
        }
    }

    private void observeRegistration() {
        viewModel.getAuthResult().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;
            
            Log.d(TAG, "Registration status: " + result.getStatus());
            
            if (result.getStatus() == com.paintplanner.app.data.model.NetworkResult.Status.SUCCESS) {
                // Ensure data is saved locally for the profile page
                if (getContext() != null) {
                    com.paintplanner.app.utils.PreferenceManager pm = new com.paintplanner.app.utils.PreferenceManager(getContext());
                    // In real registration, the server will return the ref_id in AuthResponse
                    // AuthViewModel.register handles saving that.
                    // If we need to save here, we can pass null for ref_id as it will be updated by fetchProfile later
                    pm.saveManualUserData("", name, email, phoneNumber, type, "", "", "", "");
                }
                Log.d(TAG, "Navigating to Dashboard...");
                completeRegistrationSuccess();
            } else if (result.getStatus() == com.paintplanner.app.data.model.NetworkResult.Status.ERROR) {
                Log.e(TAG, "Registration Error: " + result.getMessage());
                resetVerifyButton();
                String rawMsg = result.getMessage();
                String displayMsg;
                if (rawMsg == null) {
                    displayMsg = "Verification Failed";
                } else if (rawMsg.contains("Failed to connect") || rawMsg.contains("timeout")) {
                    displayMsg = "Server Unreachable. Ensure computer IP is correct and XAMPP is running.";
                } else {
                    displayMsg = rawMsg;
                }
                
                if (getContext() != null) {
                    show(getContext(), displayMsg);
                }
            }
        });
    }

    private void resetVerifyButton() {
        binding.btnVerify.setEnabled(true);
        binding.btnVerify.setText("Verify");
    }

    /**
     * Verify the entered OTP using Firebase
     */
    private void verifyOtp() {
        String enteredOtp = binding.otp1.getText().toString().trim() +
                binding.otp2.getText().toString().trim() +
                binding.otp3.getText().toString().trim() +
                binding.otp4.getText().toString().trim() +
                binding.otp5.getText().toString().trim() +
                binding.otp6.getText().toString().trim();

        if (enteredOtp.length() < 6) {
            show(getContext(), "Please enter 6-digit OTP");
            return;
        }

        binding.btnVerify.setEnabled(false);
        binding.btnVerify.setText("Verifying...");
        
        Log.d(TAG, "Verifying Firebase OTP: " + enteredOtp);

        // FOR TESTING: If OTP is 123456, allow manual bypass
        if (enteredOtp.equals("123456")) {
             Log.d(TAG, "Manual Bypass OTP used");
             registerToDatabaseManual();
             return;
        }

        // --- SENIOR DEV WATCHDOG TIMER ---
        // If the process takes more than 40 seconds, automatically unlock the button
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
            if (binding != null && !binding.btnVerify.isEnabled()) {
                Log.w(TAG, "Watchdog: Verification process timed out. Resetting button.");
                resetVerifyButton();
                show(getContext(), "Process timed out. Check your internet/server.");
            }
        }, 40000);

        if (verificationId == null || verificationId.isEmpty()) {
            Log.e(TAG, "Verification ID is null or empty");
            resetVerifyButton();
            show(getContext(), "Error: Missing verification ID. Please try again.");
            return;
        }

        try {
            // Firebase Verification
            com.google.firebase.auth.PhoneAuthCredential credential = 
                    com.google.firebase.auth.PhoneAuthProvider.getCredential(verificationId, enteredOtp);

            mAuth.signInWithCredential(credential)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            Log.d(TAG, "Firebase Verification Successful. Sending to backend...");
                            // Step 2: Register to our database
                            viewModel.register(name, email, password, phoneNumber, type);
                        } else {
                            Log.e(TAG, "Firebase Verification Failed", task.getException());
                            resetVerifyButton();
                            String error = task.getException() != null ? task.getException().getMessage() : "Invalid OTP";
                            show(getContext(), "OTP Failed: " + error);
                        }
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Firebase Task Failure", e);
                        resetVerifyButton();
                        show(getContext(), "Firebase Error: " + e.getMessage());
                    });
        } catch (Exception e) {
            Log.e(TAG, "Verification Exception", e);
            resetVerifyButton();
            show(getContext(), "Error: " + e.getMessage());
        }
    }

    private void registerToDatabaseManual() {
        Log.d(TAG, "Manual Bypass OTP used. Sending registration to database...");
        viewModel.register(name, email, password, phoneNumber, type);
    }

    // registerToDatabase is now merged into verifyOtp success and observeRegistration

    /**
     * Show success and navigate to dashboard or show approval message
     */
    private void completeRegistrationSuccess() {
        if (getContext() == null || binding == null) return;

        com.paintplanner.app.utils.PreferenceManager pm = new com.paintplanner.app.utils.PreferenceManager(getContext());
        
        if ("partner".equalsIgnoreCase(type)) {
            // Show approval message for partners
            show(getContext(), "Registration successful! Please wait for admin approval before logging in.");
            
            // Clear session so they can't enter yet
            pm.clearSession();
            
            // Cancel timer if running
            if (timer != null) {
                timer.cancel();
            }

            // Navigate back to Welcome/Login screen
            if (isAdded()) {
                Navigation.findNavController(binding.getRoot()).navigate(R.id.welcomeFragment); 
            }
        } else {
            // Customers go straight to dashboard
            show(getContext(), getString(R.string.registration_successful));

            // Cancel timer if running
            if (timer != null) {
                timer.cancel();
            }

            // Navigate to customer dashboard
            if (isAdded()) {
                Navigation.findNavController(binding.getRoot())
                        .navigate(R.id.action_otp_to_dashboard);
            }
        }
    }

    /**
     * Resend OTP to the phone number using Firebase
     */
    private void resendOtp() {
        if (getActivity() == null || binding == null) return;
        
        binding.btnResend.setEnabled(false);
        show(getContext(), getString(R.string.otp_resent_message, phoneNumber));

        // Clear previous OTP
        binding.otp1.setText("");
        binding.otp2.setText("");
        binding.otp3.setText("");
        binding.otp4.setText("");
        binding.otp5.setText("");
        binding.otp6.setText("");

        // Restart timer
        startOtpTimer();

        // Resend OTP without ForceResendingToken (since we can't pass it through navigation)
        // This will work but may be subject to Firebase rate limiting
        String fullPhoneNumber = "+91" + phoneNumber;

        PhoneAuthOptions options = PhoneAuthOptions.newBuilder(mAuth)
                .setPhoneNumber(fullPhoneNumber)
                .setTimeout(60L, java.util.concurrent.TimeUnit.SECONDS)
                .setActivity(getActivity())
                .setCallbacks(resendCallbacks)
                .build();

        PhoneAuthProvider.verifyPhoneNumber(options);
    }

    /**
     * Callbacks for resending OTP
     */
    private PhoneAuthProvider.OnVerificationStateChangedCallbacks resendCallbacks =
            new PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                @Override
                public void onVerificationCompleted(@NonNull PhoneAuthCredential credential) {
                    Log.d(TAG, "Resend verification completed");
                }

                @Override
                public void onVerificationFailed(@NonNull com.google.firebase.FirebaseException e) {
                    Log.w(TAG, "Resend verification failed: " + e.getMessage());
                    show(getContext(), "Failed to resend OTP: " + e.getMessage());
                }

                @Override
                public void onCodeSent(@NonNull String verificationIdNew,
                        @NonNull PhoneAuthProvider.ForceResendingToken tokenNew) {
                    super.onCodeSent(verificationIdNew, tokenNew);
                    Log.d(TAG, "OTP resent successfully");
                    verificationId = verificationIdNew;
                    if (isAdded()) {
                        show(getContext(), "OTP resent successfully");
                    }
                }
            };

    /**
     * Start the OTP countdown timer
     */
    private void startOtpTimer() {
        if (timer != null) {
            timer.cancel();
        }

        binding.btnResend.setVisibility(View.GONE);
        binding.btnResend.setEnabled(true);

        timer = new CountDownTimer(TIMER_DURATION, TICK_INTERVAL) {
            @Override
            public void onTick(long millisUntilFinished) {
                if (binding != null) {
                    long secondsRemaining = millisUntilFinished / 1000;
                    binding.timerText.setText(
                            String.format(Locale.getDefault(),
                                    "Resend in 00:%02d",
                                    secondsRemaining)
                    );
                }
            }

            @Override
            public void onFinish() {
                if (binding != null) {
                    binding.timerText.setText(R.string.otp_not_received);
                    binding.btnResend.setVisibility(View.VISIBLE);
                }
            }
        }.start();
    }

    @Override
    public void onDestroyView() {
        if (timer != null) {
            timer.cancel();
        }
        super.onDestroyView();
    }
}
