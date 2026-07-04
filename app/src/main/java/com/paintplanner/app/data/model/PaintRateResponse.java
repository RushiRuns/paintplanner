package com.paintplanner.app.data.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class PaintRateResponse {
    @SerializedName("success")
    private boolean success;
    
    @SerializedName("message")
    private String message;
    
    @SerializedName("paints")
    private List<PaintItem> paints;

    public boolean isSuccess() { return success; }
    public String getMessage() { return message; }
    public List<PaintItem> getPaints() { return paints; }

    public static class PaintItem {
        @SerializedName(value = "name", alternate = {"paint_name", "service_name", "color_name"})
        public String name;
        
        @SerializedName(value = "price", alternate = {"rate_per_sqft", "rate"})
        public double rate;
        
        @SerializedName("category")
        public String category;

        public boolean isHeader = false;

        public PaintItem() {}

        public PaintItem(String headerName) {
            this.name = headerName;
            this.isHeader = true;
        }

        @Override
        public String toString() {
            if (isHeader) return name;
            return name + " (₹ " + String.format(java.util.Locale.US, "%.0f", rate) + ")";
        }
    }
}
