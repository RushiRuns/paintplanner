package com.paintplanner.app.data.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class CompletedRoomsResponse {
    @SerializedName("success") private boolean success;
    @SerializedName("message") private String message;
    @SerializedName("completed_rooms") private List<String> completedRooms;

    public boolean isSuccess() { return success; }
    public String getMessage() { return message; }
    public List<String> getCompletedRooms() { return completedRooms; }
}
