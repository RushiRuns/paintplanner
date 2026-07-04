package com.paintplanner.app.data.model;

import com.google.gson.annotations.SerializedName;

public class RoomDetailsResponse {
    @SerializedName("success") private boolean success;
    @SerializedName("message") private String message;
    @SerializedName("data") private RoomDetailsRequest data;

    public boolean isSuccess() { return success; }
    public String getMessage() { return message; }
    public RoomDetailsRequest getData() { return data; }
}
