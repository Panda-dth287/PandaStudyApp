package com.example.spacedrepetitionapp.ui.adapters;

import android.content.Intent;
import android.database.Cursor;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.spacedrepetitionapp.R;
import com.example.spacedrepetitionapp.ui.activities.WordList;

public class TopicAdapter extends RecyclerView.Adapter<TopicAdapter.TopicViewHolder> {
    private Cursor cursor;

    public interface OnTopicLongClickListener {
        void onTopicLongClick(String topicId, String topicName, boolean isDefault);
    }

    private OnTopicLongClickListener longClickListener;

    public void setOnTopicLongClickListener(OnTopicLongClickListener listener) {
        this.longClickListener = listener;
    }

    public TopicAdapter(Cursor cursor){
        this.cursor = cursor;
    }

    public static class TopicViewHolder extends RecyclerView.ViewHolder{
        TextView tvName, tvCount;
        private ImageButton btnPlayTopic;

        public TopicViewHolder(@NonNull View itemView){
            super(itemView);
            tvName = itemView.findViewById(R.id.tvTopicName);
            tvCount = itemView.findViewById(R.id.tvWordCount);
            btnPlayTopic = itemView.findViewById(R.id.btnPlayTopic);
        }
    }

    @NonNull
    @Override
    public TopicAdapter.TopicViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_topic, parent, false);
        return new TopicViewHolder(view);
    }//Tao san mot vai ViewHolder lap day man hinh va them 1-2 viewholder du phong

    @Override
    public void onBindViewHolder(@NonNull TopicAdapter.TopicViewHolder holder, int position) {
        if(cursor != null && cursor.moveToPosition(position)){
            bindData(holder);
            addEvents(holder);
        }
    }//Duoc goi den moi khi co vung du lieu moi can do du lieu

    @Override
    public int getItemCount() {
        return (cursor != null) ? cursor.getCount() : 0;
    }//Duoc goi dau tien de tinh toan xem nen ve bao nhieu vung du lieu tuong ung so dong du lieu cursor truy van ra

    private void bindData(TopicViewHolder holder){
        String name = cursor.getString(cursor.getColumnIndexOrThrow("topicName"));
        int count = cursor.getInt(cursor.getColumnIndexOrThrow("totalCards"));
        holder.tvName.setText(name);
        holder.tvCount.setText(count + " từ");
    }

    private void addEvents(TopicViewHolder holder){
        View.OnClickListener openWordList = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int position = holder.getBindingAdapterPosition();
                if(position != RecyclerView.NO_POSITION && cursor.moveToPosition(position)){
                    String topicId = cursor.getString(cursor.getColumnIndexOrThrow("topicId"));
                    String topicName = cursor.getString(cursor.getColumnIndexOrThrow("topicName"));
                    int isDefault = cursor.getInt(cursor.getColumnIndexOrThrow("isDefault"));

                    Intent intent = new Intent(v.getContext(), WordList.class);
                    intent.putExtra("topicId", topicId);
                    intent.putExtra("topicName", topicName);
                    intent.putExtra("isDefault", isDefault);

                    v.getContext().startActivity(intent);
                }
            }
        };

        holder.itemView.setOnClickListener(openWordList);
        holder.btnPlayTopic.setOnClickListener(openWordList);

        holder.itemView.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                if(longClickListener != null && cursor.moveToPosition(holder.getBindingAdapterPosition())){
                    String topicId = cursor.getString(cursor.getColumnIndexOrThrow("topicId"));
                    String topicName = cursor.getString(cursor.getColumnIndexOrThrow("topicName"));
                    int isDefault = cursor.getInt(cursor.getColumnIndexOrThrow("isDefault"));
                    longClickListener.onTopicLongClick(topicId, topicName, isDefault == 1);
                }
                return true;
            }
        });
    }
}