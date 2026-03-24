package com.example.spacedrepetitionapp.api;

import java.util.List;

public class FreeDictResponse {
    public String word;
    public String phonetic; // Phiên âm (có thể null ở một số từ)
    public List<Phonetic> phonetics; // Danh sách phiên âm và audio
    public List<Meaning> meanings;   // Danh sách ý nghĩa, loại từ

    public static class Phonetic {
        public String text;
        public String audio; // Chứa link file mp3 (sau này bạn có thể dùng để phát âm thanh)
    }

    public static class Meaning {
        public String partOfSpeech; // Loại từ (noun, verb, adj...)
        public List<Definition> definitions;
    }

    public static class Definition {
        public String definition; // Định nghĩa tiếng Anh
        public String example;    // Câu ví dụ minh họa
    }
}
