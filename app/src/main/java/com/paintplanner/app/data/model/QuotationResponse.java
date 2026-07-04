package com.paintplanner.app.data.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;
import java.util.Map;

public class QuotationResponse {
    @SerializedName("success")
    private boolean success;
    
    @SerializedName("quotation")
    private List<RoomQuotation> quotation;

    @SerializedName("rates")
    private Map<String, Double> rates;

    public boolean isSuccess() { return success; }
    public List<RoomQuotation> getQuotation() { return quotation; }
    public Map<String, Double> getRates() { return rates; }

    public static class RoomQuotation {
        @SerializedName("room_name")
        public String roomName;

        @SerializedName("room_cost")
        public double roomCost;

        @SerializedName("room_area")
        public double roomArea;

        @SerializedName("l_ft")
        public double length;

        @SerializedName("w_ft")
        public double width;

        @SerializedName("h_ft")
        public double height;
        
        @SerializedName("walls")
        public List<WallQuotation> walls;
    }

    public static class WallQuotation {
        @SerializedName("wall_name")
        public String wallName;
        @SerializedName("paint_type")
        public String paintType;
        @SerializedName("length_ft")
        public double length;
        @SerializedName("height_ft")
        public double height;
        @SerializedName("width_ft")
        public double width;
        @SerializedName("coat_type")
        public String coatType;
        @SerializedName("has_base_requirement")
        public int hasBaseRequirement;
        @SerializedName("color_decided")
        public String colorDecided;
        @SerializedName("color_decided_val")
        public int colorDecidedVal;
        @SerializedName("exclusions")
        public List<ExclusionQuotation> exclusions;
        @SerializedName("stored_cost")
        public double storedCost;
        @SerializedName("rate")
        public double rate;
    }

    public static class ExclusionQuotation {
        @SerializedName("item_type")
        public String itemType;
        @SerializedName("length_ft")
        public double length;
        @SerializedName("width_ft")
        public double width;
    }
}
