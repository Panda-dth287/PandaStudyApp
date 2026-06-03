package com.example.spacedrepetitionapp.ui.activities;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.SoundPool;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.spacedrepetitionapp.R;
import com.example.spacedrepetitionapp.database.DatabaseHelper;
import com.example.spacedrepetitionapp.models.Flashcard;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

public class Millionaire extends AppCompatActivity implements View.OnClickListener {
    private TextView tvTimer, tvPrize, tvQuestionNo, tvQuestionWord;
    private ImageView btnBack, btnRules;
    private MaterialButton btnAnswerA, btnAnswerB, btnAnswerC, btnAnswerD, btnHelp5050, btnHelpCall;
    private MaterialButton[] answerButtons;

    private DatabaseHelper databaseHelper;
    private List<Flashcard> quizWordsList = new ArrayList<>();
    private int currentIndex = 0;
    private String correctAnsswer = "";

    private boolean is5050Used = false;
    private boolean isCallUsed = false;

    private final String[] PRIZE_POOL = {"$100", "$200", "$300", "$500", "$1,000", "$2,000", "$4,000", "$8,000", "$16,000", "$32,000"};

    // Quản lý Timer
    private CountDownTimer countDownTimer;
    private static final long TIME_PER_QUESTION = 31000; // 30s + 1s delay

