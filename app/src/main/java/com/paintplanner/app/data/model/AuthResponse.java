package com.paintplanner.app.data.model;

public class AuthResponse {
    private String status; // Matching PHP "status" : "success"/"error"
    private String message;
    private String token;
    private UserData user;
    private boolean email_sent;
    private String email_error;

    public boolean isSuccess() { 
        return "success".equalsIgnoreCase(status); 
    }

    public String getMessage() { return message; }
    public String getToken() { return token; }
    public UserData getUser() { return user; }
    public boolean isEmailSent() { return email_sent; }
    public String getEmailError() { return email_error; }

    public static class UserData {
        private String id;
        
        @com.google.gson.annotations.SerializedName(value = "name", alternate = "full_name")
        private String name;
        
        private String email;
        
        @com.google.gson.annotations.SerializedName(value = "phone", alternate = "phone_number")
        private String phone;

        private String type;
        private String ref_id;
        private String address;
        private String painting;
        private String renovation;
        private String status; // User account status: "Pending", "Accepted", etc.

        public String getId() { return id; }
        public String getName() { return name; }
        public String getEmail() { return email; }
        public String getPhone() { return phone; }
        public String getType() { return type; }
        public String getRefId() { return ref_id; }
        public String getAddress() { return address; }
        public String getPainting() { return painting; }
        public String getRenovation() { return renovation; }
        public String getStatus() { return status; }
    }
}
