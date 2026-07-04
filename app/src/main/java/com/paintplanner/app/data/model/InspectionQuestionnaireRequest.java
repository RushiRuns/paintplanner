package com.paintplanner.app.data.model;

import com.google.gson.annotations.SerializedName;

public class InspectionQuestionnaireRequest {
    @SerializedName("enquiry_id") public String enquiryId;
    @SerializedName("painting_timeline") public String paintingTimeline;
    @SerializedName("is_cx_available") public String isCxAvailable;
    @SerializedName("carpet_area") public double carpetArea;
    @SerializedName("purpose") public String purpose;
    @SerializedName("rent_amount") public double rentAmount;
    @SerializedName("interact_with") public String interactWith;
    @SerializedName("existing_paint_type") public String existingPaintType;
    @SerializedName("ongoing_work") public String ongoingWork;
    @SerializedName("bhk_type") public String bhkType;
    @SerializedName("work_to_be_done") public String workToBeDone;
}
