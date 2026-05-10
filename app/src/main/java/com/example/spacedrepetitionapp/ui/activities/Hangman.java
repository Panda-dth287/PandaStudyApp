package com.example.spacedrepetitionapp.ui.activities;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.database.Cursor;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.ImageView;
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
import com.google.android.flexbox.FlexboxLayout;
import com.google.firebase.auth.FirebaseAuth;

import java.util.ArrayList;
import java.util.List;

public class Hangman extends AppCompatActivity {
    private TextView tvHint, tvMistakes, tvWordDisplay;
    private ImageView btnBack, ivHangman;
    private FlexboxLayout gridKeyboard;

    private List<Flashcard>sessionWordsList = new ArrayList<>();
    private int currentIndex = 0;

    private String currentWord = "";
    private char[] displayWord;
    private int mistakes = 0;
    private static final int MAX_MISTAKES = 6;

    private int []hangmanImages = {R.drawable.hangman_0, R.drawable.hangman_1, R.drawable.hangman_2, R.drawable.hangman_3, R.drawable.hangman_4, R.drawable.hangman_5, R.drawable.hangman_6};

    private SoundPool soundPool;
    private int sfxWin, sfxLose, sfxWrong, sfxCorrect, sfxPluck;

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
        setupSoundPool();
        loadSessionWord();
    }
    private void findViews(){
        tvHint = findViewById(R.id.tvHint);
        tvMistakes = findViewById(R.id.tvMistakes);
        tvWordDisplay = findViewById(R.id.tvWordDisplay);
        btnBack = findViewById(R.id.btnBack);
        ivHangman = findViewById(R.id.ivHangman);
        gridKeyboard = findViewById(R.id.gridKeyboard);
    }

    private void addEvents(){
        btnBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }

    private void setupSoundPool(){
        AudioAttributes audioAttributes = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
        soundPool = new SoundPool.Builder().setMaxStreams(5).setAudioAttributes(audioAttributes).build();

        sfxWin = soundPool.load(this, R.raw.sfx_winning_game, 1);
        sfxLose = soundPool.load(this, R.raw.sfx_game_over, 1);
        sfxWrong = soundPool.load(this, R.raw.sfx_wrong, 1);
        sfxCorrect = soundPool.load(this, R.raw.sfx_correct, 1);
        sfxPluck = soundPool.load(this, R.raw.sfx_pop, 1);
    }

    private void loadSessionWord(){
        String uid = FirebaseAuth.getInstance().getUid();
        DatabaseHelper db = DatabaseHelper.getInstance(this);

        String query = "SELECT F.frontWord, F.backMeaning FROM Flashcard F JOIN UserProgress P ON F.cardId = P.cardId WHERE P.userId = ? AND P.status != 'New' ORDER BY RANDOM() LIMIT 10";
        Cursor cursor = db.getReadableDatabase().rawQuery(query, new String[]{uid});

        sessionWordsList.clear();
        if(cursor!=null && cursor.moveToFirst()){
            do {
                Flashcard flashcard = new Flashcard();
                flashcard.setFrontWord(cursor.getString(cursor.getColumnIndexOrThrow("frontWord")));
                flashcard.setBackMeaning(cursor.getString(cursor.getColumnIndexOrThrow("backMeaning")));
                sessionWordsList.add(flashcard);
            }while (cursor.moveToNext());
        }
        if(sessionWordsList.isEmpty()){
            Toast.makeText(this, "Bạn chưa học từ nào cả! Hãy làm quen với vài từ vựng mới trước khi chơi game nhé.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        currentIndex = 0;
        startNewGame();
    }

    private void startNewGame(){
        if(currentIndex >= sessionWordsList.size()) return;
        Flashcard flashcard = sessionWordsList.get(currentIndex);
        currentWord = flashcard.getFrontWord().toUpperCase().trim();
        String meaning = flashcard.getBackMeaning();

        mistakes = 0;
        ivHangman.setImageResource(hangmanImages[0]);
        tvMistakes.setText("Lỗi: 0/" + MAX_MISTAKES);
        tvHint.setText("Gợi ý: " + meaning);

        displayWord = new char[currentWord.length()];
        for(int i = 0; i < displayWord.length; i++){
            displayWord[i] = (currentWord.charAt(i) == ' ') ? ' ' : '_';
        }

        int buttonSize = (int) (40 * getResources().getDisplayMetrics().density); // Kích thước nút 40dp
        int margin = (int) (4 * getResources().getDisplayMetrics().density);      // Lề 4dp

        updateWordDisplay();

        gridKeyboard.removeAllViews();

        for(char i = 'A' ; i <= 'Z' ; i++){
            Button btn = new Button(this);

            btn.setText(String.valueOf(i));
            btn.setTextSize(16f);

            btn.setPadding(0, 0, 0, 0);
            btn.setGravity(Gravity.CENTER);
            btn.setIncludeFontPadding(false);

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

    private void checkLetter(char guessChar){
        boolean isCorrect = false;
        for(int i = 0; i< currentWord.length(); i++){
            if(guessChar == currentWord.charAt(i)){
                displayWord[i] = guessChar;
                isCorrect = true;
            }
        }

        if(isCorrect){
            updateWordDisplay();
            soundPool.play(sfxCorrect, 1, 1, 0, 0, 1);

            if(String.valueOf(displayWord).equals(currentWord)){
                showResultDialog("ĐÚNG RỒI!", "Bạn đã cứu thành công người yêu cũ của bạn!");
                soundPool.play(sfxWin, 1, 1, 0, 0, 1);
            }
        }else{
            mistakes++;
            tvMistakes.setText("Lỗi: " + mistakes + "/" + MAX_MISTAKES);
            soundPool.play(sfxWrong, 1, 1, 0, 0, 1);
            ivHangman.setImageResource(hangmanImages[mistakes]);
            soundPool.play(sfxPluck, 1, 1, 0, 0, 1);

            if(mistakes>=MAX_MISTAKES){
                showResultDialog("GAME OVER", "Rất tiếc! Từ đúng là: " + currentWord);
                soundPool.play(sfxLose, 1, 1, 0, 0, 1);
            }
        }
    }

    private void updateWordDisplay(){
        StringBuilder sb = new StringBuilder();
        for(char c : displayWord)
            sb.append(c).append(" ");
        tvWordDisplay.setText(sb.toString().trim());
    }

    private void showResultDialog(String title, String message){
        for (int i = 0; i < gridKeyboard.getChildCount(); i++) {
            gridKeyboard.getChildAt(i).setEnabled(false);
        }

        boolean isEnd = (currentIndex == sessionWordsList.size() - 1);
        String temp = (isEnd) ? "Chơi hiệp mới" : "Kế tiếp";
        new AlertDialog.Builder(this)
                .setTitle(isEnd ? "HOÀN THÀNH HIỆP CHƠI!!" : title)
                .setMessage(message + (isEnd ? "\n\nBạn đã xong 10 từ. Tiếp tục chứ?" : ""))
                .setCancelable(false)
                .setPositiveButton(temp, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if(isEnd)
                            loadSessionWord();
                        else {
                            currentIndex++;
                            startNewGame();
                        }
                    }
                })
                .setNegativeButton("Quay lại", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        finish();
                    }
                })
                .show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if(soundPool != null){
            soundPool.release();
            soundPool = null;
        }
    }
}