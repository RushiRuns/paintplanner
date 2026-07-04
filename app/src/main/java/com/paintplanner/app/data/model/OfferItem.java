package com.paintplanner.app.data.model;

import com.google.gson.annotations.SerializedName;

public class OfferItem {
    @SerializedName("id")
    public int id;

    @SerializedName("discount")
    public String discount;

    @SerializedName("subtitle")
    public String subtitle;

    @SerializedName("code")
    public String code;
}
