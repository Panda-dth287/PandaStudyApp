package com.example.spacedrepetitionapp.ui.adapters;

import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.spacedrepetitionapp.R;
import com.example.spacedrepetitionapp.models.Topic;
import com.example.spacedrepetitionapp.ui.activities.WordList;
import java.util.List;

public class TopicAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private List<Object> items;
    private static final int TYPE_HEADER = 0;
    private static final int TYPE_TOPIC = 1;

    private int[] topicImages = {
            R.drawable.panda1, R.drawable.panda2, R.drawable.panda3, R.drawable.panda4,
            R.drawable.panda5, R.drawable.panda6, R.drawable.panda7, R.drawable.panda8,
            R.drawable.panda9, R.drawable.panda10, R.drawable.panda11, R.drawable.panda12,
            R.drawable.panda13, R.drawable.panda14, R.drawable.panda15, R.drawable.panda16
    };

    public interface OnTopicLongClickListener {
        void onTopicLongClick(String topicId, String topicName, boolean isDefault);
    }

    private OnTopicLongClickListener longClickListener;

    public void setOnTopicLongClickListener(OnTopicLongClickListener listener) {
        this.longClickListener = listener;
    }

    public TopicAdapter(List<Object> items) {
        this.items = items;
    }

    @Override
    public int getItemViewType(int position) {
        if (items.get(position) instanceof String) return TYPE_HEADER;
        return TYPE_TOPIC;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == TYPE_HEADER) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_group_header, parent, false);
            return new HeaderViewHolder(view);
        } else {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_topic, parent, false);
            return new TopicViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (getItemViewType(position) == TYPE_HEADER) {
            ((HeaderViewHolder) holder).tvHeader.setText((String) items.get(position));
        } else {
            Topic topic = (Topic) items.get(position);
            TopicViewHolder tHolder = (TopicViewHolder) holder;

            tHolder.tvName.setText(topic.getTopicName());
            tHolder.tvCount.setText(topic.getTotalCards() + " từ");

            int imageIndex = position % topicImages.length;
            tHolder.ivTopicIcon.setImageResource(topicImages[imageIndex]);

            View.OnClickListener clickListener = v -> {
                Intent intent = new Intent(v.getContext(), WordList.class);
                intent.putExtra("topicId", topic.getTopicId());
                intent.putExtra("topicName", topic.getTopicName());
                // Chuyển boolean sang int 1/0 cho Activity WordList
                intent.putExtra("isDefault", topic.isDefault() ? 1 : 0);
                v.getContext().startActivity(intent);
            };

            tHolder.itemView.setOnClickListener(clickListener);
            tHolder.btnPlayTopic.setOnClickListener(clickListener);

            tHolder.itemView.setOnLongClickListener(v -> {
                if (longClickListener != null) {
                    // Gọi đúng method isDefault() từ model
                    longClickListener.onTopicLongClick(topic.getTopicId(), topic.getTopicName(), topic.isDefault());
                }
                return true;
            });
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public static class HeaderViewHolder extends RecyclerView.ViewHolder {
        TextView tvHeader;
        public HeaderViewHolder(@NonNull View itemView) {
            super(itemView);
            tvHeader = itemView.findViewById(R.id.tvLevelHeader);
        }
    }

    public static class TopicViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvCount;
        ImageButton btnPlayTopic;
        ImageView ivTopicIcon;
        public TopicViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvTopicName);
            tvCount = itemView.findViewById(R.id.tvWordCount);
            btnPlayTopic = itemView.findViewById(R.id.btnPlayTopic);
            ivTopicIcon = itemView.findViewById(R.id.ivTopicIcon);
        }
    }
}