package com.paintplanner.app.presentation.dashboard;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.navigation.Navigation;

import com.google.firebase.FirebaseException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.PhoneAuthCredential;
import com.google.firebase.auth.PhoneAuthOptions;
import com.google.firebase.auth.PhoneAuthProvider;
import com.paintplanner.app.R;
import com.paintplanner.app.databinding.FragmentInspectionOtpBinding;
import com.paintplanner.app.utils.BaseFragment;
import com.paintplanner.app.utils.ToastUtils;

import java.util.concurrent.TimeUnit;

public class InspectionOtpFragment extends BaseFragment<FragmentInspectionOtpBinding> {

    private static final String TAG = "InspectionOtpFragment";
    private FirebaseAuth mAuth;
    private String mVerificationId;
    private PhoneAuthProvider.ForceResendingToken mResendToken;
    private String phoneNumber;
    private boolean isCompletion = false;
    private boolean isStartWork = false;

    @Override
    protected FragmentInspectionOtpBinding inflateBinding(@NonNull LayoutInflater inflater, ViewGroup container) {
        return FragmentInspectionOtpBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initView() {
        mAuth = FirebaseAuth.getInstance();
        
        if (getArguments() != null) {
            phoneNumber = getArguments().getString("phoneNumber");
            isCompletion = getArguments().getBoolean("isCompletion", false);
            isStartWork = getArguments().getBoolean("isStartWork", false);
            if (phoneNumber != null) {
                binding.tvPhoneNumber.setText(phoneNumber);
            }
        }

        if (isCompletion) {
            binding.otpHeader.setText("Job Completion\nVerify Customer");
            binding.btnVerifyOtp.setText("Verify and Complete");
        } else if (isStartWork) {
            binding.otpHeader.setText("Start Work\nVerify Customer");
            binding.btnVerifyOtp.setText("Verify and Start Work");
        }

        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());

        setupOtpInputs();

        binding.btnVerifyOtp.setOnClickListener(v -> {
            String otp = getOtpValue();
            if (otp.length() < 6) {
                ToastUtils.show(getContext(), "Please enter 6-digit code");
                return;
            }
            
            verifyCode(otp);
        });

        if (phoneNumber != null && !phoneNumber.trim().isEmpty()) {
            phoneNumber = phoneNumber.trim();
            // Ensure phone number is in E.164 format (e.g. +91XXXXXXXXXX)
            if (!phoneNumber.startsWith("+")) {
                if (phoneNumber.length() == 10) {
                    phoneNumber = "+91" + phoneNumber;
                } else if (phoneNumber.length() == 12 && phoneNumber.startsWith("91")) {
                    phoneNumber = "+" + phoneNumber;
                }
            }
            Log.d(TAG, "Starting verification for: " + phoneNumber);
            startPhoneNumberVerification(phoneNumber);
        } else {
            Log.e(TAG, "Phone number is null or empty");
            ToastUtils.show(getContext(), "Error: Phone number missing or invalid");
            // Optionally navigate back if phone is essential
            // Navigation.findNavController(binding.getRoot()).navigateUp();
        }
    }

    private void startPhoneNumberVerification(String phoneNumber) {
        if (getActivity() == null || binding == null) return;
        
        binding.btnVerifyOtp.setEnabled(false); // Disable until code is sent
        PhoneAuthOptions options =
                PhoneAuthOptions.newBuilder(mAuth)
                        .setPhoneNumber(phoneNumber)       // Phone number to verify
                        .setTimeout(60L, TimeUnit.SECONDS) // Timeout and unit
                        .setActivity(getActivity())                 // Activity (for callback binding)
                        .setCallbacks(mCallbacks)          // OnVerificationStateChangedCallbacks
                        .build();
        PhoneAuthProvider.verifyPhoneNumber(options);
    }

    private PhoneAuthProvider.OnVerificationStateChangedCallbacks mCallbacks = new PhoneAuthProvider.OnVerificationStateChangedCallbacks() {

        @Override
        public void onVerificationCompleted(@NonNull PhoneAuthCredential credential) {
            Log.d(TAG, "onVerificationCompleted:" + credential);
            if (binding != null) {
                binding.btnVerifyOtp.setEnabled(true);
            }
            String code = credential.getSmsCode();
            if (code != null) {
                setOtpValue(code);
            }
            signInWithPhoneAuthCredential(credential);
        }

        @Override
        public void onVerificationFailed(@NonNull FirebaseException e) {
            Log.w(TAG, "onVerificationFailed", e);
            if (binding != null) {
                binding.btnVerifyOtp.setEnabled(true);
            }
            if (isAdded() && getContext() != null) {
                if (e instanceof FirebaseAuthInvalidCredentialsException) {
                    ToastUtils.show(getContext(), "Invalid request: " + e.getMessage());
                } else if (e instanceof FirebaseTooManyRequestsException) {
                    ToastUtils.show(getContext(), "The SMS quota for this project has been exceeded");
                } else {
                    ToastUtils.show(getContext(), "Verification failed: " + e.getMessage());
                }
            }
        }

        @Override
        public void onCodeSent(@NonNull String verificationId,
                @NonNull PhoneAuthProvider.ForceResendingToken token) {
            Log.d(TAG, "onCodeSent:" + verificationId);
            mVerificationId = verificationId;
            mResendToken = token;
            if (binding != null) {
                binding.btnVerifyOtp.setEnabled(true);
            }
            if (isAdded()) {
                ToastUtils.show(getContext(), "OTP sent to customer successfully");
            }
        }
    };

