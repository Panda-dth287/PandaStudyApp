package com.example.spacedrepetitionapp.ui.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.example.spacedrepetitionapp.R;
import com.example.spacedrepetitionapp.database.DatabaseHelper;
import com.example.spacedrepetitionapp.ui.activities.WordDetailActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class ThongKeFragment extends Fragment {
    private TextView tvUsername, tvTotalAll, tvTotalWords, tvTotalMaster;
    private TextView tvLv1Count, tvLv2Count, tvLv3Count, tvLv4Count;
    private ProgressBar pbLv1, pbLv2, pbLv3, pbLv4;
    private LinearLayout layoutLv1, layoutLv2, layoutLv3, layoutLv4, layoutMasterBtn;
    private View view;

    // Biến lưu trữ số lượng để truyền sang màn hình chi tiết
    private int countLv1 = 0, countLv2 = 0, countLv3 = 0, countLv4 = 0, countMaster = 0;

    public ThongKeFragment() {}

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        view = inflater.inflate(R.layout.fragment_thongke, container, false);
        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Thiết lập lề cho giao diện tràn viền
        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // 1. Ánh xạ giao diện
        findViews();

        // 2. Gắn sự kiện click
        addEvents();

        // 3. Tải tên người dùng trên cùng
        loadUserName();
    }

    @Override
    public void onResume() {
        super.onResume();
        // Tải lại số liệu thống kê mỗi khi màn hình hiển thị lại
        loadStatistics();
    }

    private void findViews() {
        tvUsername = view.findViewById(R.id.tvUsername);
        tvTotalAll = view.findViewById(R.id.tvTotalAll);
        tvTotalWords = view.findViewById(R.id.tvTotalWords);
        tvTotalMaster = view.findViewById(R.id.tvTotalMaster);

        tvLv1Count = view.findViewById(R.id.tvLv1Count);
        tvLv2Count = view.findViewById(R.id.tvLv2Count);
        tvLv3Count = view.findViewById(R.id.tvLv3Count);
        tvLv4Count = view.findViewById(R.id.tvLv4Count);

        pbLv1 = view.findViewById(R.id.pbLv1);
        pbLv2 = view.findViewById(R.id.pbLv2);
        pbLv3 = view.findViewById(R.id.pbLv3);
        pbLv4 = view.findViewById(R.id.pbLv4);

        layoutLv1 = view.findViewById(R.id.layoutLv1);
        layoutLv2 = view.findViewById(R.id.layoutLv2);
        layoutLv3 = view.findViewById(R.id.layoutLv3);
        layoutLv4 = view.findViewById(R.id.layoutLv4);
        layoutMasterBtn = view.findViewById(R.id.layoutMasterBtn);
    }

    private void addEvents() {
        // Gắn sự kiện click vào nguyên khối Layout Level 1
        layoutLv1.setOnClickListener(v -> openDetailActivity("Level 1", 1, countLv1));

        // Gắn sự kiện click vào nguyên khối Layout Level 2
        layoutLv2.setOnClickListener(v -> openDetailActivity("Level 2", 2, countLv2));

        // Gắn sự kiện click vào nguyên khối Layout Level 3
        layoutLv3.setOnClickListener(v -> openDetailActivity("Level 3", 3, countLv3));

        // Gắn sự kiện click vào nguyên khối Layout Level 4
        layoutLv4.setOnClickListener(v -> openDetailActivity("Level 4", 4, countLv4));

        // Gắn sự kiện click vào nguyên cái ô vuông Master (Gồm cả chữ Master và số từ)
        layoutMasterBtn.setOnClickListener(v -> openDetailActivity("Master", 5, countMaster));
    }

    private void loadStatistics() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        String uid = (user != null) ? user.getUid() : "";
        DatabaseHelper dbHelper = DatabaseHelper.getInstance(getContext());

        // Lấy số liệu từ SQLite và gán vào các biến toàn cục
        int theMoi = dbHelper.countCardsByLevel(uid, 0);
        countLv1 = dbHelper.countCardsByLevel(uid, 1);
        countLv2 = dbHelper.countCardsByLevel(uid, 2);
        countLv3 = dbHelper.countCardsByLevel(uid, 3);
        countLv4 = dbHelper.countCardsByLevel(uid, 4);
        countMaster = dbHelper.countCardsByLevel(uid, 5);

        // Tính toán tổng
        int totalLearned = countLv1 + countLv2 + countLv3 + countLv4 + countMaster;
        int totalAllCards = totalLearned + theMoi;

        // Cập nhật Text lên giao diện
        tvTotalAll.setText(String.valueOf(totalAllCards));
        tvTotalWords.setText(String.valueOf(totalLearned));
        tvTotalMaster.setText(String.valueOf(countMaster));

        tvLv1Count.setText(countLv1 + " từ");
        tvLv2Count.setText(countLv2 + " từ");
        tvLv3Count.setText(countLv3 + " từ");
        tvLv4Count.setText(countLv4 + " từ");

        // Cập nhật ProgressBar (Tránh lỗi chia cho 0)
        if (totalLearned > 0) {
            pbLv1.setProgress((countLv1 * 100) / totalLearned);
            pbLv2.setProgress((countLv2 * 100) / totalLearned);
            pbLv3.setProgress((countLv3 * 100) / totalLearned);
            pbLv4.setProgress((countLv4 * 100) / totalLearned);
        } else {
            pbLv1.setProgress(0);
            pbLv2.setProgress(0);
            pbLv3.setProgress(0);
            pbLv4.setProgress(0);
        }
    }

    private void loadUserName() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            String uid = user.getUid();
            FirebaseFirestore db = FirebaseFirestore.getInstance();
            // Lấy tên từ Firestore real-time
            db.collection("Users").document(uid).addSnapshotListener((documentSnapshot, e) -> {
                if (e != null) return;
                if (documentSnapshot != null && documentSnapshot.exists()) {
                    tvUsername.setText(documentSnapshot.getString("username"));
                }
            });
        }
    }

    // CẬP NHẬT: Thêm tham số levelValue và putExtra để gửi sang Activity mới
    private void openDetailActivity(String levelTitle, int levelValue, int count) {
        Intent intent = new Intent(getContext(), WordDetailActivity.class);
        intent.putExtra("LEVEL_TITLE", levelTitle);
        intent.putExtra("LEVEL_VALUE", levelValue);
        intent.putExtra("LEVEL_COUNT", count);
        startActivity(intent);
    }
}