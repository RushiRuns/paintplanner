package com.paintplanner.app.data.model;

import com.google.gson.annotations.SerializedName;

public class QuotationPdfResponse {

    @SerializedName("status")
    private String status;

    @SerializedName("found")
    private boolean found;

    @SerializedName("message")
    private String message;

    @SerializedName("data")
    private PdfData data;

    public boolean isSuccess() {
        return "success".equalsIgnoreCase(status);
    }

    public boolean isFound() {
        return found;
    }

    public String getMessage() {
        return message;
    }

    public PdfData getData() {
        return data;
    }

    public static class PdfData {
        @SerializedName("id")
        public int id;

        @SerializedName("enquiry_id")
        public int enquiryId;

        @SerializedName("pdf_path")
        public String pdfPath;

        @SerializedName("pdf_url")
        public String pdfUrl;

        @SerializedName("uploaded_at")
        public String uploadedAt;

        @SerializedName("physical_file_exists")
        public boolean physicalFileExists;
    }
}
