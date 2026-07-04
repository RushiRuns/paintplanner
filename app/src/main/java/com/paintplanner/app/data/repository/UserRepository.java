package com.paintplanner.app.data.repository;

import android.content.Context;

import androidx.lifecycle.LiveData;

import com.paintplanner.app.data.local.AppDatabase;
import com.paintplanner.app.data.local.dao.UserDao;
import com.paintplanner.app.data.local.entity.User;
import com.paintplanner.app.data.remote.ApiClient;
import com.paintplanner.app.data.remote.ApiService;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class UserRepository extends BaseRepository {
    private final UserDao userDao;
    private final ApiService apiService;
    private final ExecutorService executorService;

    public UserRepository(Context context) {
        AppDatabase db = AppDatabase.getDatabase(context);
        userDao = db.userDao();
        apiService = ApiClient.getApiService();
        executorService = Executors.newSingleThreadExecutor();
    }

    public LiveData<User> getUser(String userId) {
        return userDao.getUserById(userId);
    }

    public void insertUser(User user) {
        executorService.execute(() -> userDao.insertUser(user));
    }
}
