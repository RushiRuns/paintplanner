package com.paintplanner.app.utils;

import android.content.Context;
import android.content.SharedPreferences;

public class PreferenceManager {
    private static final String PREF_NAME = "paint_planner_prefs";
    private static final String KEY_IS_LOGGED_IN = "is_logged_in";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_USER_EMAIL = "user_email";
    private static final String KEY_USER_NAME = "user_name";
    private static final String KEY_USER_PHONE = "user_phone";
    private static final String KEY_USER_TYPE = "user_type";
    private static final String KEY_REF_ID = "ref_id";
    private static final String KEY_USER_ADDRESS = "user_address";
    private static final String KEY_PAINTING_SERVICES = "painting_services";
    private static final String KEY_RENOVATION_SERVICES = "renovation_services";
    private static final String KEY_AUTH_TOKEN = "auth_token";
    private static final String KEY_PROFILE_IMAGE_PATH = "profile_image_path";

    private final SharedPreferences prefs;

    public PreferenceManager(Context context) {
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void setPaintingServices(String services) {
        prefs.edit().putString(KEY_PAINTING_SERVICES, services).apply();
    }

    public String getPaintingServices() {
        return prefs.getString(KEY_PAINTING_SERVICES, "");
    }

    public void setRenovationServices(String services) {
        prefs.edit().putString(KEY_RENOVATION_SERVICES, services).apply();
    }

    public String getRenovationServices() {
        return prefs.getString(KEY_RENOVATION_SERVICES, "");
    }

    public void setProfileImagePath(String email, String path) {
        prefs.edit().putString(KEY_PROFILE_IMAGE_PATH + "_" + email, path).apply();
    }

    public String getProfileImagePath(String email) {
        return prefs.getString(KEY_PROFILE_IMAGE_PATH + "_" + email, null);
    }

    public void setLoggedIn(boolean isLoggedIn) {
        prefs.edit().putBoolean(KEY_IS_LOGGED_IN, isLoggedIn).apply();
    }

    public boolean isLoggedIn() {
        return prefs.getBoolean(KEY_IS_LOGGED_IN, false);
    }

    public void saveUserSession(String userId, String email, String token, String name, String phone, String type, String refId, String address, String painting, String renovation) {
        prefs.edit()
                .putString(KEY_USER_ID, userId != null ? userId : "")
                .putString(KEY_USER_EMAIL, email != null ? email : "")
                .putString(KEY_AUTH_TOKEN, token != null ? token : "")
                .putString(KEY_USER_NAME, name != null ? name : "User")
                .putString(KEY_USER_PHONE, phone != null ? phone : "")
                .putString(KEY_USER_TYPE, type != null ? type : "customer")
                .putString(KEY_REF_ID, refId != null ? refId : "")
                .putString(KEY_USER_ADDRESS + "_" + (email != null ? email : "unknown"), address != null ? address : "")
                .putString(KEY_PAINTING_SERVICES, painting != null ? painting : "")
                .putString(KEY_RENOVATION_SERVICES, renovation != null ? renovation : "")
                .putBoolean(KEY_IS_LOGGED_IN, true)
                .apply();
    }

    public void saveManualUserData(String id, String name, String email, String phone, String type, String refId, String address, String painting, String renovation) {
        SharedPreferences.Editor editor = prefs.edit()
                .putString(KEY_USER_NAME, name != null ? name : "User")
                .putString(KEY_USER_EMAIL, email != null ? email : "")
                .putString(KEY_USER_PHONE, phone != null ? phone : "")
                .putString(KEY_USER_TYPE, type != null ? type : "customer")
                .putString(KEY_REF_ID, refId != null ? refId : "")
                .putString(KEY_USER_ADDRESS + "_" + (email != null ? email : "unknown"), address != null ? address : "")
                .putString(KEY_PAINTING_SERVICES, painting != null ? painting : "")
                .putString(KEY_RENOVATION_SERVICES, renovation != null ? renovation : "")
                .putBoolean(KEY_IS_LOGGED_IN, true);
        
        if (id != null && !id.isEmpty()) {
            editor.putString(KEY_USER_ID, id);
        }
        
        editor.apply();
    }

    public String getUserName() {
        return prefs.getString(KEY_USER_NAME, "User");
    }

    public String getUserEmail() {
        return prefs.getString(KEY_USER_EMAIL, "No Email");
    }

    public String getUserPhone() {
        return prefs.getString(KEY_USER_PHONE, "No Phone");
    }

    public String getUserAddress() {
        String email = getUserEmail();
        return prefs.getString(KEY_USER_ADDRESS + "_" + email, "");
    }

    public String getUserType() {
        return prefs.getString(KEY_USER_TYPE, "customer");
    }

    public String getRefId() {
        return prefs.getString(KEY_REF_ID, "No ID");
    }

    public String getUserId() {
        return prefs.getString(KEY_USER_ID, "");
    }

    public void clearSession() {
        prefs.edit()
                .putBoolean(KEY_IS_LOGGED_IN, false)
                .remove(KEY_USER_ID)
                .remove(KEY_USER_EMAIL)
                .remove(KEY_USER_NAME)
                .remove(KEY_USER_PHONE)
                .remove(KEY_USER_TYPE)
                .remove(KEY_REF_ID)
                .remove(KEY_AUTH_TOKEN)
                .remove(KEY_PAINTING_SERVICES)
                .remove(KEY_RENOVATION_SERVICES)
                .apply();
    }

    public String getAuthToken() {
        return prefs.getString(KEY_AUTH_TOKEN, null);
    }
}
