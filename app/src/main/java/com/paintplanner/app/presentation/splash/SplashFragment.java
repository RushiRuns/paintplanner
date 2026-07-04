package com.paintplanner.app.presentation.splash;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.navigation.Navigation;

import com.paintplanner.app.R;
import com.paintplanner.app.databinding.FragmentSplashBinding;
import com.paintplanner.app.utils.BaseFragment;

public class SplashFragment extends BaseFragment<FragmentSplashBinding> {

    @Override
    protected FragmentSplashBinding inflateBinding(LayoutInflater inflater, ViewGroup container) {
        return FragmentSplashBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initView() {
        // Navigate to welcome/login screen when "Get Started" is clicked
        binding.btnGetStarted.setOnClickListener(v -> {
            if (binding != null && isAdded()) {
                Navigation.findNavController(v).navigate(R.id.action_splash_to_welcome);
            }
        });
    }
}
