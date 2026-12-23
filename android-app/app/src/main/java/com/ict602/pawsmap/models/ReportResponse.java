package com.ict602.pawsmap.models;

import com.google.gson.annotations.SerializedName;

public class ReportResponse {

    @SerializedName("success")
    private boolean success;

    @SerializedName("message")
    private String message;

    @SerializedName("data")
    private Report data;

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }

    public Report getData() {
        return data;
    }
}