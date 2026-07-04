package com.paintplanner.app.data.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class JobDetailsResponse {
    @SerializedName("success")
    private boolean success;
    
    @SerializedName("data")
    private JobData data;

    public boolean isSuccess() { return success; }
    public JobData getData() { return data; }

    public static class JobData {
        @SerializedName("id") public String id;
        @SerializedName("customer_name") public String customerName;
        @SerializedName("customer_phone") public String customerPhone;
        @SerializedName("customer_email") public String customerEmail;
        @SerializedName("services") public String services;
        @SerializedName("status") public String status;
        @SerializedName("date") public String date;
        @SerializedName("address") public String address;
        @SerializedName("bhk_type") public String bhkType;
        @SerializedName("carpet_area") public String carpetArea;
        @SerializedName("latitude") public String latitude;
        @SerializedName("longitude") public String longitude;
        @SerializedName("rooms") public List<String> rooms;
        @SerializedName("preferences") public String preferences;
    }
}
