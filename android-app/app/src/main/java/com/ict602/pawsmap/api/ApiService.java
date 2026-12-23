package com.ict602.pawsmap.api;

import com.ict602.pawsmap.models.ReportRequest;
import com.ict602.pawsmap.models.ReportResponse;
import com.ict602.pawsmap.models.ReportListResponse;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Headers;
import retrofit2.http.POST;
import retrofit2.http.Path;

public interface ApiService {

    // Submit new animal report
    @Headers("Accept: application/json")
    @POST("reports")
    Call<ReportResponse> submitReport(
            @Body ReportRequest report
    );

    // Retrieve all animal reports
    @Headers("Accept: application/json")
    @GET("reports")
    Call<ReportListResponse> getReports();

    // Retrieve specific animal report
    @Headers("Accept: application/json")
    @GET("reports/{id}")
    Call<ReportResponse> getReportById(
            @Path("id") long id
    );
}