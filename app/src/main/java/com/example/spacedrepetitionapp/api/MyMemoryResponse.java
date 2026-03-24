package com.example.spacedrepetitionapp.api;

public class MyMemoryResponse {
    public ResponseData responseData;

    public static class ResponseData {
        public String translatedText; // Nơi chứa chữ tiếng Việt (VD: "trường học")
    }
}