package com.example.spacedrepetitionapp.api;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface GoogleTranslateApi {
    // Đây là đường dẫn "bí mật" của Google Translate
    @GET("translate_a/single?client=gtx&sl=en&tl=vi&dt=t")
    Call<ResponseBody> translateWord(@Query("q") String word);
}