    // Quản lý Âm thanh
    private MediaPlayer bgmPlayer, victoryPlayer, defeatPlayer; //dùng để phát nhạc nền
    private SoundPool soundPool;   //dùng để phát SFX
    private int sfxCorrect, sfxWrong, sfxTimeTick, sfxHelp, sfxTimeOut, sfxWinning;
    private long timeLeftInMillis = TIME_PER_QUESTION; // Biến lưu thời gian còn lại

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_millionaire);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.millionaire_activity), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        databaseHelper = DatabaseHelper.getInstance(this);
        findViews();
        addEvents();
        setupAudio();
        loadSessionWords();
    }

    private void findViews() {
        tvPrize = findViewById(R.id.tvPrize);
        tvTimer = findViewById(R.id.tvTimer);
        tvQuestionNo = findViewById(R.id.tvQuestionNo);
        tvQuestionWord = findViewById(R.id.tvQuestionWord);

        btnBack = findViewById(R.id.btnBack);
        btnRules = findViewById(R.id.btnRules);

        btnAnswerA = findViewById(R.id.btnAnswerA);
        btnAnswerB = findViewById(R.id.btnAnswerB);
        btnAnswerC = findViewById(R.id.btnAnswerC);
        btnAnswerD = findViewById(R.id.btnAnswerD);

        btnHelp5050 = findViewById(R.id.btnHelp5050);
        btnHelpCall = findViewById(R.id.btnHelpCall);
    }

    private void addEvents() {
        btnBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        answerButtons = new MaterialButton[]{btnAnswerA, btnAnswerB, btnAnswerC, btnAnswerD};

        // Gắn sự kiện click
        for (MaterialButton btn : answerButtons) {
            btn.setOnClickListener(this);
        }
        btnHelpCall.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                handleCall();
            }
        });
        btnHelp5050.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                handle5050();
            }
        });
        btnRules.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showRulesDialog();
            }
        });
    }

    private void setupAudio() {
        bgmPlayer = MediaPlayer.create(this, R.raw.nhac_nen_millionaire);

        if (bgmPlayer != null) {
            bgmPlayer.setLooping(true);
            bgmPlayer.start();
        }

        AudioAttributes audioAttributes = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
        soundPool = new SoundPool.Builder().setMaxStreams(5).setAudioAttributes(audioAttributes).build();

        sfxCorrect = soundPool.load(this, R.raw.sfx_correct, 1);
        sfxWrong = soundPool.load(this, R.raw.sfx_wrong, 1);
        sfxTimeTick = soundPool.load(this, R.raw.sfx_tick, 1);
        sfxHelp = soundPool.load(this, R.raw.hint, 1);
        sfxTimeOut = soundPool.load(this, R.raw.time_out, 1);
    }

    private void loadSessionWords() {
        String uid = FirebaseAuth.getInstance().getUid();

        String query = "Select F.frontWord, F.backMeaning, F.example " +
                "from Flashcard F join Userprogress P on F.cardId = P.cardId " +
                "where P.userId = ? and P.status != 'New' " +
                "order by random() limit 10";

        Cursor cursor = databaseHelper.getReadableDatabase().rawQuery(query, new String[]{uid});
        quizWordsList.clear();

        if (cursor.moveToFirst()) {
            do {
                Flashcard card = new Flashcard();
                card.setFrontWord(cursor.getString(0));
                card.setBackMeaning(cursor.getString(1));
                card.setExample(cursor.getString(2));
                quizWordsList.add(card);
            } while (cursor.moveToNext());
            cursor.close();
        }
        if (quizWordsList.isEmpty()) {
            finish();
            return;
        }
        currentIndex = 0;
        // Reset trạng thái quyền trợ giúp cho hiệp mới
        is5050Used = false;
        isCallUsed = false;
        btnHelp5050.setEnabled(true);
        btnHelpCall.setEnabled(true);
        btnHelp5050.setAlpha(1.0f); // Phục hồi độ sáng
        btnHelpCall.setAlpha(1.0f); // Phục hồi độ sáng

        showQuestion();
    }

    private void showQuestion() {
        resetButtonStyles();

        Flashcard currentCard = quizWordsList.get(currentIndex);

        tvQuestionNo.setText("Câu hỏi " + (currentIndex + 1) + " / " + quizWordsList.size());
        tvPrize.setText(currentIndex > 0 ? PRIZE_POOL[currentIndex - 1] : "$0");
        tvQuestionWord.setText(currentCard.getFrontWord());

        correctAnsswer = currentCard.getBackMeaning();

        List<String> options = databaseHelper.getWrongMeanings(3, correctAnsswer);
        options.add(correctAnsswer);
        Collections.shuffle(options);

        String[] prefix = {"A. ", "B. ", "C. ", "D. "};
        for (int i = 0; i < 4; i++) {
            answerButtons[i].setText(prefix[i] + options.get(i));
            answerButtons[i].setTag(options.get(i)); // Cất nghĩa gốc vào Tag để so sánh
            answerButtons[i].setVisibility(View.VISIBLE); // Đảm bảo hiện lại nếu câu trước bị ẩn bởi 50:50
        }

        timeLeftInMillis = TIME_PER_QUESTION;
        startTimer();

    }

    private void resetButtonStyles() {
        for (MaterialButton btn : answerButtons) {
            btn.setTextColor(getResources().getColor(R.color.on_surface));
            btn.setBackgroundTintList(ColorStateList.valueOf(android.graphics.Color.TRANSPARENT));
            btn.setEnabled(true);
        }
        btnHelp5050.setEnabled(!is5050Used);
        btnHelpCall.setEnabled(!isCallUsed);
    }

    private void handle5050() {
        if (is5050Used)
            return;
        soundPool.play(sfxHelp, 1.0f, 1.0f, 0, 0, 1.0f);

        is5050Used = true;
        btnHelp5050.setEnabled(false);
        btnHelp5050.setAlpha(0.5f);

        List<MaterialButton> wrongButtons = new ArrayList<>();
        for (MaterialButton btn : answerButtons) {
            if (!btn.getTag().toString().equals(correctAnsswer))
                wrongButtons.add(btn);
        }
        Collections.shuffle(wrongButtons);
        wrongButtons.get(0).setVisibility(View.GONE);
        wrongButtons.get(0).setEnabled(false); // Khóa luôn cho chắc chắn
        wrongButtons.get(1).setVisibility(View.GONE);
        wrongButtons.get(1).setEnabled(false);
    }

    private void handleCall() {
        if (isCallUsed)
            return;
        soundPool.play(sfxHelp, 1.0f, 1.0f, 0, 0, 1.0f);

        isCallUsed = true;
        btnHelpCall.setEnabled(false);
        btnHelpCall.setAlpha(0.5f);

        Flashcard card = quizWordsList.get(currentIndex);
        String example = card.getExample();
        if (example == null || example.trim().isEmpty())
            example = "Không có ví dụ đi kèm cho từ này!";

        View dialogView = getLayoutInflater().inflate(R.layout.dialog_millionaire_help_call, null);
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setView(dialogView);
        builder.setCancelable(false);

        AlertDialog alertDialog = builder.create();
        if (alertDialog.getWindow() != null) {
            alertDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        TextView tvCallMessage = dialogView.findViewById(R.id.tvCallMessage);
        MaterialButton btnCloseCall = dialogView.findViewById(R.id.btnCloseCall);

        tvCallMessage.setText("Gấu trúc đang chia sẻ ngữ cảnh:\n\n\"" + example + "\"");
        btnCloseCall.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                alertDialog.dismiss();
            }
        });
        alertDialog.show();
    }

    private void startTimer() {
        if (countDownTimer != null)
            countDownTimer.cancel();
        countDownTimer = new CountDownTimer(timeLeftInMillis, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                timeLeftInMillis = millisUntilFinished;
                int secondLeft = (int) millisUntilFinished / 1000;
                tvTimer.setText(secondLeft + "");

                if (secondLeft <= 10) {
                    tvTimer.setTextColor(getResources().getColor(R.color.color_again));
                    soundPool.play(sfxTimeTick, 1.0f, 1.0f, 0, 0, 1.0f);
                } else {
                    tvTimer.setTextColor(getResources().getColor(R.color.primary_variant));
                }
            }

            @Override
            public void onFinish() {
                timeLeftInMillis = 0;
                tvTimer.setText("0");
                handleTimeOut();
            }
        }.start();
    }

    private void handleTimeOut() {
        if (bgmPlayer != null) {
            bgmPlayer.pause();   // TẠM DỪNG thay vì stop
            bgmPlayer.seekTo(0);
        }

        soundPool.play(sfxTimeOut, 1.0f, 1.0f, 0, 0, 1.0f);

        disableAllButtons();

        highlightCorrectAnswer();

        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                showEndDialog("HẾT GIỜ!", "Thời gian suy nghĩ đã cạn.\nBạn nhận phần thưởng: " + tvPrize.getText().toString());
                defeatPlayer = MediaPlayer.create(Millionaire.this, R.raw.altp_losing);
                if (defeatPlayer != null) {
                    defeatPlayer.start();
                }
            }
        }, 3000);
    }

    @Override
    public void onClick(View v) {
        if (countDownTimer != null)
            countDownTimer.cancel();
        disableAllButtons();

        MaterialButton clickedButton = (MaterialButton) v;
        String selectedAnswer = (String) clickedButton.getTag();

        if (selectedAnswer.equals(correctAnsswer)) {
            soundPool.play(sfxCorrect, 1.0f, 1.0f, 0, 0, 1.0f);
            clickedButton.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(R.color.primary)));
            clickedButton.setTextColor(getResources().getColor(R.color.white));

            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (currentIndex < quizWordsList.size() - 1) {
                        currentIndex++;
                        showQuestion();
                    } else {
                        showEndDialog("VÔ ĐỊCH !!", "Chúc mừng bạn đã vượt qua câu số " + String.valueOf(currentIndex + 1) + " và ôm trọn tiền thưởng: " + PRIZE_POOL[currentIndex]);
                        if (bgmPlayer != null) {
                            bgmPlayer.pause();   // Tạm dừng nhạc nền kịch tính
                            bgmPlayer.seekTo(0);
                        }
                        victoryPlayer = MediaPlayer.create(Millionaire.this, R.raw.altp_winning);
                        if (victoryPlayer != null) {
                            victoryPlayer.start();
                        }
                    }
                }
            }, 1500);
        } else {
            soundPool.play(sfxWrong, 1.0f, 1.0f, 0, 0, 1.0f);
            clickedButton.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(R.color.color_again)));
            clickedButton.setTextColor(getResources().getColor(R.color.white));

            highlightCorrectAnswer();

            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                @Override
                public void run() {
                    showEndDialog("GAME OVER", "Rất tiếc, câu trả lời không chính xác!\nBạn dừng cuộc chơi với mốc phần thưởng: " + tvPrize.getText().toString());
                    if (bgmPlayer != null) {
                        bgmPlayer.pause();   // Tạm dừng nhạc nền kịch tính
                        bgmPlayer.seekTo(0);
                    }
                    defeatPlayer = MediaPlayer.create(Millionaire.this, R.raw.altp_losing);
                    if (defeatPlayer != null) {
                        defeatPlayer.start();
                    }
                }
            }, 2000);
        }
    }

    private void showEndDialog(String title, String message) {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_millionaire_end, null);
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setView(dialogView);
        builder.setCancelable(false);

        AlertDialog alertDialog = builder.create();
        if (alertDialog.getWindow() != null) {
            alertDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        TextView tvDialogTitle = dialogView.findViewById(R.id.tvDialogTitle), tvDialogMessage = dialogView.findViewById(R.id.tvDialogMessage);
        MaterialButton btnPlayAgain = dialogView.findViewById(R.id.btnPlayAgain), btnExit = dialogView.findViewById(R.id.btnExit);
        ImageView imgPandaResult = dialogView.findViewById(R.id.imgPandaResult);
        LinearLayout layoutHeader = dialogView.findViewById(R.id.layoutHeader);

        tvDialogTitle.setText(title);
        tvDialogMessage.setText(message);

        if (title.equals("GAME OVER") || title.equals("HẾT GIỜ!")) {
            layoutHeader.setBackgroundResource(R.color.color_again);
            btnPlayAgain.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(R.color.color_again)));
            imgPandaResult.setImageResource(R.drawable.panda_sad);
        } else {
            layoutHeader.setBackgroundResource(R.color.primary);
            btnPlayAgain.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(R.color.primary)));
            imgPandaResult.setImageResource(R.drawable.panda_happy);
        }

        btnPlayAgain.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                alertDialog.dismiss();
                loadSessionWords();

                if (victoryPlayer != null) {
                    victoryPlayer.release();
                    victoryPlayer = null;
                }

                if (defeatPlayer != null) {
                    defeatPlayer.release();
                    defeatPlayer = null;
                }

                if (bgmPlayer != null) {
                    bgmPlayer.start(); // Lúc này dùng start() vô tư vì nó chỉ đang bị pause
                }

            }
        });
        btnExit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                alertDialog.dismiss();
                finish();
            }
        });

        alertDialog.show();
    }

    private void highlightCorrectAnswer() {
        for (MaterialButton btn : answerButtons) {
            if (btn.getTag().equals(correctAnsswer)) {
                btn.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(R.color.primary)));
                btn.setTextColor(getResources().getColor(R.color.white));
            }
        }
    }

    private void disableAllButtons() {
        for (MaterialButton btn : answerButtons) {
            btn.setEnabled(false);
        }
        btnHelpCall.setEnabled(false);
        btnHelp5050.setEnabled(false);
    }

    private void pauseTimer() {
        if (countDownTimer != null) {
            countDownTimer.cancel(); // Hủy đồng hồ hiện tại (thời gian đã được lưu trong biến timeLeftInMillis)
        }
    }

    private void showRulesDialog() {
        pauseTimer(); // BƯỚC 1: Tạm dừng đồng hồ ngay lập tức

        View dialogView = getLayoutInflater().inflate(R.layout.dialog_game_rules, null);
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setView(dialogView);
        builder.setCancelable(false); // Bắt buộc bấm "Đã hiểu" mới thoát được

        AlertDialog alertDialog = builder.create();
        if (alertDialog.getWindow() != null) {
            alertDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        TextView tvRuleObjective = dialogView.findViewById(R.id.tvRuleObjective);
        TextView tvRuleContent = dialogView.findViewById(R.id.tvRuleContent);
        MaterialButton btnGotIt = dialogView.findViewById(R.id.btnGotIt);

        tvRuleObjective.setText("Vượt qua 10 câu hỏi từ vựng để giành $32,000!");
        tvRuleContent.setText("• Chọn đáp án đúng (A, B, C, D) trong 30 giây.\n• Sai hoặc hết giờ sẽ dừng cuộc chơi.\n\nQuyền trợ giúp:\n🌟 50:50: Loại bỏ 2 đáp án sai.\n🌟 Gọi điện: Nhận 1 câu ví dụ.");

        btnGotIt.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                alertDialog.dismiss();
                startTimer(); // BƯỚC 2: Khôi phục lại đồng hồ khi đóng hộp thoại
            }
        });

        alertDialog.show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (countDownTimer != null)
            countDownTimer.cancel();

        if (bgmPlayer != null) {
            bgmPlayer.stop();
            bgmPlayer.release();
            bgmPlayer = null;
        }
        if (victoryPlayer != null) {
            victoryPlayer.stop();
            victoryPlayer.release();
            victoryPlayer = null;
        }
        if (defeatPlayer != null) {
            defeatPlayer.stop();
            defeatPlayer.release();
            defeatPlayer = null;
        }
        if (soundPool != null) {
            soundPool.release();
            soundPool = null;
        }
    }
}