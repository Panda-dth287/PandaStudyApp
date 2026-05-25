package com.example.spacedrepetitionapp.ui.activities;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

import com.example.spacedrepetitionapp.R;
import com.example.spacedrepetitionapp.database.DatabaseHelper;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.List;

public class WordDetailActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_word_detail);

        // 1. Ánh xạ giao diện
        TextView tvLevelTitle = findViewById(R.id.tvLevelTitle);
        TextView tvTotalInLevel = findViewById(R.id.tvTotalInLevel);
        ListView lvWords = findViewById(R.id.lvWords); // Đảm bảo file XML đã có ListView này

        android.widget.ImageView btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> finish());

        // 2. Lấy dữ liệu được truyền sang từ Intent của ThongKeFragment
        String title = getIntent().getStringExtra("LEVEL_TITLE");
        int count = getIntent().getIntExtra("LEVEL_COUNT", 0);
        int levelValue = getIntent().getIntExtra("LEVEL_VALUE", -1); // Lấy mã số Level (0 đến 5)

        // 3. Hiển thị thông tin tiêu đề lên màn hình
        tvLevelTitle.setText(title);
        tvTotalInLevel.setText("Số lượng: " + count + " từ");

        // 4. Lấy UID của người dùng hiện tại
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        String uid = (user != null) ? user.getUid() : "";

        // 5. Gọi DB để lấy danh sách từ vựng tương ứng với Level đó
        DatabaseHelper dbHelper = DatabaseHelper.getInstance(this);
        List<String> wordList = dbHelper.getWordsByLevel(uid, levelValue);

        // 6. Dùng ArrayAdapter để đổ danh sách mặt chữ (wordList) lên ListView
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_list_item_1, // Layout danh sách mặc định của Android
                wordList
        );
        lvWords.setAdapter(adapter);
    }
}