    private void verifyCode(String code) {
        if (mVerificationId == null) {
            ToastUtils.show(getContext(), "Verification code has not been sent yet. Please wait or try again.");
            return;
        }
        PhoneAuthCredential credential = PhoneAuthProvider.getCredential(mVerificationId, code);
        signInWithPhoneAuthCredential(credential);
    }

    private void signInWithPhoneAuthCredential(PhoneAuthCredential credential) {
        if (getActivity() == null) return;
        
        mAuth.signInWithCredential(credential)
                .addOnCompleteListener(getActivity(), task -> {
                    if (task.isSuccessful()) {
                        if (binding != null) {
                            if (isCompletion) {
                                completeJob();
                            } else if (isStartWork) {
                                startWork();
                            } else {
                                // Clear old inspection data for a new inspection session
                                new androidx.lifecycle.ViewModelProvider(requireActivity())
                                        .get(SharedInspectionViewModel.class).clearData();

                                Bundle nextArgs = new Bundle();
                                if (getArguments() != null) {
                                    nextArgs.putString("customerName", getArguments().getString("customerName"));
                                    nextArgs.putString("enquiryId", getArguments().getString("enquiryId"));
                                    nextArgs.putString("phoneNumber", getArguments().getString("phoneNumber"));
                                    nextArgs.putString("preferences", getArguments().getString("preferences"));
                                }

                                String preferences = getArguments() != null ? getArguments().getString("preferences", "") : "";
                                String lowerPrefs = preferences.toLowerCase();
                                boolean isRenovation = lowerPrefs.contains("renovation") ||
                                                     lowerPrefs.contains("decoration") ||
                                                     lowerPrefs.contains("pop work") ||
                                                     lowerPrefs.contains("modular") ||
                                                     lowerPrefs.contains("civil") ||
                                                     lowerPrefs.contains("tiles") ||
                                                     lowerPrefs.contains("carpentry") ||
                                                     lowerPrefs.contains("electrical") ||
                                                     lowerPrefs.contains("kitchen") ||
                                                     lowerPrefs.contains("fabrication") ||
                                                     lowerPrefs.contains("plumbing") ||
                                                     lowerPrefs.contains("pigeon net");

                                if (isRenovation) {
                                    Navigation.findNavController(binding.getRoot()).navigate(R.id.action_inspectionOtp_to_renovationQuestionnaire, nextArgs);
                                } else {
                                    Navigation.findNavController(binding.getRoot()).navigate(R.id.action_inspectionOtp_to_uploadImages, nextArgs);
                                }
                            }
                        }
                    } else {
                        if (isAdded() && getContext() != null) {
                            if (task.getException() instanceof FirebaseAuthInvalidCredentialsException) {
                                ToastUtils.show(getContext(), "Invalid OTP");
                            } else {
                                ToastUtils.show(getContext(), "Verification failed");
                            }
                        }
                    }
                });
    }

