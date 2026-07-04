package com.paintplanner.app.data.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class NotificationResponse {
    @SerializedName("status")
    public String status;

    @SerializedName("message")
    public String message;

    @SerializedName("data")
    public List<NotificationItem> data;

    public static class NotificationItem {
        @SerializedName("id")
        public int id;

        @SerializedName("enquiry_id")
        public int enquiryId;

        @SerializedName("title")
        public String title;

        @SerializedName("message")
        public String message;

        @SerializedName("pdf_url")
        public String pdfUrl;

        @SerializedName("uploaded_at")
        public String uploadedAt;
    }
}
