package com.paintplanner.app.data.remote;

public class ApiClient {
    private static ApiService apiService;

    public static ApiService getApiService() {
        if (apiService == null) {
            apiService = RetrofitBuilder.getRetrofitInstance().create(ApiService.class);
        }
        return apiService;
    }
}
