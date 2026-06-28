package com.example.spacedrepetitionapp.ui.fragments;

import android.app.AlarmManager;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;

import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.RelativeLayout;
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
import com.example.spacedrepetitionapp.services.NotificationReceiver;
import com.example.spacedrepetitionapp.ui.activities.DangNhap;
import com.example.spacedrepetitionapp.ui.activities.QuizReview;
import com.example.spacedrepetitionapp.utils.PandaSnackbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class ProfileFragment extends Fragment {
    private TextView tvTotalDue, tvUserName, tvUserEmail, tvReminderTime;
    private SwitchMaterial switchReminder;
    private Button btnReviewAll, btnLogout;
    private View view;
    private RadioGroup rgDailyLimit;
    private RadioButton rbLimit25, rbLimit50, rbLimit100, rbLimitCustom;
    private LinearLayout llCustomLimitInput;
    private EditText etCustomLimit;
    private Button btnSaveCustomLimit;
    private RelativeLayout layoutReminderContainer;

    private static final String PREF_NAME = "AppSettings";
    private static final String KEY_DAILY_LIMIT = "daily_limit";
    private static final String KEY_REMINDER_ENABLED = "reminder_enabled";
    private static final String KEY_REMINDER_HOUR = "reminder_hour";
    private static final String KEY_REMINDER_MINUTE = "reminder_minute";

    public ProfileFragment() {}

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        view = inflater.inflate(R.layout.fragment_profile, container, false);
        return view;
    }

    public void findViews() {
        tvTotalDue = view.findViewById(R.id.tvTotalDue);
        tvUserName = view.findViewById(R.id.tvUserName);
        tvUserEmail = view.findViewById(R.id.tvUserEmail);
        tvReminderTime = view.findViewById(R.id.tvReminderTime);
        switchReminder = view.findViewById(R.id.switchReminder);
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
        layoutReminderContainer = view.findViewById(R.id.layoutReminderContainer);
    }

    public void addEvents() {
        btnReviewAll.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                FirebaseUser fbu = FirebaseAuth.getInstance().getCurrentUser();
                if (fbu != null) {
                    SharedPreferences prefs = getContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
                    int dailyLimit = prefs.getInt(KEY_DAILY_LIMIT, 50);

                    // 1. Tính toán lại giới hạn y hệt như bên QuizReview
                    String todayDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
                    String lastReviewDate = prefs.getString("last_review_date", "");
                    int reviewedToday = prefs.getInt("reviewed_today_count", 0);

                    if (!todayDate.equals(lastReviewDate)) {
                        reviewedToday = 0;
                    }

                    int remainingLimit = dailyLimit - reviewedToday;

                    // KIỂM TRA 1: Đã hết chỉ tiêu ôn tập
                    if (remainingLimit <= 0) {
                        PandaSnackbar.show(v, "Bạn đã hoàn thành mục tiêu hôm nay rồi!", PandaSnackbar.Type.SUCCESS);
                        return; // Chặn lại, không mở Activity
                    }

                    // KIỂM TRA 2: Không có từ nào đến hạn cần ôn
                    int count = DatabaseHelper.getInstance(getContext()).getDueCardsCount(fbu.getUid(), remainingLimit);
                    if (count == 0) {
                        PandaSnackbar.show(v, "Hôm nay bạn không có từ nào cần ôn tập!", PandaSnackbar.Type.INFO);
                        return; // Chặn lại, không mở Activity
                    }

                    // NẾU VƯỢT QUA 2 BÀI KIỂM TRA -> Mở màn hình ôn tập mượt mà
                    Intent intent = new Intent(getActivity(), QuizReview.class);
                    startActivity(intent);
                }
            }
        });

        btnLogout.setOnClickListener(v -> { //Hieu
            View dialogView = getLayoutInflater().inflate(R.layout.dialog_logout, null);
            AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
            builder.setView(dialogView);
            builder.setCancelable(false);

            AlertDialog alertDialog = builder.create();
            if (alertDialog.getWindow() != null) {
                alertDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            }

            MaterialButton btnCancelLogout = dialogView.findViewById(R.id.btnCancelLogout);
            MaterialButton btnConfirmLogout = dialogView.findViewById(R.id.btnConfirmLogout);

            btnCancelLogout.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    alertDialog.dismiss();
                }
            });

            btnConfirmLogout.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    alertDialog.dismiss();

                    FirebaseAuth.getInstance().signOut();

                    Intent intent = new Intent(getActivity(), com.example.spacedrepetitionapp.ui.activities.DangNhap.class);
                    startActivity(intent);
                    if(getActivity() != null){
                        getActivity().finish();
                    }
                }
            });

            alertDialog.show();
        });

        rgDailyLimit.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                if (checkedId == R.id.rbLimitCustom) {
                    llCustomLimitInput.setVisibility(View.VISIBLE);
                } else {
                    llCustomLimitInput.setVisibility(View.GONE);
                    int newLimit = 50;
                    if (checkedId == R.id.rbLimit25) newLimit = 25;
                    if (checkedId == R.id.rbLimit50) newLimit = 50;
                    if (checkedId == R.id.rbLimit100) newLimit = 100;

                    saveDailyLimit(newLimit);
                }
            }
        });

        btnSaveCustomLimit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String input = etCustomLimit.getText().toString().trim();
                if (!input.isEmpty()) {
                    int newLimit = Integer.parseInt(input);
                    if (newLimit > 0) {
                        saveDailyLimit(newLimit);
                        //Toast.makeText(getContext(), "Đã lưu giới hạn: " + newLimit + " từ", Toast.LENGTH_SHORT).show();
                        PandaSnackbar.show(requireActivity().findViewById(android.R.id.content), "Đã lưu giới hạn: " + newLimit + " từ", PandaSnackbar.Type.SUCCESS);
                        etCustomLimit.clearFocus();
                    } else {
                        //Toast.makeText(getContext(), "Số lượng phải lớn hơn 0", Toast.LENGTH_SHORT).show();
                        PandaSnackbar.show(requireActivity().findViewById(android.R.id.content), "Số lượng phải lớn hơn 0", PandaSnackbar.Type.ERROR);
                    }
                }
            }
        });

        layoutReminderContainer.setOnClickListener(new View.OnClickListener() { //Hieu
            @Override
            public void onClick(View v) {
                //Lay gio cu trong AppSetting ra de hien thi len dong ho
                SharedPreferences pref = getContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
                int h = pref.getInt(KEY_REMINDER_HOUR, 20);
                int m = pref.getInt(KEY_REMINDER_MINUTE, 0);
                //Hien thi dong ho tron cua Android
                new TimePickerDialog(getContext(), (picker, hourSelected, minuteSelected) -> {
                    pref.edit().putInt(KEY_REMINDER_HOUR, hourSelected).//edit khi User an OK
                            putInt(KEY_REMINDER_MINUTE, minuteSelected).
                            apply();//Ghi du lieu xuong file xml
                    tvReminderTime.setText(String.format("%02d:%02d hàng ngày", hourSelected, minuteSelected));

                    if (switchReminder.isChecked()) { //Neu switch ON -> Dat lich moi luon
                        scheduleNotification(hourSelected, minuteSelected);
                    }
                }, h, m, true).show();
            }
        });

        switchReminder.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { //Hieu
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                SharedPreferences pref = getContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
                pref.edit().putBoolean(KEY_REMINDER_ENABLED, isChecked).apply(); //Luu trang thai switch

                if (isChecked) {
                    int h = pref.getInt(KEY_REMINDER_HOUR, 20);
                    int m = pref.getInt(KEY_REMINDER_MINUTE, 0);
                    scheduleNotification(h, m);//Lay du lieu trong AppSetting.xml ra va gan vao ham
                    //Toast.makeText(getContext(), "Đã bật nhắc nhở học tập", Toast.LENGTH_SHORT).show();
                    PandaSnackbar.show(requireActivity().findViewById(android.R.id.content), "Đã bật nhắc nhở học tập", PandaSnackbar.Type.INFO);
                } else {
                    cancelNotification();
                    //Toast.makeText(getContext(), "Đã tắt nhắc nhở", Toast.LENGTH_SHORT).show();
                    PandaSnackbar.show(requireActivity().findViewById(android.R.id.content), "Đã tắt nhắc nhở học tập", PandaSnackbar.Type.INFO);
                }
            }
        });
    }
    private void scheduleNotification(int hour, int minute) { //Hieu
        AlarmManager alarmManager = (AlarmManager) getContext().getSystemService(Context.ALARM_SERVICE);

        // 1. Kiểm tra quyền "Con tên lửa" trước khi làm bất cứ việc gì (Android 12+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager != null && !alarmManager.canScheduleExactAlarms()) {
                //Chua cho phep dat bao thuc chinh xac -> Mo trang cai dat cua he thong de gat "Cho phep"
                Intent intentSettings = new Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                startActivity(intentSettings);
                return; // Thoát ra để user bật xong mới quay lại set lịch
            }
        }

        // 2. Thiết lập Intent gửi tới NotificationReceiver
        Intent intentBroadcast = new Intent(getContext(), NotificationReceiver.class);
        //Thiet lap requestCode cung la 100 de ghi de du lieu len gio phut cu
        PendingIntent pIntent = PendingIntent.getBroadcast(getContext(), 100, intentBroadcast,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, hour);
        calendar.set(Calendar.MINUTE, minute);
        calendar.set(Calendar.SECOND, 0);
        //Neu gio chon da qua gio hien tai -> Cong them 1 ngay cho bao thuc vao gio nay ngay mai
        if (calendar.getTimeInMillis() <= System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_YEAR, 1);
        }

        // 3. Đặt báo thức chính xác cao
        try {
            if (alarmManager != null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    // Ép nổ đúng giờ kể cả khi máy đang ngủ sâu (Doze Mode) Android 6.0
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pIntent);
                } else {
                    alarmManager.setExact(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pIntent);
                }
            }
        } catch (SecurityException e) {
            // Phòng hờ trường hợp hiếm hoi bị thu hồi quyền đột ngột
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Intent intentSettings = new Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                startActivity(intentSettings);
            }
        }
    }

    private void cancelNotification() { //Hieu
        AlarmManager alarmManager = (AlarmManager) getContext().getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(getContext(), NotificationReceiver.class);
        //Dung chinh ma 100 de he thong tim dung lenh bao thuc he thong
        PendingIntent pIntent = PendingIntent.getBroadcast(getContext(), 100, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        if (alarmManager != null) {
            alarmManager.cancel(pIntent); //Huy dat lich bao thuc he thong
        }
    }
    private void saveDailyLimit(int limit) {
        SharedPreferences prefs = getContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);//truy xuất vào hệ thống lưu trữ cục bộc của hdh Android.
        prefs.edit().putInt(KEY_DAILY_LIMIT, limit).apply();//Lưu lại giá trị limit theo cặp key value là (KEY_DAILY_LIMIT, limit)
        refreshDueCount();//làm mới bộ đếm từ cần ôn tập
    }

    private void loadCurrentSettings() { //Hieu
        //Mo file AppSetting trong bo nho dien thoai
        SharedPreferences prefs = getContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        int currentLimit = prefs.getInt(KEY_DAILY_LIMIT, 50); //Doc gia tri han muc on tap moi ngay
        //Tich xanh vao lua chon cu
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

        boolean isEnabled = prefs.getBoolean(KEY_REMINDER_ENABLED, true);//Lay trang thai switch
        int hour = prefs.getInt(KEY_REMINDER_HOUR, 20); //Lay gio da luu trong AppSetting
        int minute = prefs.getInt(KEY_REMINDER_MINUTE, 0); //Lay phut

        switchReminder.setChecked(isEnabled);//Gat switch tuong ung voi trang thai
        tvReminderTime.setText(String.format("%02d:%02d hàng ngày", hour, minute));//Hien thi gio phut da lay len
    }

    private void refreshDueCount() {
        FirebaseUser fbu = FirebaseAuth.getInstance().getCurrentUser();
        if (fbu != null && tvTotalDue != null) {
            SharedPreferences prefs = getContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
            int dailyLimit = prefs.getInt(KEY_DAILY_LIMIT, 50);//Lấy giá trị của KEY_DAILY_LIMIT được lưu trong hdh Android ra

            // giờ địa phương của hiện tại và ép về định dạng năm - tháng - ngày
            String todayDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
            String lastReviewDate = prefs.getString("last_review_date", "");//Lấy giá trị của last_review_date được lưu trong hdh Android ra
            int reviewedToday = prefs.getInt("reviewed_today_count", 0);//Lấy giá trị của reviewed_today_count được lưu trong hdh Android ra

            if (!todayDate.equals(lastReviewDate)) {//Nếu ngày ôn tập gần nhất khác hôm nay (tức là hôm nay chưa ôn)
                reviewedToday = 0;
            }

            // Tính toán hạn mức còn lại
            int remainingLimit = dailyLimit - reviewedToday;
            if (remainingLimit < 0) remainingLimit = 0;

            if (remainingLimit == 0) {
                // Đã hết từ cần ôn -> Khóa nút, đổi màu xám và báo 0 từ
                tvTotalDue.setText("0 từ");
                btnReviewAll.setEnabled(false);
                btnReviewAll.setBackgroundTintList(android.content.res.ColorStateList.valueOf(getResources().getColor(R.color.white)));
                btnReviewAll.setText("ĐÃ HOÀN THÀNH MỤC TIÊU");
            } else {
                // Vẫn còn từ cần ôn -> Mở khóa nút, tính toán lại số từ thực tế cần học
                btnReviewAll.setEnabled(true);
                btnReviewAll.setBackgroundTintList(android.content.res.ColorStateList.valueOf(getResources().getColor(R.color.white)));
                btnReviewAll.setText("ÔN TẬP TOÀN BỘ");

                int count = DatabaseHelper.getInstance(getContext()).getDueCardsCount(fbu.getUid(), remainingLimit);//tih toán lại số từ cần ôn
                tvTotalDue.setText(count + " từ");
            }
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
        loadCurrentSettings();
        addEvents();
    }

    @Override
    public void onResume() { //Hieu
        //Chay moi khi man hinh nay duoc chon lai
        super.onResume();
        FirebaseUser fbu = FirebaseAuth.getInstance().getCurrentUser();//Lay thong tin User dang dang nhap
        if (fbu != null) {
            if (tvUserEmail != null) tvUserEmail.setText(fbu.getEmail());//Hien thi Email

            Cursor cursor = DatabaseHelper.getInstance(getContext()).getUserById(fbu.getUid());
            if (cursor != null && cursor.moveToFirst()) {
                int nameIndex = cursor.getColumnIndex("username");
                if (nameIndex != -1) {
                    tvUserName.setText(cursor.getString(nameIndex));//Hien thi ten
                }
                cursor.close();
            }
            refreshDueCount();//Cap nhat so luong tu can hoc
        }
    }
}