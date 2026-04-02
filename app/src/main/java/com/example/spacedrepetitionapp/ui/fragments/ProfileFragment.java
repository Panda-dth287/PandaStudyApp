package com.example.spacedrepetitionapp.ui.fragments;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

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

public class ProfileFragment extends Fragment {
    private TextView tvTotalDue, tvUserName, tvUserEmail;
    private Button btnReviewAll, btnLogout;
    private View view;
    private RadioGroup rgDailyLimit;
    private RadioButton rbLimit25, rbLimit50, rbLimit100, rbLimitCustom;
    private LinearLayout llCustomLimitInput;
    private EditText etCustomLimit;
    private Button btnSaveCustomLimit;

    // Tên file lưu trữ cài đặt
    private static final String PREF_NAME = "AppSettings";
    private static final String KEY_DAILY_LIMIT = "daily_limit";

    public ProfileFragment() {}

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        view =  inflater.inflate(R.layout.fragment_profile, container, false);
        return view;
    }

    public void findViews(){
        tvTotalDue = view.findViewById(R.id.tvTotalDue);
        tvUserName = view.findViewById(R.id.tvUserName);
        tvUserEmail = view.findViewById(R.id.tvUserEmail);
        btnReviewAll = view.findViewById(R.id.btnReviewAll);
        btnLogout = view.findViewById(R.id.btnLogout);

        rgDailyLimit = view.findViewById(R.id.rgDailyLimit);
        rbLimit25 = view.findViewById(R.id.rbLimit25);
        rbLimit50 = view.findViewById(R.id.rbLimit50);
        rbLimit100 = view.findViewById(R.id.rbLimit100);
        rbLimitCustom = view.findViewById(R.id.rbLimitCustom);
        llCustomLimitInput = view.findViewById(R.id.llCustomLimitInput);
        etCustomLimit = view.findViewById(R.id.etCustomLimit);
        btnSaveCustomLimit = view.findViewById(R.id.btnSaveCustomLimit);
    }

    public void addEvents(){
        btnReviewAll.setOnClickListener(v -> {
            Intent intent = new Intent(getActivity(), com.example.spacedrepetitionapp.ui.activities.QuizReview.class);
            startActivity(intent);
        });

        btnLogout.setOnClickListener(v -> {
            FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
            if(currentUser != null){
                String userId = currentUser.getUid();
                SQLiteDatabase db = DatabaseHelper.getInstance(getContext()).getWritableDatabase();
                db.delete("Flashcard", "cardId IN (SELECT cardId FROM UserProgress WHERE userId = ?)", new String[]{userId});
                db.delete("UserProgress", "userId = ?", new String[]{userId});
                db.delete("Topic", "userId = ?", new String[]{userId});
            }

            FirebaseAuth.getInstance().signOut();
            Intent intent = new Intent(getActivity(), com.example.spacedrepetitionapp.ui.activities.DangNhap.class);
            startActivity(intent);
            getActivity().finish();
        });

        // Xử lý sự kiện khi chọn Giới hạn từ vựng
        rgDailyLimit.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rbLimitCustom) {
                llCustomLimitInput.setVisibility(View.VISIBLE);
            } else {
                llCustomLimitInput.setVisibility(View.GONE);
                int newLimit = 50; // Mặc định
                if (checkedId == R.id.rbLimit25) newLimit = 25;
                if (checkedId == R.id.rbLimit50) newLimit = 50;
                if (checkedId == R.id.rbLimit100) newLimit = 100;

                saveDailyLimit(newLimit);
            }
        });

        // Nút lưu khi nhập số thủ công
        btnSaveCustomLimit.setOnClickListener(v -> {
            String input = etCustomLimit.getText().toString().trim();
            if (!input.isEmpty()) {
                int newLimit = Integer.parseInt(input);
                if (newLimit > 0) {
                    saveDailyLimit(newLimit);
                    Toast.makeText(getContext(), "Đã lưu giới hạn: " + newLimit + " từ", Toast.LENGTH_SHORT).show();
                    // Ẩn bàn phím đi (Tùy chọn)
                    etCustomLimit.clearFocus();
                } else {
                    Toast.makeText(getContext(), "Số lượng phải lớn hơn 0", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void saveDailyLimit(int limit) {
        SharedPreferences prefs = getContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit().putInt(KEY_DAILY_LIMIT, limit).apply();
        refreshDueCount(); // Cập nhật lại con số hiển thị ngay lập tức
    }

    private void loadCurrentSettings() {
        // Đọc cài đặt, mặc định là 50 nếu mới cài app
        SharedPreferences prefs = getContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        int currentLimit = prefs.getInt(KEY_DAILY_LIMIT, 50);

        if (currentLimit == 25) {
            rbLimit25.setChecked(true);
        } else if (currentLimit == 50) {
            rbLimit50.setChecked(true);
        } else if (currentLimit == 100) {
            rbLimit100.setChecked(true);
        } else {
            rbLimitCustom.setChecked(true);
            etCustomLimit.setText(String.valueOf(currentLimit));
            llCustomLimitInput.setVisibility(View.VISIBLE);
        }
    }

    private void refreshDueCount() {
        FirebaseUser fbu = FirebaseAuth.getInstance().getCurrentUser();
        if (fbu != null && tvTotalDue != null) {
            SharedPreferences prefs = getContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
            int dailyLimit = prefs.getInt(KEY_DAILY_LIMIT, 50);

            // Lấy số lượng đã áp dụng LIMIT
            int count = DatabaseHelper.getInstance(getContext()).getDueCardsCount(fbu.getUid(), dailyLimit);
            tvTotalDue.setText(count + " từ");
        }
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        ViewCompat.setOnApplyWindowInsetsListener(view.findViewById(R.id.fragment_profile), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        findViews();
        loadCurrentSettings(); // Phải load setting trước khi gán sự kiện
        addEvents();
    }

    @Override
    public void onResume(){
        super.onResume();
        FirebaseUser fbu = FirebaseAuth.getInstance().getCurrentUser();
        if(fbu != null){
            if(tvUserEmail != null) tvUserEmail.setText(fbu.getEmail());

            Cursor cursor = DatabaseHelper.getInstance(getContext()).getUserById(fbu.getUid());
            if(cursor != null && cursor.moveToFirst()){
                int nameIndex = cursor.getColumnIndex("username");
                if(nameIndex != -1){
                    tvUserName.setText(cursor.getString(nameIndex));
                }
                cursor.close();
            }
            // Gọi hàm cập nhật số lượng
            refreshDueCount();
        }
    }
}