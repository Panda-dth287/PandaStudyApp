package com.example.spacedrepetitionapp.ui.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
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
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class ThongKeFragment extends Fragment {
    // Đã thêm tvTotalAll
    private TextView tvUsername, tvTotalAll, tvTotalWords, tvTotalMaster;
    private TextView tvLv1Count, tvLv2Count, tvLv3Count, tvLv4Count;
    private ProgressBar pbLv1, pbLv2, pbLv3, pbLv4;
    private View view;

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
        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        findViews();
        loadUserName();
    }

    public void findViews() {
        tvUsername = view.findViewById(R.id.tvUsername);
        tvTotalAll = view.findViewById(R.id.tvTotalAll); // Ánh xạ ô mới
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
    }

    @Override
    public void onResume() {
        super.onResume();
        loadStatistics();
    }

    private void loadStatistics() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        String uid = (user != null) ? user.getUid() : "";
        DatabaseHelper dbHelper = DatabaseHelper.getInstance(getContext());

        // Gọi hàm đếm theo cột LEVEL (số nguyên)
        int theMoi = dbHelper.countCardsByLevel(uid, 0); // Thẻ mới
        int lv1 = dbHelper.countCardsByLevel(uid, 1);
        int lv2 = dbHelper.countCardsByLevel(uid, 2);
        int lv3 = dbHelper.countCardsByLevel(uid, 3);
        int lv4 = dbHelper.countCardsByLevel(uid, 4);
        int master = dbHelper.countCardsByLevel(uid, 5); // Level 5 là Master

        // Tính toán tổng số
        int totalLearned = lv1 + lv2 + lv3 + lv4 + master;
        int totalAllCards = totalLearned + theMoi;

        // Cập nhật TextView
        tvTotalAll.setText(String.valueOf(totalAllCards));
        tvTotalWords.setText(String.valueOf(totalLearned));
        tvTotalMaster.setText(String.valueOf(master));

        tvLv1Count.setText(lv1 + " từ");
        tvLv2Count.setText(lv2 + " từ");
        tvLv3Count.setText(lv3 + " từ");
        tvLv4Count.setText(lv4 + " từ");

        // Cập nhật ProgressBar (Tính % dựa trên tổng số từ đã học)
        if (totalLearned > 0) {
            pbLv1.setProgress((lv1 * 100) / totalLearned);
            pbLv2.setProgress((lv2 * 100) / totalLearned);
            pbLv3.setProgress((lv3 * 100) / totalLearned);
            pbLv4.setProgress((lv4 * 100) / totalLearned);
        } else {
            pbLv1.setProgress(0); pbLv2.setProgress(0); pbLv3.setProgress(0); pbLv4.setProgress(0);
        }
    }

    private void loadUserName() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            String uid = user.getUid();
            FirebaseFirestore db = FirebaseFirestore.getInstance();
            db.collection("Users").document(uid).addSnapshotListener((documentSnapshot, e) -> {
                if (e != null) return;
                if (documentSnapshot != null && documentSnapshot.exists()) {
                    tvUsername.setText(documentSnapshot.getString("username"));
                }
            });
        }
    }
}