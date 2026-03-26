package com.example.spacedrepetitionapp.ui.fragments;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.spacedrepetitionapp.R;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.utils.ColorTemplate;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.ArrayList;

public class ThongKeFragment extends Fragment {

    private PieChart pieChartStatus;
    private TextView tvun;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // 1. Bơm giao diện fragment_thongke vào
        View view = inflater.inflate(R.layout.fragment_thongke, container, false);
        // 2. Ánh xạ ID (Trong Fragment phải dùng view.findViewById)
        pieChartStatus = view.findViewById(R.id.pieChartStatus);
        tvun = view.findViewById(R.id.tvUsername);
        // 3. Vẽ biểu đồ
        setupPieChart();
        loadUserName();
        return view;
    }

    private void setupPieChart() {
        com.google.firebase.auth.FirebaseUser user = com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser();
        String uid = (user != null) ? user.getUid() : "";

        com.example.spacedrepetitionapp.database.DatabaseHelper dbHelper =
                com.example.spacedrepetitionapp.database.DatabaseHelper.getInstance(getContext());
        //Lấy số liệu thật từ Database
        int theMoi = dbHelper.countCardsByStatus(uid, "New");
        int dangHoc = dbHelper.countCardsByStatus(uid, "Learning");
        int quen = dbHelper.countCardsByStatus(uid, "Lapsed");
        int onTap = dbHelper.countCardsByStatus(uid, "Review");

        ArrayList<PieEntry> entries = new ArrayList<>();

        if (dangHoc > 0) entries.add(new PieEntry(dangHoc, "Đang học"));
        if (quen > 0) entries.add(new PieEntry(quen, "Quên"));
        if (onTap > 0) entries.add(new PieEntry(onTap, "Ôn tập"));
        if (theMoi > 0) entries.add(new PieEntry(theMoi, "Thẻ mới"));

        if (entries.isEmpty()) {
            entries.add(new PieEntry(1f, "Chưa có thẻ nào"));
        }

        PieDataSet dataSet = new PieDataSet(entries, "");

        int[] myColors = {
                getResources().getColor(R.color.color_good),
                getResources().getColor(R.color.color_again),
                getResources().getColor(R.color.color_hard),
                getResources().getColor(R.color.color_easy),
                android.graphics.Color.GRAY
        };
        dataSet.setColors(myColors);

        dataSet.setValueTextColor(android.graphics.Color.WHITE);
        dataSet.setValueTextSize(12f);
        dataSet.setSliceSpace(3f);

        PieData pieData = new PieData(dataSet);
        pieChartStatus.setData(pieData);

        pieChartStatus.setHoleRadius(60f);
        pieChartStatus.setTransparentCircleRadius(65f);
        pieChartStatus.setCenterText("Tiến độ");

        pieChartStatus.animateY(1000);
        pieChartStatus.invalidate();
    }
    private void loadUserName() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        if (user != null) {
            String uid = user.getUid();
            FirebaseFirestore db = FirebaseFirestore.getInstance();

            db.collection("Users").document(uid).addSnapshotListener((documentSnapshot, e) -> {
                if (e != null) {
                    tvun.setText("Lỗi: Không kết nối được Firebase");
                    return;
                }
                if (documentSnapshot == null || !documentSnapshot.exists()) {
                    // Nếu nó nhảy vào đây, nghĩa là mày có đăng nhập nhưng bảng trên Firebase TRỐNG TRƠN
                    tvun.setText("Tên: (Không có trên Firebase)");
                    return;
                }

                String name = documentSnapshot.getString("username");
                tvun.setText("Tên: " + name);
            });
        } else {
            // Nếu nó nhảy vào đây, nghĩa là hệ thống đăng nhập của nhóm mày KHÔNG DÙNG Firebase luôn
            if (tvun != null) tvun.setText("Chưa đăng nhập Firebase");
        }
    }
    public void onResume(){
        super.onResume();
        setupPieChart();
    }
}

