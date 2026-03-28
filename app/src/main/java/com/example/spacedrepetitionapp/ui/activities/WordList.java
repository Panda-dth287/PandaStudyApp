package com.example.spacedrepetitionapp.ui.activities;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import androidx.appcompat.widget.Toolbar;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.spacedrepetitionapp.R;
import com.example.spacedrepetitionapp.database.DatabaseHelper;
import com.example.spacedrepetitionapp.ui.adapters.WordAdapter;
import com.google.firebase.auth.FirebaseAuth;

public class WordList extends AppCompatActivity {
    private Toolbar toolbar;
    private RecyclerView rvWords;
    private Button btnStudyNow;
    private DatabaseHelper databaseHelper;
    private WordAdapter wordAdapter;
    private Cursor cursor;
    private String topicId, topicName;
    private int isDefault;
    private void findViews(){
        toolbar = findViewById(R.id.toolbar);
        rvWords = findViewById(R.id.rvWords);
        btnStudyNow = findViewById(R.id.btnStudyNow);

        rvWords.setLayoutManager(new LinearLayoutManager(this));
    }
    private void initData(){
        topicId = getIntent().getStringExtra("topicId");
        topicName = getIntent().getStringExtra("topicName");

        isDefault = getIntent().getIntExtra("isDefault", 0);

        if(topicName!=null){
            toolbar.setTitle("Chủ đề: " + topicName);
        }

        databaseHelper = DatabaseHelper.getInstance(this);
        String currentUserId = FirebaseAuth.getInstance().getUid();
        cursor = databaseHelper.getCardsByTopic(topicId, currentUserId);

        wordAdapter = new WordAdapter(cursor);

        // --- ĐOẠN CODE MỚI THÊM: BẮT SỰ KIỆN XÓA TỪ ---
        wordAdapter.setOnWordLongClickListener((cardId, wordEng) -> {

            // Nếu là chủ đề hệ thống (isDefault == 1) -> Báo lỗi và chặn ngay!
            if (isDefault == 1) {
                android.widget.Toast.makeText(this, "Không thể xóa từ vựng thuộc Chủ đề Hệ thống!", android.widget.Toast.LENGTH_SHORT).show();
                return; // Lệnh return sẽ đá văng ra ngoài, không cho chạy code hiện Hộp thoại bên dưới
            }

            new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle("Xóa từ vựng")
                    .setMessage("Bạn có chắc chắn muốn xóa từ '" + wordEng + "' khỏi chủ đề này không?")
                    .setPositiveButton("Xóa", (dialog, which) -> {
                        boolean isDeleted = databaseHelper.deleteFlashcard(cardId, topicId, currentUserId);
                        if(isDeleted){
                            android.widget.Toast.makeText(this, "Đã xóa từ: " + wordEng, android.widget.Toast.LENGTH_SHORT).show();
                            // Refresh lại danh sách ngay lập tức
                            initData();
                        } else {
                            android.widget.Toast.makeText(this, "Lỗi khi xóa từ", android.widget.Toast.LENGTH_SHORT).show();
                        }
                    })
                    .setNegativeButton("Hủy", null)
                    .show();
        });
        // ----------------------------------------------

        rvWords.setAdapter(wordAdapter);
    }
    private void addEvents(){
        toolbar.setNavigationOnClickListener(v->finish());
        btnStudyNow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(WordList.this, com.example.spacedrepetitionapp.ui.activities.Study.class);
                intent.putExtra("topicId", topicId);
                intent.putExtra("topicName", topicName);
                startActivity(intent);
            }
        });
    }
    @Override
    public void onDestroy(){
        super.onDestroy();
        if(cursor != null && !cursor.isClosed()){
            cursor.close();
        }
    }
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_word_list);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.word_list_activity), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        findViews();
        initData();
        addEvents();
    }
}