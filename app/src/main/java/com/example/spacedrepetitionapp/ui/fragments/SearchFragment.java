package com.example.spacedrepetitionapp.ui.fragments;

import android.os.Bundle;
import android.util.Log;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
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
import com.example.spacedrepetitionapp.api.MyMemoryApi;
import com.example.spacedrepetitionapp.api.MyMemoryResponse;

import java.util.List;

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
    private android.media.MediaPlayer mediaPlayer;

    public SearchFragment() {
        // Required empty public constructor
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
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

    public void findViews(View view){
        etSearchWord = view.findViewById(R.id.etSearchWord);
        llEmptyState = view.findViewById(R.id.llEmptyState);
        cvSearchResult = view.findViewById(R.id.cvSearchResult);
        tvResultWord = view.findViewById(R.id.tvResultWord);
        tvResultIPA = view.findViewById(R.id.tvResultIPA);
        tvResultMeaning = view.findViewById(R.id.tvResultMeaning);
        tvResultExample = view.findViewById(R.id.tvResultExample);
        btnPlayAudio = view.findViewById(R.id.btnPlayAudio);
    }

    public void addEvents(){
        etSearchWord.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH ||
                    (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {

                String query = etSearchWord.getText().toString().trim().toLowerCase();
                if (!query.isEmpty()) {
                    performSearch(query);
                    v.setText("");
                }
                return true;
            }
            return false;
        });
    }

    private void performSearch(String word) {
        Retrofit retrofitFreeDict = new Retrofit.Builder()
                .baseUrl("https://api.dictionaryapi.dev/")
                .addConverterFactory(GsonConverterFactory.create())
                .build();
        FreeDictApi freeDictApi = retrofitFreeDict.create(FreeDictApi.class);

        Retrofit retrofitTranslate = new Retrofit.Builder()
                .baseUrl("https://api.mymemory.translated.net/")
                .addConverterFactory(GsonConverterFactory.create())
                .build();
        MyMemoryApi translateApi = retrofitTranslate.create(MyMemoryApi.class);

        // BẮT ĐẦU LUỒNG 1: Lấy thông tin tiếng Anh
        freeDictApi.getWordDetails(word).enqueue(new Callback<List<FreeDictResponse>>() {
            @Override
            public void onResponse(Call<List<FreeDictResponse>> call, Response<List<FreeDictResponse>> response) {
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    try {
                        FreeDictResponse data = response.body().get(0);

                        // --- CODE MỚI: Quét tất cả loại từ (Danh từ, Động từ, Tính từ...) ---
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

                        // Cắt dấu phẩy thừa ở cuối chuỗi wordTypes
                        String wordType = wordTypes.length() > 0 ? wordTypes.substring(0, wordTypes.length() - 2) : "";
                        String fallbackDefinition = engDefinitions.length() > 0 ? engDefinitions.toString().trim() : "Không tìm thấy định nghĩa.";
                        String example = engExamples.length() > 0 ? engExamples.toString().trim() : "Không có ví dụ minh họa.";
                        // -------------------------------------------------------------------

                        // Lọc lấy IPA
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

                        // Lọc lấy Audio Link
                        String audioUrl = "";
                        if (data.phonetics != null) {
                            for (FreeDictResponse.Phonetic p : data.phonetics) {
                                if (p.audio != null && !p.audio.isEmpty()) {
                                    audioUrl = p.audio;
                                    break;
                                }
                            }
                        }

                        final String finalAudioUrl = audioUrl;
                        if (!finalAudioUrl.isEmpty()) {
                            btnPlayAudio.setVisibility(View.VISIBLE);
                            btnPlayAudio.setOnClickListener(v -> playAudio(finalAudioUrl));
                        } else {
                            btnPlayAudio.setVisibility(View.GONE);
                        }

                        // CÁC BIẾN CHUẨN BỊ CHO UI
                        final String finalWordType = wordType;
                        final String finalExample = example;
                        final String finalFallbackDef = fallbackDefinition;
                        final String finalIpa = ipa;

                        // BẮT ĐẦU LUỒNG 2: Dịch từ đó sang Tiếng Việt
                        translateApi.translateWord(word, "en|vi").enqueue(new Callback<MyMemoryResponse>() {
                            @Override
                            public void onResponse(Call<MyMemoryResponse> call, Response<MyMemoryResponse> transResponse) {
                                String vietnameseMeaning = "";

                                if (transResponse.isSuccessful() && transResponse.body() != null) {
                                    // Lấy nghĩa tiếng Việt thành công!
                                    vietnameseMeaning = transResponse.body().responseData.translatedText.toUpperCase() + "\n\n";
                                }

                                // GẮN TOÀN BỘ DỮ LIỆU LÊN GIAO DIỆN
                                tvResultWord.setText(data.word);
                                tvResultIPA.setText(String.format("%s (%s)", finalIpa, finalWordType));
                                tvResultExample.setText(finalExample);

                                // Nối nghĩa Tiếng Việt in hoa lên trên, Tiếng Anh ở dưới
                                tvResultMeaning.setText(vietnameseMeaning + finalFallbackDef);

                                llEmptyState.setVisibility(View.GONE);
                                cvSearchResult.setVisibility(View.VISIBLE);
                            }

                            @Override
                            public void onFailure(Call<MyMemoryResponse> call, Throwable t) {
                                // Nếu API dịch mạng lỗi, chỉ hiện nghĩa tiếng Anh
                                tvResultWord.setText(data.word);
                                tvResultIPA.setText(String.format("%s (%s)", finalIpa, finalWordType));
                                tvResultExample.setText(finalExample);
                                tvResultMeaning.setText(finalFallbackDef);

                                llEmptyState.setVisibility(View.GONE);
                                cvSearchResult.setVisibility(View.VISIBLE);
                            }
                        });

                    } catch (Exception e) {
                        Toast.makeText(getContext(), "Lỗi khi đọc dữ liệu từ vựng", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(getContext(), "Không tìm thấy từ này trong từ điển!", Toast.LENGTH_SHORT).show();
                    llEmptyState.setVisibility(View.VISIBLE);
                    cvSearchResult.setVisibility(View.GONE);
                }
            }

            @Override
            public void onFailure(Call<List<FreeDictResponse>> call, Throwable t) {
                Toast.makeText(getContext(), "Lỗi mạng: Không thể kết nối", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void playAudio(String audioUrl) {
        try {
            if (mediaPlayer != null) {
                mediaPlayer.release();
            }
            mediaPlayer = new android.media.MediaPlayer();
            mediaPlayer.setDataSource(audioUrl);
            mediaPlayer.prepareAsync();

            mediaPlayer.setOnPreparedListener(mp -> mp.start());

        } catch (Exception e) {
            Toast.makeText(getContext(), "Không thể phát âm thanh lúc này", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
        }
    }
}