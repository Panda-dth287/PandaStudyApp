package com.example.spacedrepetitionapp.ui.fragments;

import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.spacedrepetitionapp.R;
import com.example.spacedrepetitionapp.database.DatabaseHelper;
import com.example.spacedrepetitionapp.models.Topic;
import com.example.spacedrepetitionapp.ui.adapters.TopicAdapter;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class HomeFragment extends Fragment {
    private RecyclerView rvTopics;
    private TopicAdapter topicAdapter;
    private DatabaseHelper databaseHelper;
    private ImageView ivHomePanda;
    private FloatingActionButton fabAddTopic;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);
        rvTopics = view.findViewById(R.id.rvTopics);
        ivHomePanda = view.findViewById(R.id.ivHomePanda);
        fabAddTopic = view.findViewById(R.id.fabAddTopic);

        // Thiết lập LayoutManager phẳng cho RecyclerView chính
        rvTopics.setLayoutManager(new LinearLayoutManager(getContext()));

        fabAddTopic.setOnClickListener(v -> showAddTopicDialog());

        initData();
        return view;
    }

    private void initData() {
        databaseHelper = DatabaseHelper.getInstance(requireContext());
        String currentUserId = FirebaseAuth.getInstance().getUid();
        if (currentUserId == null) currentUserId = "SYSTEM";

        // 1. Lấy dữ liệu đã nhóm từ Database
        Map<String, List<Topic>> groupedTopics = databaseHelper.getTopicsGroupedByLevel(currentUserId);

        // 2. Trộn Header và Topic vào một danh sách hiển thị
        List<Object> displayList = new ArrayList<>();
        for (Map.Entry<String, List<Topic>> entry : groupedTopics.entrySet()) {
            displayList.add(entry.getKey()); // Thêm nhãn "Trình độ A (Cơ bản)"...
            displayList.addAll(entry.getValue()); // Thêm các Topic thuộc trình độ đó
        }

        // 3. Khởi tạo Adapter với danh sách đã trộn
        topicAdapter = new TopicAdapter(displayList);
        topicAdapter.setOnTopicLongClickListener((topicId, topicName, isDefault) -> {
            handleTopicLongClick(topicId, topicName, isDefault, FirebaseAuth.getInstance().getUid());
        });

        rvTopics.setAdapter(topicAdapter);

        if (isAdded()) {
            Glide.with(this).load(R.drawable.panda_load).into(ivHomePanda);
        }
    }

    private void showAddTopicDialog() {
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_add_topic, null);
        TextInputEditText etTopicName = dialogView.findViewById(R.id.etTopicName);

        new AlertDialog.Builder(getContext())
                .setTitle("Thêm chủ đề mới")
                .setView(dialogView)
                .setPositiveButton("Thêm", (dialog, which) -> {
                    String name = etTopicName.getText().toString().trim();
                    if (!name.isEmpty()) {
                        String currentUserId = FirebaseAuth.getInstance().getUid();
                        ContentValues v = new ContentValues();
                        v.put("topicId", UUID.randomUUID().toString());
                        v.put("topicName", name);
                        v.put("isDefault", 0);
                        v.put("totalCards", 0);
                        v.put("userId", currentUserId != null ? currentUserId : "SYSTEM");
                        v.put("levelLabel", "Chủ đề của bạn"); // Nhãn cho các mục tự tạo

                        databaseHelper.getWritableDatabase().insert("Topic", null, v);
                        initData();
                    }
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void handleTopicLongClick(String topicId, String topicName, boolean isDefault, String currentUserId) {
        if (isDefault) {
            Toast.makeText(getContext(), "Không thể chỉnh sửa chủ đề hệ thống", Toast.LENGTH_SHORT).show();
            return;
        }

        String[] options = {"Xóa chủ đề"};
        new AlertDialog.Builder(getContext())
                .setTitle(topicName)
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        new AlertDialog.Builder(getContext())
                                .setMessage("Bạn có chắc chắn muốn xóa chủ đề này?")
                                .setPositiveButton("Xóa", (d, w) -> {
                                    databaseHelper.deleteTopic(topicId, currentUserId != null ? currentUserId : "SYSTEM");
                                    initData();
                                })
                                .setNegativeButton("Hủy", null).show();
                    }
                }).show();
    }

    @Override
    public void onResume() {
        super.onResume();
        initData();
    }
}