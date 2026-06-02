package com.example.spacedrepetitionapp.ui.activities;

import android.animation.ObjectAnimator;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.bumptech.glide.Glide;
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
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_word_detail);

        // 1. Ánh xạ giao diện
        LinearLayout rootLayout = findViewById(R.id.rootLayout);
        ImageView ivBackground = findViewById(R.id.ivBackground);
        View viewOverlay = findViewById(R.id.viewOverlay);
        ImageView ivStardust = findViewById(R.id.ivStardust);

        CardView cvWordList = findViewById(R.id.cvWordList);
        TextView tvLevelTitle = findViewById(R.id.tvLevelTitle);
        TextView tvTotalInLevel = findViewById(R.id.tvTotalInLevel);
        ListView lvWords = findViewById(R.id.lvWords);
        ImageView btnBack = findViewById(R.id.btnBack);

        btnBack.setOnClickListener(v -> finish());

        // 2. Lấy dữ liệu Intent
        String title = getIntent().getStringExtra("LEVEL_TITLE");
        int count = getIntent().getIntExtra("LEVEL_COUNT", 0);
        int levelValue = getIntent().getIntExtra("LEVEL_VALUE", -1);

        tvLevelTitle.setText(title);
        tvTotalInLevel.setText("Số lượng: " + count + " từ");

        // 3. THIẾT LẬP LOGIC PHÂN TÁCH GIAO DIỆN THEO LEVEL
        int[] gradientColors = null;
        boolean isDarkTheme = false;

        // Xóa sạch các tài nguyên cũ bám trên background tránh lỗi tái sử dụng View
        ivBackground.setImageDrawable(null);
        viewOverlay.setVisibility(View.GONE);

        switch (levelValue) {
            case 1: // Level 1: Trắng sang Xám xanh nhạt
                gradientColors = new int[]{Color.parseColor("#F8FAFC"), Color.parseColor("#94d2fc")};
                break;
            case 2: // Level 2: Xanh ngọc nhạt
                gradientColors = new int[]{Color.parseColor("#ECFDF5"), Color.parseColor("#62eaab")};
                break;
            case 3: // Level 3: Tím mộng mơ
                gradientColors = new int[]{Color.parseColor("#F5F3FF"), Color.parseColor("#9d8afc")};
                break;
            case 4: // Level 4: Hồng/Đỏ rực bứt phá
                gradientColors = new int[]{Color.parseColor("#FFF1F2"), Color.parseColor("#fd818f")};
                break;
            case 5: // Level Master: BẬT NỀN ĐỘNG RỒNG THẦN TOÀN MÀN HÌNH
                gradientColors = new int[]{Color.parseColor("#0F172A"), Color.parseColor("#312E81")};
                isDarkTheme = true;
                ivStardust.setVisibility(View.VISIBLE);

                ObjectAnimator rotation = ObjectAnimator.ofFloat(ivStardust, "rotation", 0f, 360f);
                rotation.setDuration(180000);
                rotation.setRepeatCount(ObjectAnimator.INFINITE);
                rotation.setInterpolator(new LinearInterpolator());
                rotation.start();

                break;
            default:
                gradientColors = new int[]{Color.parseColor("#FFFFFF"), Color.parseColor("#E2E8F0")};
                break;
        }

        // Nếu thuộc Level 1-4 thì vẽ nền mượt bằng Gradient định dạng TOP_BOTTOM
        if (gradientColors != null) {
            GradientDrawable gradientDrawable = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, gradientColors);
            ivBackground.setBackground(gradientDrawable);
        }

        // CÂN CHỈNH MÀU TEXT VÀ ĐỘ TRONG SUỐT CỦA BOX CHỨA DANH SÁCH
        if (isDarkTheme) {
            // Dark Theme cho cấp Master
            tvLevelTitle.setTextColor(Color.WHITE);
            tvTotalInLevel.setTextColor(Color.parseColor("#94A3B8"));
            btnBack.setColorFilter(Color.WHITE);

            // Hộp chứa danh sách từ vựng chuyển sang màu đen trong suốt (Đen mờ 35%) để lộ nền rồng
            cvWordList.setCardBackgroundColor(Color.parseColor("#59000000"));
        } else {
            // Light Theme cho cấp độ thường
            tvLevelTitle.setTextColor(Color.parseColor("#0F172A"));
            tvTotalInLevel.setTextColor(Color.parseColor("#64748B"));
            btnBack.setColorFilter(Color.parseColor("#0F172A"));

            // Hộp chứa từ vựng chuyển sang màu trắng trong suốt (Trắng mờ 50%) nhìn cực kỳ thanh thoát
            cvWordList.setCardBackgroundColor(Color.parseColor("#80FFFFFF"));
        }

        // 4. Đổ dữ liệu vào Adapter cũ
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        String uid = (user != null) ? user.getUid() : "";
        DatabaseHelper dbHelper = DatabaseHelper.getInstance(this);
        List<String> wordList = dbHelper.getWordsByLevel(uid, levelValue);

        WordDetailAdapter customAdapter =
                new WordDetailAdapter(this, wordList, levelValue);
        lvWords.setAdapter(customAdapter);
        lvWords.setOnItemClickListener((parent, view, position, id) -> {
            String selectedWord = wordList.get(position);
            showFlashcardDetailDialog(selectedWord, uid, dbHelper);
        });
    }
    // Hàm xử lý hiển thị Dialog chi tiết từ vựng
    private void showFlashcardDetailDialog(String word, String uid, DatabaseHelper dbHelper) {
        Cursor cursor = dbHelper.getFlashcardDetailByWord(word, uid);

        if (cursor != null && cursor.moveToFirst()) {
            // 1. Lấy dữ liệu từ DB lên
            String frontWord = cursor.getString(0);
            String backMeaning = cursor.getString(1);
            String ipa = cursor.getString(2);
            String wordType = cursor.getString(3);
            String example = cursor.getString(4);
            String topicName = cursor.getString(5);
            cursor.close();

            // 2. Gọi file XML dialog_flashcard_detail vừa tạo để làm giao diện
            AlertDialog.Builder builder = new AlertDialog.Builder(this);
            View view = getLayoutInflater().inflate(R.layout.dialog_flashcard_detail, null);
            builder.setView(view);

            // 3. Ánh xạ các thành phần
            TextView tvWord = view.findViewById(R.id.tvDialogWord);
            TextView tvIpa = view.findViewById(R.id.tvDialogIpa);
            TextView tvType = view.findViewById(R.id.tvDialogType);
            TextView tvMeaning = view.findViewById(R.id.tvDialogMeaning);
            TextView tvExample = view.findViewById(R.id.tvDialogExample);
            TextView tvTopic = view.findViewById(R.id.tvDialogTopic);

            // 4. Bơm chữ vào giao diện (Kiểm tra null cẩn thận)
            tvWord.setText(frontWord);
            tvIpa.setText(ipa != null && !ipa.isEmpty() ? ipa : "");
            // Thay thế dòng tvType.setText cũ bằng đoạn xử lý đồng bộ này:
            if (wordType != null && !wordType.isEmpty()) {
                // Bóc hết các dấu ngoặc cũ đi (để xử lý dữ liệu từ file JSON)
                String cleanType = wordType.replace("(", "").replace(")", "").trim();
                // Bọc lại 1 lớp ngoặc chuẩn duy nhất cho cả dữ liệu JSON và API
                tvType.setText("(" + cleanType + ")");
            } else {
                tvType.setText("");
            }
            tvMeaning.setText(backMeaning != null ? backMeaning : "Chưa có nghĩa");
            tvExample.setText(example != null && !example.isEmpty() ? "Ví dụ: " + example : "");
            tvTopic.setText("Chủ đề: " + (topicName != null ? topicName : "Tự do"));

            // 5. Hiển thị Dialog (Hỗ trợ chạm ra ngoài để đóng)
            AlertDialog dialog = builder.create();
            dialog.setCanceledOnTouchOutside(true); // Chạm ra viền ngoài tự tắt thẻ
            dialog.show();

        } else {
            if (cursor != null) cursor.close();
            Toast.makeText(this, "Lỗi: Không tìm thấy chi tiết thẻ!", android.widget.Toast.LENGTH_SHORT).show();
        }
    }
}