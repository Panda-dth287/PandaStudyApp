package com.example.spacedrepetitionapp.ui.activities;

import android.graphics.Color;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;

// Nhớ import mấy cái này của thư viện MPAndroidChart nhé
import com.example.spacedrepetitionapp.R;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.utils.ColorTemplate;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.ArrayList;

public class thongke extends AppCompatActivity {

    // Khai báo biến biểu đồ
    private PieChart pieChartStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Nhớ check lại dòng này xem có đúng tên file giao diện của mày chưa nhé
        setContentView(R.layout.activity_thongke);

        // 1. Ánh xạ ID từ XML sang (cái ID pieChartStatus lúc nãy báo đỏ đấy)
        pieChartStatus = findViewById(R.id.pieChartStatus);

        // 2. Gọi hàm vẽ biểu đồ
        setupPieChart();
        BottomNavigationView bottomNav = findViewById(R.id.bottom_navigation_thongke);

// Làm cho icon Thống kê sáng lên
        bottomNav.setSelectedItemId(R.id.nav_thongke);

        bottomNav.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            // Nếu bấm vào các nút khác thì đóng màn hình này để về MainActivity
            if (itemId != R.id.nav_thongke) {
                finish();
                return true;
            }
            return false;
        });
    }

    private void setupPieChart() {
        // BƯỚC 1: Tạo danh sách dữ liệu giả (sau này mày lôi từ Database ra thay vào đây)
        ArrayList<PieEntry> entries = new ArrayList<>();
        entries.add(new PieEntry(45f, "Đang học"));
        entries.add(new PieEntry(15f, "Quên"));
        entries.add(new PieEntry(30f, "Ôn tập"));
        entries.add(new PieEntry(10f, "Thẻ mới"));

        // BƯỚC 2: Nhồi data vào DataSet và trang trí
        PieDataSet dataSet = new PieDataSet(entries, ""); // Để chuỗi rỗng cho đỡ hiện tên rườm rà

        // Cài đặt màu sắc cho từng miếng bánh (Dùng màu có sẵn của thư viện cho lẹ)
        dataSet.setColors(ColorTemplate.MATERIAL_COLORS);
        dataSet.setValueTextColor(Color.BLACK); // Màu chữ số phần trăm
        dataSet.setValueTextSize(14f); // Cỡ chữ

        // BƯỚC 3: Đổ dữ liệu lên biểu đồ thực tế
        PieData pieData = new PieData(dataSet);
        pieChartStatus.setData(pieData);

        // Trang trí thêm râu ria cho biểu đồ nó ngầu
        pieChartStatus.getDescription().setEnabled(false); // Tắt cái dòng chữ Description bé tí
        pieChartStatus.setCenterText("Từ vựng"); // Chữ hiển thị ở giữa lỗ tròn
        pieChartStatus.setCenterTextSize(18f);
        pieChartStatus.animateY(1000); // Hiệu ứng xoay xoay lúc vừa mở màn hình lên (1 giây)

        // BƯỚC 4: Refresh lại biểu đồ
        pieChartStatus.invalidate();
    }
}