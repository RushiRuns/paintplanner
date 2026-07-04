package com.paintplanner.app.data.repository;

import com.paintplanner.app.data.model.NetworkResult;

public abstract class BaseRepository {
    // Common repository functionality
    // e.g., handle API calls, database operations

    protected <T> NetworkResult<T> handleApiResponse(T data) {
        if (data != null) {
            return NetworkResult.success(data);
        } else {
            return NetworkResult.error("Unknown error");
        }
    }
}
