package com.example.spacedrepetitionapp.ui.fragments;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.spacedrepetitionapp.R;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.utils.ColorTemplate;

import java.util.ArrayList;

public class ThongKeFragment extends Fragment {

    private PieChart pieChartStatus;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // 1. Bơm giao diện fragment_thongke vào
        View view = inflater.inflate(R.layout.fragment_thongke, container, false);

        // 2. Ánh xạ ID (Trong Fragment phải dùng view.findViewById)
        pieChartStatus = view.findViewById(R.id.pieChartStatus);

        // 3. Vẽ biểu đồ
        setupPieChart();

        return view;
    }

    private void setupPieChart() {
        ArrayList<PieEntry> entries = new ArrayList<>();
        // Mẹo: Sắp xếp thứ tự dữ liệu cho hợp với mảng màu bên dưới
        entries.add(new PieEntry(45f, "Đang học"));
        entries.add(new PieEntry(15f, "Quên"));
        entries.add(new PieEntry(30f, "Ôn tập"));
        entries.add(new PieEntry(10f, "Thẻ mới"));

        PieDataSet dataSet = new PieDataSet(entries, "");

        // --- ĐÂY LÀ CHỖ ĐỔI MÀU CHI TIẾT ---
        int[] myColors = {
                getResources().getColor(R.color.color_good),  // Màu cho Đang học
                getResources().getColor(R.color.color_again), // Màu cho Quên
                getResources().getColor(R.color.color_hard),  // Màu cho Ôn tập
                getResources().getColor(R.color.color_easy)   // Màu cho Thẻ mới
        };
        dataSet.setColors(myColors);
        // ----------------------------------

        dataSet.setValueTextColor(Color.WHITE); // Chuyển chữ số sang màu trắng cho dịu trên nền màu
        dataSet.setValueTextSize(12f);
        dataSet.setSliceSpace(3f); // Tạo khoảng cách nhỏ giữa các miếng bánh cho sang

        PieData pieData = new PieData(dataSet);
        pieChartStatus.setData(pieData);

        // Làm cái lỗ ở giữa to ra và mịn hơn
        pieChartStatus.setHoleRadius(60f);
        pieChartStatus.setTransparentCircleRadius(65f);
        pieChartStatus.setCenterText("Tiến độ");

        pieChartStatus.animateY(1000);
        pieChartStatus.invalidate();
    }
}
