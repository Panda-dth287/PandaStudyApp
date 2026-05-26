package com.example.spacedrepetitionapp.ui.activities;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.example.spacedrepetitionapp.R;
import com.example.spacedrepetitionapp.database.DatabaseHelper;
import com.example.spacedrepetitionapp.ui.adapters.WordDetailAdapter;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.List;

public class WordDetailActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_word_detail);

        // 1. Ánh xạ giao diện
        LinearLayout word_detail = findViewById(R.id.word_detail);
        CardView cvWordList = findViewById(R.id.cvWordList);
        TextView tvLevelTitle = findViewById(R.id.tvLevelTitle);
        TextView tvTotalInLevel = findViewById(R.id.tvTotalInLevel);
        ListView lvWords = findViewById(R.id.lvWords); // Đảm bảo file XML đã có ListView này

        ImageView btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> finish());

        // 2. Lấy dữ liệu được truyền sang từ Intent của ThongKeFragment
        String title = getIntent().getStringExtra("LEVEL_TITLE");
        int count = getIntent().getIntExtra("LEVEL_COUNT", 0);
        int levelValue = getIntent().getIntExtra("LEVEL_VALUE", -1); // Lấy mã số Level (0 đến 5)

        tvLevelTitle.setText(title);
        tvTotalInLevel.setText("Số lượng: " + count + " từ");

        // 3. TẠO MÀU NỀN GRADIENT ĐỘNG THEO LEVEL
        int[] gradientColors;
        boolean isDarkTheme = false;

        switch (levelValue) {
            case 1: // Level 1: Trắng sang Xám xanh nhạt
                gradientColors = new int[]{Color.parseColor("#F8FAFC"), Color.parseColor("#E0F2FE")};
                break;
            case 2: // Level 2: Xanh ngọc nhạt
                gradientColors = new int[]{Color.parseColor("#ECFDF5"), Color.parseColor("#A7F3D0")};
                break;
            case 3: // Level 3: Tím mộng mơ
                gradientColors = new int[]{Color.parseColor("#F5F3FF"), Color.parseColor("#DDD6FE")};
                break;
            case 4: // Level 4: Hồng/Đỏ rực
                gradientColors = new int[]{Color.parseColor("#FFF1F2"), Color.parseColor("#FECDD3")};
                break;
            case 5: // Level Master: Vũ trụ tối
                gradientColors = new int[]{Color.parseColor("#0F172A"), Color.parseColor("#312E81")};
                isDarkTheme = true;
                break;
            default:
                gradientColors = new int[]{Color.parseColor("#FFFFFF"), Color.parseColor("#E2E8F0")};
                break;
        }

        // Áp dụng Gradient lên màn hình gốc
        GradientDrawable gradientDrawable = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, gradientColors);
        word_detail.setBackground(gradientDrawable);

        // Đổi màu Header và CardView cho hợp với Dark Theme của Level Master
        if (isDarkTheme) {
            tvLevelTitle.setTextColor(Color.WHITE);
            tvTotalInLevel.setTextColor(Color.parseColor("#94A3B8")); // Xám nhạt
            btnBack.setColorFilter(Color.WHITE);
            cvWordList.setCardBackgroundColor(Color.parseColor("#66000000")); // Nền danh sách: Đen mờ 40%
        } else {
            cvWordList.setCardBackgroundColor(Color.parseColor("#99FFFFFF")); // Nền danh sách: Trắng mờ 60%
        }

        // 4. Lấy UID của người dùng hiện tại
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        String uid = (user != null) ? user.getUid() : "";

        // 5. Gọi DB để lấy danh sách từ vựng tương ứng với Level đó
        DatabaseHelper dbHelper = DatabaseHelper.getInstance(this);
        List<String> wordList = dbHelper.getWordsByLevel(uid, levelValue);

        // 6. Dùng ArrayAdapter để đổ danh sách mặt chữ (wordList) lên ListView
//        ArrayAdapter<String> adapter = new ArrayAdapter<>(
//                this,
//                android.R.layout.simple_list_item_1, // Layout danh sách mặc định của Android
//                wordList
//        );
        WordDetailAdapter adapter = new WordDetailAdapter(this, wordList, levelValue);
        lvWords.setAdapter(adapter);
    }
}