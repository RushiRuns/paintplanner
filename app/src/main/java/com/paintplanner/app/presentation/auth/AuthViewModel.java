package com.paintplanner.app.presentation.auth;

import android.app.Application;
import android.util.Patterns;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.paintplanner.app.data.model.AuthResponse;
import com.paintplanner.app.data.model.NetworkResult;
import com.paintplanner.app.data.remote.ApiClient;
import com.paintplanner.app.utils.BaseViewModel;
import com.paintplanner.app.utils.PreferenceManager;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AuthViewModel extends BaseViewModel {
    // Enabled real database logic
    private static final boolean SKIP_AUTH_CHECK = false;

    private final PreferenceManager preferenceManager;
    private final MutableLiveData<NetworkResult<AuthResponse>> authResult = new MutableLiveData<>();
    private final MutableLiveData<NetworkResult<AuthResponse>> profileFetchResult = new MutableLiveData<>();
    private final MutableLiveData<NetworkResult<String>> otpResult = new MutableLiveData<>();
    private final MutableLiveData<Boolean> otpSentSuccess = new MutableLiveData<>();

    public AuthViewModel(@NonNull Application application) {
        super(application);
        preferenceManager = new PreferenceManager(application);
    }

    public LiveData<NetworkResult<AuthResponse>> getAuthResult() {
        return authResult;
    }

    public LiveData<NetworkResult<AuthResponse>> getProfileFetchResult() {
        return profileFetchResult;
    }

    public LiveData<NetworkResult<String>> getOtpResult() {
        return otpResult;
    }

    public LiveData<Boolean> getOtpSentSuccess() {
        return otpSentSuccess;
    }

    /**
     * Validate name field
     */
    public boolean validateName(String name) {
        if (SKIP_AUTH_CHECK) return true;
        if (name.isEmpty()) {
            setError("Name is required");
            return false;
        }
        if (name.length() < 3) {
            setError("Name must be at least 3 characters");
            return false;
        }
        if (!name.matches("^[a-zA-Z\\s]*$")) {
            setError("Name can only contain letters and spaces");
            return false;
        }
        return true;
    }

    /**
     * Validate email format
     */
    public boolean validateEmail(String email) {
        if (SKIP_AUTH_CHECK) return true;
        if (email.isEmpty()) {
            setError("Email is required");
            return false;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            setError("Invalid email format");
            return false;
        }
        return true;
    }

    /**
     * Validate phone number
     */
    public boolean validatePhoneNumber(String phone) {
        if (SKIP_AUTH_CHECK) return true;
        if (phone.isEmpty()) {
            setError("Phone number is required");
            return false;
        }
        if (phone.length() != 10) {
            setError("Phone number must be 10 digits");
            return false;
        }
        if (!phone.matches("^[0-9]{10}$")) {
            setError("Phone number can only contain digits");
            return false;
        }
        return true;
    }

    /**
     * Validate OTP
     */
    public boolean validateOtp(String otp) {
        if (otp.isEmpty()) {
            setError("OTP is required");
            return false;
        }
        if (otp.length() != 6) {
            setError("OTP must be 6 digits");
            return false;
        }
        if (!otp.matches("^[0-9]{6}$")) {
            setError("OTP can only contain digits");
            return false;
        }
        return true;
    }

    /**
     * Validate password
     */
    public boolean validatePassword(String password) {
        if (SKIP_AUTH_CHECK) return true;
        if (password.isEmpty()) {
            setError("Password is required");
            return false;
        }
        if (password.length() < 6) {
            setError("Password must be at least 6 characters");
            return false;
        }
        return true;
    }

    /**
     * Send OTP to phone number
     */
    public void sendOtpToPhone(String phoneNumber) {
        if (SKIP_AUTH_CHECK) {
            otpSentSuccess.postValue(true);
            return;
        }

        setLoading(true);
        Map<String, String> params = new HashMap<>();
        params.put("phoneNumber", phoneNumber);

        ApiClient.getApiService().sendOtp(params).enqueue(new Callback<AuthResponse>() {
            @Override
            public void onResponse(@NonNull Call<AuthResponse> call, @NonNull Response<AuthResponse> response) {
                setLoading(false);
                if (response.isSuccessful() && response.body() != null) {
                    if (response.body().isSuccess()) {
                        otpSentSuccess.postValue(true);
                    } else {
                        setError(response.body().getMessage());
                        otpSentSuccess.postValue(false);
                    }
                } else {
                    setError("Failed to send OTP");
                    otpSentSuccess.postValue(false);
                }
            }

            @Override
            public void onFailure(@NonNull Call<AuthResponse> call, @NonNull Throwable t) {
                setLoading(false);
                setError(t.getMessage());
                otpSentSuccess.postValue(false);
            }
        });
    }

    /**
     * Verify OTP
     */
    public void verifyOtp(String phoneNumber, String otp) {
        if (SKIP_AUTH_CHECK) {
            otpResult.postValue(NetworkResult.success("OTP verified (Skipped)"));
            return;
        }

        setLoading(true);
        Map<String, String> params = new HashMap<>();
        params.put("phoneNumber", phoneNumber);
        params.put("otp", otp);

        ApiClient.getApiService().verifyOtp(params).enqueue(new Callback<AuthResponse>() {
            @Override
            public void onResponse(@NonNull Call<AuthResponse> call, @NonNull Response<AuthResponse> response) {
                setLoading(false);
                if (response.isSuccessful() && response.body() != null) {
                    AuthResponse authResponse = response.body();
                    if (authResponse.isSuccess()) {
                        otpResult.postValue(NetworkResult.success("OTP verified"));
                    } else {
                        setError(authResponse.getMessage());
                        otpResult.postValue(NetworkResult.error(authResponse.getMessage()));
                    }
                } else {
                    setError("OTP verification failed");
                    otpResult.postValue(NetworkResult.error("OTP verification failed"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<AuthResponse> call, @NonNull Throwable t) {
                setLoading(false);
                setError(t.getMessage());
                otpResult.postValue(NetworkResult.error(t.getMessage()));
            }
        });
    }

    /**
     * Register with phone and OTP
     */
    public void registerWithPhone(String name, String email, String phoneNumber, String otp) {
        if (SKIP_AUTH_CHECK) {
            authResult.postValue(NetworkResult.success(null));
            return;
        }

        setLoading(true);
        Map<String, String> fields = new HashMap<>();
        fields.put("name", name);
        fields.put("email", email);
        fields.put("phoneNumber", phoneNumber);
        fields.put("otp", otp);

        ApiClient.getApiService().registerWithPhone(fields).enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<AuthResponse> call, @NonNull Response<AuthResponse> response) {
                setLoading(false);
                if (response.isSuccessful() && response.body() != null) {
                    AuthResponse authResponse = response.body();
                    if (authResponse.isSuccess()) {
                        // Registration success. Note: PHP may not return full user object yet.
                        if (authResponse.getUser() != null) {
                            AuthResponse.UserData user = authResponse.getUser();
                            preferenceManager.saveUserSession(
                                    user.getId(),
                                    user.getEmail(),
                                    authResponse.getToken(),
                                    user.getName(),
                                    user.getPhone(),
                                    user.getType(),
                                    user.getRefId(),
                                    user.getAddress() != null ? user.getAddress() : "",
                                    user.getPainting() != null ? user.getPainting() : "",
                                    user.getRenovation() != null ? user.getRenovation() : ""
                            );
                        } else {
                            preferenceManager.setLoggedIn(true);
                        }
                        authResult.postValue(NetworkResult.success(authResponse));
                    } else {
                        String msg = authResponse.getMessage() != null ? authResponse.getMessage() : "Registration failed";
                        setError(msg);
                        authResult.postValue(NetworkResult.error(msg));
                    }
                } else {
                    String errorMsg = "Server Error: Malformed response or PHP crash. Check Logcat.";
                    setError(errorMsg);
                    authResult.postValue(NetworkResult.error(errorMsg));
                }
            }

            @Override
            public void onFailure(@NonNull Call<AuthResponse> call, @NonNull Throwable t) {
                setLoading(false);
                String originalMsg = t.getMessage();
                String errorMsg;
                if (originalMsg != null && originalMsg.contains("BEGIN_OBJECT")) {
                    errorMsg = "Server Error: Script crashed or outputted HTML. Verify 'dbcon.php' and database connection.";
                } else if (originalMsg != null && originalMsg.contains("Connection refused")) {
                    errorMsg = "Connection Error: Cannot reach the server at tsm.ecssofttech.com. Please check your internet.";
                } else {
                    errorMsg = "Login error: " + (originalMsg != null ? originalMsg : "Unknown error");
                }
                setError(errorMsg);
                authResult.postValue(NetworkResult.error(errorMsg));
            }
        });
    }

    /**
     * Login with email and password
     */
    public void loginWithEmail(String email, String password) {
        if (SKIP_AUTH_CHECK) {
            // Development Bypass: Auto-login as Partner
            preferenceManager.saveManualUserData(
                    "1", // Mock ID
                    "Dev Partner", 
                    email.isEmpty() ? "partner@dev.com" : email, 
                    "9999999999", 
                    "partner", 
                    "DEV-001", 
                    "Dev Studio, Pune",
                    "Interior Painting", // Mock Painting
                    "POP Work"           // Mock Renovation
            );
            authResult.postValue(NetworkResult.success(null));
            return;
        }
        setLoading(true);
        Map<String, String> fields = new HashMap<>();
        fields.put("email", email);
        fields.put("password", password);

        ApiClient.getApiService().login(fields).enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<AuthResponse> call, @NonNull Response<AuthResponse> response) {
                setLoading(false);
                if (response.isSuccessful() && response.body() != null) {
                    AuthResponse authResponse = response.body();
                    if (authResponse.isSuccess()) {
                        // Login success.
                        if (authResponse.getUser() != null) {
                            AuthResponse.UserData user = authResponse.getUser();
                            
                            // BLOCK LOGIN IF PARTNER NOT ACCEPTED
                            if ("partner".equalsIgnoreCase(user.getType())) {
                                String status = user.getStatus();
                                if (!"Accepted".equalsIgnoreCase(status) && !"Approved".equalsIgnoreCase(status)) {
                                    String msg = "Your account is pending approval. Please wait for admin to accept your registration.";
                                    setError(msg);
                                    authResult.postValue(NetworkResult.error(msg));
                                    return;
                                }
                            }

                            preferenceManager.saveUserSession(
                                    user.getId(),
                                    user.getEmail(),
                                    authResponse.getToken(),
                                    user.getName(),
                                    user.getPhone(),
                                    user.getType(),
                                    user.getRefId(),
                                    user.getAddress() != null ? user.getAddress() : "",
                                    user.getPainting() != null ? user.getPainting() : "",
                                    user.getRenovation() != null ? user.getRenovation() : ""
                            );
                        } else {
                            preferenceManager.setLoggedIn(true);
                        }
                        authResult.postValue(NetworkResult.success(authResponse));
                    } else {
                        String msg = authResponse.getMessage() != null ? authResponse.getMessage() : "Login failed";
                        setError(msg);
                        authResult.postValue(NetworkResult.error(msg));
                    }
                } else {
                    String errorMsg = "Server Error: Malformed response or PHP crash. Check Logcat.";
                    setError(errorMsg);
                    authResult.postValue(NetworkResult.error(errorMsg));
                }
            }

            @Override
            public void onFailure(@NonNull Call<AuthResponse> call, @NonNull Throwable t) {
                setLoading(false);
                String originalMsg = t.getMessage();
                String errorMsg;
                if (originalMsg != null && originalMsg.contains("BEGIN_OBJECT")) {
                    errorMsg = "Server Error: Script crashed or outputted HTML. Verify 'dbcon.php' and database connection.";
                } else if (originalMsg != null && originalMsg.contains("Connection refused")) {
                    errorMsg = "Connection Error: Cannot reach the server at tsm.ecssofttech.com. Please check your internet.";
                } else {
                    errorMsg = "Login error: " + (originalMsg != null ? originalMsg : "Unknown error");
                }
                setError(errorMsg);
                authResult.postValue(NetworkResult.error(errorMsg));
            }
        });
    }

    /**
     * Register with email and password
     */
    public void register(String name, String email, String password, String phone, String type) {
        if (SKIP_AUTH_CHECK) {
            authResult.postValue(NetworkResult.success(null));
            return;
        }
        setLoading(true);
        Map<String, String> fields = new HashMap<>();
        fields.put("name", name);
        fields.put("email", email);
        fields.put("password", password);
        fields.put("phone", phone);
        fields.put("type", type);

        ApiClient.getApiService().register(fields).enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<AuthResponse> call, @NonNull Response<AuthResponse> response) {
                setLoading(false);
                if (response.isSuccessful() && response.body() != null) {
                    AuthResponse authResponse = response.body();
                    if (authResponse.isSuccess()) {
                        // Registration success.
                        if (authResponse.getUser() != null) {
                            AuthResponse.UserData user = authResponse.getUser();

                            // IF PARTNER, DON'T AUTO-SAVE SESSION (Fragment will handle message and navigation)
                            if (!"partner".equalsIgnoreCase(user.getType())) {
                                preferenceManager.saveUserSession(
                                        user.getId(),
                                        user.getEmail(),
                                        authResponse.getToken(),
                                        user.getName(),
                                        user.getPhone(),
                                        user.getType(),
                                        user.getRefId(),
                                        user.getAddress() != null ? user.getAddress() : "",
                                        user.getPainting() != null ? user.getPainting() : "",
                                        user.getRenovation() != null ? user.getRenovation() : ""
                                );
                            }
                        } else {
                            preferenceManager.setLoggedIn(true);
                        }
                        authResult.postValue(NetworkResult.success(authResponse));
                    } else {
                        String msg = authResponse.getMessage() != null ? authResponse.getMessage() : "Registration failed";
                        setError(msg);
                        authResult.postValue(NetworkResult.error(msg));
                    }
                } else {
                    String errorMsg = "Server Error: Malformed response or PHP crash. Check Logcat.";
                    setError(errorMsg);
                    authResult.postValue(NetworkResult.error(errorMsg));
                }
            }

            @Override
            public void onFailure(@NonNull Call<AuthResponse> call, @NonNull Throwable t) {
                setLoading(false);
                String originalMsg = t.getMessage();
                String errorMsg;
                if (originalMsg != null && originalMsg.contains("BEGIN_OBJECT")) {
                    errorMsg = "Server Error: Script crashed or outputted HTML. Verify 'dbcon.php' and database connection.";
                } else if (originalMsg != null && originalMsg.contains("Connection refused")) {
                    errorMsg = "Connection Error: Cannot reach the server at tsm.ecssofttech.com. Please check your internet.";
                } else {
                    errorMsg = "Login error: " + (originalMsg != null ? originalMsg : "Unknown error");
                }
                setError(errorMsg);
                authResult.postValue(NetworkResult.error(errorMsg));
            }
        });
    }

    /**
     * Fetch user profile from database
     */
    public void fetchProfile(String userId) {
        setLoading(true);
        Map<String, String> fields = new HashMap<>();
        fields.put("id", userId);
        fields.put("type", preferenceManager.getUserType());

        ApiClient.getApiService().getProfile(fields).enqueue(new Callback<AuthResponse>() {
            @Override
            public void onResponse(@NonNull Call<AuthResponse> call, @NonNull Response<AuthResponse> response) {
                setLoading(false);
                if (response.isSuccessful() && response.body() != null) {
                    AuthResponse authResponse = response.body();
                    if (authResponse.isSuccess() && authResponse.getUser() != null) {
                        // Refresh local cache
                        AuthResponse.UserData user = authResponse.getUser();
                        preferenceManager.saveManualUserData(
                                user.getId(),
                                user.getName(),
                                user.getEmail(),
                                user.getPhone(),
                                user.getType(),
                                user.getRefId(),
                                user.getAddress(),
                                "", 
                                ""
                        );
                        
                        profileFetchResult.postValue(NetworkResult.success(authResponse));
                    } else {
                        String rawMsg = authResponse.getMessage();
                        String errorMsg = (rawMsg == null) ? "Failed to fetch profile" : rawMsg;
                        setError(errorMsg);
                        profileFetchResult.postValue(NetworkResult.error(errorMsg));
                    }
                } else {
                    setError("Failed to fetch profile");
                    profileFetchResult.postValue(NetworkResult.error("Failed to fetch profile"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<AuthResponse> call, @NonNull Throwable t) {
                setLoading(false);
                setError(t.getMessage());
                profileFetchResult.postValue(NetworkResult.error(t.getMessage()));
            }
        });
    }

    /**
     * Update password logic
     */
    public void updatePassword(String email, String phone, String newPassword, String type) {
        setLoading(true);
        Map<String, String> fields = new HashMap<>();
        fields.put("email", email);
        fields.put("phone", phone);
        fields.put("new_password", newPassword);
        fields.put("type", type);

        ApiClient.getApiService().updatePassword(fields).enqueue(new Callback<AuthResponse>() {
            @Override
            public void onResponse(@NonNull Call<AuthResponse> call, @NonNull Response<AuthResponse> response) {
                setLoading(false);
                if (response.isSuccessful() && response.body() != null) {
                    AuthResponse authResponse = response.body();
                    if (authResponse.isSuccess()) {
                        authResult.postValue(NetworkResult.success(authResponse));
                    } else {
                        String msg = authResponse.getMessage() != null ? authResponse.getMessage() : "Failed to update password";
                        setError(msg);
                        authResult.postValue(NetworkResult.error(msg));
                    }
                } else {
                    setError("Server Error: Failed to process request");
                    authResult.postValue(NetworkResult.error("Server Error"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<AuthResponse> call, @NonNull Throwable t) {
                setLoading(false);
                setError(t.getMessage());
                authResult.postValue(NetworkResult.error(t.getMessage()));
            }
        });
    }

    /**
     * Logout
     */
    public void logout() {
        preferenceManager.clearSession();
    }

    public void updateProfile(String name, String email, String phone, String type, String address, String painting, String renovation) {
        authResult.postValue(NetworkResult.loading());

        Map<String, String> fields = new HashMap<>();
        String userId = preferenceManager.getUserId();
        String refId = preferenceManager.getRefId();
        
        // Log for debugging (Check Logcat for 'AuthViewModel')
        android.util.Log.d("AuthViewModel", "Updating profile for ID: " + userId + ", RefID: " + refId);
        android.util.Log.d("AuthViewModel", "Data: " + name + ", " + email + ", " + phone + ", " + address);

        // Send multiple ID variations to ensure backend catches one
        fields.put("id", (userId != null && !userId.isEmpty() && !userId.equals("No ID")) ? userId : refId);
        fields.put("user_id", userId);
        fields.put("ref_id", refId);

        fields.put("name", name);
        fields.put("email", email);
        fields.put("phone", phone);
        fields.put("type", type);
        fields.put("address", address);
        fields.put("painting", painting);
        fields.put("home_renovation", renovation);

        com.paintplanner.app.data.remote.ApiClient.getApiService().updateProfile(fields).enqueue(new Callback<okhttp3.ResponseBody>() {
            @Override
            public void onResponse(Call<okhttp3.ResponseBody> call, Response<okhttp3.ResponseBody> response) {
                try {
                    final String rawResponse = (response.body() != null) 
                            ? response.body().string() 
                            : (response.errorBody() != null ? response.errorBody().string() : "");

                    // Try to parse as JSON first
                    com.google.gson.Gson gson = new com.google.gson.Gson();
                    try {
                        AuthResponse authResponse = gson.fromJson(rawResponse, AuthResponse.class);
                        if (authResponse != null && authResponse.isSuccess()) {
                            AuthResponse.UserData user = authResponse.getUser();
                            if (user != null) {
                                String finalId = (user.getId() != null && !user.getId().isEmpty()) ? user.getId() : userId;
                                String finalName = (user.getName() != null && !user.getName().isEmpty()) ? user.getName() : name;
                                String finalPhone = (user.getPhone() != null && !user.getPhone().isEmpty()) ? user.getPhone() : phone;
                                String finalEmail = (user.getEmail() != null && !user.getEmail().isEmpty()) ? user.getEmail() : email;
                                String finalAddress = (user.getAddress() != null) ? user.getAddress() : address;
                                
                                preferenceManager.saveManualUserData(finalId, finalName, finalEmail, finalPhone, type, (user.getRefId() != null ? user.getRefId() : refId), finalAddress, painting, renovation);
                                
                                // Update services in local prefs
                                preferenceManager.setPaintingServices(painting);
                                preferenceManager.setRenovationServices(renovation);

                            } else {
                                // Update succeeded but no user returned, save sent data
                                preferenceManager.saveManualUserData(userId, name, email, phone, type, refId, address, painting, renovation);
                                preferenceManager.setPaintingServices(painting);
                                preferenceManager.setRenovationServices(renovation);
                            }
                            authResult.postValue(NetworkResult.success(authResponse));
                            return;
                        }
else if (authResponse != null) {
                            authResult.postValue(NetworkResult.error(authResponse.getMessage()));
                            return;
                        }
                    } catch (Exception e) {
                        // Not a JSON object, check if it's a success string
                        if (rawResponse.toLowerCase().contains("success") || rawResponse.toLowerCase().contains("updated")) {
                            preferenceManager.saveManualUserData(userId, name, email, phone, type, refId, address, painting, renovation);
                            preferenceManager.setPaintingServices(painting);
                            preferenceManager.setRenovationServices(renovation);
                            authResult.postValue(NetworkResult.success(null));
                            return;
                        }
                    }
                    
                    authResult.postValue(NetworkResult.error("Update failed: " + rawResponse));
                    
                } catch (Exception e) {
                    authResult.postValue(NetworkResult.error("Error processing response: " + e.getMessage()));
                }
            }

            @Override
            public void onFailure(Call<okhttp3.ResponseBody> call, Throwable t) {
                authResult.postValue(NetworkResult.error("Network error: " + t.getMessage()));
            }
        });
    }
}
