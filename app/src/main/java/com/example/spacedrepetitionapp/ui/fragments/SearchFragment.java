package com.example.spacedrepetitionapp.ui.fragments;

import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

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
import com.google.firebase.auth.FirebaseAuth;

import org.json.JSONArray;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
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
    private boolean isSelectingSuggestion = false;

    public SearchFragment() {
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_search, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        ViewCompat.setOnApplyWindowInsetsListener(view.findViewById(R.id.fragment_search), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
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
        etSearchWord.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_SEARCH || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                    String query = etSearchWord.getText().toString().trim().toLowerCase();
                    if (!query.isEmpty()) {
                        lvSuggestions.setVisibility(View.GONE);
                        performSearch(query);
                        v.setText("");
                        hideKeyboard();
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
                    showAddToTopicDialog();
                }
            }
        });

        etSearchWord.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (isSelectingSuggestion) return;

                String query = s.toString().trim().toLowerCase();

                if (debounceRunnable != null) {
                    debounceHandler.removeCallbacks(debounceRunnable);
                }

                if (query.isEmpty()) {
                    lvSuggestions.setVisibility(View.GONE);
                    return;
                }

                debounceRunnable = () -> fetchSuggestions(query);
                debounceHandler.postDelayed(debounceRunnable, 300);
            }
        });

        lvSuggestions.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                String selectedWord = suggestionList.get(position);

                isSelectingSuggestion = true;
                etSearchWord.setText(selectedWord);
                etSearchWord.setSelection(selectedWord.length());
                isSelectingSuggestion = false;

                lvSuggestions.setVisibility(View.GONE);
                performSearch(selectedWord);
                etSearchWord.setText("");
                hideKeyboard();
            }
        });
    }

    private void performSearch(String word) {
        progressBarSearch.setVisibility(View.VISIBLE);
        cvSearchResult.setVisibility(View.GONE);
        llEmptyState.setVisibility(View.GONE);

        Retrofit retrofitFreeDict = new Retrofit.Builder()
                .baseUrl("https://api.dictionaryapi.dev/")
                .addConverterFactory(GsonConverterFactory.create())
                .build();
        FreeDictApi freeDictApi = retrofitFreeDict.create(FreeDictApi.class);

        Retrofit retrofitTranslate = new Retrofit.Builder()
                .baseUrl("https://translate.googleapis.com/")
                .addConverterFactory(GsonConverterFactory.create())
                .build();
        GoogleTranslateApi translateApi = retrofitTranslate.create(GoogleTranslateApi.class);

        freeDictApi.getWordDetails(word).enqueue(new Callback<List<FreeDictResponse>>() {
            @Override
            public void onResponse(Call<List<FreeDictResponse>> call, Response<List<FreeDictResponse>> response) {
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    try {
                        FreeDictResponse data = response.body().get(0);
                        StringBuilder engDefinitions = new StringBuilder();
                        StringBuilder engExamples = new StringBuilder();
                        StringBuilder wordTypes = new StringBuilder();

                        if (data.meanings != null && !data.meanings.isEmpty()) {
                            for (FreeDictResponse.Meaning meaning : data.meanings) {
                                String type = meaning.partOfSpeech;
                                wordTypes.append(type).append(", ");

                                if (meaning.definitions != null && !meaning.definitions.isEmpty()) {
                                    FreeDictResponse.Definition def = meaning.definitions.get(0);
                                    engDefinitions.append("• (").append(type).append(") ").append(def.definition).append("\n\n");
                                    if (def.example != null) {
                                        engExamples.append("• (").append(type).append(") ").append(def.example).append("\n\n");
                                    }
                                }
                            }
                        }

                        String wordType = wordTypes.length() > 0 ? wordTypes.substring(0, wordTypes.length() - 2) : "";
                        String fallbackDefinition = engDefinitions.length() > 0 ? engDefinitions.toString().trim() : "Không tìm thấy định nghĩa.";
                        String example = engExamples.length() > 0 ? engExamples.toString().trim() : "Không có ví dụ minh họa.";

                        String ipa = "/.../";
                        if (data.phonetic != null && !data.phonetic.isEmpty()) {
                            ipa = data.phonetic;
                        } else if (data.phonetics != null && !data.phonetics.isEmpty()) {
                            for (FreeDictResponse.Phonetic p : data.phonetics) {
                                if (p.text != null && !p.text.isEmpty()) {
                                    ipa = p.text;
                                    break;
                                }
                            }
                        }

                        String audioUrl = "";
                        if (data.phonetics != null) {
                            for (FreeDictResponse.Phonetic p : data.phonetics) {
                                if (p.audio != null && !p.audio.isEmpty()) {
                                    audioUrl = p.audio;
                                    break;
                                }
                            }
                        }

                        currentAudioUrl = audioUrl;
                        final String finalAudioUrl = audioUrl;
                        if (!finalAudioUrl.isEmpty()) {
                            btnPlayAudio.setVisibility(View.VISIBLE);
                            btnPlayAudio.setOnClickListener(new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    playAudio(finalAudioUrl);
                                }
                            });
                        } else {
                            btnPlayAudio.setVisibility(View.GONE);
                        }

                        final String finalWordType = wordType;
                        final String finalExample = example;
                        final String finalFallbackDef = fallbackDefinition;
                        final String finalIpa = ipa;
                        String tempEngWord = data.word;
                        if (tempEngWord != null && !tempEngWord.isEmpty()) {
                            tempEngWord = tempEngWord.substring(0, 1).toUpperCase() +
                                    tempEngWord.substring(1).toLowerCase();
                        }
                        final String finalEngWord = tempEngWord;

                        translateApi.translateWord(word).enqueue(new Callback<ResponseBody>() {
                            @Override
                            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> transResponse) {
                                String vietnameseMeaning = "";

                                try {
                                    if (transResponse.isSuccessful() && transResponse.body() != null) {
                                        String jsonResponse = transResponse.body().string();
                                        JSONArray jsonArray = new JSONArray(jsonResponse);
                                        String rawText = jsonArray.getJSONArray(0).getJSONArray(0).getString(0);

                                        if (rawText != null && !rawText.isEmpty()) {
                                            vietnameseMeaning = rawText.substring(0, 1).toUpperCase() +
                                                    rawText.substring(1).toLowerCase() + "\n\n";
                                        }
                                    }
                                } catch (Exception e) {
                                    e.printStackTrace();
                                }

                                tvResultWord.setText(finalEngWord);
                                tvResultIPA.setText(String.format("%s (%s)", finalIpa, finalWordType));
                                tvResultExample.setText(finalExample);
                                tvResultMeaning.setText(vietnameseMeaning + finalFallbackDef);

                                progressBarSearch.setVisibility(View.GONE);
                                llEmptyState.setVisibility(View.GONE);
                                cvSearchResult.setVisibility(View.VISIBLE);
                            }

                            @Override
                            public void onFailure(Call<ResponseBody> call, Throwable t) {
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
                        Toast.makeText(getContext(), "Lỗi khi đọc dữ liệu từ vựng", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    progressBarSearch.setVisibility(View.GONE);
                    Toast.makeText(getContext(), "Từ vựng này hơi hiếm hoặc chưa có dữ liệu định nghĩa trong hệ thống.", Toast.LENGTH_SHORT).show();
                    llEmptyState.setVisibility(View.VISIBLE);
                    cvSearchResult.setVisibility(View.GONE);
                }
            }

            @Override
            public void onFailure(Call<List<FreeDictResponse>> call, Throwable t) {
                progressBarSearch.setVisibility(View.GONE);
                Toast.makeText(getContext(), "Lỗi mạng: Không thể kết nối", Toast.LENGTH_SHORT).show();
                llEmptyState.setVisibility(View.VISIBLE);
            }
        });
    }
    private void hideKeyboard(){
        View view = getActivity().getCurrentFocus();
        if(view != null){
            InputMethodManager imm = (InputMethodManager) getActivity().getSystemService(Context.INPUT_METHOD_SERVICE);
            if(imm != null){
                imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
            }
        }
    }
    private void playAudio(String audioUrl) {
        try {
            if (mediaPlayer != null) {
                mediaPlayer.release();
            }
            mediaPlayer = new MediaPlayer();
            mediaPlayer.setDataSource(audioUrl);
            mediaPlayer.prepareAsync();
            mediaPlayer.setOnPreparedListener(mp -> mp.start());
        } catch (Exception e) {
            Toast.makeText(getContext(), "Không thể phát âm thanh lúc này", Toast.LENGTH_SHORT).show();
        }
    }

    private void showAddToTopicDialog() {
        String currentWord = tvResultWord.getText().toString().trim();
        DatabaseHelper dbHelper = DatabaseHelper.getInstance(requireContext());
        String currentUserId = FirebaseAuth.getInstance().getUid();
        String existingTopicName = dbHelper.getTopicNameIfWordExists(currentWord, currentUserId);

        if (existingTopicName != null) {
            new AlertDialog.Builder(getContext()).setTitle("Từ đã tồn tại").
                    setMessage("Từ '" + currentWord + "' đã có trong chủ đề: " + existingTopicName +
                            ". Vui lòng không thêm trùng lặp để đảm bảo hiệu quả học tập.").
                    setPositiveButton("ĐÃ HIỂU", null).show();
            return;
        }

        String currentIpaText = tvResultIPA.getText().toString();
        String currentExample = tvResultExample.getText().toString();
        String currentMeaning = tvResultMeaning.getText().toString();

        if (currentMeaning.contains("•")) {
            currentMeaning = currentMeaning.substring(0, currentMeaning.indexOf("•")).trim();
        }
        if (currentMeaning.contains("\n")) {
            currentMeaning = currentMeaning.substring(0, currentMeaning.indexOf("\n")).trim();
        }

        LayoutInflater inflater = requireActivity().getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.dialog_add_to_topic, null);

        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setView(dialogView);
        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        TextView tvDialogWordPreview = dialogView.findViewById(R.id.tvDialogWordPreview);
        LinearLayout llHasTopics = dialogView.findViewById(R.id.llHasTopics);
        TextView tvNoTopicsWarning = dialogView.findViewById(R.id.tvNoTopicsWarning);
        Spinner spinnerTopics = dialogView.findViewById(R.id.spinnerTopics);
        Button btnCancelAdd = dialogView.findViewById(R.id.btnCancelAdd);
        Button btnSaveWord = dialogView.findViewById(R.id.btnSaveWord);

        tvDialogWordPreview.setText("Lưu từ: " + currentWord);

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT topicId, topicName FROM Topic WHERE userId = ?", new String[]{currentUserId});

        ArrayList<TopicItem> topicList = new ArrayList<>();
        if (cursor.moveToFirst()) {
            do {
                String id = cursor.getString(cursor.getColumnIndexOrThrow("topicId"));
                String name = cursor.getString(cursor.getColumnIndexOrThrow("topicName"));
                topicList.add(new TopicItem(id, name));
            } while (cursor.moveToNext());
            cursor.close();
        }

        if (topicList.isEmpty()) {
            llHasTopics.setVisibility(View.GONE);
            tvNoTopicsWarning.setVisibility(View.VISIBLE);
            btnSaveWord.setEnabled(false);
            btnSaveWord.setBackgroundTintList(android.content.res.ColorStateList.valueOf(getResources().getColor(R.color.grey_200)));
        } else {
            llHasTopics.setVisibility(View.VISIBLE);
            tvNoTopicsWarning.setVisibility(View.GONE);
            ArrayAdapter<TopicItem> adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, topicList);
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spinnerTopics.setAdapter(adapter);
        }

        btnCancelAdd.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });

        String finalCurrentMeaning = currentMeaning;
        btnSaveWord.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                TopicItem selectedTopic = (TopicItem) spinnerTopics.getSelectedItem();
                String targetTopicId = selectedTopic.id;

                String ipa = currentIpaText;
                String wordType = "";
                if (currentIpaText.contains("(") && currentIpaText.contains(")")) {
                    int start = currentIpaText.lastIndexOf("(");
                    int end = currentIpaText.lastIndexOf(")");
                    wordType = currentIpaText.substring(start + 1, end);
                    ipa = currentIpaText.substring(0, start).trim();
                }

                SQLiteDatabase writeDb = dbHelper.getWritableDatabase();
                String newCardId = UUID.randomUUID().toString();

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

                if (cardResult != -1) {
                    downloadAudioAndSave(currentAudioUrl, newCardId);

                    Flashcard newCardModel = new Flashcard();
                    newCardModel.setCardId(newCardId);
                    newCardModel.setFrontWord(currentWord);
                    newCardModel.setBackMeaning(finalCurrentMeaning);
                    newCardModel.setIpa(ipa);
                    newCardModel.setExample(currentExample);
                    newCardModel.setTopicId(targetTopicId);
                    newCardModel.setWordType(wordType);
                    newCardModel.setNextReviewDate(0);
                    newCardModel.setCorrectCount(0);
                    newCardModel.setInterval(0);
                    newCardModel.setLevel(1);
                    newCardModel.setStatus("New");

                    dbHelper.saveOrUpdateProgress(newCardModel, currentUserId);
                    SyncService.pushProgressRemote(currentUserId, newCardModel);

                    writeDb.execSQL("UPDATE Topic SET totalCards = totalCards + 1 WHERE topicId = ?", new String[]{targetTopicId});
                    Cursor c = writeDb.rawQuery("SELECT totalCards, topicName FROM Topic WHERE topicId = ?", new String[]{targetTopicId});
                    if (c.moveToFirst()) {
                        int newCount = c.getInt(0);
                        String tName = c.getString(1);
                        SyncService.pushTopicRemote(currentUserId, targetTopicId, tName, newCount);
                    }
                    c.close();
                    Toast.makeText(getContext(), "Đã lưu vào: " + selectedTopic.name, Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(getContext(), "Lỗi khi lưu nội dung từ vựng!", Toast.LENGTH_SHORT).show();
                }
                dialog.dismiss();
            }
        });

        dialog.show();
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
                if (response.isSuccessful() && response.body() != null) {
                    suggestionList.clear();
                    int limit = Math.min(response.body().size(), 5);
                    for (int i = 0; i < limit; i++) {
                        suggestionList.add(response.body().get(i).word);
                    }

                    if (!suggestionList.isEmpty()) {
                        suggestionAdapter.notifyDataSetChanged();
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
        if (audioUrl == null || audioUrl.isEmpty()) return;
        String secureUrl = audioUrl.replace("http://", "https://");
        new Thread(() -> {
            try {
                URL url = new URL(secureUrl);
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.connect();
                if (connection.getResponseCode() == HttpURLConnection.HTTP_OK) {
                    InputStream input = connection.getInputStream();
                    File audioFile = new File(requireContext().getFilesDir(), cardId + ".mp3");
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