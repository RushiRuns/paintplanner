package com.paintplanner.app.data.local.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "enquiry")
public class Booking {
    @PrimaryKey(autoGenerate = true)
    private int id;
    
    private String userEmail;
    private String bhkType;
    private String carpetArea;
    private String services;
    private String painting;
    private String homeRenovation;
    private String locationName;
    private String latitude;
    private String longitude;
    private String flatNo;
    private String landmark;
    private String addressType;
    private String scheduleDate;
    private String scheduleTime;
    private long timestamp;

    public Booking(String userEmail, String bhkType, String carpetArea, String services, 
                   String painting, String homeRenovation,
                   String locationName, String latitude, String longitude, String flatNo, 
                   String landmark, String addressType, String scheduleDate, String scheduleTime) {
        this.userEmail = userEmail;
        this.bhkType = bhkType;
        this.carpetArea = carpetArea;
        this.services = services;
        this.painting = painting;
        this.homeRenovation = homeRenovation;
        this.locationName = locationName;
        this.latitude = latitude;
        this.longitude = longitude;
        this.flatNo = flatNo;
        this.landmark = landmark;
        this.addressType = addressType;
        this.scheduleDate = scheduleDate;
        this.scheduleTime = scheduleTime;
        this.timestamp = System.currentTimeMillis();
    }

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getUserEmail() { return userEmail; }
    public void setUserEmail(String userEmail) { this.userEmail = userEmail; }

    public String getBhkType() { return bhkType; }
    public void setBhkType(String bhkType) { this.bhkType = bhkType; }

    public String getCarpetArea() { return carpetArea; }
    public void setCarpetArea(String carpetArea) { this.carpetArea = carpetArea; }

    public String getServices() { return services; }
    public void setServices(String services) { this.services = services; }

    public String getPainting() { return painting; }
    public void setPainting(String painting) { this.painting = painting; }

    public String getHomeRenovation() { return homeRenovation; }
    public void setHomeRenovation(String homeRenovation) { this.homeRenovation = homeRenovation; }

    public String getLocationName() { return locationName; }
    public void setLocationName(String locationName) { this.locationName = locationName; }

    public String getLatitude() { return latitude; }
    public void setLatitude(String latitude) { this.latitude = latitude; }

    public String getLongitude() { return longitude; }
    public void setLongitude(String longitude) { this.longitude = longitude; }

    public String getFlatNo() { return flatNo; }
    public void setFlatNo(String flatNo) { this.flatNo = flatNo; }

    public String getLandmark() { return landmark; }
    public void setLandmark(String landmark) { this.landmark = landmark; }

    public String getAddressType() { return addressType; }
    public void setAddressType(String addressType) { this.addressType = addressType; }

    public String getScheduleDate() { return scheduleDate; }
    public void setScheduleDate(String scheduleDate) { this.scheduleDate = scheduleDate; }

    public String getScheduleTime() { return scheduleTime; }
    public void setScheduleTime(String scheduleTime) { this.scheduleTime = scheduleTime; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
}
