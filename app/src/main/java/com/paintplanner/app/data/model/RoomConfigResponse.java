package com.paintplanner.app.data.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class RoomConfigResponse {
    @SerializedName("success")
    private boolean success;
    
    @SerializedName("message")
    private String message;
    
    @SerializedName("rooms")
    private List<String> rooms;

    public boolean isSuccess() { return success; }
    public String getMessage() { return message; }
    public List<String> getRooms() { return rooms; }
}
