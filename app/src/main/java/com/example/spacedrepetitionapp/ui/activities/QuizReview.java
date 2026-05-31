package com.example.spacedrepetitionapp.ui.activities;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.AnimationDrawable;
import android.graphics.drawable.Drawable;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.SoundPool;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.util.DisplayMetrics;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.spacedrepetitionapp.R;
import com.example.spacedrepetitionapp.algorithm.PSR;
import com.example.spacedrepetitionapp.database.DatabaseHelper;
import com.example.spacedrepetitionapp.models.Flashcard;
import com.example.spacedrepetitionapp.utils.KeyboardUtils;
import com.example.spacedrepetitionapp.utils.PandaSnackbar;
import com.google.firebase.auth.FirebaseAuth;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class QuizReview extends AppCompatActivity implements TextToSpeech.OnInitListener {
    private ProgressBar pbQuizProgress;
    private TextView tvQuizProgressText, tvCorrectAnswerHint;
    private ImageView btnPlayQuizAudio, ivPandaAnimation;
    private LinearLayout layoutMultipleChoice, layoutTyping;
    private Button btnOptionA, btnOptionB, btnOptionC, btnOptionD, btnSubmitTyping;
    private EditText etTypingAnswer;

    private TextToSpeech tts;
    private boolean isTtsReady = false;
    private DatabaseHelper databaseHelper;
    private String currentUserId;
    private MediaPlayer mediaPlayer;
    private SoundPool soundPool;
    private int sfxWrong, sfxCorrect;

    private List<Flashcard> originalDueCards = new ArrayList<>();//ds từ vựng
    private List<QuizQuestion> questionList = new ArrayList<>();//ds cau hỏi
    private Map<String, Boolean> cardPassFailMap = new HashMap<>();

    private int currentIndex = 0;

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
        startPandaAnimation();
        loadAndShuffleQuestions();
        setupSoundEffect();
    }

    private void findViews() {
        pbQuizProgress = findViewById(R.id.pbQuizProgress);
        tvQuizProgressText = findViewById(R.id.tvQuizProgressText);
        btnPlayQuizAudio = findViewById(R.id.btnPlayQuizAudio);
        ivPandaAnimation = findViewById(R.id.ivPandaAnimation);

        layoutMultipleChoice = findViewById(R.id.layoutMultipleChoice);
        btnOptionA = findViewById(R.id.btnOptionA);
        btnOptionB = findViewById(R.id.btnOptionB);
        btnOptionC = findViewById(R.id.btnOptionC);
        btnOptionD = findViewById(R.id.btnOptionD);

        layoutTyping = findViewById(R.id.layoutTyping);
        etTypingAnswer = findViewById(R.id.etTypingAnswer);
        tvCorrectAnswerHint = findViewById(R.id.tvCorrectAnswerHint);
        btnSubmitTyping = findViewById(R.id.btnSubmitTyping);
    }

    private void setupSoundEffect(){
        AudioAttributes audioAttributes = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
        soundPool = new SoundPool.Builder().setMaxStreams(5).setAudioAttributes(audioAttributes).build();

        sfxCorrect = soundPool.load(this, R.raw.sfx_correct, 1);
        sfxWrong = soundPool.load(this, R.raw.sfx_wrong, 1);
    }

    private void loadAndShuffleQuestions() {
        SharedPreferences prefs = getSharedPreferences("AppSettings", MODE_PRIVATE);
        int dailyLimit = prefs.getInt("daily_limit", 50);

        // Tính toán lại Remaining Limit y hệt bên Profile
        String todayDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());//lấy ngày hiện tại và ép về dạng năm-tháng-ngày
        String lastReviewDate = prefs.getString("last_review_date", "");//Lấy ngày ôn tập gần nhất ra.
        int reviewedToday = prefs.getInt("reviewed_today_count", 0);
        if (!todayDate.equals(lastReviewDate)) reviewedToday = 0;//Nếu hôm nay khác ngày ôn tập gần nhất (tức hnay chưa ôn tập)

        int remainingLimit = dailyLimit - reviewedToday;

        if (remainingLimit <= 0) {
            //Toast.makeText(this, "Bạn đã hoàn thành mục tiêu hôm nay rồi!", Toast.LENGTH_SHORT).show();
            View rootView = findViewById(android.R.id.content);
            PandaSnackbar.show(rootView, "Bạn đã hoàn thành mục tiêu hôm nay rồi!", PandaSnackbar.Type.INFO);
            finish();
            return;
        }

        Cursor cursor = databaseHelper.getDueCardsCursor(currentUserId, remainingLimit);//Lấy danh sách các từ cần ôn

        if (cursor != null && cursor.moveToFirst()) {
            do {
                Flashcard card = new Flashcard();
                card.setCardId(cursor.getString(cursor.getColumnIndexOrThrow("cardId")));
                card.setFrontWord(cursor.getString(cursor.getColumnIndexOrThrow("frontWord")));
                card.setBackMeaning(cursor.getString(cursor.getColumnIndexOrThrow("backMeaning")));
                card.setWordType(cursor.getString(cursor.getColumnIndexOrThrow("wordType")));
                card.setIpa(cursor.getString(cursor.getColumnIndexOrThrow("ipa")));
                card.setExample(cursor.getString(cursor.getColumnIndexOrThrow("example")));
                card.setTopicId(cursor.getString(cursor.getColumnIndexOrThrow("topicId")));

                int audioIdx = cursor.getColumnIndex("audioUrl");
                card.setAudioUrl(audioIdx != -1 ? cursor.getString(audioIdx) : "");
                card.setLevel(cursor.getInt(cursor.getColumnIndexOrThrow("level")));
                card.setCorrectCount(cursor.getInt(cursor.getColumnIndexOrThrow("correctCount")));
                card.setInterval(cursor.getInt(cursor.getColumnIndexOrThrow("interval")));

                originalDueCards.add(card);
                cardPassFailMap.put(card.getCardId(), true);//tạo giá trị mặc định cho các từ được trả lời đúng, tí ôn bài sai thì chuyển thành false sau.

                //Thêm 2 kểu câu hỏi cho mỗi từ vào danh sách các câu hỏi
                questionList.add(new QuizQuestion(card, QuestionType.MULTIPLE_CHOICE));
                questionList.add(new QuizQuestion(card, QuestionType.TYPING));

            } while (cursor.moveToNext());
            cursor.close();
        }

        if (questionList.isEmpty()) {
            //Toast.makeText(this, "Hôm nay bạn không có từ nào cần ôn tập!", Toast.LENGTH_SHORT).show();
            View rootView = findViewById(android.R.id.content);
            PandaSnackbar.show(rootView, "Hôm nay bạn không có từ nào cần ôn tập!", PandaSnackbar.Type.INFO);
            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                @Override
                public void run() {
                    finish();
                }
            }, 2500);
            return;
        }

        Collections.shuffle(questionList);
        pbQuizProgress.setMax(questionList.size());
        showQuestion(currentIndex);
    }

    private void showQuestion(int index) {
        if (index >= questionList.size()) {
            finishQuizSession();
            return;
        }
        changePandaAnimation(index);
        pbQuizProgress.setProgress(index + 1);
        tvQuizProgressText.setText((index + 1) + " / " + questionList.size() + " câu");

        QuizQuestion currentQ = questionList.get(index);
        Flashcard currentCard = currentQ.card;

        btnPlayQuizAudio.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                speakWord(currentCard);
            }
        });

        //Cứ mỗi khi sang 1 câu mới là đặt lại màu nút và tự phát âm thanh
        speakWord(currentCard);
        resetButtonColors();

        if (currentQ.type == QuestionType.MULTIPLE_CHOICE) {//chuẩn bị giao diện và logic cho câu hỏi lựa chọn
            layoutMultipleChoice.setVisibility(View.VISIBLE);
            layoutTyping.setVisibility(View.GONE);
            setupMultipleChoice(currentCard);
        } else {//chuẩn bị giao diện và logic cho câu hỏi điền từ
            layoutMultipleChoice.setVisibility(View.GONE);
            layoutTyping.setVisibility(View.VISIBLE);
            etTypingAnswer.setText("");
            setupTyping(currentCard);
        }
    }

    private void setupMultipleChoice(Flashcard card) {
        //List<String> options = getRandomWrongMeanings(card.getBackMeaning(), 3);//lấy 3 lựa chọn sai
        List<String> options = databaseHelper.getWrongMeanings(3, card.getBackMeaning());
        options.add(card.getBackMeaning());
        Collections.shuffle(options);

        Button[] btnArray = {btnOptionA, btnOptionB, btnOptionC, btnOptionD};
        for (int i = 0; i < 4; i++) {//với mỗi nút:
            if (i < options.size()) {
                btnArray[i].setText(options.get(i));//gán đáp án và hiển thị
                btnArray[i].setVisibility(View.VISIBLE);

                String optionText = options.get(i);
                btnArray[i].setOnClickListener(new View.OnClickListener() {//bắt sự kiện nhấn nút được chọn
                    @Override
                    public void onClick(View v) {
                        handleAnswer(optionText.equals(card.getBackMeaning()), (Button) v);//xử lý lựa chọn của người dùng.
                    }
                });
            } else {
                btnArray[i].setVisibility(View.INVISIBLE);
            }
        }
    }

    private void setupTyping(Flashcard card) {
        btnSubmitTyping.setOnClickListener(new View.OnClickListener() {//bắt sự kiện nút nộp
            @Override
            public void onClick(View v) {
                KeyboardUtils.hideKeyboard(QuizReview.this);
                String userAnswer = etTypingAnswer.getText().toString().trim();
                boolean isCorrect = userAnswer.equalsIgnoreCase(card.getFrontWord());
                handleAnswer(isCorrect, btnSubmitTyping);//xử lý câu trả lời của người dùng
            }
        });
    }

    private List<String> getRandomWrongMeanings(String correctMeaning, int limit) {
        List<String> wrongOptions = new ArrayList<>();
        SQLiteDatabase db = databaseHelper.getReadableDatabase();
        //lấy ra nghĩa tiếng Việt khác với đáp án
        Cursor cursor = db.rawQuery(
                "SELECT backMeaning FROM Flashcard WHERE backMeaning != ? ORDER BY RANDOM() LIMIT ?",
                new String[]{correctMeaning, String.valueOf(limit)});

        if (cursor.moveToFirst()) {
            do {
                wrongOptions.add(cursor.getString(0));
            } while (cursor.moveToNext());
        }
        cursor.close();

        while (wrongOptions.size() < limit) {
            wrongOptions.add("Nghĩa khác " + Math.random());
        }
        return wrongOptions;
    }

    private void handleAnswer(boolean isCorrect, Button clickedButton) {
        disableAllButtons();
        QuizQuestion currentQ = questionList.get(currentIndex);
        Flashcard currentCard = questionList.get(currentIndex).card;

        if (isCorrect) {
            soundPool.play(sfxCorrect, 1.0f, 1.0f, 0, 0, 1.0f);
            clickedButton.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(R.color.color_easy)));//nếu đúng thì đổi màu của lựa chọn hoặc cảu nút nộp thành màu xanh, chữ trắng
            clickedButton.setTextColor(Color.WHITE);
        } else {
            soundPool.play(sfxWrong, 1.0f, 1.0f, 0, 0, 1.0f);
            clickedButton.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(R.color.color_again)));//sai thì nền thành màu đỏ.
            clickedButton.setTextColor(Color.WHITE);
            cardPassFailMap.put(currentCard.getCardId(), false);

            // logic đổi màu và hiện đáp án đúng
            if (currentQ.type == QuestionType.MULTIPLE_CHOICE) {
                // Trắc nghiệm: Tìm nút chứa đáp án đúng và bôi xanh nó
                Button[] btnArray = {btnOptionA, btnOptionB, btnOptionC, btnOptionD};
                for (Button btn : btnArray) {
                    if (btn.getText().toString().equals(currentCard.getBackMeaning())) {
                        btn.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(R.color.color_easy))); // đổi màu đáp án đúng thành xanh lá.
                        btn.setTextColor(Color.WHITE);
                        break;
                    }
                }
            } else if (currentQ.type == QuestionType.TYPING) {
                // Điền từ: hiện text view chứa đáp án đúng
                tvCorrectAnswerHint.setText("Đáp án đúng: " + currentCard.getFrontWord());
                tvCorrectAnswerHint.setVisibility(View.VISIBLE);
            }
        }

        new Handler(Looper.getMainLooper()).postDelayed(() -> { //tạo một xử lý đồng bộ chạy trên luồng chính sau 1,5 giây
            currentIndex++;
            showQuestion(currentIndex);
        }, 1500);
    }

    private void finishQuizSession() {
        for (Flashcard card : originalDueCards) {
            boolean isPassed = cardPassFailMap.get(card.getCardId());
            int quality = isPassed ? 1 : 0;
            PSR.calculateNextLevel(card, quality);//tính next review date với giá trị quality = 0 và 1 cho tất cả các từ đã ôn
            databaseHelper.saveOrUpdateProgress(card, currentUserId);//đồng bộ các giá trị của thẻ sau khi làm bài lên cloud
        }

        // Lưu bộ đếm số từ đã học hôm nay
        SharedPreferences prefs = getSharedPreferences("AppSettings", MODE_PRIVATE);
        String todayDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        String lastReviewDate = prefs.getString("last_review_date", "");
        int reviewedToday = prefs.getInt("reviewed_today_count", 0);

        // Nếu hôm nay là một ngày mới -> Reset bộ đếm về 0
        if (!todayDate.equals(lastReviewDate)) {
            reviewedToday = 0;
        }

        // Cộng thêm số từ vừa học xong trong phiên này
        reviewedToday += originalDueCards.size();

        // Lưu lại vào appsetting của ứng dụng
        prefs.edit()
                .putString("last_review_date", todayDate)
                .putInt("reviewed_today_count", reviewedToday)
                .apply();

        //Toast.makeText(this, "Tuyệt vời! Bạn đã hoàn thành phiên ôn tập.", Toast.LENGTH_LONG).show();
        View rootView = findViewById(android.R.id.content);
        PandaSnackbar.show(rootView, "Tuyệt vời! Bạn đã hoàn thành phiên ôn tập.", PandaSnackbar.Type.INFO);
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                finish(); // Đóng Activity mượt mà sau khi đọc xong
            }
        }, 2500);
    }

    private void speakWord(Flashcard card) {
        if (card == null) return;
        if (mediaPlayer != null) {//xóa máy phát cũ
            mediaPlayer.release();
            mediaPlayer = null;
        }

        //tạo đường dẫn cục bộ tìm xem có file nào là cardId.mp3 không
        File audioFile = new File(getFilesDir(), card.getCardId() + ".mp3");

        if (audioFile.exists()) {//nều tồn tại thì phát
            try {
                mediaPlayer = new MediaPlayer();
                mediaPlayer.setDataSource(audioFile.getAbsolutePath());
                mediaPlayer.prepare();
                mediaPlayer.start();
                return;
            } catch (Exception e) { e.printStackTrace(); }
        }

        //Trường họp ko có file trong bộ nhớ, nhưng có link của file do api trả về:
        String audioUrl = card.getAudioUrl();
        if (audioUrl != null && !audioUrl.isEmpty()) {
            String secureUrl = audioUrl.replace("http://", "https://");
            try {
                mediaPlayer = new MediaPlayer();
                mediaPlayer.setDataSource(secureUrl);
                mediaPlayer.prepareAsync();
                mediaPlayer.setOnPreparedListener(mp -> mediaPlayer.start());
                mediaPlayer.setOnErrorListener((mp, what, extra) -> {
                    fallbackToTTS(card.getFrontWord());
                    return true;
                });
                downloadAudioAndSave(secureUrl, card.getCardId());
                return;
            } catch (Exception e) { e.printStackTrace(); }
        }

        //Trường hợp từ không có file audio cũng không có link do api trả về, hoặc trường hợp có link nhưng không có mạng
        fallbackToTTS(card.getFrontWord());
    }

    private void fallbackToTTS(String word) {
        if (isTtsReady && word != null) {
            tts.speak(word, TextToSpeech.QUEUE_FLUSH, null, null);//đọc từu hiện tại, bỏ từ cũ đi nếu đang đọc dở
        }
    }

    private void downloadAudioAndSave(String audioUrl, String cardId) {
        if (audioUrl == null || audioUrl.isEmpty()) return;
        String secureUrl = audioUrl.replace("http://", "https://");
        new Thread(() -> {
            try {
                URL url = new URL(secureUrl);
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.connect();
                if (connection.getResponseCode() == HttpURLConnection.HTTP_OK) {//Nếu máy chủ đồng ý thì tải file
                    InputStream input = connection.getInputStream();
                    File audioFile = new File(getFilesDir(), cardId + ".mp3");
                    FileOutputStream output = new FileOutputStream(audioFile);
                    byte[] data = new byte[1024];
                    int count;
                    while ((count = input.read(data)) != -1) {//đọc tối đa 1 kB mỗi lần và ghi vào file audio vừa tạo. biến count đếm số lượng byte thực tế được lấy bởi lệnh read
                        output.write(data, 0, count);
                    }
                    output.flush();
                    output.close();
                    input.close();
                }
            } catch (Exception e) { e.printStackTrace(); }
        }).start();
    }

    private void resetButtonColors() {
        int defaultBgColor = getResources().getColor(R.color.surface);
        int defaultTextColor = getResources().getColor(R.color.on_surface);

        //đạt lại màu nền và màu chữ mặc định cho 4 đáp án
        Button[] btnArray = {btnOptionA, btnOptionB, btnOptionC, btnOptionD};
        for (Button btn : btnArray) {
            btn.setBackgroundTintList(ColorStateList.valueOf(defaultBgColor));
            btn.setTextColor(defaultTextColor);
            btn.setEnabled(true);
        }

        //đặt lại nền xanh chữ trắng cho nút nộp
        btnSubmitTyping.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(R.color.primary)));
        btnSubmitTyping.setTextColor(Color.WHITE);
        btnSubmitTyping.setEnabled(true);

        if (tvCorrectAnswerHint != null) {
            tvCorrectAnswerHint.setVisibility(View.GONE); // Ẩn thông báo đáp án đúng của câu cũ
        }
        etTypingAnswer.setEnabled(true); // Mở khóa ô nhập phòng trường hợp câu trước bị khóa
        etTypingAnswer.setTextColor(defaultTextColor); // Trả lại màu chữ mặc định
    }

    private void disableAllButtons() {
        btnOptionA.setEnabled(false);
        btnOptionB.setEnabled(false);
        btnOptionC.setEnabled(false);
        btnOptionD.setEnabled(false);
        btnSubmitTyping.setEnabled(false);
    }

    private void changePandaAnimation(int questionIndex) {
        if (ivPandaAnimation == null) return;

        // 1. Dừng hoạt ảnh cũ (bắt buộc để giải phóng RAM)
        Drawable currentDrawable = ivPandaAnimation.getDrawable();
        if (currentDrawable instanceof AnimationDrawable) {
            ((AnimationDrawable) currentDrawable).stop();
        }

        // 2. Thuật toán xoay vòng 12 mảng hoạt ảnh
        int animType = questionIndex % 21;

        switch (animType) {
            case 0: ivPandaAnimation.setImageResource(R.drawable.anim_panda_board); break;
            case 1: ivPandaAnimation.setImageResource(R.drawable.anim_panda_carpet); break;
            case 2: ivPandaAnimation.setImageResource(R.drawable.anim_panda_jetpack); break;
            case 3: ivPandaAnimation.setImageResource(R.drawable.anim_panda_mage); break;
            case 4: ivPandaAnimation.setImageResource(R.drawable.anim_panda_pencil); break;
            case 5: ivPandaAnimation.setImageResource(R.drawable.anim_panda_pogo); break;
            case 6: ivPandaAnimation.setImageResource(R.drawable.anim_panda_sack); break;
            case 7: ivPandaAnimation.setImageResource(R.drawable.anim_panda_scouter); break;
            case 8: ivPandaAnimation.setImageResource(R.drawable.anim_panda_sketch); break;
            case 9: ivPandaAnimation.setImageResource(R.drawable.anim_panda_tazan); break;
            case 10: ivPandaAnimation.setImageResource(R.drawable.anim_panda_ufo); break;
            case 11: ivPandaAnimation.setImageResource(R.drawable.anim_panda_warrior); break;
            case 12: ivPandaAnimation.setImageResource(R.drawable.anim_panda_book); break;
            case 13: ivPandaAnimation.setImageResource(R.drawable.anim_panda_butterfly); break;
            case 14: ivPandaAnimation.setImageResource(R.drawable.anim_panda_detective); break;
            case 15: ivPandaAnimation.setImageResource(R.drawable.anim_panda_dragon); break;
            case 16: ivPandaAnimation.setImageResource(R.drawable.anim_panda_origami); break;
            case 17: ivPandaAnimation.setImageResource(R.drawable.anim_panda_ramen); break;
            case 18: ivPandaAnimation.setImageResource(R.drawable.anim_panda_robot); break;
            case 19: ivPandaAnimation.setImageResource(R.drawable.anim_panda_rocket); break;
            case 20: ivPandaAnimation.setImageResource(R.drawable.anim_panda_snail); break;
        }

        // 3. Kích hoạt hoạt ảnh mới lên màn hình
        AnimationDrawable newAnimation = (AnimationDrawable) ivPandaAnimation.getDrawable();
        if (newAnimation != null) {
            newAnimation.start();
        }
    }

    private void startPandaAnimation(){
        // Lấy chiều rộng của màn hình điện thoại
        DisplayMetrics metrics = new DisplayMetrics();
        getWindowManager().getDefaultDisplay().getMetrics(metrics);
        float screenWidth = metrics.widthPixels;

        // Chiều rộng của con gấu trúc
        float pandaWidth = 100 * getResources().getDisplayMetrics().density;

        // Cho con gấu chạy từ lề trái sang phải
        ValueAnimator animator = ValueAnimator.ofFloat(-pandaWidth, screenWidth);
        animator.setDuration(12000);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new LinearInterpolator()); // LinearInterpolator giúp con gấu bò tốc độ bth, không bị giật hay tăng tốc, giảm tốc

        animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(@NonNull ValueAnimator animation) {
                // Cập nhật tọa độ x liên tục cho panda
                float value = (float) animation.getAnimatedValue();
                if (ivPandaAnimation != null) {
                    ivPandaAnimation.setTranslationX(value);
                }
            }
        });

        animator.start();
    }

    @Override
    public void onInit(int status) {
        if (status == TextToSpeech.SUCCESS) {
            int result = tts.setLanguage(Locale.US);
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                //Toast.makeText(this, "Điện thoại không hỗ trợ gói giọng nói tiếng Anh!", Toast.LENGTH_SHORT).show();
                View rootView = findViewById(android.R.id.content);
                PandaSnackbar.show(rootView, "Điện thoại không hỗ trợ gói giọng nói tiếng Anh!", PandaSnackbar.Type.ERROR);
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
        if(soundPool != null){
            soundPool.release();
            soundPool = null;
        }
        super.onDestroy();
    }
    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if(ev.getAction() == MotionEvent.ACTION_DOWN){
            View view = getCurrentFocus();
            if(view instanceof EditText){
                Rect outRect = new Rect();
                view.getGlobalVisibleRect(outRect);
                if(!outRect.contains((int) ev.getRawX(), (int) ev.getRawX())){
                    KeyboardUtils.hideKeyboard(this);
                    view.clearFocus();
                }
            }
        }
        return super.dispatchTouchEvent(ev);
    }
}