package com.example.spacedrepetitionapp.ui.fragments;

import android.app.AlertDialog;
import android.database.Cursor;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.spacedrepetitionapp.R;
import com.example.spacedrepetitionapp.database.DatabaseHelper;
import com.example.spacedrepetitionapp.services.SyncService;
import com.example.spacedrepetitionapp.ui.adapters.TopicAdapter;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;

public class HomeFragment extends Fragment {
    private RecyclerView rvTopics;
    private TopicAdapter topicAdapter;
    private DatabaseHelper databaseHelper;
    private Cursor cursor;
    private FloatingActionButton fabAddTopic;

    public HomeFragment() {
    }

    public void findViews(View view){
        rvTopics = view.findViewById(R.id.rvTopics);
        rvTopics.setLayoutManager(new LinearLayoutManager(getContext()));
        fabAddTopic = view.findViewById(R.id.fabAddTopic);
    }
    public void addEvents(){
        fabAddTopic.setOnClickListener(v -> {
            showAddTopicDialog();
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

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnSave.setOnClickListener(v -> {
            String rawTopicName = etTopicName.getText().toString().trim();
            if (rawTopicName.isEmpty()) {
                etTopicName.setError("Vui lòng nhập tên chủ đề!");
                return;
            }
            String topicName = capitalizeEachWord(rawTopicName);

            // ===============================================================
            // --- ĐOẠN CODE MỚI: KIỂM TRA TRÙNG LẶP TÊN CHỦ ĐỀ ---
            // ===============================================================
            android.database.sqlite.SQLiteDatabase temp_db = databaseHelper.getReadableDatabase();

            // Dùng COLLATE NOCASE để so sánh không phân biệt hoa thường (VD: "Money" và "money" coi là trùng)
            android.database.Cursor checkCursor = temp_db.rawQuery(
                    "SELECT 1 FROM Topic WHERE topicName = ? COLLATE NOCASE",
                    new String[]{topicName}
            );

            if (checkCursor != null && checkCursor.getCount() > 0) {
                // Nếu Count > 0 nghĩa là đã tìm thấy chủ đề trùng tên
                checkCursor.close();
                etTopicName.setError("Chủ đề này đã tồn tại!");
                Toast.makeText(getContext(), "Vui lòng chọn tên khác.", Toast.LENGTH_SHORT).show();
                return; // << Lệnh return này sẽ CẤM chạy tiếp đoạn code Lưu phía dưới
            }
            if (checkCursor != null) {
                checkCursor.close(); // Dọn dẹp RAM nếu không trùng
            }
            // ===============================================================

            // 1. Lấy userId hiện tại từ Firebase
            com.google.firebase.auth.FirebaseUser currentUser = com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser();
            if (currentUser == null) {
                Toast.makeText(getContext(), "Lỗi: Bạn chưa đăng nhập!", Toast.LENGTH_SHORT).show();
                return;
            }
            String currentUserId = currentUser.getUid();

            // 2. Tạo topicId ngẫu nhiên
            String newTopicId = java.util.UUID.randomUUID().toString();

            // 3. Chuẩn bị dữ liệu theo đúng cấu trúc bảng Topic của DatabaseHelper
            android.database.sqlite.SQLiteDatabase db = databaseHelper.getWritableDatabase();
            android.content.ContentValues values = new android.content.ContentValues();
            values.put("topicId", newTopicId);
            values.put("topicName", topicName);
            values.put("isDefault", 0); // 0 = False (Đây là chủ đề cá nhân, không phải mặc định)
            values.put("totalCards", 0); // Chủ đề mới chưa có thẻ nào
            values.put("userId", currentUserId);

            // 4. Lưu vào SQLite
            long result = db.insert("Topic", null, values);

            if (result != -1) {
                SyncService.pushTopicRemote(currentUserId, newTopicId, topicName, 0);
                Toast.makeText(getContext(), "Đã tạo chủ đề: " + topicName, Toast.LENGTH_SHORT).show();
                dialog.dismiss();

                // 5. Cập nhật (Refresh) lại danh sách RecyclerView ngay lập tức
                if (cursor != null && !cursor.isClosed()) {
                    cursor.close(); // Đóng con trỏ cũ
                }
                // Truy vấn lại dữ liệu mới nhất
                cursor = databaseHelper.getReadableDatabase().rawQuery("SELECT * FROM Topic WHERE isDefault = 1 OR userId = ?",
                        new String[]{currentUserId});
                // Tạo Adapter mới và gán lại cho RecyclerView (giống hệt hàm initData của bạn)
                topicAdapter = new TopicAdapter(cursor);
                rvTopics.setAdapter(topicAdapter);

            } else {
                Toast.makeText(getContext(), "Có lỗi xảy ra khi lưu vào CSDL!", Toast.LENGTH_SHORT).show();
            }
        });

        dialog.show();
    }

    public void initData(){
        //ĐÓng cursor cũ
        if (cursor != null && !cursor.isClosed()) {
            cursor.close();
        }

        databaseHelper = DatabaseHelper.getInstance(requireContext());
        String currentUserId = FirebaseAuth.getInstance().getUid();
        cursor = databaseHelper.getReadableDatabase().rawQuery("SELECT * FROM Topic WHERE isDefault = 1 OR userId = ?",
                new String[]{currentUserId});

        topicAdapter = new TopicAdapter(cursor);
        // --- ĐOẠN CODE MỚI THÊM: BẮT SỰ KIỆN TÙY CHỌN TOPIC ---
        topicAdapter.setOnTopicLongClickListener((topicId, topicName, isDefault) -> {
            if (isDefault) {
                Toast.makeText(getContext(), "Không thể chỉnh sửa hoặc xóa chủ đề Hệ thống!", Toast.LENGTH_SHORT).show();
                return;
            }

            CharSequence[] options = new CharSequence[]{"Xóa toàn bộ từ vựng", "Xóa chủ đề này"};
            new AlertDialog.Builder(getContext())
                    .setTitle("Tùy chọn: " + topicName)
                    .setItems(options, (dialog, which) -> {
                        if (which == 0) { // Xóa toàn bộ từ
                            new AlertDialog.Builder(getContext())
                                    .setTitle("Cảnh báo")
                                    .setMessage("Xóa toàn bộ từ vựng trong chủ đề này? Hành động không thể hoàn tác.")
                                    .setPositiveButton("Xóa sạch", (d, w) -> {
                                        databaseHelper.deleteAllFlashcardsInTopic(topicId, currentUserId);
                                        Toast.makeText(getContext(), "Đã xóa sạch từ vựng", Toast.LENGTH_SHORT).show();
                                        initData(); // Refresh màn hình
                                    })
                                    .setNegativeButton("Hủy", null).show();
                        } else if (which == 1) { // Xóa Topic
                            new AlertDialog.Builder(getContext())
                                    .setTitle("Cảnh báo")
                                    .setMessage("Xóa hoàn toàn chủ đề này?")
                                    .setPositiveButton("Xóa chủ đề", (d, w) -> {
                                        databaseHelper.deleteTopic(topicId, currentUserId);
                                        Toast.makeText(getContext(), "Đã xóa chủ đề", Toast.LENGTH_SHORT).show();
                                        initData(); // Refresh màn hình
                                    })
                                    .setNegativeButton("Hủy", null).show();
                        }
                    }).show();
        });
        // -----------------------------------------------------
        rvTopics.setAdapter(topicAdapter);
    }

    @Override
    public void onDestroyView(){
        super.onDestroyView();
        if(cursor != null && !cursor.isClosed()){
            cursor.close();
        }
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

    @Override
    public void onResume() {
        super.onResume();
        // Mỗi khi màn hình Home hiện lên (VD: bấm Back từ WordList về), tự động tải lại dữ liệu!
        initData();
    }
    private String capitalizeEachWord(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        // Tách chuỗi thành các từ dựa trên khoảng trắng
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