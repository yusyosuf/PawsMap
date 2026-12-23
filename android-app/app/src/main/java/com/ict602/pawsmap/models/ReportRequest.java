package com.ict602.pawsmap.models;

import com.google.gson.annotations.SerializedName;

public class ReportRequest {

    @SerializedName("username")
    private final String username;

    @SerializedName("category")
    private final String category;

    @SerializedName("description")
    private final String description;

    @SerializedName("location")
    private final String location;

    @SerializedName("latitude")
    private final double latitude;

    @SerializedName("longitude")
    private final double longitude;

    @SerializedName("device_info")
    private final String deviceInfo;

    public ReportRequest(
            String username,
            String category,
            String description,
            String location,
            double latitude,
            double longitude,
            String deviceInfo
    ) {
        this.username = username;
        this.category = category;
        this.description = description;
        this.location = location;
        this.latitude = latitude;
        this.longitude = longitude;
        this.deviceInfo = deviceInfo;
    }
}