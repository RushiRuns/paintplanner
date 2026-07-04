package com.paintplanner.app.data.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class RoomDetailsRequest {
    @SerializedName("enquiry_id") public String enquiryId;
    @SerializedName("user_id") public String userId;
    @SerializedName("customer_name") public String customerName;
    @SerializedName("room_name") public String roomName;
    @SerializedName("bhk_type") public String bhkType;
    @SerializedName("l_ft") public double length;
    @SerializedName("w_ft") public double width;
    @SerializedName("h_ft") public double height;
    @SerializedName("walls") public List<WallRequest> walls;

    public static class WallRequest {
        @SerializedName("wall_name") public String wallName;
        @SerializedName("paint_type") public String paintType;
        @SerializedName("length_ft") public double length;
        @SerializedName("height_ft") public double height;
        @SerializedName("has_base_requirement") public int hasBaseRequirement;
        @SerializedName("color_decided") public int colorDecided;
        @SerializedName("coat_type") public String coatType;
        @SerializedName("exclusions") public List<ExclusionRequest> exclusions;
    }

    public static class ExclusionRequest {
        @SerializedName("item_type") public String itemType;
        @SerializedName("length_ft") public double length;
        @SerializedName("width_ft") public double width;
    }
}
