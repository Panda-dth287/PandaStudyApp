package com.example.spacedrepetitionapp.ui.activities;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.spacedrepetitionapp.R;
import com.example.spacedrepetitionapp.algorithm.SM2Engine;
import com.example.spacedrepetitionapp.database.DatabaseHelper;
import com.example.spacedrepetitionapp.models.Flashcard;
import com.google.firebase.auth.FirebaseAuth;

import java.util.ArrayList;
import java.util.List;

public class Study extends AppCompatActivity {

    private ProgressBar pbStudyProgress;
    private TextView tvProgressText, tvStudyWord, tvStudyExample, tvStudyIPA, tvStudyMeaning;
    private CardView cvFlashcard;
    private LinearLayout layoutFront, layoutBack, llActionButtons;
    private Button btnFlipCard, btnAgain, btnHard, btnGood, btnEasy;

    private List<Flashcard> flashcardList = new ArrayList<>();
    private int currentIndex = 0;
    private boolean isFront = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_study);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.study_activity), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        findViews();
        loadFlashcards();
        addEvents();
    }

    private void findViews() {
        pbStudyProgress = findViewById(R.id.pbStudyProgress);
        tvProgressText = findViewById(R.id.tvProgressText);
        cvFlashcard = findViewById(R.id.cvFlashcard);

        layoutFront = findViewById(R.id.layoutFront);
        layoutBack = findViewById(R.id.layoutBack);
        llActionButtons = findViewById(R.id.llActionButtons);

        tvStudyWord = findViewById(R.id.tvStudyWord);
        tvStudyExample = findViewById(R.id.tvStudyExample);
        tvStudyIPA = findViewById(R.id.tvStudyIPA);
        tvStudyMeaning = findViewById(R.id.tvStudyMeaning);

        btnFlipCard = findViewById(R.id.btnFlipCard);
        btnAgain = findViewById(R.id.btnAgain);
        btnHard = findViewById(R.id.btnHard);
        btnGood = findViewById(R.id.btnGood);
        btnEasy = findViewById(R.id.btnEasy);
    }

    private void loadFlashcards() {
        String mode = getIntent().getStringExtra("MODE");
        String topicId = getIntent().getStringExtra("topicId");
        String currentUserId = FirebaseAuth.getInstance().getUid();
        Cursor cursor;
        if("REVIEW_ALL".equals(mode)){
            cursor = DatabaseHelper.getInstance(this).getDueCardsCursor(currentUserId);
        }
        else{
            cursor = DatabaseHelper.getInstance(this).getCardsByTopic(topicId, currentUserId);
        }
        if (cursor != null) {
            if (cursor.moveToFirst()) {
                do {
                    Flashcard card = new Flashcard();
                    card.setCardId(cursor.getString(cursor.getColumnIndexOrThrow("cardId")));
                    card.setFrontWord(cursor.getString(cursor.getColumnIndexOrThrow("frontWord")));
                    card.setBackMeaning(cursor.getString(cursor.getColumnIndexOrThrow("backMeaning")));
                    card.setIpa(cursor.getString(cursor.getColumnIndexOrThrow("ipa")));
                    card.setExample(cursor.getString(cursor.getColumnIndexOrThrow("example")));
                    // Các trường khác phục vụ thuật toán SM2 có thể get thêm ở đây
                    card.setNextReviewDate(cursor.getLong(cursor.getColumnIndexOrThrow("nextReviewDate")));
                    card.setEaseFactor(cursor.getFloat(cursor.getColumnIndexOrThrow("easeFactor")));
                    card.setInterval(cursor.getInt(cursor.getColumnIndexOrThrow("interval")));
                    card.setRepetition(cursor.getInt(cursor.getColumnIndexOrThrow("repetition")));
                    card.setStatus(cursor.getString(cursor.getColumnIndexOrThrow("status")));

                    flashcardList.add(card);
                } while (cursor.moveToNext());
                cursor.close();
            }
        }

        if (!flashcardList.isEmpty()) {
            showCard(0);
        } else {
            String msg = "REVIEW_ALL".equals(mode) ? "Hôm nay bạn không có từ nào cần ôn tập!" : "Chủ đề này chưa có từ vựng!";
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void showCard(int index) {
        String mode = getIntent().getStringExtra("MODE");
        String msg = "REVIEW_ALL".equals(mode) ? "Bạn đã hoàn thành các từ cần ôn tập hôm nay!" : "Bạn đã hoàn thành phiên học!";
        if (index >= flashcardList.size()) {
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        Flashcard card = flashcardList.get(index);

        // Đổ dữ liệu lên giao diện
        tvStudyWord.setText(card.getFrontWord());
        tvStudyExample.setText("\"" + card.getExample() + "\"");
        tvStudyIPA.setText(card.getIpa());
        tvStudyMeaning.setText(card.getBackMeaning());

        // Reset trạng thái thẻ về mặt trước
        isFront = true;
        cvFlashcard.setScaleX(1f); // Trả thẻ về kích thước chiều ngang mặc định (100%)
        layoutFront.setVisibility(View.VISIBLE);
        layoutBack.setVisibility(View.INVISIBLE);

        // Ẩn 4 nút chọn độ khó, hiện nút Lật thẻ
        llActionButtons.setVisibility(View.GONE);
        btnFlipCard.setVisibility(View.VISIBLE);

        // Cập nhật thanh tiến trình (ProgressBar)
        int progress = (int) (((index + 1) / (float) flashcardList.size()) * 100);
        pbStudyProgress.setProgress(progress);
        tvProgressText.setText((index + 1) + " / " + flashcardList.size() + " từ");
    }

    private void handleUserAssessment(int quality){
        Flashcard currentCard = flashcardList.get(currentIndex);
        String currentUserId = FirebaseAuth.getInstance().getUid();
        SM2Engine.calculateNextReview(currentCard, quality);
        DatabaseHelper.getInstance(this).saveOrUpdateProgress(currentCard, currentUserId);

        currentIndex++;
        showCard(currentIndex);
    }

    private void addEvents() {
        // Nút lật thẻ
        btnFlipCard.setOnClickListener(v -> flipCardAnimation());

        btnAgain.setOnClickListener(v->handleUserAssessment(0));
        btnHard.setOnClickListener(v->handleUserAssessment(1));
        btnGood.setOnClickListener(v->handleUserAssessment(2));
        btnEasy.setOnClickListener(v->handleUserAssessment(3));
    }

    private void flipCardAnimation() {
        // Bước 1: Bóp dẹp chiều ngang thẻ từ 1 (100%) về 0 (Tàng hình)
        ObjectAnimator flipOut = ObjectAnimator.ofFloat(cvFlashcard, "scaleX", 1f, 0f);
        flipOut.setDuration(150);

        // Bước 2: Kéo giãn chiều ngang thẻ từ 0 về lại 1
        ObjectAnimator flipIn = ObjectAnimator.ofFloat(cvFlashcard, "scaleX", 0f, 1f);
        flipIn.setDuration(150);

        // Lắng nghe khoảnh khắc thẻ bị bóp dẹp về 0 -> Đổi nội dung
        flipOut.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (isFront) {
                    layoutFront.setVisibility(View.INVISIBLE);
                    layoutBack.setVisibility(View.VISIBLE);
                    btnFlipCard.setVisibility(View.GONE);
                    llActionButtons.setVisibility(View.VISIBLE);
                } else {
                    layoutFront.setVisibility(View.VISIBLE);
                    layoutBack.setVisibility(View.INVISIBLE);
                }
                isFront = !isFront;
                flipIn.start(); // Bắt đầu kéo giãn thẻ ra lại
            }
        });

        flipOut.start();
    }
}