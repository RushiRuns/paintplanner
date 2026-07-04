package com.paintplanner.app.presentation.auth;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;

import com.paintplanner.app.R;
import com.paintplanner.app.data.model.NetworkResult;
import com.paintplanner.app.databinding.FragmentLoginBinding;
import com.paintplanner.app.utils.BaseFragment;
import com.paintplanner.app.utils.PreferenceManager;

public class LoginFragment extends BaseFragment<FragmentLoginBinding> {

    private AuthViewModel viewModel;

    @Override
    protected FragmentLoginBinding inflateBinding(LayoutInflater inflater, ViewGroup container) {
        return FragmentLoginBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initView() {
        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        binding.btnLogin.setOnClickListener(v -> {
            String email = binding.emailInput.getText() != null ? binding.emailInput.getText().toString().trim() : "";
            String password = binding.passwordInput.getText() != null ? binding.passwordInput.getText().toString().trim() : "";

            boolean isValid = true;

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

            if (isValid) {
                PreferenceManager pm = new PreferenceManager(requireContext());
                String currentId = pm.getUserId();
                String currentName = pm.getUserName();
                String currentPhone = pm.getUserPhone();
                String currentType = pm.getUserType();
                String currentRefId = pm.getRefId();
                String currentAddress = pm.getUserAddress();
                String currentPainting = pm.getPaintingServices();
                String currentRenovation = pm.getRenovationServices();
                pm.saveManualUserData(currentId, currentName, email, currentPhone, currentType, currentRefId, currentAddress, currentPainting, currentRenovation);

                viewModel.loginWithEmail(email, password);
            }
        });

        binding.btnRegister.setOnClickListener(v -> 
            Navigation.findNavController(v).navigate(R.id.action_welcome_to_register));

        binding.btnForgotPassword.setOnClickListener(v ->
            Navigation.findNavController(v).navigate(R.id.action_welcome_to_forgotPassword));

        // Clear errors on type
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

        observeViewModel();
    }

    private void observeViewModel() {
        viewModel.getAuthResult().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;
            
            if (result.getStatus() == NetworkResult.Status.SUCCESS) {
                PreferenceManager pm = new PreferenceManager(requireContext());
                if ("partner".equalsIgnoreCase(pm.getUserType())) {
                    Navigation.findNavController(binding.getRoot()).navigate(R.id.action_welcome_to_myJobs);
                } else {
                    Navigation.findNavController(binding.getRoot()).navigate(R.id.action_welcome_to_dashboard);
                }
            } else if (result.getStatus() == NetworkResult.Status.ERROR) {
                String msg = result.getMessage() != null ? result.getMessage() : "Authentication failed";
                if (msg.toLowerCase().contains("email")) {
                    binding.emailLayout.setError(msg);
                } else if (msg.toLowerCase().contains("password") || msg.toLowerCase().contains("credentials")) {
                    binding.passwordLayout.setError(msg);
                } else {
                    binding.emailLayout.setError(msg);
                }
            }
        });

        viewModel.isLoading.observe(getViewLifecycleOwner(), isLoading -> {
            binding.btnLogin.setEnabled(!isLoading);
            binding.btnLogin.setText(isLoading ? "LOGGING IN..." : "SIGN IN");
        });
    }
}
