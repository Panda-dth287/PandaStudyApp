package com.example.spacedrepetitionapp.api;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface DatamuseApi {
    @GET("sug") //Sdung phương thức get để lấy dữ liệu với API endpoint là sug
    // API này trả về một MẢNG [] chứa các kết quả, nên phải dùng List<FreeDictResponse>
    Call<List<DatamuseResponse>> getSuggestions(@Query("s") String query); //Dùng call để mở luồng chạy ngầm
}