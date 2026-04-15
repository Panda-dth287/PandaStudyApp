package com.example.spacedrepetitionapp.services;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import androidx.core.app.NotificationCompat;

import com.example.spacedrepetitionapp.database.DatabaseHelper;
import com.example.spacedrepetitionapp.ui.activities.MainActivity;
import com.google.firebase.auth.FirebaseAuth;

import java.util.Calendar;

public class NotificationReceiver extends BroadcastReceiver {
    private static final String CHANNEL_ID = "study_reminder_channel";

    private void showNotification(Context context, int count) {
        //Lay dich vu quan ly thong bao cua Android
        NotificationManager noMa = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        //Check neu dien thoai chay Android 8.0 (Oreo) tro len -> Tao kenh thong bao
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                    "Nhắc nhở học tập", NotificationManager.IMPORTANCE_DEFAULT);
            noMa.createNotificationChannel(channel);
        }
        //Khi an vao thong bao se nhay toi MainActivity
        Intent intent = new Intent(context, MainActivity.class);
        intent.putExtra("ACTION", "OPEN_PROFILE");
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        //Giao cho Android giu ho, khi nao User an vao thong bao -> Mo
        PendingIntent pIntent = PendingIntent.getActivity(context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        //Xay noi dung & giao dien thong bao
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("Dậy học đi bạn ơi!")
                .setContentText("Bạn có " + count + " từ vựng đang chờ. Vào học ngay thôi!")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true) //Tu dong bien mat khi User an vao thong bao
                .setContentIntent(pIntent); //Gan hanh dong khi User an vao thong bao
        noMa.notify(1, builder.build());
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        //Neu User khong dang nhap -> khong hien thi thong bao
        String userId = FirebaseAuth.getInstance().getUid();
        if (userId == null) return;

        //Doc du lieu ghi nho tu bo nho SharedPreferences
        SharedPreferences pre = context.getSharedPreferences("AppSettings", Context.MODE_PRIVATE);
        int limit = pre.getInt("daily_limit", 50);
        //Truy van xem co bao nhieu tu den han
        int count = DatabaseHelper.getInstance(context).getDueCardsCount(userId, limit);

        if (count > 0) {
            showNotification(context, count);
        }

        // --- TỰ ĐỘNG ĐẶT LỊCH GỐI ĐẦU CHO NGÀY MAI ---
        int h = pre.getInt("reminder_hour", 20);
        int m = pre.getInt("reminder_minute", 0);

        Calendar nextDay = Calendar.getInstance();
        nextDay.add(Calendar.DAY_OF_YEAR, 1); // Cộng thêm 1 ngày
        nextDay.set(Calendar.HOUR_OF_DAY, h);
        nextDay.set(Calendar.MINUTE, m);
        nextDay.set(Calendar.SECOND, 0);
        //Lay dich vu bao thuc cua he thong
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        // Dùng đúng requestCode 100 để đè lên lịch cũ nếu cần
        PendingIntent pIntent = PendingIntent.getBroadcast(context, 100, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        if (am != null) {
            try {
                //Android 6.0 (Marshmallow) co che do tiet kiem pin
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    // Dùng hàm Exact để ngày mai nổ chuẩn giờ
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextDay.getTimeInMillis(), pIntent);
                } else {
                    am.setExact(AlarmManager.RTC_WAKEUP, nextDay.getTimeInMillis(), pIntent);
                }
            } catch (SecurityException e) {
                e.printStackTrace(); // Phòng hờ lỗi quyền trên Android 12+
            }
        }
    }
}