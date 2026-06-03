package com.example.spacedrepetitionapp.ui.activities;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.database.Cursor;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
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
import com.example.spacedrepetitionapp.algorithm.PSR;
import com.example.spacedrepetitionapp.database.DatabaseHelper;
import com.example.spacedrepetitionapp.models.Flashcard;
import com.example.spacedrepetitionapp.utils.PandaSnackbar;
import com.google.firebase.auth.FirebaseAuth;

import org.json.JSONArray;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

public class Study extends AppCompatActivity implements TextToSpeech.OnInitListener{

    private ProgressBar pbStudyProgress;
    private TextView tvProgressText, tvStudyWord, tvStudyExample, tvStudyIPA, tvStudyMeaning,
            tvFlipHint, tvFlipHintBack, tvStudyExampleBack, tvStudyExampleTranslated;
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
    private ImageView ivPandaThinking, ivPandaWaiting;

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
        tvFlipHintBack = findViewById(R.id.tvFlipHintBack);
        tvStudyExampleBack = findViewById(R.id.tvStudyExampleBack);
        tvStudyExampleTranslated = findViewById(R.id.tvStudyExampleTranslated);
        btnKnown = findViewById(R.id.btnKnown);
        btnUnknown = findViewById(R.id.btnUnknown);

        btnStudyAudio = findViewById(R.id.btnStudyAudio);
        tts = new android.speech.tts.TextToSpeech(this, this);

