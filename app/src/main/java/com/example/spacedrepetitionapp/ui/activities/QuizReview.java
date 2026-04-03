package com.example.spacedrepetitionapp.ui.activities;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.spacedrepetitionapp.R;
import com.example.spacedrepetitionapp.algorithm.SM2Engine;
import com.example.spacedrepetitionapp.database.DatabaseHelper;
import com.example.spacedrepetitionapp.models.Flashcard;
import com.example.spacedrepetitionapp.services.SyncService;
import com.google.firebase.auth.FirebaseAuth;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class QuizReview extends AppCompatActivity implements TextToSpeech.OnInitListener {
    private ProgressBar pbQuizProgress;
    private TextView tvQuizProgressText;
    private ImageView btnPlayQuizAudio;
    private LinearLayout layoutMultipleChoice, layoutTyping;
    private Button btnOptionA, btnOptionB, btnOptionC, btnOptionD, btnSubmitTyping;
    private EditText etTypingAnswer;

    private TextToSpeech tts;
    private boolean isTtsReady = false;
    private DatabaseHelper databaseHelper;
    private String currentUserId;
    private MediaPlayer mediaPlayer;

    // Danh sách lưu từ vựng gốc (để cuối giờ chấm điểm)
    private List<Flashcard> originalDueCards = new ArrayList<>();

    // Danh sách câu hỏi đã được nhân đôi và xáo trộn
    private List<QuizQuestion> questionList = new ArrayList<>();

    // Bộ đếm điểm: Lưu trạng thái Pass/Fail của từng thẻ
    // Nếu sai 1 trong 2 câu -> Giá trị biến thành FALSE (Rớt đài)
    private Map<String, Boolean> cardPassFailMap = new HashMap<>();

    private int currentIndex = 0;

    // --- CLASS NỘI BỘ ĐỂ GÓI CÂU HỎI ---
    enum QuestionType {MULTIPLE_CHOICE, TYPING}

    class QuizQuestion {
        Flashcard card;
        QuestionType type;

        QuizQuestion(Flashcard card, QuestionType type) {
            this.card = card;
            this.type = type;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_quiz_review);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.quizreview_activity), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        tts = new TextToSpeech(this, this);
        databaseHelper = DatabaseHelper.getInstance(this);
        currentUserId = FirebaseAuth.getInstance().getUid();

        findViews();
        loadAndShuffleQuestions();
    }

    private void findViews() {
        pbQuizProgress = findViewById(R.id.pbQuizProgress);
        tvQuizProgressText = findViewById(R.id.tvQuizProgressText);
        btnPlayQuizAudio = findViewById(R.id.btnPlayQuizAudio);

        layoutMultipleChoice = findViewById(R.id.layoutMultipleChoice);
        btnOptionA = findViewById(R.id.btnOptionA);
        btnOptionB = findViewById(R.id.btnOptionB);
        btnOptionC = findViewById(R.id.btnOptionC);
        btnOptionD = findViewById(R.id.btnOptionD);

        layoutTyping = findViewById(R.id.layoutTyping);
        etTypingAnswer = findViewById(R.id.etTypingAnswer);
        btnSubmitTyping = findViewById(R.id.btnSubmitTyping);
    }

    // ========================================================
    // BƯỚC 1: LẤY DỮ LIỆU, NHÂN ĐÔI VÀ XÁO TRỘN
    // ========================================================
    private void loadAndShuffleQuestions() {
        // Lấy danh sách cần ôn tập hôm nay
        // Đọc giới hạn từ SharedPreferences (Mặc định là 50)
        int dailyLimit = getSharedPreferences("AppSettings", MODE_PRIVATE).getInt("daily_limit", 50);

        // Truyền dailyLimit vào hàm để chặn đúng số lượng
        Cursor cursor = databaseHelper.getDueCardsCursor(currentUserId, dailyLimit);

        if (cursor != null && cursor.moveToFirst()) {
            do {
                Flashcard card = new Flashcard();
                card.setCardId(cursor.getString(cursor.getColumnIndexOrThrow("cardId")));
                card.setFrontWord(cursor.getString(cursor.getColumnIndexOrThrow("frontWord")));
                card.setBackMeaning(cursor.getString(cursor.getColumnIndexOrThrow("backMeaning")));

                // THÊM DÒNG NÀY: Load wordType từ máy lên Object trước khi ôn
                card.setWordType(cursor.getString(cursor.getColumnIndexOrThrow("wordType")));
                // Load thêm mấy cái này cho chắc chắn đồng bộ
                card.setIpa(cursor.getString(cursor.getColumnIndexOrThrow("ipa")));
                card.setExample(cursor.getString(cursor.getColumnIndexOrThrow("example")));
                card.setTopicId(cursor.getString(cursor.getColumnIndexOrThrow("topicId")));
                int audioIdx = cursor.getColumnIndex("audioUrl");
                card.setAudioUrl(audioIdx != -1 ? cursor.getString(audioIdx) : "");

                card.setLevel(cursor.getInt(cursor.getColumnIndexOrThrow("level")));
                card.setCorrectCount(cursor.getInt(cursor.getColumnIndexOrThrow("correctCount")));
                card.setInterval(cursor.getInt(cursor.getColumnIndexOrThrow("interval")));

                originalDueCards.add(card);

                // Mặc định cho thẻ này là Đậu (True). Tí làm sai sẽ đổi thành Rớt (False)
                cardPassFailMap.put(card.getCardId(), true);

                // NHÂN ĐÔI: Tạo 1 câu chọn đáp án
                questionList.add(new QuizQuestion(card, QuestionType.MULTIPLE_CHOICE));
                // NHÂN ĐÔI: Tạo 1 câu điền từ
                questionList.add(new QuizQuestion(card, QuestionType.TYPING));

            } while (cursor.moveToNext());
            cursor.close();
        }

        if (questionList.isEmpty()) {
            Toast.makeText(this, "Hôm nay bạn không có từ nào cần ôn tập!", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // XÁO TRỘN LỘN TÙNG PHÈO
        Collections.shuffle(questionList);

        // Thiết lập ProgressBar
        pbQuizProgress.setMax(questionList.size());

        // Bắt đầu hiển thị câu đầu tiên
        showQuestion(currentIndex);
    }

    // ========================================================
    // BƯỚC 2: HIỂN THỊ CÂU HỎI RA GIAO DIỆN
    // ========================================================
    private void showQuestion(int index) {
        if (index >= questionList.size()) {
            finishQuizSession();
            return;
        }

        // Cập nhật tiến độ
        pbQuizProgress.setProgress(index + 1);
        tvQuizProgressText.setText((index + 1) + " / " + questionList.size() + " câu");

        QuizQuestion currentQ = questionList.get(index);
        Flashcard currentCard = currentQ.card;

        // Cài đặt nút bấm Audio
        btnPlayQuizAudio.setOnClickListener(v -> speakWord(currentCard));

        // Tự động phát âm thanh khi câu hỏi mới hiện lên
        speakWord(currentCard);

        // Reset màu nút (Phòng trường hợp câu trước bị đổi màu)
        resetButtonColors();

        if (currentQ.type == QuestionType.MULTIPLE_CHOICE) {
            layoutMultipleChoice.setVisibility(View.VISIBLE);
            layoutTyping.setVisibility(View.GONE);
            setupMultipleChoice(currentCard);
        } else {
            layoutMultipleChoice.setVisibility(View.GONE);
            layoutTyping.setVisibility(View.VISIBLE);
            etTypingAnswer.setText(""); // Xóa trắng ô nhập
            setupTyping(currentCard);
        }
    }

    private void setupMultipleChoice(Flashcard card) {
        // Lấy 3 đáp án sai ngẫu nhiên từ DB
        List<String> options = getRandomWrongMeanings(card.getBackMeaning(), 3);
        // Nhét đáp án đúng vào
        options.add(card.getBackMeaning());
        // Trộn 4 đáp án lên
        Collections.shuffle(options);

        // Đổ chữ vào 4 nút
        Button[] btnArray = {btnOptionA, btnOptionB, btnOptionC, btnOptionD};
        for (int i = 0; i < 4; i++) {
            if (i < options.size()) {
                btnArray[i].setText(options.get(i));
                btnArray[i].setVisibility(View.VISIBLE);

                String optionText = options.get(i);
                btnArray[i].setOnClickListener(v -> handleAnswer(optionText.equals(card.getBackMeaning()), (Button) v));
            } else {
                btnArray[i].setVisibility(View.INVISIBLE); // Đề phòng lỗi thiếu từ trong DB
            }
        }
    }

    private void setupTyping(Flashcard card) {
        btnSubmitTyping.setOnClickListener(v -> {
            String userAnswer = etTypingAnswer.getText().toString().trim();
            // So sánh không phân biệt hoa thường
            boolean isCorrect = userAnswer.equalsIgnoreCase(card.getFrontWord());
            handleAnswer(isCorrect, btnSubmitTyping);
        });
    }

    // Hàm gọi DB lấy 3 nghĩa ngẫu nhiên làm đáp án nhiễu
    private List<String> getRandomWrongMeanings(String correctMeaning, int limit) {
        List<String> wrongOptions = new ArrayList<>();
        SQLiteDatabase db = databaseHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT backMeaning FROM Flashcard WHERE backMeaning != ? ORDER BY RANDOM() LIMIT ?",
                new String[]{correctMeaning, String.valueOf(limit)});

        if (cursor.moveToFirst()) {
            do {
                wrongOptions.add(cursor.getString(0));
            } while (cursor.moveToNext());
        }
        cursor.close();

        // Nếu database ít từ quá, ném vài nghĩa rác vào cho đủ 4 nút
        while(wrongOptions.size() < limit){
            wrongOptions.add("Nghĩa khác " + Math.random());
        }
        return wrongOptions;
    }

    // ========================================================
    // BƯỚC 3: XỬ LÝ ĐÚNG/SAI
    // ========================================================
    private void handleAnswer(boolean isCorrect, Button clickedButton) {
        disableAllButtons();

        Flashcard currentCard = questionList.get(currentIndex).card;

        if (isCorrect) {
            clickedButton.setBackgroundTintList(android.content.res.ColorStateList.valueOf(getResources().getColor(R.color.color_easy))); // Xanh lá
            clickedButton.setTextColor(android.graphics.Color.WHITE); // Bắt buộc chữ trắng
        } else {
            clickedButton.setBackgroundTintList(android.content.res.ColorStateList.valueOf(getResources().getColor(R.color.color_again))); // Đỏ
            clickedButton.setTextColor(android.graphics.Color.WHITE); // Bắt buộc chữ trắng

            cardPassFailMap.put(currentCard.getCardId(), false);
        }

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            currentIndex++;
            showQuestion(currentIndex);
        }, 1000);
    }

    // ========================================================
    // BƯỚC 4: KẾT THÚC VÀ CHẤM ĐIỂM BẰNG THUẬT TOÁN
    // ========================================================
    private void finishQuizSession() {
        Toast.makeText(this, "Đang lưu kết quả...", Toast.LENGTH_SHORT).show();

        for (Flashcard card : originalDueCards) {
            // Lấy kết quả cuối cùng của thẻ này (Phải đúng cả 2 câu thì nó mới giữ được chữ True)
            boolean isPassed = cardPassFailMap.get(card.getCardId());

            // quality = 1 nếu đậu, 0 nếu rớt. Gọi não bộ SM2Engine bạn Hiếu vừa viết
            int quality = isPassed ? 1 : 0;
            SM2Engine.calculateNextLevel(card, quality);

            // Lưu xuống Local SQLite & Cloud
            databaseHelper.saveOrUpdateProgress(card, currentUserId);
        }

        Toast.makeText(this, "Tuyệt vời! Bạn đã hoàn thành phiên ôn tập.", Toast.LENGTH_LONG).show();
        finish();
    }

    private void speakWord(Flashcard card) {
        if (card == null) return;
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
        }

        java.io.File audioFile = new java.io.File(getFilesDir(), card.getCardId() + ".mp3");

        // LỚP 1: Dùng file mp3 đã lưu sẵn
        if (audioFile.exists()) {
            try {
                mediaPlayer = new android.media.MediaPlayer();
                mediaPlayer.setDataSource(audioFile.getAbsolutePath());
                mediaPlayer.prepare();
                mediaPlayer.start();
                return;
            } catch (Exception e) { e.printStackTrace(); }
        }

        // LỚP 2: dùng thông qua url của api (nma cần mạng)
        String audioUrl = card.getAudioUrl();
        if (audioUrl != null && !audioUrl.isEmpty()) {
            String secureUrl = audioUrl.replace("http://", "https://");
            try {
                mediaPlayer = new android.media.MediaPlayer();
                mediaPlayer.setDataSource(secureUrl);
                mediaPlayer.prepareAsync();
                mediaPlayer.setOnPreparedListener(mp -> mediaPlayer.start());
                mediaPlayer.setOnErrorListener((mp, what, extra) -> {
                    fallbackToTTS(card.getFrontWord());
                    return true;
                });

                // Tự động tải file về cho lần sau
                downloadAudioAndSave(secureUrl, card.getCardId());
                return;
            } catch (Exception e) { e.printStackTrace(); }
        }

        // LỚP 3: dùng tts của máy
        fallbackToTTS(card.getFrontWord());
    }

    private void fallbackToTTS(String word) {
        if (isTtsReady && word != null) {
            tts.speak(word, TextToSpeech.QUEUE_FLUSH, null, null);
        }
    }

    private void downloadAudioAndSave(String audioUrl, String cardId) {
        if (audioUrl == null || audioUrl.isEmpty()) return;
        String secureUrl = audioUrl.replace("http://", "https://");
        new Thread(() -> {
            try {
                java.net.URL url = new java.net.URL(secureUrl);
                java.net.HttpURLConnection connection = (java.net.HttpURLConnection) url.openConnection();
                connection.connect();
                if (connection.getResponseCode() == java.net.HttpURLConnection.HTTP_OK) {
                    java.io.InputStream input = connection.getInputStream();
                    java.io.File audioFile = new java.io.File(getFilesDir(), cardId + ".mp3");
                    java.io.FileOutputStream output = new java.io.FileOutputStream(audioFile);
                    byte[] data = new byte[1024];
                    int count;
                    while ((count = input.read(data)) != -1) { output.write(data, 0, count); }
                    output.flush(); output.close(); input.close();
                }
            } catch (Exception e) { e.printStackTrace(); }
        }).start();
    }

    private void resetButtonColors() {
        // Đổi thành lấy màu hệ thống thay vì gõ mã Hex
        int defaultBgColor = getResources().getColor(R.color.surface); // Màu trắng
        int defaultTextColor = getResources().getColor(R.color.on_surface); // Màu đen tuyền

        Button[] btnArray = {btnOptionA, btnOptionB, btnOptionC, btnOptionD};
        for (Button btn : btnArray) {
            btn.setBackgroundTintList(android.content.res.ColorStateList.valueOf(defaultBgColor));
            btn.setTextColor(defaultTextColor);
            btn.setEnabled(true);
        }

        // Reset luôn nút Kiểm tra
        btnSubmitTyping.setBackgroundTintList(android.content.res.ColorStateList.valueOf(getResources().getColor(R.color.primary)));
        btnSubmitTyping.setTextColor(android.graphics.Color.WHITE);
        btnSubmitTyping.setEnabled(true);
    }

    private void disableAllButtons() {
        btnOptionA.setEnabled(false);
        btnOptionB.setEnabled(false);
        btnOptionC.setEnabled(false);
        btnOptionD.setEnabled(false);
        btnSubmitTyping.setEnabled(false);
    }

    @Override
    public void onInit(int status) {
        if (status == TextToSpeech.SUCCESS) {
            int result = tts.setLanguage(Locale.US); // Giọng tiếng Anh Mỹ
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                Toast.makeText(this, "Điện thoại không hỗ trợ gói giọng nói tiếng Anh!", Toast.LENGTH_SHORT).show();
            } else {
                isTtsReady = true;
            }
        }
    }

    @Override
    public void onDestroy() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
        }
        super.onDestroy();
    }
}