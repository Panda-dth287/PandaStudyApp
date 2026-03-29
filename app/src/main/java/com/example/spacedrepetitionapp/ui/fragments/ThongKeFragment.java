package com.example.spacedrepetitionapp.ui.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.example.spacedrepetitionapp.R;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.ArrayList;

public class ThongKeFragment extends Fragment {
    private TextView tvTheMoi, tvQuen, tvOnTap, tvun;
    private PieChart pieChartStatus;
    private View view;
    public ThongKeFragment() {
    }
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Bơm giao diện
        view = inflater.inflate(R.layout.fragment_thongke, container, false);
        return view;
    }
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // Bo viền màn hình
        ViewCompat.setOnApplyWindowInsetsListener(view.findViewById(R.id.fragment_thongke), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        findViews();
        addEvents();
        loadUserName();
    }
    public void findViews() {
        tvTheMoi = view.findViewById(R.id.tvTheMoi);
        tvQuen = view.findViewById(R.id.tvQuen);
        tvOnTap = view.findViewById(R.id.tvOnTap);
        pieChartStatus = view.findViewById(R.id.pieChartStatus);
        tvun = view.findViewById(R.id.tvUsername);
    }
    public void addEvents() {
       // chỉ xem nen kh can tuong tac
    }
    @Override
    public void onResume() {
        super.onResume();
        // vẽ lại moi
        setupPieChart();
    }
    private void setupPieChart() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        String uid = (user != null) ? user.getUid() : "";
        com.example.spacedrepetitionapp.database.DatabaseHelper dbHelper =
                com.example.spacedrepetitionapp.database.DatabaseHelper.getInstance(getContext());
        // Lấy từ Database
        int theMoi = dbHelper.countCardsByStatus(uid, "New");
        int dangHoc = dbHelper.countCardsByStatus(uid, "Learning");
        int quen = dbHelper.countCardsByStatus(uid, "Lapsed");
        int onTap = dbHelper.countCardsByStatus(uid, "Review");
        // Bơm dữ liệu và màu chữ cho 3 ô bên trên
        if (tvTheMoi != null) {
            tvTheMoi.setText(String.valueOf(theMoi));
            tvTheMoi.setTextColor(android.graphics.Color.parseColor("#3182CE"));
        }
        if (tvQuen != null) {
            tvQuen.setText(String.valueOf(quen));
            tvQuen.setTextColor(android.graphics.Color.parseColor("#E53E3E"));
        }
        if (tvOnTap != null) {
            tvOnTap.setText(String.valueOf(onTap));
            tvOnTap.setTextColor(android.graphics.Color.parseColor("#38A169"));
        }
        // Do du lieu va ep mau
        ArrayList<PieEntry> entries = new ArrayList<>();
        ArrayList<Integer> pieColors = new ArrayList<>();
        if (dangHoc > 0) {
            entries.add(new PieEntry(dangHoc, "Đang học"));
            pieColors.add(android.graphics.Color.parseColor("#D69E2E"));
        }
        if (quen > 0) {
            entries.add(new PieEntry(quen, "Quên"));
            pieColors.add(android.graphics.Color.parseColor("#E53E3E"));
        }
        if (onTap > 0) {
            entries.add(new PieEntry(onTap, "Ôn tập"));
            pieColors.add(android.graphics.Color.parseColor("#38A169"));
        }
        if (theMoi > 0) {
            entries.add(new PieEntry(theMoi, "Thẻ mới"));
            pieColors.add(android.graphics.Color.parseColor("#3182CE"));
        }
        if (entries.isEmpty()) {
            entries.add(new PieEntry(1f, "Chưa có thẻ nào"));
            pieColors.add(android.graphics.Color.parseColor("#E2E8F0"));
        }
        PieDataSet dataSet = new PieDataSet(entries, "");
        dataSet.setColors(pieColors); // day danh sach vao
        //dataSet.setValueTextColor(android.graphics.Color.WHITE);
        //dataSet.setValueTextSize(12f);
        dataSet.setSliceSpace(3f);
        PieData pieData = new PieData(dataSet);
        pieChartStatus.setData(pieData);
        pieChartStatus.setHoleRadius(60f);
        pieChartStatus.setTransparentCircleRadius(65f);
        pieChartStatus.setCenterText("Tiến độ");
        pieChartStatus.setNoDataText("Chưa có dữ liệu học tập!");
        pieChartStatus.setNoDataTextColor(android.graphics.Color.parseColor("#A0AEC0")); //
        pieChartStatus.getDescription().setEnabled(false);
        pieChartStatus.setDrawEntryLabels(false);
        dataSet.setDrawValues(false);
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
                    tvun.setText("Tên: (Không có trên Firebase)");
                    return;
                }
                String name = documentSnapshot.getString("username");
                tvun.setText(name);
            });
        } else {
            if (tvun != null) tvun.setText("Chưa đăng nhập Firebase");
        }
    }
}