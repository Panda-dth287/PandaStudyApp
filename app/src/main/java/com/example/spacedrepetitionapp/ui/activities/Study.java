package com.example.spacedrepetitionapp.ui.activities;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.database.Cursor;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.Handler;
import android.speech.tts.TextToSpeech;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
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

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

public class Study extends AppCompatActivity implements TextToSpeech.OnInitListener{

    private ProgressBar pbStudyProgress;
    private TextView tvProgressText, tvStudyWord, tvStudyExample, tvStudyIPA, tvStudyMeaning, tvFlipHint;
    private CardView cvFlashcard;
    private LinearLayout layoutFront, layoutBack, llActionButtons;
    private Button btnKnown, btnUnknown;
    private ImageView btnStudyAudio;
    private TextToSpeech tts;
    private boolean isTtsReady = false;
    private MediaPlayer mediaPlayer;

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

        tvFlipHint = findViewById(R.id.tvFlipHint);
        btnKnown = findViewById(R.id.btnKnown);
        btnUnknown = findViewById(R.id.btnUnknown);

        btnStudyAudio = findViewById(R.id.btnStudyAudio);
        tts = new android.speech.tts.TextToSpeech(this, this);
    }

    private void loadFlashcards() {
        String topicId = getIntent().getStringExtra("topicId");
        String currentUserId = FirebaseAuth.getInstance().getUid();

        DatabaseHelper db = DatabaseHelper.getInstance(this);
        Cursor cursor = db.getCardsByTopic(topicId, currentUserId);

        if (cursor != null) {
            if (cursor.moveToFirst()) {
                do {
                    Flashcard card = new Flashcard();
                    card.setCardId(cursor.getString(cursor.getColumnIndexOrThrow("cardId")));
                    card.setFrontWord(cursor.getString(cursor.getColumnIndexOrThrow("frontWord")));
                    card.setBackMeaning(cursor.getString(cursor.getColumnIndexOrThrow("backMeaning")));
                    card.setIpa(cursor.getString(cursor.getColumnIndexOrThrow("ipa")));
                    card.setExample(cursor.getString(cursor.getColumnIndexOrThrow("example")));
                    card.setWordType(cursor.getString(cursor.getColumnIndexOrThrow("wordType")));
                    card.setTopicId(cursor.getString(cursor.getColumnIndexOrThrow("topicId")));

                    card.setNextReviewDate(cursor.getLong(cursor.getColumnIndexOrThrow("nextReviewDate")));
                    card.setCorrectCount(cursor.getInt(cursor.getColumnIndexOrThrow("correctCount")));
                    card.setInterval(cursor.getInt(cursor.getColumnIndexOrThrow("interval")));
                    card.setLevel(cursor.getInt(cursor.getColumnIndexOrThrow("level")));
                    card.setStatus(cursor.getString(cursor.getColumnIndexOrThrow("status")));

                    flashcardList.add(card);
                } while (cursor.moveToNext());
                cursor.close();
            }
        }

        if (!flashcardList.isEmpty()) {
            showCard(0);
        } else {
            Toast.makeText(this, "Chủ đề này chưa có từ vựng!", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void showCard(int index) {
        if (index >= flashcardList.size()) {
            Toast.makeText(this, "Bạn đã hoàn thành phiên học chủ đề này!", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        Flashcard card = flashcardList.get(index);

        tvStudyWord.setText(card.getFrontWord());
        tvStudyExample.setText("\"" + card.getExample() + "\"");
        tvStudyIPA.setText(card.getIpa());
        tvStudyMeaning.setText(card.getBackMeaning());

        isFront = true;
        cvFlashcard.setScaleX(1f);
        layoutFront.setVisibility(View.VISIBLE);
        layoutBack.setVisibility(View.INVISIBLE);

        llActionButtons.setVisibility(View.GONE);
        tvFlipHint.setVisibility(View.VISIBLE);

        int progress = (int) (((index + 1) / (float) flashcardList.size()) * 100);
        pbStudyProgress.setProgress(progress);
        tvProgressText.setText((index + 1) + " / " + flashcardList.size() + " từ");
    }

    private void handleUserAssessment(int quality) {
        if (currentIndex >= flashcardList.size()) return;

        Flashcard currentCard = flashcardList.get(currentIndex);
        String currentUserId = FirebaseAuth.getInstance().getUid();
        long currentTime = System.currentTimeMillis();

        if (quality == 1 && currentTime < currentCard.getNextReviewDate()) {
            Toast.makeText(this, "Từ này bạn đã học hôm nay rồi! Hãy chuyển sang từ tiếp theo nhé.",
                    Toast.LENGTH_SHORT).show();
            new Handler().postDelayed(() -> {
                currentIndex++;
                showCard(currentIndex);
            }, 1500);

            return;
        }

        SM2Engine.calculateNextLevel(currentCard, quality);
        DatabaseHelper.getInstance(this).saveOrUpdateProgress(currentCard, currentUserId);

        currentIndex++;
        showCard(currentIndex);
    }

    private void addEvents() {
        btnUnknown.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                handleUserAssessment(0);
            }
        });

        btnKnown.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                handleUserAssessment(1);
            }
        });

        cvFlashcard.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                flipCardAnimation();
            }
        });

        btnStudyAudio.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                speakWord(flashcardList.get(currentIndex));
            }
        });
    }

    private void flipCardAnimation() {
        ObjectAnimator flipOut = ObjectAnimator.ofFloat(cvFlashcard, "scaleX", 1f, 0f);
        flipOut.setDuration(150);

        ObjectAnimator flipIn = ObjectAnimator.ofFloat(cvFlashcard, "scaleX", 0f, 1f);
        flipIn.setDuration(150);

        flipOut.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (isFront) {
                    layoutFront.setVisibility(View.INVISIBLE);
                    layoutBack.setVisibility(View.VISIBLE);
                    tvFlipHint.setVisibility(View.GONE);
                    llActionButtons.setVisibility(View.VISIBLE);
                } else {
                    layoutFront.setVisibility(View.VISIBLE);
                    layoutBack.setVisibility(View.INVISIBLE);
                    tvFlipHint.setVisibility(View.VISIBLE);
                }
                isFront = !isFront;
                flipIn.start();
            }
        });

        flipOut.start();
    }

    private void speakWord(Flashcard card) {
        if (card == null) return;
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
        }

        File audioFile = new File(getFilesDir(), card.getCardId() + ".mp3");

        if (audioFile.exists()) {
            try {
                mediaPlayer = new MediaPlayer();
                mediaPlayer.setDataSource(audioFile.getAbsolutePath());
                mediaPlayer.prepare();
                mediaPlayer.start();
                return;
            } catch (Exception e) { e.printStackTrace(); }
        }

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
                URL url = new URL(secureUrl);
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.connect();
                if (connection.getResponseCode() == HttpURLConnection.HTTP_OK) {
                    InputStream input = connection.getInputStream();
                    File audioFile = new File(getFilesDir(), cardId + ".mp3");
                    FileOutputStream output = new FileOutputStream(audioFile);
                    byte[] data = new byte[1024];
                    int count;
                    while ((count = input.read(data)) != -1) {
                        output.write(data, 0, count);
                    }
                    output.flush();
                    output.close();
                    input.close();
                }
            } catch (Exception e) { e.printStackTrace(); }
        }).start();
    }

    @Override
    public void onInit(int status) {
        if (status == android.speech.tts.TextToSpeech.SUCCESS) {
            int result = tts.setLanguage(java.util.Locale.US);
            if (result != android.speech.tts.TextToSpeech.LANG_MISSING_DATA && result != android.speech.tts.TextToSpeech.LANG_NOT_SUPPORTED) {
                isTtsReady = true;
            }
        }
    }

    @Override
    protected void onDestroy() {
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