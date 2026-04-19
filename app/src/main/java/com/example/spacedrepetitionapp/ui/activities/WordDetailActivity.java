package com.example.spacedrepetitionapp.ui.activities;

import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.example.spacedrepetitionapp.R;

public class WordDetailActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_word_detail);

        TextView tvLevelTitle = findViewById(R.id.tvLevelTitle);
        TextView tvTotalInLevel = findViewById(R.id.tvTotalInLevel);

        // Lấy dữ liệu được truyền sang từ Intent
        String title = getIntent().getStringExtra("LEVEL_TITLE");
        int count = getIntent().getIntExtra("LEVEL_COUNT", 0);

        // Hiển thị lên màn hình
        tvLevelTitle.setText(title);
        tvTotalInLevel.setText("Số lượng: " + count + " từ");
    }
}