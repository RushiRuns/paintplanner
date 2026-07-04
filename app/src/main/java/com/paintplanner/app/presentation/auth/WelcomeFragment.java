package com.paintplanner.app.presentation.auth;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import com.paintplanner.app.R;
import com.paintplanner.app.databinding.FragmentWelcomeBinding;
import com.paintplanner.app.utils.BaseFragment;

public class WelcomeFragment extends BaseFragment<FragmentWelcomeBinding> {

    @Override
    protected FragmentWelcomeBinding inflateBinding(LayoutInflater inflater, ViewGroup container) {
        return FragmentWelcomeBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initView() {
        // Load LoginFragment as the default in the red area
        if (getChildFragmentManager().findFragmentById(R.id.auth_container) == null) {
            getChildFragmentManager().beginTransaction()
                    .replace(R.id.auth_container, new LoginFragment())
                    .commit();
        }
    }
}
