package com.example.spacedrepetitionapp.api;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface DatamuseApi {
    @GET("sug")
    Call<List<DatamuseResponse>> getSuggestions(@Query("s") String query);
}