    private void completeJob() {
        String enquiryId = getArguments() != null ? getArguments().getString("enquiryId", "") : "";
        if (enquiryId.isEmpty()) {
            ToastUtils.show(getContext(), "Error: Enquiry ID missing");
            return;
        }

        binding.btnVerifyOtp.setEnabled(false);
        binding.btnVerifyOtp.setText("Completing Job...");

        com.paintplanner.app.data.remote.ApiClient.getApiService()
            .updateEnquiryStatus(enquiryId, "Work Finished")
            .enqueue(new retrofit2.Callback<com.paintplanner.app.data.model.AuthResponse>() {
                @Override
                public void onResponse(@NonNull retrofit2.Call<com.paintplanner.app.data.model.AuthResponse> call, @NonNull retrofit2.Response<com.paintplanner.app.data.model.AuthResponse> response) {
                    if (isAdded() && binding != null) {
                        if (response.isSuccessful()) {
                            ToastUtils.show(getContext(), "Job Completed Successfully!");
                            Bundle args = new Bundle();
                            args.putString("defaultFilter", "COMPLETED");
                            Navigation.findNavController(binding.getRoot()).navigate(R.id.action_inspectionOtp_to_myJobs, args);
                        } else {
                            binding.btnVerifyOtp.setEnabled(true);
                            binding.btnVerifyOtp.setText("Verify and Complete");
                            ToastUtils.show(getContext(), "Update failed");
                        }
                    }
                }

                @Override
                public void onFailure(@NonNull retrofit2.Call<com.paintplanner.app.data.model.AuthResponse> call, @NonNull Throwable t) {
                    if (isAdded() && binding != null) {
                        binding.btnVerifyOtp.setEnabled(true);
                        binding.btnVerifyOtp.setText("Verify and Complete");
                        ToastUtils.show(getContext(), "Network error: " + t.getMessage());
                    }
                }
            });
    }

    private void startWork() {
        String enquiryId = getArguments() != null ? getArguments().getString("enquiryId", "") : "";
        if (enquiryId.isEmpty()) {
            ToastUtils.show(getContext(), "Error: Enquiry ID missing");
            return;
        }

        binding.btnVerifyOtp.setEnabled(false);
        binding.btnVerifyOtp.setText("Starting Work...");

        com.paintplanner.app.data.remote.ApiClient.getApiService()
            .updateEnquiryStatus(enquiryId, "Ongoing")
            .enqueue(new retrofit2.Callback<com.paintplanner.app.data.model.AuthResponse>() {
                @Override
                public void onResponse(@NonNull retrofit2.Call<com.paintplanner.app.data.model.AuthResponse> call, @NonNull retrofit2.Response<com.paintplanner.app.data.model.AuthResponse> response) {
                    if (isAdded() && binding != null) {
                        if (response.isSuccessful()) {
                            ToastUtils.show(getContext(), "Job Started Successfully!");
                            Bundle args = new Bundle();
                            args.putString("defaultFilter", "COMPLETED"); // Move to DONE tab as requested
                            Navigation.findNavController(binding.getRoot()).navigate(R.id.action_inspectionOtp_to_myJobs, args);
                        } else {
                            binding.btnVerifyOtp.setEnabled(true);
                            binding.btnVerifyOtp.setText("Verify and Start Work");
                            ToastUtils.show(getContext(), "Update failed");
                        }
                    }
                }

                @Override
                public void onFailure(@NonNull retrofit2.Call<com.paintplanner.app.data.model.AuthResponse> call, @NonNull Throwable t) {
                    if (isAdded() && binding != null) {
                        binding.btnVerifyOtp.setEnabled(true);
                        binding.btnVerifyOtp.setText("Verify and Start Work");
                        ToastUtils.show(getContext(), "Network error: " + t.getMessage());
                    }
                }
            });
    }

    private void setupOtpInputs() {
        // Updated to 6 inputs for Firebase OTP
        EditText[] inputs = {binding.otp1, binding.otp2, binding.otp3, binding.otp4, binding.otp5, binding.otp6};
        
        for (int i = 0; i < inputs.length; i++) {
            final int index = i;
            inputs[i].addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                    if (s.length() == 1 && index < inputs.length - 1) {
                        inputs[index + 1].requestFocus();
                    }
                }
                @Override public void afterTextChanged(Editable s) {}
            });

            inputs[i].setOnKeyListener((v, keyCode, event) -> {
                if (keyCode == android.view.KeyEvent.KEYCODE_DEL && event.getAction() == android.view.KeyEvent.ACTION_DOWN) {
                    if (inputs[index].getText().length() == 0 && index > 0) {
                        inputs[index - 1].requestFocus();
                        inputs[index - 1].setText("");
                        return true;
                    }
                }
                return false;
            });
        }
    }

    private String getOtpValue() {
        return binding.otp1.getText().toString() + 
               binding.otp2.getText().toString() + 
               binding.otp3.getText().toString() + 
               binding.otp4.getText().toString() +
               binding.otp5.getText().toString() +
               binding.otp6.getText().toString();
    }

    private void setOtpValue(String code) {
        if (code.length() >= 6) {
            binding.otp1.setText(String.valueOf(code.charAt(0)));
            binding.otp2.setText(String.valueOf(code.charAt(1)));
            binding.otp3.setText(String.valueOf(code.charAt(2)));
            binding.otp4.setText(String.valueOf(code.charAt(3)));
            binding.otp5.setText(String.valueOf(code.charAt(4)));
            binding.otp6.setText(String.valueOf(code.charAt(5)));
        }
    }
}
