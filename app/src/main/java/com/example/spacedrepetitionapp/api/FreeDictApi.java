package com.example.spacedrepetitionapp.api;


import java.util.List;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;

public interface FreeDictApi {
    // API này trả về một mảng chứa các kết quả, nên phải dùng List<FreeDictResponse>
    @GET("api/v2/entries/en/{word}") //Placeholder dùng để nhúng thẳng vào cấu trúc thư mục
    Call<List<FreeDictResponse>> getWordDetails(@Path("word") String word);
}