package com.ict602.pawsmap.api;

import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class ApiClient {

    // Laravel local server
    private static final String BASE_URL =
            "http://127.0.0.1:8000/api/";
    private static Retrofit retrofit;

    private ApiClient() {
    }

    public static synchronized Retrofit getClient() {

        if (retrofit == null) {

            retrofit = new Retrofit.Builder()
                    .baseUrl(BASE_URL)
                    .addConverterFactory(
                            GsonConverterFactory.create()
                    )
                    .build();
        }

        return retrofit;
    }
}