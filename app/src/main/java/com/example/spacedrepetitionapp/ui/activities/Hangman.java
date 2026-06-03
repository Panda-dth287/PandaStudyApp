package com.example.spacedrepetitionapp.ui.activities;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.SoundPool;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.GridLayout;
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
import com.example.spacedrepetitionapp.utils.PandaSnackbar;
import com.google.android.flexbox.FlexboxLayout;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;

import java.util.ArrayList;
import java.util.List;

public class Hangman extends AppCompatActivity {
    private TextView tvHint;
    private ImageView btnBack, ivHangman, btnRules;
    private FlexboxLayout gridKeyboard, layoutWordDisplay;
    private LinearLayout layoutLives;

    private List<Flashcard> sessionWordsList = new ArrayList<>();
    private int currentIndex = 0;

    private String currentWord = "";
    private char[] displayWord;
    private int mistakes = 0;
    private static final int MAX_MISTAKES = 6;

    private int[] hangmanImages = {R.drawable.hangman_0, R.drawable.hangman_1, R.drawable.hangman_2, R.drawable.hangman_3, R.drawable.hangman_4, R.drawable.hangman_5, R.drawable.hangman_6};

    private SoundPool soundPool;
    private int sfxWin, sfxLose, sfxWrong, sfxCorrect, sfxPluck;
    private MediaPlayer bgm;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_hangman);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.hangman_activity), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        findViews();
        addEvents();
        setupAudio();
        loadSessionWord();
    }

    private void findViews() {
        tvHint = findViewById(R.id.tvHint);
        layoutLives = findViewById(R.id.layoutLives);
        layoutWordDisplay = findViewById(R.id.layoutWordDisplay);
        btnBack = findViewById(R.id.btnBack);
        btnRules = findViewById(R.id.btnRules);
        ivHangman = findViewById(R.id.ivHangman);
        gridKeyboard = findViewById(R.id.gridKeyboard);
    }

    private void addEvents() {
        btnBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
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
        AudioAttributes audioAttributes = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
        soundPool = new SoundPool.Builder().setMaxStreams(5).setAudioAttributes(audioAttributes).build();

        sfxWin = soundPool.load(this, R.raw.sfx_winning_game, 1);
        sfxLose = soundPool.load(this, R.raw.sfx_game_over, 1);
        sfxWrong = soundPool.load(this, R.raw.sfx_wrong, 1);
        sfxCorrect = soundPool.load(this, R.raw.sfx_correct, 1);
        sfxPluck = soundPool.load(this, R.raw.sfx_pop, 1);

        bgm = MediaPlayer.create(this, R.raw.hangman_bgm);
        if(bgm!=null){
            bgm.setLooping(true);
            bgm.start();
        }
    }

    private void loadSessionWord() {
        String uid = FirebaseAuth.getInstance().getUid();
        DatabaseHelper db = DatabaseHelper.getInstance(this);

        String query = "SELECT F.frontWord, F.backMeaning FROM Flashcard F JOIN UserProgress P ON F.cardId = P.cardId WHERE P.userId = ? AND P.status != 'New' ORDER BY RANDOM() LIMIT 10";
        Cursor cursor = db.getReadableDatabase().rawQuery(query, new String[]{uid});

        sessionWordsList.clear();
        if (cursor != null && cursor.moveToFirst()) {
            do {
                Flashcard flashcard = new Flashcard();
                flashcard.setFrontWord(cursor.getString(cursor.getColumnIndexOrThrow("frontWord")));
                flashcard.setBackMeaning(cursor.getString(cursor.getColumnIndexOrThrow("backMeaning")));
                sessionWordsList.add(flashcard);
            } while (cursor.moveToNext());
        }
        if (sessionWordsList.isEmpty()) {
            finish();
            return;
        }
        currentIndex = 0;
        startNewGame();
    }

    private void startNewGame() {
        if (currentIndex >= sessionWordsList.size()) return;
        Flashcard flashcard = sessionWordsList.get(currentIndex);
        currentWord = flashcard.getFrontWord().toUpperCase().trim();
        String meaning = flashcard.getBackMeaning();

        mistakes = 0;
        ivHangman.setImageResource(hangmanImages[0]);
        updateHeartsDisplay();
        tvHint.setText(meaning);

        displayWord = new char[currentWord.length()];
        for (int i = 0; i < displayWord.length; i++) {
            displayWord[i] = (currentWord.charAt(i) == ' ') ? ' ' : '_';
        }

        int buttonSize = (int) (40 * getResources().getDisplayMetrics().density); // Kích thước nút 40dp
        int margin = (int) (4 * getResources().getDisplayMetrics().density);      // Lề 4dp

        updateWordDisplay();

        gridKeyboard.removeAllViews();

        for (char i = 'A'; i <= 'Z'; i++) {
            MaterialButton btn = new MaterialButton(this);

            btn.setText(String.valueOf(i));
            btn.setTextSize(16f);

            btn.setPadding(0, 0, 0, 0);
            btn.setGravity(Gravity.CENTER);
            btn.setIncludeFontPadding(false);

            btn.setCornerRadius((int) (8 * getResources().getDisplayMetrics().density)); // Bo góc 8dp
            btn.setElevation(4 * getResources().getDisplayMetrics().density); // Bóng đổ 4dp

            btn.setBackgroundTintList(android.content.res.ColorStateList.valueOf(getResources().getColor(R.color.primary)));
            btn.setTextColor(getResources().getColor(R.color.background));

            FlexboxLayout.LayoutParams params = new FlexboxLayout.LayoutParams(buttonSize, buttonSize);
            params.setMargins(margin, margin, margin, margin);
            btn.setLayoutParams(params);

            char guessedChar = i;
            btn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    btn.setEnabled(false);
                    checkLetter(guessedChar);
                    btn.setAlpha(0.5f);
                }
            });
            gridKeyboard.addView(btn);
        }
    }

    private void checkLetter(char guessChar) {
        boolean isCorrect = false;
        for (int i = 0; i < currentWord.length(); i++) {
            if (guessChar == currentWord.charAt(i)) {
                displayWord[i] = guessChar;
                isCorrect = true;
            }
        }

        if (isCorrect) {
            updateWordDisplay();
            soundPool.play(sfxCorrect, 1, 1, 0, 0, 1);

            if (String.valueOf(displayWord).equals(currentWord)) {
                showResultDialog("ĐÚNG RỒI!", "Bạn đã thành công giải cứu người yêu cũ của bạn!");
                soundPool.play(sfxWin, 1, 1, 0, 0, 1);
            }
        } else {
            mistakes++;
            updateHeartsDisplay();
            soundPool.play(sfxWrong, 1, 1, 0, 0, 1);
            ivHangman.setImageResource(hangmanImages[mistakes]);
            soundPool.play(sfxPluck, 1, 1, 0, 0, 1);

            if (mistakes >= MAX_MISTAKES) {
                showResultDialog("GAME OVER", "Rất tiếc! Từ đúng là: " + currentWord);
                soundPool.play(sfxLose, 1, 1, 0, 0, 1);
            }
        }
    }

    private void updateWordDisplay() {
        layoutWordDisplay.removeAllViews(); // Xóa các ô chữ cũ

        int tileSize = (int) (36 * getResources().getDisplayMetrics().density); // Kích thước ô chữ 36dp
        int margin = (int) (4 * getResources().getDisplayMetrics().density);

        for (int i = 0; i < currentWord.length(); i++) {
            TextView tile = new TextView(this);
            tile.setTextSize(20f);
            tile.setGravity(Gravity.CENTER);
            tile.setTypeface(null, Typeface.BOLD);

            FlexboxLayout.LayoutParams params = new FlexboxLayout.LayoutParams(tileSize, tileSize);
            params.setMargins(margin, margin, margin, margin);
            tile.setLayoutParams(params);

            if (currentWord.charAt(i) == ' ')
                tile.setVisibility(View.INVISIBLE);
            else {
                char currentChar = displayWord[i];
                if (currentChar == '_'){
                    //Nếu chữ chưa được đoán
                    tile.setBackgroundResource(R.drawable.bg_tile);//Viền xám
                    tile.setText("");
                }else{
                    // Chữ đã được đoán trúng -> viền xanh
                    GradientDrawable gd = new GradientDrawable();
                    gd.setColor(getResources().getColor(R.color.surface));
                    gd.setCornerRadius(4 * getResources().getDisplayMetrics().density);
                    gd.setStroke(6, getResources().getColor(R.color.primary)); // Viền xanh 6px
                    tile.setBackground(gd);

                    tile.setText(String.valueOf(currentChar));
                    tile.setTextColor(getResources().getColor(R.color.primary));
                }
            }
            layoutWordDisplay.addView(tile);
        }
    }

    private void updateHeartsDisplay() {
        layoutLives.removeAllViews();
        int heartSize = (int) (32 * getResources().getDisplayMetrics().density);
        int margin = (int) (4 * getResources().getDisplayMetrics().density);

        int remainingLives = MAX_MISTAKES - mistakes;

        for (int i = 0; i < MAX_MISTAKES; i++) {
            ImageView heart = new ImageView(this);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(heartSize, heartSize);
            params.setMargins(margin, 0, margin, 0);
            heart.setLayoutParams(params);

            if (i < remainingLives) {
                // Trái tim còn đỏ
                heart.setImageResource(R.drawable.ic_heart_full);
            } else {
                // Trái tim đã mất
                heart.setImageResource(R.drawable.ic_heart_broke);
            }
            layoutLives.addView(heart);
        }
    }

    private void showResultDialog(String title, String message) {
        for (int i = 0; i < gridKeyboard.getChildCount(); i++) {
            gridKeyboard.getChildAt(i).setEnabled(false);
        }

        boolean isWin = title.equals("ĐÚNG RỒI!");
        boolean isEnd = (currentIndex == sessionWordsList.size() - 1);

        String btnPositiveText;
        String finalTitle;
        String finalMessage = message;

        if(!isWin){
            //Trường hợp trả lời sai
            finalTitle = "GAME OVER";
            btnPositiveText = "Chơi lại từ đầu";
        }else{
            //Trường hợp trả lời đúng
            if(isEnd){
                //Xong 10 câu
                finalTitle = "HOÀN THÀNH HIỆP CHƠI!!";
                finalMessage += "\nBạn đã xong 10 từ. Tiếp tục chứ?";
                btnPositiveText = "Chơi hiệp mới";
            }else {
                //Chưa xong 10 câu
                finalTitle = "ĐÚNG RỒI!";
                btnPositiveText = "Câu kế tiếp";
            }
        }

        View dialogView = getLayoutInflater().inflate(R.layout.dialog_hangman_end, null);
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setView(dialogView);
        builder.setCancelable(false);

        AlertDialog alertDialog = builder.create();
        if(alertDialog.getWindow() != null){
            alertDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        LinearLayout layoutHeader = dialogView.findViewById(R.id.layoutHeader);
        TextView tvDialogTitle = dialogView.findViewById(R.id.tvDialogTitle);
        ImageView imgPandaResult = dialogView.findViewById(R.id.imgPandaResult);
        TextView tvDialogMessage = dialogView.findViewById(R.id.tvDialogMessage);
        MaterialButton btnExit = dialogView.findViewById(R.id.btnExit);
        MaterialButton btnNext = dialogView.findViewById(R.id.btnNext);

        tvDialogTitle.setText(finalTitle);
        tvDialogMessage.setText(finalMessage);
        btnNext.setText(btnPositiveText);

        if (!isWin) {
            // Thua: Header đỏ, Gấu buồn
            layoutHeader.setBackgroundResource(R.color.color_again);
            imgPandaResult.setImageResource(R.drawable.panda_sad);
            btnNext.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(R.color.color_again)));

        } else if (isEnd) {
            // Thắng + Vượt qua câu 10: Header Xanh, Gấu vui
            layoutHeader.setBackgroundResource(R.color.primary);
            imgPandaResult.setImageResource(R.drawable.panda_happy);
            btnNext.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(R.color.primary)));

        } else {
            // Thắng câu lẻ: Header xanh dương
            layoutHeader.setBackgroundResource(R.color.color_good);
            imgPandaResult.setImageResource(R.drawable.panda_like);
            btnNext.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(R.color.color_good)));
        }

        btnNext.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                alertDialog.dismiss();
                if (!isWin) {
                    // NẾU THUA -> Gọi loadSessionWord() để làm mới từ câu 1
                    loadSessionWord();
                } else if (isEnd) {
                    // NẾU THẮNG + HẾT 10 CẦU -> Tải 10 câu mới
                    loadSessionWord();
                } else {
                    // NẾU THẮNG + CHƯA HẾT -> Chuyển câu tiếp theo
                    currentIndex++;
                    startNewGame();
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

    private void showRulesDialog(){
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_game_rules, null);
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setView(dialogView);
        builder.setCancelable(false);

        AlertDialog alertDialog = builder.create();
        if(alertDialog.getWindow() != null){
            alertDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        MaterialButton btnGotIt = dialogView.findViewById(R.id.btnGotIt);

        btnGotIt.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                alertDialog.dismiss();
            }
        });

        alertDialog.show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (soundPool != null) {
            soundPool.release();
            soundPool = null;
        }
        if(bgm != null){
            bgm.stop();
            bgm.release();
            bgm = null;
        }
    }
}