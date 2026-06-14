package com.example.spacedrepetitionapp.ui.fragments;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.example.spacedrepetitionapp.R;
import com.example.spacedrepetitionapp.api.FreeDictApi;
import com.example.spacedrepetitionapp.api.FreeDictResponse;
import com.example.spacedrepetitionapp.api.GoogleTranslateApi;
import com.example.spacedrepetitionapp.api.DatamuseApi;
import com.example.spacedrepetitionapp.api.DatamuseResponse;
import com.example.spacedrepetitionapp.database.DatabaseHelper;
import com.example.spacedrepetitionapp.models.Flashcard;
import com.example.spacedrepetitionapp.services.SyncService;
import com.example.spacedrepetitionapp.utils.KeyboardUtils;
import com.example.spacedrepetitionapp.utils.PandaSnackbar;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;

import org.json.JSONArray;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class SearchFragment extends Fragment {
    private EditText etSearchWord;
    private LinearLayout llEmptyState;
    private CardView cvSearchResult;
    private TextView tvResultWord, tvResultIPA, tvResultMeaning, tvResultExample;
    private ImageView btnPlayAudio;
    private MediaPlayer mediaPlayer;
    private Button btnAddToTopic;
    private ProgressBar progressBarSearch;
    private String currentAudioUrl = "";

    private ListView lvSuggestions;
    private ArrayAdapter<String> suggestionAdapter;
    private List<String> suggestionList = new ArrayList<>();
    private Handler debounceHandler = new Handler(Looper.getMainLooper());
    private Runnable debounceRunnable;
    private TextToSpeech tts;
    private boolean isTtsReady = false;

    public SearchFragment() {
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_search, container, false);
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        view.setOnTouchListener((v, event) -> {
            KeyboardUtils.hideKeyboard(getActivity());
            return false;
        });

        ViewCompat.setOnApplyWindowInsetsListener(view.findViewById(R.id.fragment_search), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        tts = new TextToSpeech(requireContext(), status -> {
            if(status == TextToSpeech.SUCCESS){
                int result = tts.setLanguage(Locale.US);
                if(result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED){
                    isTtsReady = true;
                }
            }
        });

        findViews(view);
        addEvents();
    }

    public void findViews(View view) {
        etSearchWord = view.findViewById(R.id.etSearchWord);
        llEmptyState = view.findViewById(R.id.llEmptyState);
        cvSearchResult = view.findViewById(R.id.cvSearchResult);
        tvResultWord = view.findViewById(R.id.tvResultWord);
        tvResultIPA = view.findViewById(R.id.tvResultIPA);
        tvResultMeaning = view.findViewById(R.id.tvResultMeaning);
        tvResultExample = view.findViewById(R.id.tvResultExample);
        btnPlayAudio = view.findViewById(R.id.btnPlayAudio);
        btnAddToTopic = view.findViewById(R.id.btnAddToTopic);
        progressBarSearch = view.findViewById(R.id.progressBarSearch);
        lvSuggestions = view.findViewById(R.id.lvSuggestions);

        suggestionAdapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_list_item_1, suggestionList);
        lvSuggestions.setAdapter(suggestionAdapter);
    }

    public void addEvents() {

        //sk lắng nghe xem người dùng có bấm các phím chức năng đặc biệt trên bàn phím ko.
        //Thường dùng khi nguời dùng tự gõ đầy đủ và ấn nút trên bàn phím để tìm kiếm
        etSearchWord.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                //Bắt sự kiến ấn nút hình kính nút trên bàn phím điện thoại, hoặc enter trên máy tính
                if (actionId == EditorInfo.IME_ACTION_SEARCH || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER && event.getAction() == KeyEvent.ACTION_DOWN)) {
                    String query = etSearchWord.getText().toString().trim().toLowerCase();
                    if (!query.isEmpty()) {
                        if (debounceRunnable != null) {
                            debounceHandler.removeCallbacks(debounceRunnable);
                        }
                        lvSuggestions.setVisibility(View.GONE);
                        KeyboardUtils.hideKeyboard(getActivity());
                        etSearchWord.clearFocus();

                        performSearch(query);
                        v.setText("");
                    }
                    return true;
                }
                return false;
            }
        });

        btnAddToTopic.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (cvSearchResult.getVisibility() == View.VISIBLE) {
                    String currentWord = tvResultWord.getText().toString().trim();
                    DatabaseHelper dbHelper = DatabaseHelper.getInstance(requireContext());
                    String currentUserId = FirebaseAuth.getInstance().getUid();
                    String existingTopicName = dbHelper.getTopicNameIfWordExists(currentWord, currentUserId);//lấy được tên của topic chứa từ cần thêm nếu đã tồn tại, còn không thì trả về null

                    if (existingTopicName != null) {//nếu từ đã được lưu vào 1 topic nào đó:
                        View dialogView = getLayoutInflater().inflate(R.layout.dialog_word_exists, null);
                        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
                        builder.setView(dialogView);
                        AlertDialog alertDialog = builder.create();

                        if(alertDialog.getWindow() != null)
                            alertDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

                        TextView tvExistMessage = dialogView.findViewById(R.id.tvExistMessage);
                        MaterialButton btnUnderstand = dialogView.findViewById(R.id.btnUnderstand);

                        tvExistMessage.setText("Từ '" + currentWord + "' đã có trong chủ đề:\n\n\"" + existingTopicName + "\"\n\nVui lòng không thêm trùng lặp để đảm bảo hiệu quả học tập.");
                        btnUnderstand.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                alertDialog.dismiss();
                            }
                        });

                        alertDialog.show();
                        return;
                    }
                    showSaveOptionDialog();
                }
            }
        });

        //sk lắng nghe người dùng nhập hoặc xóa các ký tự trong view
        etSearchWord.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                String query = s.toString().trim().toLowerCase();

                if (debounceRunnable != null) { //Ktra xem còn gói lệnh cũ nào trong hàng đợi không, có thì xóa, tránh việc bị nối chuỗi mới vào chuỗi cũ
                    debounceHandler.removeCallbacks(debounceRunnable);
                }

                if (query.isEmpty()) { //thanh nhập liệu rỗng thì thôi, ẩn listview gợi ý đi rồi returrn để tránh gọi api.
                    lvSuggestions.setVisibility(View.GONE);
                    return;
                }

                debounceRunnable = () -> fetchSuggestions(query);//đưa nhệm vụ chạy hàm fetchSuggestions() cho runnable
                debounceHandler.postDelayed(debounceRunnable, 300);//nếu sau 0.3s mà không có cách thao tác khác thì chạy nhiệm vụ mà thằng runnable được giao
            }
        });

        lvSuggestions.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                String selectedWord = suggestionList.get(position); //lấy từ được ấn trong số các từ gợi ý

                lvSuggestions.setVisibility(View.GONE);//ẩn list view các gợi ý đi
                performSearch(selectedWord);
                etSearchWord.setText("");
                KeyboardUtils.hideKeyboard(getActivity());
            }
        });
    }

    private void performSearch(String word) {
        //Cho thanh progress quay quay để biết ệ thống đang làm việc (hoặc cho vui)
        progressBarSearch.setVisibility(View.VISIBLE);
        //Dọn giao diện cũ đi
        cvSearchResult.setVisibility(View.GONE);
        llEmptyState.setVisibility(View.GONE);

        //Khởi tạo retrofit với url trỏ vào máy chủ của Free Dictionary, thêm GsonConverterFactory để nó tự biến JSON thành Java
        Retrofit retrofitFreeDict = new Retrofit.Builder().baseUrl("https://api.dictionaryapi.dev/").addConverterFactory(GsonConverterFactory.create()).build();
        FreeDictApi freeDictApi = retrofitFreeDict.create(FreeDictApi.class);

        Retrofit retrofitTranslate = new Retrofit.Builder().baseUrl("https://translate.googleapis.com/").addConverterFactory(GsonConverterFactory.create()).build();
        GoogleTranslateApi translateApi = retrofitTranslate.create(GoogleTranslateApi.class);

        freeDictApi.getWordDetails(word).enqueue(new Callback<List<FreeDictResponse>>() {
            @Override
            public void onResponse(Call<List<FreeDictResponse>> call, Response<List<FreeDictResponse>> response) {
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    try {
                        FreeDictResponse data = response.body().get(0); //Lấy kq đầu tiên do từ đó phổ biến nhất
                        StringBuilder engDefinitions = new StringBuilder();//Sd StringBuider để thao tác với chuỗi dễ dàng hơn
                        StringBuilder engExamples = new StringBuilder();
                        StringBuilder wordTypes = new StringBuilder();

                        if (data.meanings != null && !data.meanings.isEmpty()) {
                            for (FreeDictResponse.Meaning meaning : data.meanings) {
                                String type = meaning.partOfSpeech;
                                wordTypes.append(type).append(", "); //Lấy hết tất cả các từ loại cho vào 1 chuỗi và ngăn cách nhau bởi dấu ,

                                if (meaning.definitions != null && !meaning.definitions.isEmpty()) {
                                    FreeDictResponse.Definition def = meaning.definitions.get(0);
                                    engDefinitions.append("• (").append(type).append(") ").append(def.definition).append("\n\n"); //Lấy định nghĩa và ví dụ đầu tiên cho mỗi từ loại
                                    if (def.example != null) {
                                        engExamples.append("• (").append(type).append(") ").append(def.example).append("\n\n");
                                    }
                                }
                            }
                        }

                        String wordType = wordTypes.length() > 0 ? wordTypes.substring(0, wordTypes.length() - 2) : ""; //Cắt dấu cách và dấu phẩy thừa ở cuối chuỗi các từ loại đi
                        String fallbackDefinition = engDefinitions.length() > 0 ? engDefinitions.toString().trim() : "Không tìm thấy định nghĩa."; //Xóa 2 dấu xuống dòng thừa
                        String example = engExamples.length() > 0 ? engExamples.toString().trim() : "Không có ví dụ minh họa.";

                        String ipa = "/.../";
                        if (data.phonetic != null && !data.phonetic.isEmpty()) { //trường hợp từ chỉ có 1 phiên âm
                            ipa = data.phonetic;
                        } else if (data.phonetics != null && !data.phonetics.isEmpty()) { //trường hợp có 2 phiên âm hoặc nhiều hơn
                            for (FreeDictResponse.Phonetic p : data.phonetics) {
                                if (p.text != null && !p.text.isEmpty()) {
                                    ipa = p.text;
                                    break;
                                    //Lấy phiên âm đầu và rút quân
                                }
                            }
                        }

                        String audioUrl = "";
                        if (data.phonetics != null) {
                            for (FreeDictResponse.Phonetic p : data.phonetics) {
                                if (p.audio != null && !p.audio.isEmpty()) {
                                    audioUrl = p.audio;
                                    break;
                                    //Lấy đường dẫn chứa audio đầu tiên thôi
                                }
                            }
                        }

                        // --- 1. LOGIC PHÒNG THỦ: NẾU API THIẾU AUDIO THÌ DÙNG YOUDAO ---
                        if (audioUrl == null || audioUrl.trim().isEmpty()) {
                            // Dùng Uri.encode bọc từ vựng lại để xử lý hoàn hảo dấu cách hoặc gạch ngang
                            String encodedWord = android.net.Uri.encode(word.trim());
                            audioUrl = "https://dict.youdao.com/dictvoice?audio=" + encodedWord + "&type=2";
                        }

                        currentAudioUrl = audioUrl; // Lát nữa lưu DB sẽ ăn link này
                        final String finalAudioUrl = audioUrl;

                        // --- 2. ÉP HIỆN LOA VÀ TRUYỀN TỪ VỰNG CHO TTS ---
                        btnPlayAudio.setVisibility(View.VISIBLE);
                        btnPlayAudio.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                playAudio(finalAudioUrl, word); // Bổ sung truyền biến 'word' vào đây
                            }
                        });

                        final String finalWordType = wordType;
                        final String finalExample = example;
                        final String finalFallbackDef = fallbackDefinition;
                        final String finalIpa = ipa;

                        //Chuẩn hóa lại từ tiếng Anh để nó viết hoa chữ cái đầu
                        String tempEngWord = data.word;
                        if (tempEngWord != null && !tempEngWord.isEmpty()) {
                            tempEngWord = tempEngWord.substring(0, 1).toUpperCase() +
                                    tempEngWord.substring(1).toLowerCase();
                        }
                        final String finalEngWord = tempEngWord;

                        //Gọi api của gg trans để lấy nghĩa tiếng Việt
                        translateApi.translateWord(word).enqueue(new Callback<ResponseBody>() {
                            @Override
                            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> transResponse) {
                                String vietnameseMeaning = "";

                                try {
                                    if (transResponse.isSuccessful() && transResponse.body() != null) {
                                        String jsonResponse = transResponse.body().string();
                                        JSONArray jsonArray = new JSONArray(jsonResponse);
                                        String rawText = jsonArray.getJSONArray(0).getJSONArray(0).getString(0);//vị trí của từ tiếng Việt trong mảng json được biến đổi từ kết quả phản hồi của api

                                        if (rawText != null && !rawText.isEmpty()) {
                                            vietnameseMeaning = rawText.substring(0, 1).toUpperCase() + rawText.substring(1).toLowerCase() + "\n\n";//chuẩn hóa để tư tiếng Việt viết hoa chữ cái đầu
                                        }
                                    }
                                } catch (Exception e) {
                                    e.printStackTrace();
                                }

                                //Đưa các thông tin của từ lên giao diện

                                tvResultWord.setText(finalEngWord);
                                tvResultIPA.setText(String.format("%s (%s)", finalIpa, finalWordType));
                                tvResultExample.setText(finalExample);
                                tvResultMeaning.setText(vietnameseMeaning + finalFallbackDef);

                                progressBarSearch.setVisibility(View.GONE);
                                llEmptyState.setVisibility(View.GONE);
                                cvSearchResult.setVisibility(View.VISIBLE);//Hiện giao dện kết quả tìm kiếm lên
                            }

                            //Luồng fail của api gg trans
                            @Override
                            public void onFailure(Call<ResponseBody> call, Throwable t) {
                                //Nếu quá trình gọi API gg trans lỗi thì hiện tất cả các thông tin khác trừ nghĩa tếng Việt
                                tvResultWord.setText(finalEngWord);
                                tvResultIPA.setText(String.format("%s (%s)", finalIpa, finalWordType));
                                tvResultExample.setText(finalExample);
                                tvResultMeaning.setText(finalFallbackDef);

                                progressBarSearch.setVisibility(View.GONE);
                                llEmptyState.setVisibility(View.GONE);
                                cvSearchResult.setVisibility(View.VISIBLE);
                            }
                        });

                    } catch (Exception e) {
                        //Toast.makeText(getContext(), "Lỗi khi đọc dữ liệu từ vựng", Toast.LENGTH_SHORT).show();
                        PandaSnackbar.show(requireActivity().findViewById(android.R.id.content), "Lỗi khi đọc dữ liệu từ vựng", PandaSnackbar.Type.ERROR);
                    }
                } else {//Nếu phản hồi của api free dictionary rỗng
                    progressBarSearch.setVisibility(View.GONE);
                    //Toast.makeText(getContext(), "Từ vựng này hơi hiếm hoặc chưa có dữ liệu định nghĩa trong hệ thống.", Toast.LENGTH_SHORT).show();
                    PandaSnackbar.show(requireActivity().findViewById(android.R.id.content), "Từ vựng này hơi hiếm hoặc chưa có dữ liệu định nghĩa trong hệ thống.", PandaSnackbar.Type.INFO);
                    llEmptyState.setVisibility(View.VISIBLE); //Hiển thị giao diện trống
                    cvSearchResult.setVisibility(View.GONE);
                }
            }

            //Luồng fail của api free dictionary
            @Override
            public void onFailure(Call<List<FreeDictResponse>> call, Throwable t) {
                progressBarSearch.setVisibility(View.GONE);
                //Toast.makeText(getContext(), "Lỗi mạng: Không thể kết nối", Toast.LENGTH_SHORT).show();
                PandaSnackbar.show(requireActivity().findViewById(android.R.id.content), "Lỗi mạng: Không thể kết nối", PandaSnackbar.Type.ERROR);
                llEmptyState.setVisibility(View.VISIBLE);
            }
        });
    }

    // Đã đổi tham số nhận vào để đón biến 'word'
    private void playAudio(String audioUrl, String word) {
        try {
            if (mediaPlayer != null) {
                mediaPlayer.release();
            }
            mediaPlayer = new MediaPlayer();

            // Đổi http thành https cho an toàn
            String secureUrl = audioUrl.replace("http://", "https://");
            mediaPlayer.setDataSource(secureUrl);

            // Lớp phòng thủ cuối cùng: Bắt lỗi mạng/URL chết -> Chuyển sang đọc TTS
            mediaPlayer.setOnErrorListener((mp, what, extra) -> {
                fallbackToTTS(word);
                return true;
            });

            mediaPlayer.prepareAsync();
            mediaPlayer.setOnPreparedListener(mp -> mp.start());
        } catch (Exception e) {
            fallbackToTTS(word); // Lỗi phần cứng cũng rẽ nhánh sang TTS
        }
    }

    // Hàm phụ trợ gọi chị Google đọc
    private void fallbackToTTS(String word) {
        if (isTtsReady && word != null) {
            tts.speak(word, TextToSpeech.QUEUE_FLUSH, null, null);
        } else {
            PandaSnackbar.show(requireActivity().findViewById(android.R.id.content), "Không thể phát âm thanh lúc này", PandaSnackbar.Type.ERROR);
        }
    }

    private void showSaveOptionDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_save_option, null);
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setCancelable(false);
        builder.setView(dialogView);
        AlertDialog alertDialog = builder.create();

        if(alertDialog.getWindow() != null)
            alertDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        MaterialButton btnSaveToTopicOnly = dialogView.findViewById(R.id.btnSaveToTopicOnly);
        MaterialButton btnSaveAndReview = dialogView.findViewById(R.id.btnSaveAndReview);
        Button btnCancelSaveOption = dialogView.findViewById(R.id.btnCancelSaveOption);

        btnSaveToTopicOnly.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                alertDialog.dismiss();
                showAddToTopicDialog(false);
            }
        });

        btnSaveAndReview.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                alertDialog.dismiss();
                showAddToTopicDialog(true);
            }
        });

        btnCancelSaveOption.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                alertDialog.dismiss();
            }
        });

        alertDialog.show();
    }

    private void showAddToTopicDialog(boolean isForReview) {
        String currentWord = tvResultWord.getText().toString().trim();
        DatabaseHelper dbHelper = DatabaseHelper.getInstance(requireContext());
        String currentUserId = FirebaseAuth.getInstance().getUid();

        String currentIpaText = tvResultIPA.getText().toString();
        String currentExample = tvResultExample.getText().toString();
        String currentMeaning = tvResultMeaning.getText().toString();

        if (currentMeaning.contains("•")) {
            currentMeaning = currentMeaning.substring(0, currentMeaning.indexOf("•")).trim();//chỉ lấy phần ghĩa tiếng Việt của tvResultMeaning
        }
        if (currentMeaning.contains("\n")) {
            currentMeaning = currentMeaning.substring(0, currentMeaning.indexOf("\n")).trim();//Cắt luôn phần dấu xuống dòng
        }

        LayoutInflater inflater = requireActivity().getLayoutInflater();//xin quyền sử dụng layout ìnlater service
        View dialogView = inflater.inflate(R.layout.dialog_add_to_topic, null); //tạo giao dện thêm từ vào topic

        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setView(dialogView);
        AlertDialog dialog = builder.create();
        //tạo 1 khung hộp thoại và chứa cái giao diện thêm từ vào topic

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        //Khởi tạo và ánh xạ các view trong giao diện Thêm từ vào topic
        TextView tvDialogWordPreview = dialogView.findViewById(R.id.tvDialogWordPreview);
        LinearLayout llHasTopics = dialogView.findViewById(R.id.llHasTopics);
        TextView tvNoTopicsWarning = dialogView.findViewById(R.id.tvNoTopicsWarning);
        AutoCompleteTextView spinnerTopics = dialogView.findViewById(R.id.spinnerTopics);
        Button btnCancelAdd = dialogView.findViewById(R.id.btnCancelAdd);
        Button btnSaveWord = dialogView.findViewById(R.id.btnSaveWord);

        // Thay đổi text hiển thị trên dialog tùy theo lựa chọn
        if (isForReview) {
            tvDialogWordPreview.setText("Để ôn tập ngay, cần lưu từ vào chủ đề cố định: " + currentWord);
        } else {
            tvDialogWordPreview.setText("Lưu từ: " + currentWord);
        }

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        //lấy bảng chứa dữ liệu topic id và topic name thuộc sở hữu của ng dùng và cho th cursor cầm
        Cursor cursor = db.rawQuery("SELECT topicId, topicName FROM Topic WHERE userId = ?", new String[]{currentUserId});

        ArrayList<TopicItem> topicList = new ArrayList<>();
        if (cursor.moveToFirst()) {
            do {
                String id = cursor.getString(cursor.getColumnIndexOrThrow("topicId"));
                String name = cursor.getString(cursor.getColumnIndexOrThrow("topicName"));
                //với mỗi id và name tạo thành 1 đối tượng TopicItem và thêm vào list
                topicList.add(new TopicItem(id, name));
            } while (cursor.moveToNext());
            cursor.close();
        }

        if (topicList.isEmpty()) {//Chưa có topic nào do người dùng tạo thì ẩn cái layout, hiện textView thông báo, làm mờ và tắt nút lưu.
            llHasTopics.setVisibility(View.GONE);
            tvNoTopicsWarning.setVisibility(View.VISIBLE);
            btnSaveWord.setEnabled(false);
            btnSaveWord.setBackgroundTintList(android.content.res.ColorStateList.valueOf(getResources().getColor(R.color.grey_200)));
        } else {//có topic do ngừi dùng tạo thì hiển thị menu dropdown và truyền dữ liệu danh sách các TopicItem vào
            llHasTopics.setVisibility(View.VISIBLE);
            tvNoTopicsWarning.setVisibility(View.GONE);
            ArrayAdapter<TopicItem> adapter = new ArrayAdapter<>(requireContext(), R.layout.item_add_to_topic_dropdown, topicList);
            spinnerTopics.setAdapter(adapter);

            if (!topicList.isEmpty()) {
                spinnerTopics.setText(topicList.get(0).name, false);
                // Tham số false giúp menu pop-up không bị xổ xuống ngay khi vừa gán text
            }
        }

        //Bấn hủy thì dimiss cái hộp thoại đi
        btnCancelAdd.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });

        String finalCurrentMeaning = currentMeaning; //muốn chui vào sự kiện thì phải dùng biến final
        btnSaveWord.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String selectedTopicName = spinnerTopics.getText().toString();
                TopicItem selectedTopic = null;

                for(TopicItem i : topicList){
                    if(i.name.equals(selectedTopicName))
                    {
                        selectedTopic = i;
                        break;
                    }
                }
                if (selectedTopic == null) {
                    //Toast.makeText(getContext(), "Vui lòng chọn một chủ đề hợp lệ", Toast.LENGTH_SHORT).show();
                    PandaSnackbar.show(requireActivity().findViewById(android.R.id.content), "Vui lòng chọn một chủ đề hợp lệ", PandaSnackbar.Type.INFO);
                    return;
                }

                String targetTopicId = selectedTopic.id;

                //tách phiên âm và từ loại ra và lưu vào 2 biến riêng.
                String ipa = currentIpaText;
                String wordType = "";
                if (currentIpaText.contains("(") && currentIpaText.contains(")")) {
                    int start = currentIpaText.lastIndexOf("(");
                    int end = currentIpaText.lastIndexOf(")");
                    wordType = currentIpaText.substring(start + 1, end);
                    ipa = currentIpaText.substring(0, start).trim();
                }

                SQLiteDatabase writeDb = dbHelper.getWritableDatabase();//ghi được vào db
                String newCardId = UUID.randomUUID().toString(); //lấy 1 cái id random

                //đưa các thông tin vào ContentValues và thêm vào db
                ContentValues cardValues = new ContentValues();
                cardValues.put("cardId", newCardId);
                cardValues.put("frontWord", currentWord);
                cardValues.put("backMeaning", finalCurrentMeaning);
                cardValues.put("ipa", ipa);
                cardValues.put("wordType", wordType);
                cardValues.put("example", currentExample);
                cardValues.put("topicId", targetTopicId);
                cardValues.put("audioUrl", currentAudioUrl);

                long cardResult = writeDb.insert("Flashcard", null, cardValues);

                if (cardResult != -1) {//Nếu câu lệnh thêm đươc thực thi thành công
                    downloadAudioAndSave(currentAudioUrl, newCardId);//tải audio về để lần sau có thể dùng mà không cần mạng

                    //khởi tạo và truyền dữ liệu vào đối tương flashcard
                    Flashcard newCardModel = new Flashcard();
                    newCardModel.setCardId(newCardId);
                    newCardModel.setFrontWord(currentWord);
                    newCardModel.setBackMeaning(finalCurrentMeaning);
                    newCardModel.setIpa(ipa);
                    newCardModel.setExample(currentExample);
                    newCardModel.setTopicId(targetTopicId);
                    newCardModel.setWordType(wordType);
                    newCardModel.setAudioUrl(currentAudioUrl);

                    // rẽ nhánh phân chia thông số cho chức năng thêm luôn vòa danh sách ôn tập hoặc chỉ thêm vaào topic
                    if (isForReview) {
                        // Ép về đầu giờ ngày hôm nay
                        Calendar cal = Calendar.getInstance();
                        //cal.add(Calendar.DAY_OF_YEAR, 1);
                        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0);
                        cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0);

                        newCardModel.setNextReviewDate(cal.getTimeInMillis());
                        newCardModel.setCorrectCount(0);
                        newCardModel.setInterval(1);
                        newCardModel.setLevel(1);
                        newCardModel.setStatus("Learning"); // Trạng thái đang học

                        PandaSnackbar.show(requireView(), "Đã lưu từ mới vào topic " + selectedTopic.name + " và danh sách ôn tập.", PandaSnackbar.Type.SUCCESS);
                    } else {
                        // Lưu bình thường chờ người dùng tự bấm vào học sau
                        newCardModel.setNextReviewDate(0);
                        newCardModel.setCorrectCount(0);
                        newCardModel.setInterval(0);
                        newCardModel.setLevel(1);
                        newCardModel.setStatus("New"); // Trạng thái: Từ mới

                        PandaSnackbar.show(requireView(), "Đã lưu vào: " + selectedTopic.name, PandaSnackbar.Type.SUCCESS);
                    }

                    dbHelper.saveOrUpdateProgress(newCardModel, currentUserId);//lưu thẻ mới vào bảng UserProgress và đẩy dữ liệu lên cloud
                    SyncService.pushProgressRemote(currentUserId, newCardModel);

                    writeDb.execSQL("UPDATE Topic SET totalCards = totalCards + 1 WHERE topicId = ?", new String[]{targetTopicId}); //cập nhật tổng số từ
                    Cursor c = writeDb.rawQuery("SELECT totalCards, topicName FROM Topic WHERE topicId = ?", new String[]{targetTopicId});
                    if (c.moveToFirst()) {
                        int newCount = c.getInt(0);
                        String tName = c.getString(1);
                        //lấy tên topic và tổng số từ mới sau khi cập nhật để chuẩn bị đồng bộ lên cloud
                        SyncService.pushTopicRemote(currentUserId, targetTopicId, tName, newCount, "Chủ đề của bạn");
                    }
                    c.close();
                } else {//Nếu câu lệnh thêm thất bại
                    //Toast.makeText(getContext(), "Lỗi khi lưu nội dung từ vựng!", Toast.LENGTH_SHORT).show();
                    PandaSnackbar.show(requireActivity().findViewById(android.R.id.content), "Lỗi khi lưu nội dung từ vựng!", PandaSnackbar.Type.ERROR);
                }
                dialog.dismiss();//xong tất cả thao tác thì dimiss cái gioa diện Thêm từ vo topic
            }
        });

        dialog.show();//Hiên thị giao diện Thêm từ vào topic lên
    }

    private void fetchSuggestions(String query) {
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl("https://api.datamuse.com/")
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        DatamuseApi api = retrofit.create(DatamuseApi.class);
        api.getSuggestions(query).enqueue(new Callback<List<DatamuseResponse>>() {
            @Override
            public void onResponse(Call<List<DatamuseResponse>> call, Response<List<DatamuseResponse>> response) {
                // Kiểm tra xem ô nhập liệu có còn focus hay không
                // Nếu người dùng đã ấn Enter hoặc xóa hết chữ, ta lập tức dọn dẹp và chặn luồng này
                if (!etSearchWord.hasFocus() || etSearchWord.getText().toString().trim().isEmpty()) {
                    suggestionList.clear();
                    suggestionAdapter.notifyDataSetChanged();
                    lvSuggestions.setVisibility(View.GONE);
                    return; // Thoát ngay, không cho chạy code hiện ListView bên dưới nữa
                }

                if (response.isSuccessful() && response.body() != null) {
                    suggestionList.clear(); //xóa hết các gợi ý cũ
                    int limit = Math.min(response.body().size(), 5); //lấy tối đa 5 gợi ý đầu tiên nếu số gợi ý > 5
                    for (int i = 0; i < limit; i++) {
                        suggestionList.add(response.body().get(i).word);
                    }

                    if (!suggestionList.isEmpty()) {
                        suggestionAdapter.notifyDataSetChanged(); //thông báo cho adapter biết đã có sự thay đổi, hãy cập nhật lại list view
                        lvSuggestions.setVisibility(View.VISIBLE);
                    } else {
                        lvSuggestions.setVisibility(View.GONE);
                    }
                }
            }

            @Override
            public void onFailure(Call<List<DatamuseResponse>> call, Throwable t) {
                lvSuggestions.setVisibility(View.GONE);
            }
        });
    }

    private void downloadAudioAndSave(String audioUrl, String cardId) {
        if (audioUrl == null || audioUrl.isEmpty()) return; //khoogn có link audio thì thôi, lượn
        String secureUrl = audioUrl.replace("http://", "https://");//chuyển link về https để bảo mật và ko bị chặn
        new Thread(() -> {//tạo một luồng phụ
            try {
                URL url = new URL(secureUrl);
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.connect();//mở kết nối đến đường link
                if (connection.getResponseCode() == HttpURLConnection.HTTP_OK) {//Nếu máy chủ đồng ý thì tải file
                    InputStream input = connection.getInputStream();
                    File audioFile = new File(requireContext().getFilesDir(), cardId + ".mp3");//tạo một file rỗng trong nội bộ unwgs dụng và có tên là cardId.mp3
                    FileOutputStream output = new FileOutputStream(audioFile);//khai báo đối tượng để ghi dữ liệu vào file audio vừa tạo
                    byte[] data = new byte[1024];
                    int count;
                    while ((count = input.read(data)) != -1) {//đọc tối đa 1 kB mỗi lần và ghi vào file audio vừa tạo. biến count đếm số lượng byte thực tế được lấy bởi lệnh read
                        output.write(data, 0, count);
                    }
                    output.flush(); //xả hết dl trong đối tượng và đóng lại
                    output.close();
                    input.close();
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
        }
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
    }

    public static class TopicItem {
        public String id;
        public String name;

        public TopicItem(String id, String name) {
            this.id = id;
            this.name = name;
        }

        @NonNull
        @Override
        public String toString() {
            return name;
        }
    }
}