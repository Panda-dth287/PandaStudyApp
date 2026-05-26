package com.example.spacedrepetitionapp.ui.adapters;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.spacedrepetitionapp.R;

import java.util.List;

public class WordDetailAdapter extends ArrayAdapter<String> {
    private int levelValue;
    private Context context;

    public WordDetailAdapter(@NonNull Context context, List<String> words, int levelValue) {
        super(context, 0, words);
        this.context = context;
        this.levelValue = levelValue;
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.item_word_detail, parent, false);
        }

        TextView tvWord = convertView.findViewById(R.id.tvWordItem);
        String word = getItem(position);
        tvWord.setText(word);

        // 1. RESET ĐỂ TRÁNH LỖI HIỂN THỊ KHI CUỘN
        tvWord.setTypeface(null, Typeface.NORMAL);
        tvWord.setShadowLayer(0, 0, 0, Color.TRANSPARENT);

        // 2. PHÂN TÁCH HIỆU ỨNG TỪNG LEVEL
        switch (levelValue) {
            case 1:
                // Level 1 (Khởi động): Chữ xám xanh đậm, không hiệu ứng
                tvWord.setTextColor(Color.parseColor("#334155"));
                break;

            case 2:
                // Level 2 (Đang lên): Chữ Xanh lá ngọc, in đậm
                tvWord.setTextColor(Color.parseColor("#059669"));
                tvWord.setTypeface(null, Typeface.BOLD);
                break;

            case 3:
                // Level 3 (Bứt phá): Chữ Tím Violet, in đậm, phát sáng mờ
                tvWord.setTextColor(Color.parseColor("#7C3AED"));
                tvWord.setTypeface(null, Typeface.BOLD);
                tvWord.setShadowLayer(8f, 0f, 0f, Color.parseColor("#D8B4FE"));
                break;

            case 4:
                // Level 4 (Cao thủ): Chữ Đỏ Crimson, in đậm, phát sáng mạnh
                tvWord.setTextColor(Color.parseColor("#E11D48"));
                tvWord.setTypeface(null, Typeface.BOLD);
                tvWord.setShadowLayer(12f, 0f, 0f, Color.parseColor("#FDA4AF"));
                break;

            case 5:
                // Level Master (Vinh quang): Chữ Vàng Gold, in nghiêng đậm, hào quang rực rỡ
                tvWord.setTextColor(Color.parseColor("#F59E0B"));
                tvWord.setTypeface(null, Typeface.BOLD_ITALIC);
                tvWord.setShadowLayer(15f, 0f, 0f, Color.parseColor("#FCD34D"));
                break;

            default:
                tvWord.setTextColor(Color.parseColor("#000000"));
                break;
        }

        return convertView;
    }
}