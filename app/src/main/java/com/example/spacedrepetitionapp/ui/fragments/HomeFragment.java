package com.example.spacedrepetitionapp.ui.fragments;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.DialogInterface;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.bumptech.glide.Glide;
import com.example.spacedrepetitionapp.R;
import com.example.spacedrepetitionapp.database.DatabaseHelper;
import com.example.spacedrepetitionapp.models.Topic;
import com.example.spacedrepetitionapp.services.SyncService;
import com.example.spacedrepetitionapp.ui.adapters.TopicAdapter;
import com.example.spacedrepetitionapp.utils.KeyboardUtils;
import com.example.spacedrepetitionapp.utils.PandaSnackbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class HomeFragment extends Fragment {
    private RecyclerView rvTopics;
    private TopicAdapter topicAdapter;
    private DatabaseHelper databaseHelper;
    private FloatingActionButton fabAddTopic;
    private ImageView ivHomePanda;
    private SwipeRefreshLayout swipeRefreshLayout;
    public static boolean isFirstSyncOnLaunch = true;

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
        swipeRefreshLayout = view.findViewById(R.id.swipeRefreshLayout);
    }

    private void addEvents() {
        fabAddTopic.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAddTopicDialog();
            }
        });

        swipeRefreshLayout.setOnRefreshListener(new SwipeRefreshLayout.OnRefreshListener() {
            @Override
            public void onRefresh() {
                String currentUserId = FirebaseAuth.getInstance().getUid();
                if(currentUserId != null){
                    SyncService.pullAllDataFromCloud(currentUserId, requireContext(), true, new Runnable() {
                        @Override
                        public void run() {
                            if(isAdded()){
                                initData();
                                swipeRefreshLayout.setRefreshing(false);
                            }
                        }
                    });
                }
                else{
                    swipeRefreshLayout.setRefreshing(false);
                }
            }
        });
    }

    private void showAddTopicDialog() { // Khôi phục nguyên vẹn giao diện custom và logic của Hiếu & Trường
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

        dialogView.setOnTouchListener(new View.OnTouchListener() {
            @SuppressLint("ClickableViewAccessibility")
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                KeyboardUtils.hideKeyboard(etTopicName, getContext());
                etTopicName.clearFocus();
                return false;
            }
        });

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
                    return;
                }
                if (checkCursor != null) {
                    checkCursor.close();
                }

                FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
                if (currentUser == null) {
                    //Toast.makeText(getContext(), "Lỗi: Bạn chưa đăng nhập!", Toast.LENGTH_SHORT).show();
                    PandaSnackbar.show(requireActivity().findViewById(android.R.id.content), "Lỗi: Bạn chưa đăng nhập!", PandaSnackbar.Type.ERROR);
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
                values.put("levelLabel", "Chủ đề của bạn"); // Đảm bảo gán nhãn để gom nhóm chuẩn

                long result = db.insert("Topic", null, values);

                if (result != -1) {
                    SyncService.pushTopicRemote(currentUserId, newTopicId, topicName, 0, "Chủ đề của bạn");
                    //Toast.makeText(getContext(), "Đã tạo chủ đề: " + topicName, Toast.LENGTH_SHORT).show();
                    PandaSnackbar.show(requireActivity().findViewById(android.R.id.content), "Đã tạo chủ đề: " + topicName, PandaSnackbar.Type.SUCCESS);
                    dialog.dismiss();

                    // Làm mới lại danh sách hiển thị sau khi thêm thành công
                    initData();
                } else {
                    //Toast.makeText(getContext(), "Có lỗi xảy ra khi lưu vào CSDL!", Toast.LENGTH_SHORT).show();
                    PandaSnackbar.show(requireActivity().findViewById(android.R.id.content), "Có lỗi xảy ra khi lưu vào CSDL!", PandaSnackbar.Type.SUCCESS);
                }
            }
        });

        dialog.show();
    }

    private void initData() { // Chỉ thay đổi cơ chế nạp dữ liệu nhóm sang List hiển thị
        databaseHelper = DatabaseHelper.getInstance(requireContext());
        String currentUserId = FirebaseAuth.getInstance().getUid();

        // Lấy Map dữ liệu đã nhóm từ hàm mới của DatabaseHelper
        Map<String, List<Topic>> groupedTopics = databaseHelper.getTopicsGroupedByLevel(currentUserId);

        List<Object> displayList = new ArrayList<>();
        for (Map.Entry<String, List<Topic>> entry : groupedTopics.entrySet()) {
            displayList.add(entry.getKey()); // Thêm text Header trình độ
            displayList.addAll(entry.getValue()); // Thêm danh sách các Topic tương ứng
        }

        // Đổ List Object vào Adapter lười "Tất cả trong một"
        topicAdapter = new TopicAdapter(displayList);
        topicAdapter.setOnTopicLongClickListener((topicId, topicNameAdapter, isDefault) -> {
            handleTopicLongClick(topicId, topicNameAdapter, isDefault, currentUserId);
        });

        rvTopics.setAdapter(topicAdapter);

        if (isAdded()) {
            Glide.with(this).load(R.drawable.panda_load).into(ivHomePanda);
        }
    }

    private void handleTopicLongClick(String topicId, String topicName, boolean isDefault, String currentUserId) { // Khôi phục đầy đủ 2 option xóa ban đầu
        if (isDefault) {
            //Toast.makeText(getContext(), "Không thể chỉnh sửa hoặc xóa chủ đề Hệ thống!", Toast.LENGTH_SHORT).show();
            PandaSnackbar.show(requireActivity().findViewById(android.R.id.content), "Không thể chỉnh sửa hoặc xóa chủ đề Hệ thống!", PandaSnackbar.Type.SUCCESS);
            return;
        }

        View dialogView = getLayoutInflater().inflate(R.layout.dialog_topic_long_click_options, null);
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setView(dialogView);
        builder.setCancelable(false);

        AlertDialog alertDialog = builder.create();
        if(alertDialog.getWindow() != null){
            alertDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        TextView tvOptionsMessage = dialogView.findViewById(R.id.tvOptionsMessage);
        MaterialButton btnClearWords = dialogView.findViewById(R.id.btnClearWords);
        MaterialButton btnDeleteTopic = dialogView.findViewById(R.id.btnDeleteTopic);
        Button btnCancelOptions = dialogView.findViewById(R.id.btnCancelOptions);

        tvOptionsMessage.setText("Bạn muốn thực hiện thao tác nào với chủ đề:\n\"" + topicName + "\"?");

        btnCancelOptions.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                alertDialog.dismiss();
            }
        });

        btnClearWords.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                alertDialog.dismiss();
                showConfrimDeleteDialog(topicId, topicName, currentUserId, false);
            }
        });

        btnDeleteTopic.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                alertDialog.dismiss();
                showConfrimDeleteDialog(topicId, topicName, currentUserId, true);
            }
        });

        alertDialog.show();
    }

    private void showConfrimDeleteDialog(String topicId, String topicName, String currentUserId, boolean isDeleteTopic){
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_delete_word, null);
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setView(dialogView);
        builder.setCancelable(false);

        AlertDialog alertDialog = builder.create();
        if(alertDialog.getWindow() != null){
            alertDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        TextView tvDeleteMessage = dialogView.findViewById(R.id.tvDeleteMessage);
        TextView tvDeleteTitle = dialogView.findViewById(R.id.tvDeleteTitle);
        MaterialButton btnCancelDelete = dialogView.findViewById(R.id.btnCancelDelete);
        MaterialButton btnConfirmDelete = dialogView.findViewById(R.id.btnConfirmDelete);

        if (isDeleteTopic) {
            tvDeleteTitle.setText("Xóa Chủ Đề");
            tvDeleteMessage.setText("Bạn có chắc chắn muốn xóa hoàn toàn chủ đề\n\"" + topicName + "\"\nTất cả từ vựng bên trong cũng sẽ bị mất và không thể hoàn tác!");
        } else {
            tvDeleteTitle.setText("Xóa Từ Vựng");
            tvDeleteMessage.setText("Bạn có chắc chắn muốn xóa SẠCH toàn bộ từ vựng trong chủ đề\n\"" + topicName + "\"?\nHành động này không thể hoàn tác!");
        }

        btnCancelDelete.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                alertDialog.dismiss();
            }
        });

        btnConfirmDelete.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                alertDialog.dismiss();
                if (isDeleteTopic) {
                    databaseHelper.deleteTopic(topicId, currentUserId);
                    //Toast.makeText(getContext(), "Đã xóa chủ đề: " + topicName, Toast.LENGTH_SHORT).show();
                    PandaSnackbar.show(requireActivity().findViewById(android.R.id.content), "Đã xóa chủ đề: " + topicName, PandaSnackbar.Type.SUCCESS);
                } else {
                    databaseHelper.deleteAllFlashcardsInTopic(topicId, currentUserId);
                    //Toast.makeText(getContext(), "Đã xóa sạch từ vựng trong: " + topicName, Toast.LENGTH_SHORT).show();
                    PandaSnackbar.show(requireActivity().findViewById(android.R.id.content), "Đã xóa sạch từ vựng trong: " + topicName, PandaSnackbar.Type.SUCCESS);
                }
                initData(); // Refresh giao diện
            }
        });

        alertDialog.show();
    }

    @Override
    public void onResume() {
        super.onResume();
        initData();

        String currentUserId = FirebaseAuth.getInstance().getUid();
        if(currentUserId != null){
            if(isFirstSyncOnLaunch){
                SyncService.pullAllDataFromCloud(currentUserId, requireContext(), true, new Runnable() {
                    @Override
                    public void run() {
                        if(isAdded()){
                            initData();
                            isFirstSyncOnLaunch = false;
                        }
                    }
                });
            }
            else{
                SyncService.pullAllDataFromCloud(currentUserId, requireContext(), false, null);
            }
        }
    }

    private String capitalizeEachWord(String text) { // Khôi phục hàm viết hoa chữ cái đầu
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