package com.example.spacedrepetitionapp.api;

import com.example.spacedrepetitionapp.api.MyMemoryResponse;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface MyMemoryApi {
    @GET("get")
    Call<MyMemoryResponse> translateWord(
            @Query("q") String textToTranslate, // Từ cần dịch
            @Query("langpair") String langPair  // Cặp ngôn ngữ (vd: "en|vi")
    );
}