        ivPandaThinking = findViewById(R.id.ivPandaThinking);
        ivPandaWaiting = findViewById(R.id.ivPandaWaiting);
    }

    private void loadFlashcards() {
        String topicId = getIntent().getStringExtra("topicId");//lấy topicId được truyền qua từ activity trước
        String singleCardId = getIntent().getStringExtra("cardId"); // Có thể null nếu học cả chủ đề
        String currentUserId = FirebaseAuth.getInstance().getUid();

        DatabaseHelper db = DatabaseHelper.getInstance(this);
        Cursor cursor = null;

        if (singleCardId != null) {
            cursor = db.getSingleCard(singleCardId, currentUserId); // Chế độ học 1 từ
        } else if (topicId != null) {
            cursor = db.getCardsByTopic(topicId, currentUserId); // Chế độ học cả chủ đề, lấy bảng chứa danh sách các từ trong topic và lưu vào biến cursor
        }

        if (cursor != null) {
            if (cursor.moveToFirst()) {
                do {
                    //tạo 1 thẻ và truyền hết các trường thông tin vào thẻ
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

                    flashcardList.add(card);//them thẻ đã có thông tin vào danh sách
                } while (cursor.moveToNext());
                cursor.close();
            }
        }

        if (!flashcardList.isEmpty()) {
            showCard(0);//Hiển thị thẻ đầu tiên lên màn hình.
        } else {
            finish();
        }
    }

    private void showCard(int index) {
        if (index >= flashcardList.size()) {
            //Toast.makeText(this, "Bạn đã hoàn thành phiên học chủ đề này!", Toast.LENGTH_LONG).show();
            View rootView = findViewById(android.R.id.content);
            PandaSnackbar.show(rootView, "Bạn đã hoàn thành phiên học chủ đề này!", PandaSnackbar.Type.SUCCESS);

            // Dùng Handler để hoãn lệnh finish lại 2.5 giây
            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                @Override
                public void run() {
                    finish(); // Đóng màn hình mượt mà sau khi người dùng đọc xong
                }
            }, 2500);
            return;
        }

        Flashcard card = flashcardList.get(index);

        //gán dữ liệu của thẻ hiện tại lên trên các view của gaio diện
        tvStudyWord.setText(card.getFrontWord());
        tvStudyExample.setText("\"" + card.getExample() + "\"");
        tvStudyIPA.setText(card.getIpa());
        tvStudyMeaning.setText(card.getBackMeaning());
        tvStudyExampleBack.setText("EN: \"" + card.getExample() + "\"");
        tvStudyExampleTranslated.setText("VI: Đang dịch ví dụ...");
        translateExample(card.getExample());

        isFront = true;
        cvFlashcard.setScaleX(1f);//đặt tỷ lệ trục X của CardView thành 1.0 kích thước gốc
        layoutFront.setVisibility(View.VISIBLE);
        layoutBack.setVisibility(View.INVISIBLE);

        ivPandaThinking.setVisibility(View.VISIBLE);
        ivPandaWaiting.setVisibility(View.GONE);
        ivPandaWaiting.setImageResource(R.drawable.panda_waiting);

        llActionButtons.setVisibility(View.GONE);
        tvFlipHint.setVisibility(View.VISIBLE);
        tvFlipHintBack.setVisibility(View.GONE);

        int progress = (int) (((index + 1) / (float) flashcardList.size()) * 100);//TÍnh toán % để gán vào thanh progress
        pbStudyProgress.setProgress(progress);
        tvProgressText.setText((index + 1) + " / " + flashcardList.size() + " từ");
    }

    private void handleUserAssessment(int quality) {
        if (currentIndex >= flashcardList.size()) return;

        Flashcard currentCard = flashcardList.get(currentIndex);
        String currentUserId = FirebaseAuth.getInstance().getUid();
        long currentTime = System.currentTimeMillis();//lấy thời gian hiện tại, tính bằng mili giây

        if (quality == 1 && currentTime < currentCard.getNextReviewDate()) {//tránh trường hợp người dùng spam đ lên level của từ
            //Toast.makeText(this, "Từ này bạn đã học hôm nay rồi! Hãy chuyển sang từ tiếp theo nhé.",Toast.LENGTH_SHORT).show();
            View rootView = findViewById(android.R.id.content);
            PandaSnackbar.showInShortTime(rootView, "Từ này bạn đã học hôm nay rồi! Hãy chuyển sang từ tiếp theo nhé.", PandaSnackbar.Type.INFO);
            new Handler().postDelayed(() -> {//tạo 1 luồng phụ chạy bất đông bộ khối lệnh sau 1,5s
                currentIndex++;
                showCard(currentIndex);//Hiển thị thẻ kế tiếp
            }, 1500);

            return;
        }

        PSR.calculateNextLevel(currentCard, quality);//gọi thuật toán để tính các chỉ số của thẻ.
        DatabaseHelper.getInstance(this).saveOrUpdateProgress(currentCard, currentUserId);//cập nhật kết quả vào db và đồng bộ kết quả lên cloud

        currentIndex++;
        showCard(currentIndex);//HIển thị thẻ kế tiếp
    }

    private void addEvents() {
        btnUnknown.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // 1. Đổi sang ảnh gấu buồn khi bấm Chưa biết
                ivPandaWaiting.setImageResource(R.drawable.panda_sad_study);

                // 2. Delay 1 giây cho người dùng nhìn biểu cảm rồi mới chạy logic chuyển từ
                new Handler(Looper.getMainLooper()).postDelayed(() -> handleUserAssessment(0), 1000);
            }
        });

        btnKnown.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // 1. Đổi sang ảnh gấu vui mừng khi thuộc từ
                ivPandaWaiting.setImageResource(R.drawable.panda_happy_study);

                // 2. Delay 1 giây rồi mới gọi hàm chuyển từ tiếp theo
                new Handler(Looper.getMainLooper()).postDelayed(() -> handleUserAssessment(1), 1000);
            }
        });

        // Giữ nguyên sự kiện click cvFlashcard và btnStudyAudio ở dưới...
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
    // Hàm gọi API Google Translate không chính thức (client=gtx)
    private void translateExample(String textToTranslate) {
        if (textToTranslate == null || textToTranslate.isEmpty()) {
            tvStudyExampleTranslated.setText("");
            return;
        }

        new Thread(() -> {
            try {
                // Mã hóa chuỗi để bỏ vào URL
                String encodedText = java.net.URLEncoder.encode(textToTranslate, "UTF-8");
                String urlString = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=en&tl=vi&dt=t&q=" + encodedText;

                java.net.URL url = new java.net.URL(urlString);
                java.net.HttpURLConnection connection = (java.net.HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36");

                java.io.BufferedReader in = new java.io.BufferedReader(new java.io.InputStreamReader(connection.getInputStream()));
                String inputLine;
                StringBuilder response = new StringBuilder();
                while ((inputLine = in.readLine()) != null) {
                    response.append(inputLine);
                }
                in.close();

                // LỚP 1: Vòng lặp gom TẤT CẢ các câu dịch lại
                org.json.JSONArray jsonArray = new org.json.JSONArray(response.toString());
                org.json.JSONArray textChunks = jsonArray.getJSONArray(0);
                StringBuilder fullTranslation = new StringBuilder();

                for (int i = 0; i < textChunks.length(); i++) {
                    fullTranslation.append(textChunks.getJSONArray(i).getString(0));
                }

                // LỚP 2: Cắt tỉa khoảng trắng/xuống dòng thừa ở đuôi
                String translatedText = fullTranslation.toString().trim();

                // Cập nhật giao diện trên Main Thread (Bọc ngoặc kép an toàn)
                new Handler(Looper.getMainLooper()).post(() -> {
                    tvStudyExampleTranslated.setText("\"" + translatedText + "\"");
                });

            } catch (Exception e) {
                e.printStackTrace();
                new Handler(Looper.getMainLooper()).post(() -> {
                    tvStudyExampleTranslated.setText("(Lỗi dịch tự động, vui lòng kiểm tra mạng)");
                });
            }
        }).start();
    }
    private void flipCardAnimation() {
        ObjectAnimator flipOut = ObjectAnimator.ofFloat(cvFlashcard, "scaleX", 1f, 0f);
        flipOut.setDuration(300);

        ObjectAnimator flipIn = ObjectAnimator.ofFloat(cvFlashcard, "scaleX", 0f, 1f);
        flipIn.setDuration(300);

        flipOut.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (isFront) {
                    layoutFront.setVisibility(View.INVISIBLE);
                    layoutBack.setVisibility(View.VISIBLE);
                    llActionButtons.setVisibility(View.VISIBLE);

                    // Ẩn chữ mặt trước, hiện chữ mặt sau
                    tvFlipHint.setVisibility(View.GONE);
                    tvFlipHintBack.setVisibility(View.VISIBLE);

                    // Hoán đổi trạng thái gấu
                    ivPandaThinking.setVisibility(View.GONE);
                    ivPandaWaiting.setVisibility(View.VISIBLE);
                } else {
                    layoutFront.setVisibility(View.VISIBLE);
                    layoutBack.setVisibility(View.INVISIBLE);
                    llActionButtons.setVisibility(View.GONE);

                    // Hiện lại chữ mặt trước, ẩn chữ mặt sau
                    tvFlipHint.setVisibility(View.VISIBLE);
                    tvFlipHintBack.setVisibility(View.GONE);

                    // Quay lại trạng thái gấu nghĩ
                    ivPandaThinking.setVisibility(View.VISIBLE);
                    ivPandaWaiting.setVisibility(View.GONE);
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
            mediaPlayer.release();//hủy bộ phát cũ đi, tránh bị đè âm thanh lên audio cũ
            mediaPlayer = null;
        }

        //Trường hợp có file audio trong bộ nhớ của thiết bị
        File audioFile = new File(getFilesDir(), card.getCardId() + ".mp3");//khởi tạo đối tượng file và trỏ vào file tên cardId.mp3.
        if (audioFile.exists()) {//Nếu trong bộ nhớ tồn tại file mp3 này thì phát audio của từ
            try {
                mediaPlayer = new MediaPlayer();
                mediaPlayer.setDataSource(audioFile.getAbsolutePath());//truyền đường dẫn làm nguồn phát cho media player
                mediaPlayer.prepare();//chạy đồng bộ trên luồng chính, do đã có file sẵn nên rất nhanh và ko làm đơ giao diện
                mediaPlayer.start();
                return;
            } catch (Exception e) { e.printStackTrace(); }
        }

        //Trường họp ko có file trong bộ nhớ, nhưng có link của file do api trả về:
        String audioUrl = card.getAudioUrl();
        if (audioUrl != null && !audioUrl.isEmpty()) {
            String secureUrl = audioUrl.replace("http://", "https://");//thya bằng https để bảo mật
            try {
                mediaPlayer = new MediaPlayer();
                mediaPlayer.setDataSource(secureUrl);//truyền đường dẫn mạng làm nguồn phát cho media player
                mediaPlayer.prepareAsync();//chạy bất đồng bộ ở luồng phụ do thao tác với mạng khá mất thời gian, tránh làm đơ giao dện
                mediaPlayer.setOnPreparedListener(mp -> mediaPlayer.start());
                mediaPlayer.setOnErrorListener((mp, what, extra) -> {
                    fallbackToTTS(card.getFrontWord());
                    return true;
                });
                downloadAudioAndSave(secureUrl, card.getCardId());//tải file audio và lưu vào bộ nhớ với tên cardId.mp3
                return;
            } catch (Exception e) { e.printStackTrace(); }
        }

        //Trường hợp từ không có file audio cũng không có link do api trả về, hoặc trường hợp có link nhưng không có mạng
        fallbackToTTS(card.getFrontWord());
    }

    private void fallbackToTTS(String word) {
        if (isTtsReady && word != null) {
            tts.speak(word, TextToSpeech.QUEUE_FLUSH, null, null);//nhờ chị gg đọc từ hiện tại
        }
    }

    private void downloadAudioAndSave(String audioUrl, String cardId) {
        if (audioUrl == null || audioUrl.isEmpty()) return;
        String secureUrl = audioUrl.replace("http://", "https://");
        new Thread(() -> {//tạo một luồng phụ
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
            } catch (Exception e) {
                e.printStackTrace();
            }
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