package com.ict602.pawsmap.models;

import com.google.gson.annotations.SerializedName;

public class Report {

    @SerializedName("id")
    private long id;

    @SerializedName("username")
    private String username;

    @SerializedName("category")
    private String category;

    @SerializedName("description")
    private String description;

    @SerializedName("location")
    private String location;

    @SerializedName("latitude")
    private double latitude;

    @SerializedName("longitude")
    private double longitude;

    @SerializedName("created_at")
    private String createdAt;

    public long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public String getLocation() {
        return location;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public String getCreatedAt() {
        return createdAt;
    }
}