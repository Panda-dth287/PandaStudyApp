package com.example.spacedrepetitionapp.ui.adapters;

import android.database.Cursor;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.spacedrepetitionapp.R;

public class WordAdapter extends RecyclerView.Adapter<WordAdapter.WordViewHolder> {
    public static class WordViewHolder extends RecyclerView.ViewHolder{
        TextView tvWordEng, tvWordType, tvWordIPA, tvWordViet;

        public WordViewHolder(@NonNull View itemView){
            super(itemView);
            tvWordEng = itemView.findViewById(R.id.tvWordEng);
            tvWordType = itemView.findViewById(R.id.tvWordType);
            tvWordIPA = itemView.findViewById(R.id.tvWordIPA);
            tvWordViet = itemView.findViewById(R.id.tvWordViet);
        }
    }
    private Cursor cursor;

    public WordAdapter(Cursor cursor){
        this.cursor = cursor;
    }

    @NonNull
    @Override
    public WordAdapter.WordViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_word, parent, false);
        return new WordViewHolder(view);
        //tạo ra giao diện các thẻ từ mới
    }

    @Override
    public void onBindViewHolder(@NonNull WordAdapter.WordViewHolder holder, int position) {
        if(cursor != null && cursor.moveToPosition(position)){
            bindData(holder);//điền dữ liệu vào các thẻ và hiển thị lên giao diện
            addEvents(holder);//đăng ký các sự kiêện cho thẻ
        }
    }

    @Override
    public int getItemCount() {
        return (cursor != null) ? cursor.getCount() : 0; //lấy số lượng thẻ cần hiện lên
    }

    private void bindData(WordViewHolder holder){
        String wordEng = cursor.getString(cursor.getColumnIndexOrThrow("frontWord"));
        String wordType = cursor.getString(cursor.getColumnIndexOrThrow("wordType"));
        String wordIPA = cursor.getString(cursor.getColumnIndexOrThrow("ipa"));
        String wordViet = cursor.getString(cursor.getColumnIndexOrThrow("backMeaning"));

        holder.tvWordEng.setText(wordEng);
        holder.tvWordType.setText(wordType);
        holder.tvWordIPA.setText(wordIPA);
        holder.tvWordViet.setText(wordViet);
    }

    private void addEvents(WordViewHolder holder){
        holder.itemView.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                if (longClickListener != null && cursor.moveToPosition(holder.getBindingAdapterPosition())) {
                    String cardId = cursor.getString(cursor.getColumnIndexOrThrow("cardId"));
                    String wordEng = cursor.getString(cursor.getColumnIndexOrThrow("frontWord"));
                    longClickListener.onWordLongClick(cardId, wordEng);
                }
                return true;
            }
        });

        holder.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if(clickListener != null && cursor.moveToPosition(holder.getBindingAdapterPosition())){
                    String cardId = cursor.getString(cursor.getColumnIndexOrThrow("cardId"));
                    clickListener.onWordClick(cardId);
                }
            }
        });
    }

    public interface OnWordLongClickListener {
        void onWordLongClick(String cardId, String wordEng);
    }

    public interface OnWordClickListener{
        void onWordClick(String cardId);
    }

    private OnWordLongClickListener longClickListener;
    private OnWordClickListener clickListener;

    public void setOnWordLongClickListener(OnWordLongClickListener listener) {
        this.longClickListener = listener;
    }

    public void setOnWordClickListener (OnWordClickListener listener){
        this.clickListener = listener;
    }
}