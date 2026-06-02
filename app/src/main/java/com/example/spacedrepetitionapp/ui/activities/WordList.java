package com.example.spacedrepetitionapp.ui.activities;

import android.content.DialogInterface;
import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.spacedrepetitionapp.R;
import com.example.spacedrepetitionapp.database.DatabaseHelper;
import com.example.spacedrepetitionapp.ui.adapters.WordAdapter;
import com.example.spacedrepetitionapp.utils.PandaSnackbar;
import com.google.android.material.button.MaterialButton;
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

    private void findViews() {
        toolbar = findViewById(R.id.toolbar);
        rvWords = findViewById(R.id.rvWords);
        btnStudyNow = findViewById(R.id.btnStudyNow);

        rvWords.setLayoutManager(new LinearLayoutManager(this));//bắt các item sắp xếp nối tiếp theo chều dọc
    }

    private void initData() {
        //Lấy được topicId và topicName do activity cũ truyền vào
        topicId = getIntent().getStringExtra("topicId");
        topicName = getIntent().getStringExtra("topicName");
        isDefault = getIntent().getIntExtra("isDefault", 0);

        if (topicName != null) {
            toolbar.setTitle("Chủ đề: " + topicName);
        }

        databaseHelper = DatabaseHelper.getInstance(this);
        String currentUserId = FirebaseAuth.getInstance().getUid();
        cursor = databaseHelper.getCardsByTopic(topicId, currentUserId); //lấy được bảng chứa các thẻ trong topic này

        wordAdapter = new WordAdapter(cursor);

        wordAdapter.setOnWordLongClickListener((cardId, wordEng) -> {
            if (isDefault == 1) {
                //Toast.makeText(WordList.this, "Không thể xóa từ vựng thuộc Chủ đề Hệ thống!", Toast.LENGTH_SHORT).show();
                View rootView = findViewById(android.R.id.content);
                PandaSnackbar.show(rootView, "Không thể thao tác từ vựng thuộc Chủ đề Hệ thống!", PandaSnackbar.Type.ERROR);
                return;
            }

            showOptionsDialog(cardId, wordEng, currentUserId);
        });

        wordAdapter.setOnWordClickListener(cardId -> {
            Intent intent = new Intent(WordList.this, Study.class);
            // Gửi cardId sang để Study biết là đang học chế độ 1 từ
            intent.putExtra("cardId", cardId);
            startActivity(intent);
        });

        rvWords.setAdapter(wordAdapter);
    }

    private void showOptionsDialog(String cardId, String wordEng, String currentUserId) {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_word_long_click_options, null);
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setView(dialogView);
        builder.setCancelable(false);

        AlertDialog alertDialog = builder.create();
        if (alertDialog.getWindow() != null) {
            alertDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        TextView tvOptionWord = dialogView.findViewById(R.id.tvOptionWord);
        MaterialButton btnOptionEdit = dialogView.findViewById(R.id.btnOptionEdit);
        MaterialButton btnOptionDelete = dialogView.findViewById(R.id.btnOptionDelete);
        Button btnCancelOptions = dialogView.findViewById(R.id.btnCancelOptions);

        tvOptionWord.setText("Từ vựng: " + wordEng);

        btnOptionEdit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                alertDialog.dismiss();
                showEditWorđialog(cardId, wordEng, currentUserId);
            }
        });

        btnOptionDelete.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                alertDialog.dismiss();
                showDeleteWorđialog(cardId, wordEng, currentUserId);
            }
        });

        btnCancelOptions.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                alertDialog.dismiss();
            }
        });

        alertDialog.show();

    }

    private void showEditWorđialog(String cardId, String wordEng, String currentUserId) {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_edit_meaning, null);
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setView(dialogView);
        builder.setCancelable(false);

        AlertDialog alertDialog = builder.create();
        if (alertDialog.getWindow() != null) {
            alertDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        TextView tvEditWordTarget = dialogView.findViewById(R.id.tvEditWordTarget);
        EditText etNewMeaning = dialogView.findViewById(R.id.etNewMeaning);
        MaterialButton btnCancelEdit = dialogView.findViewById(R.id.btnCancelEdit);
        MaterialButton btnSaveMeaning = dialogView.findViewById(R.id.btnSaveMeaning);

        tvEditWordTarget.setText("Đang cập nhật nghĩa cho từ: " + wordEng);

        btnCancelEdit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                alertDialog.dismiss();
            }
        });

        btnSaveMeaning.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String newMeaning = etNewMeaning.getText().toString().trim();
                newMeaning = newMeaning.substring(0,1).toUpperCase() + newMeaning.substring(1).toLowerCase();
                if(newMeaning.isEmpty()){
                    etNewMeaning.setError("Vui lòng nhập mới cho từ!");
                    return;
                }

                boolean isUpdated = databaseHelper.updateFlashcardMeaning(cardId, newMeaning, currentUserId);
                if (isUpdated) {
                    View rootView = findViewById(android.R.id.content);
                    PandaSnackbar.show(rootView, "Đã cập nhật nghĩa thành công!", PandaSnackbar.Type.SUCCESS);
                    alertDialog.dismiss();
                    initData(); // Tải lại danh sách từ vựng trên giao diện
                } else {
                    View rootView = findViewById(android.R.id.content);
                    PandaSnackbar.show(rootView, "Lỗi khi cập nhật nghĩa!", PandaSnackbar.Type.ERROR);
                }
            }
        });

        alertDialog.show();
    }

    private void showDeleteWorđialog(String cardId, String wordEng, String currentUserId) {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_delete_word, null);
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setView(dialogView);
        builder.setCancelable(false);

        AlertDialog alertDialog = builder.create();
        if (alertDialog.getWindow() != null) {
            alertDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        TextView tvDeleteMessage = dialogView.findViewById(R.id.tvDeleteMessage);
        TextView tvDeleteTitle = dialogView.findViewById(R.id.tvDeleteTitle);
        MaterialButton btnCancelDelete = dialogView.findViewById(R.id.btnCancelDelete);
        MaterialButton btnConfirmDelete = dialogView.findViewById(R.id.btnConfirmDelete);

        tvDeleteMessage.setText("Bạn có chắc chắn muốn xóa từ '" + wordEng + "' khỏi chủ đề này không?");
        tvDeleteTitle.setText("Xóa từ vựng");

        btnCancelDelete.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                alertDialog.dismiss();
            }
        });

        btnConfirmDelete.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                alertDialog.dismiss();

                boolean isDeleted = databaseHelper.deleteFlashcard(cardId, topicId, currentUserId);
                if (isDeleted) {
                    //Toast.makeText(WordList.this, "Đã xóa từ: " + wordEng, Toast.LENGTH_SHORT).show();
                    View rootView = findViewById(android.R.id.content);
                    PandaSnackbar.show(rootView, "Đã xóa từ: " + wordEng, PandaSnackbar.Type.SUCCESS);
                    initData(); // Tải lại danh sách
                } else {
                    //Toast.makeText(WordList.this, "Lỗi khi xóa từ", Toast.LENGTH_SHORT).show();
                    View rootView = findViewById(android.R.id.content);
                    PandaSnackbar.show(rootView, "Lỗi khi xóa từ" + wordEng, PandaSnackbar.Type.ERROR);
                }
            }
        });

        alertDialog.show();
    }

    private void addEvents() {
        toolbar.setNavigationOnClickListener(new View.OnClickListener() {//ấn nút quay lại thì hủy giao dện hiện tại và quay lại gai diện cũ
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        btnStudyNow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (wordAdapter.getItemCount() == 0) {
                    View rootView = findViewById(android.R.id.content);
                    PandaSnackbar.show(rootView, "Chủ đề này chưa có từ vựng! Hãy thêm từ mới trước nhé.", PandaSnackbar.Type.INFO);
                    return; // Chặn lại, không mở màn hình Study
                }

                Intent intent = new Intent(WordList.this, Study.class);
                //Nhét thêm topicId, topicName cho giao diện Study dùng
                intent.putExtra("topicId", topicId);
                intent.putExtra("topicName", topicName);
                startActivity(intent);
            }
        });
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (cursor != null && !cursor.isClosed()) {
            cursor.close();
        }
    }
}