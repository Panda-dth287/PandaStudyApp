package com.example.spacedrepetitionapp.ui.fragments;

import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.DialogInterface;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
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
import com.example.spacedrepetitionapp.services.SyncService;
import com.example.spacedrepetitionapp.ui.adapters.TopicAdapter;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.UUID;

public class HomeFragment extends Fragment {
    private RecyclerView rvTopics;
    private TopicAdapter topicAdapter;
    private DatabaseHelper databaseHelper;
    private Cursor cursor;
    private FloatingActionButton fabAddTopic;
    private ImageView ivHomePanda;

    public HomeFragment() {
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        findViews(view);
        initData();
        addEvents();
    }

    private void findViews(View view) {
        rvTopics = view.findViewById(R.id.rvTopics);
        rvTopics.setLayoutManager(new LinearLayoutManager(getContext()));
        fabAddTopic = view.findViewById(R.id.fabAddTopic);
        ivHomePanda = view.findViewById(R.id.ivHomePanda);
    }

    private void addEvents() {
        fabAddTopic.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAddTopicDialog();
            }
        });
    }

    private void showAddTopicDialog() {
        LayoutInflater inflater = requireActivity().getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.dialog_add_topic, null);

        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setView(dialogView);
        AlertDialog dialog = builder.create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        TextInputEditText etTopicName = dialogView.findViewById(R.id.etTopicName);
        Button btnCancel = dialogView.findViewById(R.id.btnCancelTopic);
        Button btnSave = dialogView.findViewById(R.id.btnSaveTopic);

        btnCancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });

        btnSave.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String rawTopicName = etTopicName.getText().toString().trim();
                if (rawTopicName.isEmpty()) {
                    etTopicName.setError("Vui lòng nhập tên chủ đề!");
                    return;
                }
                String topicName = capitalizeEachWord(rawTopicName);

                SQLiteDatabase temp_db = databaseHelper.getReadableDatabase();

                Cursor checkCursor = temp_db.rawQuery(
                        "SELECT 1 FROM Topic WHERE topicName = ? COLLATE NOCASE",
                        new String[]{topicName}
                );

                if (checkCursor != null && checkCursor.getCount() > 0) {
                    checkCursor.close();
                    etTopicName.setError("Chủ đề này đã tồn tại!");
                    Toast.makeText(getContext(), "Vui lòng chọn tên khác.", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (checkCursor != null) {
                    checkCursor.close();
                }

                FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
                if (currentUser == null) {
                    Toast.makeText(getContext(), "Lỗi: Bạn chưa đăng nhập!", Toast.LENGTH_SHORT).show();
                    return;
                }
                String currentUserId = currentUser.getUid();

                String newTopicId = UUID.randomUUID().toString();

                SQLiteDatabase db = databaseHelper.getWritableDatabase();
                ContentValues values = new ContentValues();
                values.put("topicId", newTopicId);
                values.put("topicName", topicName);
                values.put("isDefault", 0);
                values.put("totalCards", 0);
                values.put("userId", currentUserId);

                long result = db.insert("Topic", null, values);

                if (result != -1) {
                    SyncService.pushTopicRemote(currentUserId, newTopicId, topicName, 0);
                    Toast.makeText(getContext(), "Đã tạo chủ đề: " + topicName, Toast.LENGTH_SHORT).show();
                    dialog.dismiss();

                    if (cursor != null && !cursor.isClosed()) {
                        cursor.close();
                    }
                    cursor = databaseHelper.getReadableDatabase().rawQuery("SELECT * FROM Topic WHERE isDefault = 1 OR userId = ?",
                            new String[]{currentUserId});

                    topicAdapter = new TopicAdapter(cursor);

                    topicAdapter.setOnTopicLongClickListener((topicId, topicNameAdapter, isDefault) -> {
                        handleTopicLongClick(topicId, topicNameAdapter, isDefault, currentUserId);
                    });

                    rvTopics.setAdapter(topicAdapter);

                } else {
                    Toast.makeText(getContext(), "Có lỗi xảy ra khi lưu vào CSDL!", Toast.LENGTH_SHORT).show();
                }
            }
        });

        dialog.show();
    }

    private void initData() { //Hieu
        if (cursor != null && !cursor.isClosed()) {
            cursor.close();//Dong con tro cu -> tranh ro ri RAM
        }

        databaseHelper = DatabaseHelper.getInstance(requireContext());
        String currentUserId = FirebaseAuth.getInstance().getUid();
        //Lay ra danh sach cac Topic he thong va cua User tao ra
        cursor = databaseHelper.getReadableDatabase().rawQuery("SELECT * FROM Topic WHERE isDefault = 1 OR userId = ?",
                new String[]{currentUserId});

        topicAdapter = new TopicAdapter(cursor);//Do du lieu vao adapter de no ve giao dien
        //Thiet lap su kien nhan giu cho tung topic
        topicAdapter.setOnTopicLongClickListener((topicId, topicName, isDefault) -> {
            handleTopicLongClick(topicId, topicName, isDefault, currentUserId);
        });

        rvTopics.setAdapter(topicAdapter);//Gan adapter vao danh sach de hien thi len man hinh

        Glide.with(this)
                .load(R.drawable.panda_load)
                .into(ivHomePanda);
    }

    private void handleTopicLongClick(String topicId, String topicName, boolean isDefault, String currentUserId) {
        if (isDefault) {
            Toast.makeText(getContext(), "Không thể chỉnh sửa hoặc xóa chủ đề Hệ thống!", Toast.LENGTH_SHORT).show();
            return;
        }

        CharSequence[] options = new CharSequence[]{"Xóa toàn bộ từ vựng", "Xóa chủ đề này"};
        new AlertDialog.Builder(getContext())
                .setTitle("Tùy chọn: " + topicName)
                .setItems(options, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (which == 0) {
                            new AlertDialog.Builder(getContext())
                                    .setTitle("Cảnh báo")
                                    .setMessage("Xóa toàn bộ từ vựng trong chủ đề này? Hành động không thể hoàn tác.")
                                    .setPositiveButton("Xóa sạch", new DialogInterface.OnClickListener() {
                                        @Override
                                        public void onClick(DialogInterface d, int w) {
                                            databaseHelper.deleteAllFlashcardsInTopic(topicId, currentUserId);
                                            Toast.makeText(getContext(), "Đã xóa sạch từ vựng", Toast.LENGTH_SHORT).show();
                                            initData();
                                        }
                                    })
                                    .setNegativeButton("Hủy", null).show();
                        } else if (which == 1) {
                            new AlertDialog.Builder(getContext())
                                    .setTitle("Cảnh báo")
                                    .setMessage("Xóa hoàn toàn chủ đề này?")
                                    .setPositiveButton("Xóa chủ đề", new DialogInterface.OnClickListener() {
                                        @Override
                                        public void onClick(DialogInterface d, int w) {
                                            databaseHelper.deleteTopic(topicId, currentUserId);
                                            Toast.makeText(getContext(), "Đã xóa chủ đề", Toast.LENGTH_SHORT).show();
                                            initData();
                                        }
                                    })
                                    .setNegativeButton("Hủy", null).show();
                        }
                    }
                }).show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (cursor != null && !cursor.isClosed()) {
            cursor.close();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        initData();
    }

    private String capitalizeEachWord(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        String[] words = text.split("\\s+");
        StringBuilder capitalizedString = new StringBuilder();

        for (String word : words) {
            if (word.length() > 0) {
                capitalizedString.append(word.substring(0, 1).toUpperCase())
                        .append(word.substring(1).toLowerCase())
                        .append(" ");
            }
        }
        return capitalizedString.toString().trim();
    }
}