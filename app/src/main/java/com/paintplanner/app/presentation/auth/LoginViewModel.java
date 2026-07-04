package com.paintplanner.app.presentation.auth;

import android.app.Application;

import androidx.annotation.NonNull;

import com.paintplanner.app.data.repository.UserRepository;
import com.paintplanner.app.utils.BaseViewModel;

public class LoginViewModel extends BaseViewModel {
    private final UserRepository userRepository;

    public LoginViewModel(@NonNull Application application) {
        super(application);
        userRepository = new UserRepository(application);
    }

    public void login(String email, String password) {
        setLoading(true);
        // Implement login logic using API
        // For now, simulate success
        setLoading(false);
    }
}
