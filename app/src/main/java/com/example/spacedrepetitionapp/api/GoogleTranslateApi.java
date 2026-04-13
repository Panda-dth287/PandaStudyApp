package com.example.spacedrepetitionapp.api;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface GoogleTranslateApi {
    // Đây là đường dẫn nội bộ của Google Translate
    @GET("translate_a/single?client=gtx&sl=en&tl=vi&dt=t")
    //do giá trị trả về không phải cấu trúc JSON nên phải dùng ResponseBody để lấy cả chuỗi văn bản gốc ồi tự phân tích thủ công sau
    Call<ResponseBody> translateWord(@Query("q") String word); //đã có dấu ? nên sẽ tự động nối bằng dấu & vào cuối url
}